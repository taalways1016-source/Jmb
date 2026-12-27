package com.example.util

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.NotoNastaliqFallbackFamily

data class DateSheetFontStatus(
    val isJameelNooriAvailable: Boolean,
    val activeUrduFontName: String,
    val activeArabicFontName: String,
    val warningMessage: String?,
)

/**
 * Loads the licensed Jameel Noori Nastaleeq (.ttf) font from assets/fonts/JameelNooriNastaleeq.ttf
 * as the primary Urdu font for both Jetpack Compose UI and Android Canvas/PdfDocument generators.
 * Keeps bundled Noto Nastaliq Urdu strictly as a fallback if the primary asset cannot be loaded.
 */
object UrduDateSheetFontProvider {
    private const val ASSET_JAMEEL_PATH = "fonts/JameelNooriNastaleeq.ttf"
    private const val ASSET_JAMEEL_ALT_PATH = "fonts/jameel_noori_nastaleeq.ttf"

    @Volatile
    private var cachedJameelTypeface: Typeface? = null

    @Volatile
    private var cachedJameelComposeFamily: FontFamily? = null

    @Volatile
    private var cachedResolvedAssetPath: String? = null

    @Volatile
    private var jameelLoadAttempted: Boolean = false

    fun ensureInitialized(context: Context) {
        val appContext = context.applicationContext ?: context
        loadJameelTypeface(appContext)
        val primaryFamily = getUrduComposeFontFamily(appContext)
        if (com.example.ui.theme.UrduNastaliqFamily != primaryFamily) {
            com.example.ui.theme.UrduNastaliqFamily = primaryFamily
        }
    }

    fun inspectFontStatus(context: Context): DateSheetFontStatus {
        val hasJameel = loadJameelTypeface(context) != null
        return if (hasJameel) {
            DateSheetFontStatus(
                isJameelNooriAvailable = true,
                activeUrduFontName = "Jameel Noori Nastaleeq",
                activeArabicFontName = "Amiri (Arabic)",
                warningMessage = null,
            )
        } else {
            DateSheetFontStatus(
                isJameelNooriAvailable = false,
                activeUrduFontName = "Noto Nastaliq Urdu (bundled fallback)",
                activeArabicFontName = "Amiri (bundled Arabic font)",
                warningMessage = "Jameel Noori Nastaleeq (.ttf) could not be loaded from assets/fonts/JameelNooriNastaleeq.ttf. " +
                    "Currently rendering Urdu with bundled Noto Nastaliq Urdu fallback.",
            )
        }
    }

    fun getUrduTypeface(context: Context): Typeface {
        loadJameelTypeface(context)?.let { return it }
        return ResourcesCompat.getFont(context, R.font.noto_nastaliq_urdu)
            ?: Typeface.DEFAULT
    }

    fun getUrduBoldTypeface(context: Context): Typeface {
        val base = getUrduTypeface(context)
        return Typeface.create(base, Typeface.BOLD)
    }

    private val URDU_CHAR_REGEX = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")

    fun containsUrdu(text: String?): Boolean =
        !text.isNullOrBlank() && URDU_CHAR_REGEX.containsMatchIn(text)

    fun getArabicTypeface(context: Context): Typeface {
        return ResourcesCompat.getFont(context, R.font.amiri)
            ?: ResourcesCompat.getFont(context, R.font.noto_naskh_arabic)
            ?: Typeface.DEFAULT
    }

    fun getLatinTypeface(context: Context): Typeface {
        return ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
            ?: Typeface.DEFAULT
    }

    val ArabicComposeFontFamily: FontFamily = FontFamily(
        Font(R.font.amiri, FontWeight.Normal),
        Font(R.font.amiri, FontWeight.Bold),
    )

    fun getUrduComposeFontFamily(context: Context): FontFamily {
        cachedJameelComposeFamily?.let { return it }
        synchronized(this) {
            cachedJameelComposeFamily?.let { return it }
            val appContext = context.applicationContext ?: context
            val assetPath = findAvailableJameelAssetPath(appContext)
            if (assetPath != null) {
                val family = FontFamily(
                    Font(assetPath, appContext.assets, FontWeight.Normal),
                    Font(assetPath, appContext.assets, FontWeight.Medium),
                    Font(assetPath, appContext.assets, FontWeight.SemiBold),
                    Font(assetPath, appContext.assets, FontWeight.Bold),
                )
                cachedJameelComposeFamily = family
                return family
            }
            val resId = appContext.resources.getIdentifier("jameel_noori_nastaleeq", "font", appContext.packageName)
            if (resId != 0) {
                val family = FontFamily(
                    Font(resId, FontWeight.Normal),
                    Font(resId, FontWeight.Medium),
                    Font(resId, FontWeight.SemiBold),
                    Font(resId, FontWeight.Bold),
                )
                cachedJameelComposeFamily = family
                return family
            }
            return NotoNastaliqFallbackFamily
        }
    }

    private fun findAvailableJameelAssetPath(context: Context): String? {
        cachedResolvedAssetPath?.let { return it }
        for (assetPath in listOf(ASSET_JAMEEL_PATH, ASSET_JAMEEL_ALT_PATH)) {
            try {
                context.assets.open(assetPath).use { /* verify exists */ }
                cachedResolvedAssetPath = assetPath
                return assetPath
            } catch (_: Exception) {
                // Not present at this asset path
            }
        }
        return null
    }

    private fun loadJameelTypeface(context: Context): Typeface? {
        cachedJameelTypeface?.let { return it }
        if (jameelLoadAttempted) return cachedJameelTypeface
        synchronized(this) {
            cachedJameelTypeface?.let { return it }
            if (jameelLoadAttempted) return cachedJameelTypeface
            val appContext = context.applicationContext ?: context
            val assetPath = findAvailableJameelAssetPath(appContext)
            if (assetPath != null) {
                try {
                    val tf = Typeface.createFromAsset(appContext.assets, assetPath)
                    if (tf != null) {
                        cachedJameelTypeface = tf
                        jameelLoadAttempted = true
                        return tf
                    }
                } catch (_: Exception) {
                    // Fall through to res/font check
                }
            }
            val resId = appContext.resources.getIdentifier("jameel_noori_nastaleeq", "font", appContext.packageName)
            if (resId != 0) {
                try {
                    val tf = ResourcesCompat.getFont(appContext, resId)
                    if (tf != null) {
                        cachedJameelTypeface = tf
                        jameelLoadAttempted = true
                        return tf
                    }
                } catch (_: Exception) {
                    // Fall through to Noto fallback
                }
            }
            jameelLoadAttempted = true
            return null
        }
    }
}
