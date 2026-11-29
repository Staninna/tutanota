/**
 * fork: what the fork's Android app changes in the web client. Every hook in an upstream file asks
 * isForkApp() first, so the web client, the desktop client and upstream's tests behave as upstream.
 */
import { EnvProvider } from "@tutao/app-env"
import { Dialog } from "../../../ui/base/Dialog"
import { lang, Translation } from "../../../ui/utils/LanguageViewModel"

export function isForkApp(): boolean {
	try {
		return EnvProvider.get().isAndroidApp()
	} catch (e) {
		// the environment isn't set up yet (early boot, unit tests)
		return false
	}
}

/** Shown where upstream would open a plan, upgrade or payment screen. The fork has none. */
export async function showForkPlanNotAvailable(reason?: Translation | null): Promise<void> {
	const note = "Plans and payments aren't part of this app. Manage your plan at app.tuta.com in a browser."
	const text = reason ? `${reason.text}\n\n${note}` : note
	await Dialog.message(lang.makeTranslation("fork_planNotAvailable_msg", text))
}

/** Where the fork's updates come from; upstream sends Android users to the official app's Play Store page. */
export const FORK_RELEASES_URL = "https://github.com/Staninna/tutanota/releases/latest"

/** News items the fork hides: they advertise referrals or ask for usage data. */
const HIDDEN_NEWS = new Set(["referralLink", "usageOptIn"])

export function isForkHiddenNews(newsItemName: string): boolean {
	return isForkApp() && HIDDEN_NEWS.has(newsItemName)
}
