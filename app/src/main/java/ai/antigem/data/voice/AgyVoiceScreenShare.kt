package ai.antigem.data.voice

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import android.view.WindowManager
import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.data.remote.AgyHubClient
import ai.antigem.ui.components.AppToastHelper
import ai.antigem.ui.components.ChatToastType
import exa.language_server_pb.MessageDeliveryStrategy
import exa.language_server_pb.Model
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

/**
 * Manages optional live screen sharing during an Antigravity voice call via [MediaProjection].
 *
 * When active, snapshots of the user's current screen (Settings, browser, or any app) can be
 * uploaded to the active voice call conversation automatically when the user finishes speaking
 * or manually on tap so the agent can see and explain what is on screen.
 */
object AgyVoiceScreenShare {
    private const val TAG = "AgyVoiceScreenShare"
    private const val MIN_AUTO_INTERVAL_MS = 6000L
    private const val MAX_EDGE_PX = 720
    private const val THUMB_EDGE_PX = 240

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()

    private val _lastSentAt = MutableStateFlow(0L)
    val lastSentAt: StateFlow<Long> = _lastSentAt.asStateFlow()

    @Volatile private var appContext: Context? = null
    @Volatile private var projection: MediaProjection? = null
    @Volatile private var virtualDisplay: VirtualDisplay? = null
    @Volatile private var imageReader: ImageReader? = null
    @Volatile private var capWidth = 720
    @Volatile private var capHeight = 1280
    @Volatile private var lastAutoCaptureElapsed = 0L
    @Volatile private var lastFrameHash = 0

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.i(TAG, "MediaProjection stopped by system or user")
            stop()
        }
    }

    /** Launches the translucent permission activity to request screen capture consent. */
    fun requestStart(context: Context) {
        if (_active.value) return
        val app = context.applicationContext
        appContext = app
        AgyVoiceCall.noteScreenShareEvent("Requesting screen share permission")
        val intent = Intent(app, ai.antigem.ui.voice.VoiceScreenShareActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(intent) }
            .onFailure {
                Log.w(TAG, "Failed to launch screen share consent activity: ${it.message}")
                AppToastHelper.showToast("Couldn't start screen share: ${it.message}", ChatToastType.ERROR)
            }
    }

    /** Called by [ai.antigem.ui.voice.VoiceScreenShareActivity] once consent completes. */
    fun onPermissionResult(context: Context, resultCode: Int, data: Intent?) {
        val app = context.applicationContext
        appContext = app
        if (resultCode != Activity.RESULT_OK || data == null) {
            AgyVoiceCall.noteScreenShareEvent("Screen share permission cancelled")
            AppToastHelper.showToast("Screen sharing cancelled", ChatToastType.INFO)
            return
        }

        // Android 14+ requires the foreground service to carry FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        // before calling MediaProjectionManager.getMediaProjection().
        mainHandler.post {
            runCatching {
                val svcIntent = Intent(app, AgyVoiceCallService::class.java)
                    .setAction(AgyVoiceCallService.ACTION_UPGRADE_PROJECTION)
                app.startService(svcIntent)
            }
            mainHandler.postDelayed({
                beginProjection(app, resultCode, data)
            }, 180)
        }
    }

    private fun beginProjection(app: Context, resultCode: Int, data: Intent) {
        stopInternal(notifyService = false)
        runCatching {
            val mpm = app.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val mp = mpm.getMediaProjection(resultCode, data)
            if (mp == null) {
                AppToastHelper.showToast("Screen capture permission unavailable", ChatToastType.ERROR)
                return
            }

            val metrics = app.resources.displayMetrics
            var w = metrics.widthPixels
            var h = metrics.heightPixels
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching {
                    val bounds = (app.getSystemService(Context.WINDOW_SERVICE) as WindowManager).currentWindowMetrics.bounds
                    if (bounds.width() > 0 && bounds.height() > 0) {
                        w = bounds.width()
                        h = bounds.height()
                    }
                }
            }
            val maxSide = maxOf(w, h).coerceAtLeast(1)
            val scale = if (maxSide > MAX_EDGE_PX) MAX_EDGE_PX.toFloat() / maxSide else 1f
            capWidth = (w * scale).toInt().coerceAtLeast(360) and 0xFFFFFFFE.toInt()
            capHeight = (h * scale).toInt().coerceAtLeast(640) and 0xFFFFFFFE.toInt()
            val dpi = metrics.densityDpi.coerceAtLeast(160)

            val reader = ImageReader.newInstance(capWidth, capHeight, PixelFormat.RGBA_8888, 2)
            mp.registerCallback(projectionCallback, mainHandler)
            val vd = mp.createVirtualDisplay(
                "KernexVoiceScreenShare",
                capWidth,
                capHeight,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                mainHandler
            )

            projection = mp
            imageReader = reader
            virtualDisplay = vd
            lastFrameHash = 0
            lastAutoCaptureElapsed = 0L
            _active.value = true
            AgyVoiceCall.setScreenSharingState(true)
            AgyVoiceCall.noteScreenShareEvent("Screen sharing started (${capWidth}x$capHeight)")
            AppToastHelper.showToast("Screen sharing started — open any screen and ask", ChatToastType.SUCCESS)
        }.onFailure { e ->
            Log.e(TAG, "Failed to start MediaProjection: ${e.message}", e)
            stopInternal(notifyService = true)
            AgyVoiceCall.noteScreenShareEvent("Screen share failed: ${e.message}")
            AppToastHelper.showToast("Could not start screen share: ${e.message}", ChatToastType.ERROR)
        }
    }

    /** Stops active screen sharing and releases projection resources. */
    fun stop() {
        stopInternal(notifyService = true)
    }

    private fun stopInternal(notifyService: Boolean) {
        val wasActive = _active.value
        _active.value = false
        _sending.value = false
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { projection?.unregisterCallback(projectionCallback) }
        runCatching { projection?.stop() }
        projection = null
        lastFrameHash = 0
        if (wasActive) {
            AgyVoiceCall.setScreenSharingState(false)
            AgyVoiceCall.noteScreenShareEvent("Screen sharing stopped")
        }
        if (notifyService) {
            appContext?.let { ctx ->
                mainHandler.post {
                    runCatching {
                        ctx.startService(Intent(ctx, AgyVoiceCallService::class.java).setAction(AgyVoiceCallService.ACTION_DOWNGRADE_PROJECTION))
                    }
                }
            }
        }
    }

    /**
     * Automatically sends the current screen frame into the active call conversation when the user
     * finishes speaking, throttled by [MIN_AUTO_INTERVAL_MS] and frame deduplication.
     */
    fun onUserUtteranceFinished(spokenText: String) {
        if (!_active.value) return
        val clean = spokenText.trim()
        if (clean.length < 2) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastAutoCaptureElapsed < MIN_AUTO_INTERVAL_MS) return
        captureAndSend(spokenText = clean, forceIfUnchanged = false)
    }

    /** Captures the current screen immediately and sends it to the voice agent conversation. */
    fun captureAndSend(spokenText: String? = null, forceIfUnchanged: Boolean = true) {
        if (!_active.value) return
        scope.launch {
            if (_sending.value) return@launch
            _sending.value = true
            try {
                // Allow a brief frame settle when triggered from button tap
                delay(180)
                val captured = grabCurrentJpeg() ?: return@launch
                val (jpegBytes, thumbBytes, hash) = captured
                if (!forceIfUnchanged && hash == lastFrameHash && SystemClock.elapsedRealtime() - lastAutoCaptureElapsed < 15_000L) {
                    return@launch
                }
                val st = AgyVoiceCall.state.value
                val cid = st.conversationId?.takeIf { it.isNotBlank() } ?: return@launch
                lastAutoCaptureElapsed = SystemClock.elapsedRealtime()
                lastFrameHash = hash

                val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
                val thumbB64 = Base64.encodeToString(thumbBytes, Base64.NO_WRAP)
                val hub = AgyHubClient()
                val hubUrl = AuthPreferences.currentHubUrl
                val saveRes = hub.saveMediaAsArtifact(
                    mimeType = "image/jpeg",
                    base64Data = b64,
                    description = "Shared phone screen during voice call",
                    thumbnailBase64 = thumbB64,
                    hubUrl = hubUrl
                )
                val uri = saveRes.getOrNull()?.takeIf { it.isNotBlank() }
                // Avoid sending the full base64 payload a second time when the hub already saved the artifact URI
                val media = AgyHubClient.AgyMediaItem(
                    mimeType = "image/jpeg",
                    base64 = if (uri != null) "" else b64,
                    description = "Shared phone screen",
                    uri = uri
                )
                val modelNum = AgyVoiceCall.currentPlanModel()
                val modelEnum = Model.fromValue(modelNum)?.name.orEmpty()
                val prompt = buildString {
                    append("[Shared phone screen during live voice call]")
                    if (!spokenText.isNullOrBlank()) {
                        append("\nUser asked while sharing this screen: \"").append(spokenText.trim()).append("\"")
                    } else {
                        append("\nThe user manually shared this snapshot of their phone screen. Answer concisely by voice or explain the visible settings/content.")
                    }
                }
                val res = hub.sendUserPrompt(
                    cascadeId = cid,
                    text = prompt,
                    modelEnum = modelEnum,
                    media = listOf(media),
                    hubUrl = hubUrl,
                    deliveryStrategy = MessageDeliveryStrategy.MESSAGE_DELIVERY_STRATEGY_WHEN_IDLE,
                    clientMessageId = UUID.randomUUID().toString()
                )
                if (res.isSuccess) {
                    _lastSentAt.value = System.currentTimeMillis()
                    AgyVoiceCall.noteScreenShareEvent("Sent screen frame (${jpegBytes.size / 1024} KB)")
                    if (forceIfUnchanged) {
                        withContext(Dispatchers.Main) {
                            AppToastHelper.showToast("Screen sent to agent", ChatToastType.SUCCESS)
                        }
                    }
                } else {
                    Log.w(TAG, "sendUserPrompt for shared screen failed: ${res.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "captureAndSend error: ${e.message}")
            } finally {
                _sending.value = false
            }
        }
    }

    private fun grabCurrentJpeg(): Triple<ByteArray, ByteArray, Int>? {
        val reader = imageReader ?: return null
        var img: Image? = null
        return try {
            img = reader.acquireLatestImage() ?: return null
            val planes = img.planes
            if (planes.isEmpty()) return null
            val plane = planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * img.width
            val rawBitmap = Bitmap.createBitmap(
                img.width + rowPadding / pixelStride,
                img.height,
                Bitmap.Config.ARGB_8888
            )
            rawBitmap.copyPixelsFromBuffer(buffer)
            val cropped = if (rawBitmap.width != img.width) {
                Bitmap.createBitmap(rawBitmap, 0, 0, img.width, img.height).also { rawBitmap.recycle() }
            } else {
                rawBitmap
            }
            val out = ByteArrayOutputStream()
            cropped.compress(Bitmap.CompressFormat.JPEG, 70, out)
            val maxDim = maxOf(cropped.width, cropped.height).coerceAtLeast(1)
            val thumbScale = if (maxDim > THUMB_EDGE_PX) THUMB_EDGE_PX.toFloat() / maxDim else 1f
            val tw = (cropped.width * thumbScale).toInt().coerceAtLeast(1)
            val th = (cropped.height * thumbScale).toInt().coerceAtLeast(1)
            val thumbBmp = Bitmap.createScaledBitmap(cropped, tw, th, true)
            val thumbOut = ByteArrayOutputStream()
            thumbBmp.compress(Bitmap.CompressFormat.JPEG, 55, thumbOut)
            if (thumbBmp !== cropped) thumbBmp.recycle()
            val hash = samplePixelHash(cropped)
            cropped.recycle()
            Triple(out.toByteArray(), thumbOut.toByteArray(), hash)
        } catch (e: Exception) {
            Log.w(TAG, "grabCurrentJpeg failed: ${e.message}")
            null
        } finally {
            runCatching { img?.close() }
        }
    }

    private fun samplePixelHash(bmp: Bitmap): Int {
        var h = 17
        val cols = 6
        val rows = 8
        for (ry in 1..rows) {
            val y = (bmp.height * ry) / (rows + 1)
            for (rx in 1..cols) {
                val x = (bmp.width * rx) / (cols + 1)
                h = 31 * h + bmp.getPixel(x, y)
            }
        }
        return h
    }
}
