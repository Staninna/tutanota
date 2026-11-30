/**
 * fork: the sender block at the top of an opened mail, in Material 3 Expressive style: a shaped
 * avatar, the sender's name with the time, and a recipients chip that expands the details. It
 * replaces upstream's subject line and address line (MailViewerHeader) in the fork's Android app.
 */
import m, { Children, Component, Vnode } from "mithril"
import { theme } from "../../../../ui/theme"
import { lang } from "../../../../ui/utils/LanguageViewModel"
import { Icon } from "../../../../ui/base/Icon"
import { Icons } from "../../../../ui/base/icons/Icons"
import Badge from "../../../../ui/base/Badge"
import { formatDateWithWeekday, formatTime } from "../../../../ui/utils/Formatter"
import { companyTeamLabel } from "../../../../platform-kit/app-env/boot/ClientConstants"
import { isTutaTeamMail } from "../../../common/mailFunctionality/SharedMailUtils"
import { getConfidentialIcon } from "../../mail/view/MailGuiUtils"
import type { MailViewerViewModel } from "../../mail/view/MailViewerViewModel"

export interface ForkMailHeaderAttrs {
	viewModel: MailViewerViewModel
	detailsExpanded: boolean
	toggleDetails: () => unknown
	/** upstream's "more" button for this mail */
	moreButton: Children
}

/** The Material "cookie" shape: a circle with nine soft scallops, as an SVG mask. */
function cookieMask(): string {
	const steps = 180
	let d = ""
	for (let i = 0; i <= steps; i++) {
		const t = (i / steps) * 2 * Math.PI
		const r = 0.46 + 0.04 * Math.cos(9 * t)
		d += `${i === 0 ? "M" : "L"}${(0.5 + r * Math.cos(t)).toFixed(4)} ${(0.5 + r * Math.sin(t)).toFixed(4)}`
	}
	const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1 1"><path d="${d}Z"/></svg>`
	return `url("data:image/svg+xml,${encodeURIComponent(svg)}")`
}

let mask: string | null = null

/** Each sender keeps one of the theme's three container colors. */
export function avatarColors(key: string): { background: string; color: string } {
	let hash = 0
	for (const c of key) hash = (hash * 31 + c.charCodeAt(0)) | 0
	const pairs = [
		[theme.primary_container, theme.on_primary_container],
		[theme.secondary_container, theme.on_secondary_container],
		[theme.tertiary_container, theme.on_tertiary_container],
	]
	const [background, color] = pairs[Math.abs(hash) % pairs.length]
	return { background, color }
}

export function initials(name: string): string {
	const words = name
		.replace(/[^\p{L}\p{N}\s]/gu, " ")
		.split(/\s+/)
		.filter((w) => w.length > 0)
	if (words.length === 0) return "?"
	const first = words[0][0]
	const last = words.length > 1 ? words[words.length - 1][0] : ""
	return (first + last).toUpperCase()
}

/** Today's mail shows the time only, older mail the day too. */
export function shortDate(date: Date, now: Date = new Date()): string {
	return date.toDateString() === now.toDateString() ? formatTime(date) : `${formatDateWithWeekday(date)}, ${formatTime(date)}`
}

export class ForkMailHeader implements Component<ForkMailHeaderAttrs> {
	view({ attrs }: Vnode<ForkMailHeaderAttrs>): Children {
		const { viewModel } = attrs
		const sender = viewModel.getDisplayedSender()
		const name = sender?.name?.trim() || sender?.address || ""
		// Tuta's own announcements have no sender, only the team badge
		const avatarName = name || (isTutaTeamMail(viewModel.mail) ? companyTeamLabel : "")
		const recipient = viewModel.getRelevantRecipient()
		const recipientCount = viewModel.getNumberOfRecipients()
		const unread = viewModel.isUnread()
		const colors = avatarColors(sender?.address || avatarName)
		mask ??= cookieMask()

		return m(".fork-mail-header", [
			m(
				".fork-avatar",
				{ "aria-hidden": "true", style: { backgroundColor: colors.background, color: colors.color, maskImage: mask, webkitMaskImage: mask } },
				initials(avatarName),
			),
			// in a conversation, tapping the sender folds the mail up again, as upstream's subject line does
			m(".fork-mail-header-text", { onclick: () => viewModel.collapseMail() }, [
				m(".fork-mail-header-sender", [
					unread ? m(".fork-unread-dot") : null,
					isTutaTeamMail(viewModel.mail) ? m(Badge, { classes: ".mr-4" }, companyTeamLabel) : null,
					m("span.fork-sender-name" + (unread ? ".b" : ""), name),
				]),
				m(".fork-mail-header-meta", [
					recipient
						? m(
								"button.fork-recipients-chip",
								{
									"aria-expanded": String(attrs.detailsExpanded),
									onclick: (e: MouseEvent) => {
										e.stopPropagation()
										attrs.toggleDetails()
									},
								},
								[
									m("span.text-ellipsis", `${lang.get("mailViewerRecipients_label")} ${recipient.address}`),
									recipientCount > 1 ? m("span.no-wrap", ` +${recipientCount - 1}`) : null,
									m(Icon, {
										icon: Icons.ArrowDown,
										container: "div",
										style: { fill: "currentColor", transform: attrs.detailsExpanded ? "rotate(180deg)" : "" },
									}),
								],
							)
						: null,
					m(".flex-grow"),
					viewModel.isConfidential()
						? m(Icon, {
								icon: getConfidentialIcon(viewModel.mail),
								container: "div",
								style: { fill: theme.on_surface_variant },
								hoverText: lang.get("confidential_label"),
							})
						: null,
					m("span.fork-mail-date", shortDate(viewModel.mail.receivedDate)),
				]),
			]),
			m(".fork-mail-header-more", { onclick: (e: MouseEvent) => e.stopPropagation() }, attrs.moreButton),
		])
	}
}
