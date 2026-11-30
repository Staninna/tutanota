/**
 * fork: a Material 3 look for the web client inside the fork's Android app. Upstream's styles stay as
 * they are; this sheet goes on top and only reshapes (corners, type, spacing, lines). Colors come from
 * the active theme through `--fork-*` variables, so Material You and dark mode carry over, and the
 * native shell (ForkShell.kt) draws its bars from the same colors.
 */
import type { Theme } from "../theme"
import { EnvProvider } from "../../platform-kit/app-env"

// ThemeController loads at boot, so this module goes into the boot bundle too
EnvProvider.assertMainOrNodeBoot()

const STYLE_ID = "fork-styles"

/** The theme colors the sheet uses, as `--fork-<name with dashes>`. */
const COLORS = [
	"primary",
	"on_primary",
	"primary_container",
	"on_primary_container",
	"secondary_container",
	"on_secondary_container",
	"surface",
	"surface_container",
	"surface_container_high",
	"surface_container_highest",
	"on_surface",
	"on_surface_variant",
	"outline",
	"outline_variant",
] as const

const SHEET = `
/* dialogs: Material 3 shape and text */
.dialog { border-radius: 28px !important; overflow: hidden; }
.dialog-header { border-bottom: none !important; box-shadow: none !important; }
.dialog-header .b { font-size: 1.4rem; font-weight: 400; }
.dialog p, .dialog p ~ * { text-align: start !important; }

/* buttons: pills */
button.button-content.border-radius { border-radius: 999px !important; }

/* mail list: one surface under the native search bar, rows without card gaps */
.list-column { background-color: var(--fork-surface) !important; }
.list-row > div { margin: 0 8px !important; border-radius: 16px !important; }

/* settings and forms: Material 3 section headers, labels and lines */
.content-bg .h4 { font-size: 14px !important; font-weight: 500; letter-spacing: 0.1px; color: var(--fork-primary); margin-top: 28px !important; margin-bottom: 4px; }
.text-field label.i { font-style: normal; color: var(--fork-on-surface-variant); }
.text-field .flex.items-end.flex-wrap { border-bottom-color: var(--fork-outline-variant) !important; }
.table tr { border-bottom-color: var(--fork-outline-variant) !important; }
.table-header-border tr:first-child .b { font-size: 14px; font-weight: 500 !important; color: var(--fork-on-surface-variant); }

/* web top bars: Material 3 title */
.list-column > .min-button-height .font-weight-600 { font-size: 22px; font-weight: 400 !important; }
/* the "Online" line under web titles: shown only while offline, where it offers to reconnect */
.min-button-height button.small.center.mb-4[aria-disabled] { display: none; }

/* drawers: Material 3 pill rows */
.folder-row .nav-button, .folder-row.state-bg, .folder-column button.folder-row { border-radius: 999px !important; }

/* empty states: body text, not a headline */
.translucent > .h2.text-preline { font-size: 16px !important; color: var(--fork-on-surface-variant); }

/* tags: the text sits in the middle of the pill. The team tag stretches to its row's height while
   its own line stays shorter, and the week view's bubbles pad 2px on a box 2px taller than its line */
.badge-line-height > .teamLabel { line-height: inherit; }
#event-bubble > .border-radius-4:not([style*="dashed"]) { padding-top: 3px !important; padding-bottom: 1px !important; }

/* calendar month view: multi-day events get their pointed ends cut into the bar itself, so the
   points follow the bar's height at any font size (upstream draws them as fixed 18px triangles) */
.calendar-event-container > .event-continues-right-arrow { display: none; }
.calendar-event-container .calendar-event.event-continues-right { clip-path: polygon(0 0, calc(100% - 7px) 0, 100% 50%, calc(100% - 7px) 100%, 0 100%); padding-right: 8px; }
.calendar-event-container .calendar-event.event-continues-left { clip-path: polygon(0 0, 100% 0, 100% 100%, 0 100%, 7px 50%); padding-left: 10px; }
.calendar-event-container .calendar-event.event-continues-left.event-continues-right { clip-path: polygon(0 0, calc(100% - 7px) 0, 100% 50%, calc(100% - 7px) 100%, 0 100%, 7px 50%); }

/* an opened mail's sender block (ForkMailHeader): shaped avatar, name, recipients chip, time */
.fork-mail-header { display: flex; align-items: center; gap: 12px; padding: 16px 4px 8px 16px; }
.fork-avatar { flex: none; width: 44px; height: 44px; display: flex; align-items: center; justify-content: center; font-size: 17px; font-weight: 600; mask-size: 100% 100%; -webkit-mask-size: 100% 100%; }
.fork-mail-header-text { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; cursor: pointer; }
.fork-mail-header-sender { display: flex; align-items: center; gap: 6px; min-width: 0; font-size: 16px; color: var(--fork-on-surface); }
.fork-sender-name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.fork-unread-dot { flex: none; width: 8px; height: 8px; border-radius: 50%; background: var(--fork-primary); }
.fork-mail-header-meta { display: flex; align-items: center; gap: 8px; min-width: 0; font-size: 13px; color: var(--fork-on-surface-variant); }
.fork-recipients-chip { display: inline-flex; align-items: center; gap: 2px; min-width: 0; height: 28px; padding: 0 4px 0 10px; border: none; border-radius: 8px; font: inherit; background: var(--fork-surface-container-high); color: var(--fork-on-surface-variant); transition: background-color 200ms, border-radius 200ms; }
.fork-recipients-chip[aria-expanded="true"] { border-radius: 14px; background: var(--fork-secondary-container); color: var(--fork-on-secondary-container); }
.fork-recipients-chip { flex: 0 1 auto; }
.fork-recipients-chip > .text-ellipsis { min-width: 0; }
.fork-recipients-chip > .icon { flex: none; }
.fork-mail-date { flex: none; white-space: nowrap; }
.fork-mail-header-more { flex: none; align-self: flex-start; }

/* the mail viewer's action bar: a surface, not a ruled line */
.bottom-action-bar { border-top: none !important; background-color: var(--fork-surface-container) !important; }
`

function isForkAndroid(): boolean {
	try {
		return EnvProvider.get().isAndroidApp() && typeof document !== "undefined"
	} catch (e) {
		// the environment isn't set up yet (early boot, unit tests)
		return false
	}
}

/** Puts the sheet in place once and points its variables at the theme's colors. Android app only. */
export function applyForkStyles(theme: Theme) {
	if (!isForkAndroid()) return
	const root = document.documentElement.style
	for (const name of COLORS) {
		const value = theme[name]
		if (value) root.setProperty(`--fork-${name.replaceAll("_", "-")}`, value)
	}
	if (document.getElementById(STYLE_ID) == null) {
		const style = document.createElement("style")
		style.id = STYLE_ID
		style.textContent = SHEET
		document.head.appendChild(style)
	}
}
