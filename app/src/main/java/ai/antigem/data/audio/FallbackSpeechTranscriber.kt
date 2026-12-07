package ai.antigem.data.audio

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Wraps a primary [SpeechTranscriber] (e.g. Antigravity hub or Claude voice relay) with an
 * automatic device fallback ([AndroidSpeechTranscriber]) whenever the primary session fails to
 * start or hits quota / rate-limit errors (such as `ResourceExhausted`), so live dictation
 * continues working without interrupting the user.
 */
class FallbackSpeechTranscriber(
    private val primary: SpeechTranscriber,
    private val fallback: SpeechTranscriber
) : SpeechTranscriber {

    private val _latestAmplitude = MutableStateFlow(0.08f)
    override val latestAmplitude: StateFlow<Float> = _latestAmplitude.asStateFlow()

    @Volatile private var activeDelegate: SpeechTranscriber? = null
    @Volatile private var amplitudeJob: Job? = null
    @Volatile private var primaryCooldownUntilMs: Long = 0L
    @Volatile private var activeSessionToken: Long = 0L

    private fun bindAmplitude(scope: CoroutineScope, delegate: SpeechTranscriber) {
        amplitudeJob?.cancel()
        amplitudeJob = scope.launch {
            delegate.latestAmplitude.collect { _latestAmplitude.value = it }
        }
    }

    private fun isQuotaOrSetupFailure(err: String): Boolean {
        val lower = err.lowercase()
        return "resource_exhausted" in lower ||
            "resourceexhausted" in lower ||
            "quota" in lower ||
            "exhausted" in lower ||
            "setup response" in lower ||
            "rate limit" in lower ||
            "unavailable" in lower
    }

    override fun startTranscriptionSession(
        scope: CoroutineScope,
        cascadeId: String,
        preCursorText: String,
        postCursorText: String,
        onPartialText: (String) -> Unit,
        onFinalText: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val token = System.nanoTime()
        activeSessionToken = token
        val now = System.currentTimeMillis()
        if (now < primaryCooldownUntilMs) {
            activeDelegate = fallback
            bindAmplitude(scope, fallback)
            fallback.startTranscriptionSession(
                scope = scope,
                cascadeId = cascadeId,
                preCursorText = preCursorText,
                postCursorText = postCursorText,
                onPartialText = onPartialText,
                onFinalText = onFinalText,
                onError = onError
            )
            return
        }

        var producedSpeech = false
        var switchedToFallback = false

        activeDelegate = primary
        bindAmplitude(scope, primary)

        primary.startTranscriptionSession(
            scope = scope,
            cascadeId = cascadeId,
            preCursorText = preCursorText,
            postCursorText = postCursorText,
            onPartialText = { text ->
                if (activeSessionToken == token && !switchedToFallback) {
                    producedSpeech = true
                    onPartialText(text)
                }
            },
            onFinalText = { text ->
                if (activeSessionToken == token && !switchedToFallback) {
                    producedSpeech = true
                    onFinalText(text)
                }
            },
            onError = { err ->
                if (activeSessionToken != token || switchedToFallback) return@startTranscriptionSession
                if (isQuotaOrSetupFailure(err)) {
                    primaryCooldownUntilMs = System.currentTimeMillis() + 3 * 60_000L
                }
                if (!producedSpeech) {
                    switchedToFallback = true
                    runCatching { primary.cancelTranscriptionSession() }
                    activeDelegate = fallback
                    bindAmplitude(scope, fallback)
                    fallback.startTranscriptionSession(
                        scope = scope,
                        cascadeId = cascadeId,
                        preCursorText = preCursorText,
                        postCursorText = postCursorText,
                        onPartialText = onPartialText,
                        onFinalText = onFinalText,
                        onError = onError
                    )
                } else {
                    onError(err)
                }
            }
        )
    }

    override fun stopTranscriptionSession(onDone: ((String) -> Unit)?) {
        activeSessionToken = 0L
        val delegate = activeDelegate ?: primary
        activeDelegate = null
        amplitudeJob?.cancel()
        amplitudeJob = null
        _latestAmplitude.value = 0.08f
        delegate.stopTranscriptionSession(onDone)
    }

    override fun cancelTranscriptionSession() {
        activeSessionToken = 0L
        val delegate = activeDelegate ?: primary
        activeDelegate = null
        amplitudeJob?.cancel()
        amplitudeJob = null
        _latestAmplitude.value = 0.08f
        delegate.cancelTranscriptionSession()
    }

    override fun pauseTranscriptionSession() {
        (activeDelegate ?: primary).pauseTranscriptionSession()
    }

    override fun resumeTranscriptionSession() {
        (activeDelegate ?: primary).resumeTranscriptionSession()
    }
}
