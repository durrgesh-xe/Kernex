package ai.antigem.data.agent

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateMapOf
import org.json.JSONArray
import java.security.MessageDigest

/**
 * Persists user-dismissed `AgentError` cards per conversation so clearing noisy retry/execution
 * error cards stays clean across scroll, chat switches, and app restarts.
 */
object DismissedErrorStore {
    private const val PREFS_NAME = "dismissed_agent_errors"
    private const val KEY_PREFIX = "conv_"

    @Volatile
    private var prefs: SharedPreferences? = null

    /** Observable map of conversationId -> dismissed error keys for instant Compose recomposition. */
    private val dismissedByChat = mutableStateMapOf<String, Set<String>>()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = p
            p.all.forEach { (k, v) ->
                if (k.startsWith(KEY_PREFIX) && v is String) {
                    val chatId = k.removePrefix(KEY_PREFIX)
                    val set = parseArray(v)
                    if (set.isNotEmpty()) dismissedByChat[chatId] = set
                }
            }
        }
    }

    fun dismissedKeysFor(context: Context, conversationId: String): Set<String> {
        init(context)
        return dismissedByChat[conversationId].orEmpty()
    }

    fun dismiss(context: Context, conversationId: String, errorKey: String) {
        if (conversationId.isBlank() || errorKey.isBlank()) return
        init(context)
        val current = dismissedByChat[conversationId].orEmpty()
        if (errorKey in current) return
        val updated = current + errorKey
        dismissedByChat[conversationId] = updated
        prefs?.edit()?.putString(KEY_PREFIX + conversationId, encodeArray(updated))?.apply()
    }

    fun clearConversation(context: Context, conversationId: String) {
        if (conversationId.isBlank()) return
        init(context)
        dismissedByChat.remove(conversationId)
        prefs?.edit()?.remove(KEY_PREFIX + conversationId)?.apply()
    }

    fun fingerprint(
        title: String,
        userMessage: String,
        shortError: String,
        fullError: String,
        errorCode: Int?,
        errorId: String,
        rawJson: String
    ): String {
        val raw = listOf(
            title,
            userMessage,
            shortError,
            fullError,
            errorCode?.toString().orEmpty(),
            errorId,
            rawJson
        ).joinToString("\u0000")
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun parseArray(json: String): Set<String> = runCatching {
        val arr = JSONArray(json)
        buildSet(arr.length()) {
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }.getOrDefault(emptySet())

    private fun encodeArray(keys: Set<String>): String = JSONArray().apply {
        keys.forEach { put(it) }
    }.toString()
}
