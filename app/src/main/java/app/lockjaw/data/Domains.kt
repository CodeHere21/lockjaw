package app.lockjaw.data

/** Helpers for turning what the user types into a domain, and for matching lookups against a block list. */
object Domains {

    private val LABEL = Regex("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?$")

    /**
     * Turns user input such as "https://www.eBay.com/deals" or "amazon" into a bare domain
     * ("ebay.com", "amazon.com"). Returns null if the input can't be a domain.
     */
    fun normalize(input: String): String? {
        var s = input.trim().lowercase()
        s = s.substringAfter("://")
        s = s.substringBefore('/').substringBefore('?').substringBefore('#')
        s = s.substringAfterLast('@').substringBefore(':')
        s = s.trimEnd('.')
        if (s.startsWith("www.")) s = s.removePrefix("www.")
        if (s.isEmpty()) return null
        if (!s.contains('.')) s = "$s.com"
        if (s.length > 253) return null
        val labels = s.split('.')
        if (labels.any { !LABEL.matches(it) }) return null
        if (labels.last().all { it.isDigit() }) return null // looks like an IP address
        return s
    }

    /** True if [host] or any parent domain of it is in [blocked]. "m.ebay.com" matches "ebay.com". */
    fun isBlocked(host: String, blocked: Set<String>): Boolean {
        if (blocked.isEmpty()) return false
        var h = host.lowercase().trimEnd('.')
        while (true) {
            if (h in blocked) return true
            val dot = h.indexOf('.')
            if (dot < 0) return false
            h = h.substring(dot + 1)
        }
    }
}
