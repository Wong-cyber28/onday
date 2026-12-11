package app.onday

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocalePrefs {
    private const val FILE = "onday"
    private const val KEY = "language"

    fun wrap(context: Context): Context {
        val language = get(context)
        if (language == "system") return context
        val locale = if (language == "zh") Locale.SIMPLIFIED_CHINESE else Locale.ENGLISH
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    fun get(context: Context): String {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, "system") ?: "system"
    }

    fun set(context: Context, language: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, language).apply()
    }
}
