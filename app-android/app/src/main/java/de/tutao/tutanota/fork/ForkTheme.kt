package de.tutao.tutanota.fork

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import de.tutao.tutashared.AndroidThemeFacade
import de.tutao.tutashared.ipc.ThemeFacade

/**
 * Material You: a theme built from the wallpaper colors (Android 12+), and the default until the
 * user picks another one in Settings > Appearance.
 *
 * The web client loads custom themes through ThemeFacade.getThemes(), so Material You is one more
 * theme in AndroidThemeFacade.themes, rebuilt for light or dark whenever the configuration changes.
 * It's never stored: ForkThemeFacade strips it when the web client saves the theme list.
 * The web side (src/ui/fork/ForkTheme.ts) fills in what Android has no role for.
 */
object ForkTheme {
	const val ID = "material_you"

	// AndroidThemeFacade's preference key for the chosen theme
	private const val THEME_PREFERENCE_KEY = "theme"

	private fun isAvailable() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

	/** Adds Material You to the facade's themes and makes it the default when no theme was picked yet. */
	fun install(facade: AndroidThemeFacade) {
		if (!isAvailable()) return
		if (!facade.defaultSharedPreferences.contains(THEME_PREFERENCE_KEY)) {
			facade.themePreference = ID
		}
		refresh(facade, facade.context.resources.configuration)
	}

	/** Rebuilds Material You for the configuration's light or dark mode. */
	fun refresh(facade: AndroidThemeFacade, configuration: Configuration) {
		if (!isAvailable()) return
		val night = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
		facade.themes = facade.themes.filter { it["themeId"] != ID } + materialYou(facade.context, night)
	}

	private fun materialYou(context: Context, night: Boolean): Map<String, String> {
		val c: ColorScheme = if (night) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
		return mapOf(
			"themeId" to ID,
			"base" to if (night) "dark" else "light",
			"primary" to c.primary.hex(),
			"on_primary" to c.onPrimary.hex(),
			"primary_container" to c.primaryContainer.hex(),
			"on_primary_container" to c.onPrimaryContainer.hex(),
			"primary_fixed" to c.primaryFixed.hex(),
			"on_primary_fixed" to c.onPrimaryFixed.hex(),
			"primary_fixed_dim" to c.primaryFixedDim.hex(),
			"on_primary_fixed_variant" to c.onPrimaryFixedVariant.hex(),
			"secondary" to c.secondary.hex(),
			"on_secondary" to c.onSecondary.hex(),
			"secondary_container" to c.secondaryContainer.hex(),
			"on_secondary_container" to c.onSecondaryContainer.hex(),
			"secondary_fixed" to c.secondaryFixed.hex(),
			"on_secondary_fixed" to c.onSecondaryFixed.hex(),
			"secondary_fixed_dim" to c.secondaryFixedDim.hex(),
			"on_secondary_fixed_variant" to c.onSecondaryFixedVariant.hex(),
			"tertiary" to c.tertiary.hex(),
			"on_tertiary" to c.onTertiary.hex(),
			"tertiary_container" to c.tertiaryContainer.hex(),
			"on_tertiary_container" to c.onTertiaryContainer.hex(),
			"tertiary_fixed" to c.tertiaryFixed.hex(),
			"on_tertiary_fixed" to c.onTertiaryFixed.hex(),
			"tertiary_fixed_dim" to c.tertiaryFixedDim.hex(),
			"on_tertiary_fixed_variant" to c.onTertiaryFixedVariant.hex(),
			"surface" to c.surface.hex(),
			"surface_container" to c.surfaceContainer.hex(),
			"surface_container_high" to c.surfaceContainerHigh.hex(),
			"surface_container_highest" to c.surfaceContainerHighest.hex(),
			"on_surface" to c.onSurface.hex(),
			"on_surface_variant" to c.onSurfaceVariant.hex(),
			"outline" to c.outline.hex(),
			"outline_variant" to c.outlineVariant.hex(),
			"error" to c.error.hex(),
			"on_error" to c.onError.hex(),
			"error_container" to c.errorContainer.hex(),
			"on_error_container" to c.onErrorContainer.hex(),
			// deprecated tokens that parts of the web client still read
			"experimental_primary_container" to c.primaryContainer.hex(),
			"experimental_on_primary_container" to c.onPrimaryContainer.hex(),
			"experimental_tertiary" to c.tertiary.hex(),
		)
	}

	private fun Color.hex(): String = String.format("#%06X", toArgb() and 0xFFFFFF)
}

/** The ThemeFacade the web client talks to: AndroidThemeFacade, except Material You is never stored. */
class ForkThemeFacade(private val facade: AndroidThemeFacade) : ThemeFacade by facade {
	override suspend fun setThemes(themes: List<Map<String, String>>) {
		facade.setThemes(themes.filter { it["themeId"] != ForkTheme.ID })
		val configuration = facade.context.resources.configuration
		ForkTheme.refresh(facade, configuration)
		facade.applyTheme(configuration)
	}
}
