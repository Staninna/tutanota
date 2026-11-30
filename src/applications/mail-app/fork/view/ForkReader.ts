// fork: an opened mail's actions in the native reader bars; bundled with the mail viewer
import m, { Children, Component, Vnode } from "mithril"
import { multipleMailViewerMoreActions } from "../../mail/view/MailViewerUtils"
import { MobileMailActionBar, type MobileMailActionBarAttrs } from "../../mail/view/MobileMailActionBar"
import { createDropdown } from "../../../../ui/base/Dropdown"
import type { PosRect } from "../../../../ui/utils/PosRect"
import { clearForkReader, type ForkReaderHandle, isForkShell, setForkReader } from "../ForkShell"

/** What an opened mail hands the native top bar and floating toolbar: upstream's action bar actions. */
export type ForkReaderAttrs = MobileMailActionBarAttrs & {
	back: () => unknown
}

/** The reader actions the native side can show, named as its commands. */
type ReaderAction =
	| "reply"
	| "replyAll"
	| "forward"
	| "editDraft"
	| "unschedule"
	| "notSpam"
	| "trash"
	| "delete"
	| "move"
	| "labels"
	| "read"
	| "unread"
	| "more"

function readerActions(attrs: ForkReaderAttrs): ReaderAction[] {
	const available: Record<ReaderAction, boolean> = {
		reply: attrs.replyAction != null,
		replyAll: attrs.replyAllAction != null,
		forward: attrs.forwardAction != null,
		editDraft: attrs.editDraftAction != null,
		unschedule: attrs.unscheduleMailAction != null,
		notSpam: attrs.reportNotSpamAction != null,
		trash: attrs.trashMailsAction != null,
		delete: attrs.deleteMailsAction != null,
		move: attrs.moveMailsAction != null,
		labels: attrs.applyLabelsAction != null,
		read: attrs.setUnreadStateAction != null && attrs.isUnread !== false,
		unread: attrs.setUnreadStateAction != null && attrs.isUnread !== true,
		more: multipleMailViewerMoreActions(attrs.mailViewerMoreActions).length > 0,
	}
	return (Object.keys(available) as ReaderAction[]).filter((action) => available[action])
}

/**
 * A spot under the native top bar's right end, where menus opened from the bar (move, labels, more)
 * hang from. Upstream's menus take an element or its rect as their origin.
 */
function topBarAnchor(): HTMLElement {
	let anchor = document.getElementById("fork-menu-anchor")
	if (anchor == null) {
		anchor = document.createElement("div")
		anchor.id = "fork-menu-anchor"
		anchor.setAttribute("aria-hidden", "true")
		Object.assign(anchor.style, { position: "fixed", top: "0", right: "8px", width: "48px", height: "0", pointerEvents: "none" })
		document.body.appendChild(anchor)
	}
	return anchor
}

function menuWidth(): number {
	return Math.min(window.innerWidth - 32, 320)
}

function runReaderAction(attrs: ForkReaderAttrs, action: ReaderAction) {
	const anchor = topBarAnchor()
	const origin: PosRect = anchor.getBoundingClientRect()
	switch (action) {
		case "reply":
			return attrs.replyAction?.()
		case "replyAll":
			return attrs.replyAllAction?.()
		case "forward":
			return attrs.forwardAction?.()
		case "editDraft":
			return attrs.editDraftAction?.()
		case "unschedule":
			return attrs.unscheduleMailAction?.()
		case "notSpam":
			return attrs.reportNotSpamAction?.()
		case "trash":
			return attrs.trashMailsAction?.()
		case "delete":
			return attrs.deleteMailsAction?.()
		case "move":
			return attrs.moveMailsAction?.(origin, { width: menuWidth(), withBackground: true })
		case "labels":
			return attrs.applyLabelsAction?.(anchor, { width: menuWidth(), origin })
		case "read":
			return attrs.setUnreadStateAction?.(false)
		case "unread":
			return attrs.setUnreadStateAction?.(true)
		case "more":
			return createDropdown({
				lazyButtons: () => multipleMailViewerMoreActions(attrs.mailViewerMoreActions),
				width: menuWidth(),
				withBackground: true,
			})(new MouseEvent("click"), anchor)
	}
}

/** Rendered instead of an opened mail's action bar: hands its actions to the native reader bars. */
class ForkReaderMarker implements Component<ForkReaderAttrs>, ForkReaderHandle {
	private attrs: ForkReaderAttrs | null = null

	oncreate(vnode: Vnode<ForkReaderAttrs>) {
		this.attrs = vnode.attrs
		setForkReader(this)
	}

	onupdate(vnode: Vnode<ForkReaderAttrs>) {
		this.attrs = vnode.attrs
		setForkReader(this)
	}

	onremove() {
		clearForkReader(this)
	}

	actions(): string[] {
		return this.attrs == null ? [] : readerActions(this.attrs)
	}

	run(action: string) {
		if (this.attrs != null) return runReaderAction(this.attrs, action as ReaderAction)
	}

	back() {
		return this.attrs?.back()
	}

	view(): Children {
		return m(".fork-shell-marker", { "aria-hidden": "true", style: { display: "none" } })
	}
}

/** An opened mail's action bar: the native reader bars in the shell, upstream's bar everywhere else. */
export function forkReaderBar(attrs: ForkReaderAttrs): Children {
	return isForkShell() ? m(ForkReaderMarker, attrs) : m(MobileMailActionBar, attrs)
}
