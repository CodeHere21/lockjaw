package app.lockjaw.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Settings(
    val blockingOn: Boolean = false,
    val sites: List<String> = emptyList(),
    val categories: Set<Category> = emptySet(),
    val hasPassword: Boolean = false,
) {
    /** Every domain that should be blocked while blocking is on. */
    val blockedDomains: Set<String> by lazy {
        buildSet {
            addAll(sites)
            categories.forEach { addAll(it.domains) }
        }
    }
}

/**
 * Keeps the user's settings on the phone (in app-private storage) and shares them between the
 * screen and the blocking service, which run in the same process.
 */
object Store {
    private const val FILE = "lockjaw"
    private const val KEY_ON = "blocking_on"
    private const val KEY_SITES = "sites"
    private const val KEY_CATEGORIES = "categories"
    private const val KEY_PASSWORD = "password_hash"

    private lateinit var prefs: SharedPreferences
    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        reload()
    }

    private fun reload() {
        _settings.value = Settings(
            blockingOn = prefs.getBoolean(KEY_ON, false),
            sites = prefs.getStringSet(KEY_SITES, emptySet())!!.sorted(),
            categories = prefs.getStringSet(KEY_CATEGORIES, emptySet())!!
                .mapNotNull { name -> Category.entries.find { it.name == name } }
                .toSet(),
            hasPassword = prefs.getString(KEY_PASSWORD, null) != null,
        )
    }

    private fun edit(block: SharedPreferences.Editor.() -> Unit) {
        // commit() rather than apply(): the setting must survive even if the app is killed right away.
        prefs.edit().apply(block).commit()
        reload()
    }

    fun checkPassword(password: String): Boolean =
        prefs.getString(KEY_PASSWORD, null)?.let { Password.verify(password, it) } ?: false

    fun setPassword(password: String) = edit { putString(KEY_PASSWORD, Password.hash(password)) }

    fun setBlockingOn(on: Boolean) = edit { putBoolean(KEY_ON, on) }

    fun addSite(domain: String) = edit { putStringSet(KEY_SITES, settings.value.sites.toSet() + domain) }

    fun removeSite(domain: String) = edit { putStringSet(KEY_SITES, settings.value.sites.toSet() - domain) }

    fun setCategory(category: Category, on: Boolean) {
        val current = settings.value.categories
        val updated = if (on) current + category else current - category
        edit { putStringSet(KEY_CATEGORIES, updated.map { it.name }.toSet()) }
    }
}
