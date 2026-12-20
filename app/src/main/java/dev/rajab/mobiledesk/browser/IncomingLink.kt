package dev.rajab.mobiledesk.browser

/**
 * What to open for a link or text another app sends to MobileDesk: a web address, or a search
 * for the text. Only http and https addresses are ever opened, so another app cannot make the
 * browser run a javascript: or data: address, or read files through file: or content: ones.
 */
object IncomingLink {
    const val ACTION_VIEW = "android.intent.action.VIEW"
    const val ACTION_SEND = "android.intent.action.SEND"
    const val ACTION_WEB_SEARCH = "android.intent.action.WEB_SEARCH"
    const val ACTION_PROCESS_TEXT = "android.intent.action.PROCESS_TEXT"

    /** Longer text is cut before searching for it. */
    const val MAX_SEARCH_CHARS = 1000

    private val WEB_ADDRESS = Regex("""https?://[^\s<>"'`]+""", RegexOption.IGNORE_CASE)
    private const val TRAILING_PUNCTUATION = ".,;:!?'\""
    private val CLOSING = mapOf(')' to '(', ']' to '[', '}' to '{')

    /**
     * The address to open for an intent's [action], with its data URI [data] (for VIEW) and its
     * [text] (the shared text, the selected text or the search query); null if there is nothing
     * that may be opened.
     */
    fun target(action: String?, data: String?, text: String?): String? = when (action) {
        ACTION_VIEW -> data?.trim()?.takeIf(::isWebAddress)
        ACTION_SEND, ACTION_WEB_SEARCH, ACTION_PROCESS_TEXT -> text?.let(::fromText)
        else -> null
    }

    /** The first web address in [text], or [text] itself as an address or host, or else a search for it. */
    fun fromText(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        WEB_ADDRESS.find(trimmed)?.let { match -> return trimTrailing(match.value) }
        val uri = UrlInput.toUri(trimmed.take(MAX_SEARCH_CHARS))
        return if (uri != null && isWebAddress(uri)) uri else UrlInput.searchUri(trimmed.take(MAX_SEARCH_CHARS))
    }

    // Sentence punctuation after a link, and closing brackets with no opener inside it, as in
    // "(see https://example.com)"; a link's own brackets stay, as in Mercury_(planet).
    private fun trimTrailing(link: String): String {
        var end = link.length
        while (end > 0) {
            val c = link[end - 1]
            val opener = CLOSING[c]
            val drop = when {
                c in TRAILING_PUNCTUATION -> true
                opener != null -> link.substring(0, end).count { it == opener } < link.substring(0, end).count { it == c }
                else -> false
            }
            if (!drop) break
            end--
        }
        return link.substring(0, end)
    }

    fun isWebAddress(uri: String): Boolean {
        val scheme = uri.substringBefore(':', missingDelimiterValue = "").lowercase()
        return (scheme == "http" || scheme == "https") && uri.length > scheme.length + 3 && uri.substring(scheme.length).startsWith("://")
    }
}
