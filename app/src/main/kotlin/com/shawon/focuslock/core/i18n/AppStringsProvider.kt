package com.shawon.focuslock.core.i18n

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.staticCompositionLocalOf
import com.shawon.focuslock.domain.model.AppLanguage
import java.util.Locale

val LocalAppStrings = staticCompositionLocalOf { StringsEn }

object AppStringsProvider {

    fun isBangla(language: AppLanguage, configuration: Configuration? = null): Boolean {
        return when (language) {
            AppLanguage.ENGLISH -> false
            AppLanguage.BANGLA -> true
            AppLanguage.SYSTEM -> {
                val sysLocale = configuration?.locales?.takeIf { !it.isEmpty }?.get(0)
                    ?: Locale.getDefault()
                sysLocale.language.equals("bn", ignoreCase = true)
            }
        }
    }

    fun forBangla(isBangla: Boolean): AppStrings = if (isBangla) StringsBn else StringsEn

    fun get(context: Context, language: AppLanguage): AppStrings {
        return forBangla(isBangla(language, context.resources.configuration))
    }
}
