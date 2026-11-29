/**
 * fork: the web half of the Material You theme. Android builds it from the wallpaper colors
 * (app-android/app/.../fork/ForkTheme.kt) and sends the Material 3 color roles, plus "base": light
 * or dark. Tuta's themes have more tokens than Material 3 roles (warning, success, illustrations),
 * so those come from the built-in theme of the same base.
 */
import type { BaseThemeId, Theme } from "../theme"
import { getAppLogo } from "../base/Logo"
import { EnvProvider } from "../../platform-kit/app-env"

// ThemeController loads at boot, so this module goes into the boot bundle too
EnvProvider.assertMainOrNodeBoot()

export const MATERIAL_YOU_THEME_ID = "material_you"

type MaterialYouTheme = Theme & { base?: BaseThemeId }

function isMaterialYou(theme: Theme): theme is MaterialYouTheme {
	return theme.themeId === MATERIAL_YOU_THEME_ID
}

/** Completes a theme loaded from the native side; every other theme is returned unchanged. */
export function completeForkTheme(theme: Theme, getBaseTheme: (base: BaseThemeId) => Theme): Theme {
	if (!isMaterialYou(theme)) return theme
	return { ...getBaseTheme(theme.base ?? "light"), ...stateColors(theme), ...theme, logo: getAppLogo(theme.outline_variant) }
}

/**
 * Hover, focus and selection tints. The built-in light theme's are red-tinted, so Material You makes
 * its own the way the built-in themes do: a neutral role with rising alpha.
 */
function stateColors(theme: MaterialYouTheme): Partial<Theme> {
	const dark = theme.base === "dark"
	const tint = dark ? theme.on_surface_variant : theme.outline_variant
	if (!/^#[0-9a-fA-F]{6}$/.test(tint ?? "")) return {}
	const [hover, focus, active] = dark ? ["77", "99", "AA"] : ["44", "55", "66"]
	return { state_bg_hover: tint + hover, state_bg_focus: tint + focus, state_bg_active: tint + active }
}

/** Whether Material You is light; null for every other theme. */
export function isForkLightTheme(theme: Theme): boolean | null {
	return isMaterialYou(theme) ? theme.base !== "dark" : null
}

/** The theme picker's label for a custom theme id. */
export function forkThemeName(themeId: string): string {
	return themeId === MATERIAL_YOU_THEME_ID ? "Material You" : themeId
}
