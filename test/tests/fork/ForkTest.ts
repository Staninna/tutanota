// fork: tests for the fork's web modules
import o from "@tutao/otest"
import { downcast } from "../../../src/platform-kit/utils"
import { Theme } from "../../../src/ui/theme.js"
import { completeForkTheme, forkThemeName, isForkLightTheme, MATERIAL_YOU_THEME_ID } from "../../../src/ui/fork/ForkTheme.js"
import { isForkApp, isForkHiddenNews } from "../../../src/applications/common/fork/ForkApp.js"
import { isForkShell } from "../../../src/applications/mail-app/fork/ForkShell.js"
import { initials, shortDate } from "../../../src/applications/mail-app/fork/view/ForkMailHeader.js"

o.spec("fork", () => {
	const lightBase = downcast<Theme>({ themeId: "light", primary: "#light", warning: "#lightwarning", logo: "base logo" })
	const darkBase = downcast<Theme>({ themeId: "dark", primary: "#dark", warning: "#darkwarning", logo: "base logo" })
	const getBaseTheme = (base: string) => (base === "dark" ? darkBase : lightBase)

	o.spec("Material You", () => {
		o.test("fills the tokens Android has no role for from the base theme of the same mode", () => {
			const native = downcast<Theme>({ themeId: MATERIAL_YOU_THEME_ID, base: "dark", primary: "#d0bcff", outline_variant: "#49454f" })
			const theme = completeForkTheme(native, getBaseTheme)
			o.check(theme.primary).equals("#d0bcff")
			o.check(theme.warning).equals("#darkwarning")
			o.check(theme.themeId).equals(MATERIAL_YOU_THEME_ID)
			o.check(theme.logo).notEquals("base logo")
		})

		o.test("tints hover and selection with its own neutral color, not the base theme's", () => {
			const light = completeForkTheme(downcast<Theme>({ themeId: MATERIAL_YOU_THEME_ID, base: "light", outline_variant: "#C4C6D0" }), getBaseTheme)
			o.check(light.state_bg_active).equals("#C4C6D066")
			const dark = completeForkTheme(downcast<Theme>({ themeId: MATERIAL_YOU_THEME_ID, base: "dark", on_surface_variant: "#44474E" }), getBaseTheme)
			o.check(dark.state_bg_hover).equals("#44474E77")
		})

		o.test("leaves other custom themes alone", () => {
			const whitelabel = downcast<Theme>({ themeId: "example.com", primary: "#123456" })
			o.check(completeForkTheme(whitelabel, getBaseTheme)).equals(whitelabel)
		})

		o.test("is light or dark by its base", () => {
			o.check(isForkLightTheme(downcast({ themeId: MATERIAL_YOU_THEME_ID, base: "light" }))).equals(true)
			o.check(isForkLightTheme(downcast({ themeId: MATERIAL_YOU_THEME_ID, base: "dark" }))).equals(false)
			o.check(isForkLightTheme(downcast({ themeId: "light" }))).equals(null)
		})

		o.test("has a readable name in the theme picker", () => {
			o.check(forkThemeName(MATERIAL_YOU_THEME_ID)).equals("Material You")
			o.check(forkThemeName("example.com")).equals("example.com")
		})
	})

	o.spec("mail header", () => {
		o.test("initials come from the first and last word", () => {
			o.check(initials("Ada Lovelace")).equals("AL")
			o.check(initials("Tuta Team")).equals("TT")
			o.check(initials("ada.byron@example.com")).equals("AC")
			o.check(initials("Cher")).equals("C")
			o.check(initials("  ")).equals("?")
		})
		o.test("today's mail shows only the time", () => {
			const now = new Date(2026, 10, 30, 15, 0)
			o.check(shortDate(new Date(2026, 10, 30, 9, 5), now).includes(",")).equals(false)
			o.check(shortDate(new Date(2026, 10, 29, 9, 5), now).includes(",")).equals(true)
		})
	})

	o.spec("outside the Android app", () => {
		o.test("the web client behaves as upstream", () => {
			o.check(isForkApp()).equals(false)
			o.check(isForkHiddenNews("referralLink")).equals(false)
			o.check(isForkShell()).equals(false)
		})
	})
})
