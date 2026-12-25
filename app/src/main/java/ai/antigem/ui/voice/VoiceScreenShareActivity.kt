package ai.antigem.ui.voice

import android.content.Context
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import ai.antigem.data.voice.AgyVoiceScreenShare

/**
 * Translucent helper activity used to launch Android's MediaProjection screen-capture
 * consent prompt cleanly from inside a Compose Dialog or floating call overlay.
 */
class VoiceScreenShareActivity : ComponentActivity() {

    private var dispatched = false

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        AgyVoiceScreenShare.onPermissionResult(applicationContext, result.resultCode, result.data)
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && !dispatched) {
            dispatched = true
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            runCatching {
                captureLauncher.launch(mpm.createScreenCaptureIntent())
            }.onFailure {
                AgyVoiceScreenShare.onPermissionResult(applicationContext, RESULT_CANCELED, null)
                finish()
            }
        }
    }
}
