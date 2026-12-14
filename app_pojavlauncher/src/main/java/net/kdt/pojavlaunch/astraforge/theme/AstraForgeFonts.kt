package net.kdt.pojavlaunch.astraforge.theme

import android.app.Activity
import android.content.Context
import androidx.annotation.FontRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import net.kdt.pojavlaunch.R

/** Bundled, offline font choices. IDs are stable because they are saved in preferences. */
data class AstraForgeFontChoice(val id: String, val label: String, @FontRes val resource: Int = 0) {
    fun family(): FontFamily = if (resource == 0) FontFamily.SansSerif else FontFamily(Font(resource))
}

object AstraForgeFonts {
    private const val PREFS = "astraforge_font_style"
    private const val KEY = "selected"
    val choices = listOf(
        AstraForgeFontChoice("default", "AstraForge Sans", R.font.font_poppins),
        AstraForgeFontChoice("minecraft", "Minecraft", R.font.minecraft_ten),
        AstraForgeFontChoice("pressstart2p", "Pixel · Press Start 2P", R.font.font_pressstart2p),
        AstraForgeFontChoice("silkscreen", "Pixel · Silkscreen", R.font.font_silkscreen),
        AstraForgeFontChoice("vt323", "Pixel · VT323", R.font.font_vt323),
        AstraForgeFontChoice("lato", "Lato", R.font.font_lato),
        AstraForgeFontChoice("poppins", "Poppins", R.font.font_poppins),
        AstraForgeFontChoice("firasans", "Fira Sans", R.font.font_firasans),
        AstraForgeFontChoice("kanit", "Kanit", R.font.font_kanit),
        AstraForgeFontChoice("oxygen", "Oxygen", R.font.font_oxygen),
        AstraForgeFontChoice("ibmplexmono", "IBM Plex Mono", R.font.font_ibmplexmono),
        AstraForgeFontChoice("varelaround", "Varela Round", R.font.font_varelaround),
        AstraForgeFontChoice("titilliumweb", "Titillium Web", R.font.font_titilliumweb),
        AstraForgeFontChoice("bebasneue", "Bebas Neue", R.font.font_bebasneue),
        AstraForgeFontChoice("anton", "Anton", R.font.font_anton),
        AstraForgeFontChoice("arvo", "Arvo", R.font.font_arvo),
        AstraForgeFontChoice("comforter", "Comforter", R.font.font_comforter),
        AstraForgeFontChoice("amaticsc", "Amatic SC", R.font.font_amaticsc),
        AstraForgeFontChoice("abrilfatface", "Abril Fatface", R.font.font_abrilfatface),
        AstraForgeFontChoice("lobster", "Lobster", R.font.font_lobster),
        AstraForgeFontChoice("righteous", "Righteous", R.font.font_righteous),
        AstraForgeFontChoice("alegreyasans", "Alegreya Sans", R.font.font_alegreyasans),
        AstraForgeFontChoice("hind", "Hind", R.font.font_hind),
        AstraForgeFontChoice("alfaslabone", "Alfa Slab One", R.font.font_alfaslabone),
        AstraForgeFontChoice("acme", "Acme", R.font.font_acme),
        AstraForgeFontChoice("architectsdaughter", "Architects Daughter", R.font.font_architectsdaughter),
        AstraForgeFontChoice("barlow", "Barlow", R.font.font_barlow),
        AstraForgeFontChoice("breeserif", "Bree Serif", R.font.font_breeserif),
        AstraForgeFontChoice("creepster", "Creepster", R.font.font_creepster),
        AstraForgeFontChoice("mukta", "Mukta", R.font.font_mukta),
        AstraForgeFontChoice("patrickhand", "Patrick Hand", R.font.font_patrickhand),
        AstraForgeFontChoice("chakrapetch", "Chakra Petch", R.font.font_chakrapetch),
        AstraForgeFontChoice("asapcondensed", "Asap Condensed", R.font.font_asapcondensed),
        AstraForgeFontChoice("inconsolata", "Inconsolata", R.font.font_inconsolata),
        AstraForgeFontChoice("cabincondensed", "Cabin Condensed", R.font.font_cabincondensed)
    )
    private var initialized = false
    var selectedId by mutableStateOf("default")
        private set

    fun initialize(context: Context) {
        if (initialized) return
        val saved = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "default")
        selectedId = choices.firstOrNull { it.id == saved }?.id ?: "default"
        initialized = true
    }

    fun select(context: Context, choice: AstraForgeFontChoice) {
        require(choice in choices)
        initialize(context)
        selectedId = choice.id
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, choice.id).apply()
        (context as? Activity)?.let { applyNativeTheme(it) }
    }

    /** Apply the selected family when a legacy Android activity or dialog is inflated. */
    @JvmStatic
    fun applyNativeTheme(activity: Activity) {
        initialize(activity)
        val style = when (selectedId) {
            "default" -> R.style.AstraForgeFont_poppins
            "minecraft" -> R.style.AstraForgeFont_minecraft
            "pressstart2p" -> R.style.AstraForgeFont_pressstart2p
            "silkscreen" -> R.style.AstraForgeFont_silkscreen
            "vt323" -> R.style.AstraForgeFont_vt323
            "lato" -> R.style.AstraForgeFont_lato
            "poppins" -> R.style.AstraForgeFont_poppins
            "firasans" -> R.style.AstraForgeFont_firasans
            "kanit" -> R.style.AstraForgeFont_kanit
            "oxygen" -> R.style.AstraForgeFont_oxygen
            "ibmplexmono" -> R.style.AstraForgeFont_ibmplexmono
            "varelaround" -> R.style.AstraForgeFont_varelaround
            "titilliumweb" -> R.style.AstraForgeFont_titilliumweb
            "bebasneue" -> R.style.AstraForgeFont_bebasneue
            "anton" -> R.style.AstraForgeFont_anton
            "arvo" -> R.style.AstraForgeFont_arvo
            "comforter" -> R.style.AstraForgeFont_comforter
            "amaticsc" -> R.style.AstraForgeFont_amaticsc
            "abrilfatface" -> R.style.AstraForgeFont_abrilfatface
            "lobster" -> R.style.AstraForgeFont_lobster
            "righteous" -> R.style.AstraForgeFont_righteous
            "alegreyasans" -> R.style.AstraForgeFont_alegreyasans
            "hind" -> R.style.AstraForgeFont_hind
            "alfaslabone" -> R.style.AstraForgeFont_alfaslabone
            "acme" -> R.style.AstraForgeFont_acme
            "architectsdaughter" -> R.style.AstraForgeFont_architectsdaughter
            "barlow" -> R.style.AstraForgeFont_barlow
            "breeserif" -> R.style.AstraForgeFont_breeserif
            "creepster" -> R.style.AstraForgeFont_creepster
            "mukta" -> R.style.AstraForgeFont_mukta
            "patrickhand" -> R.style.AstraForgeFont_patrickhand
            "chakrapetch" -> R.style.AstraForgeFont_chakrapetch
            "asapcondensed" -> R.style.AstraForgeFont_asapcondensed
            "inconsolata" -> R.style.AstraForgeFont_inconsolata
            "cabincondensed" -> R.style.AstraForgeFont_cabincondensed
            else -> R.style.AstraForgeFont_default
        }
        activity.theme.applyStyle(style, true)
    }

    fun selected(): AstraForgeFontChoice = choices.firstOrNull { it.id == selectedId } ?: choices.first()
}
