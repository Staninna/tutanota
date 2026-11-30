/**
 * fork: the web half of the native shell (app-android/.../fork/ForkShell.kt). On Android the app's
 * navigation bar, the mail list's search bar, the compose button and the folder drawer are native
 * Material 3 views around the WebView. The web client still decides what is on screen: hooks render
 * an invisible marker where upstream would render its own bar, and the marker tells the native side
 * to show the native one. Native taps come back as commands.
 *
 * The channel is a JavaScript interface (`window.forkShell`) and `window.forkShellCommand`, never the
 * generated IPC, so upstream's ipc-schema stays untouched.
 */
import m, { Children, Component, Vnode } from "mithril"
import { elementIdToId, getElementId } from "@tutao/meta"
import type { MailSet } from "@tutao/entities/tutanota"
import { isForkApp } from "../../common/fork/ForkApp"
import { locator } from "../../common/api/main/CommonLocator"
import { CALENDAR_PREFIX, CONTACTS_PREFIX, LogoutUrl, MAIL_PREFIX, SETTINGS_PREFIX } from "../../../ui/utils/RouteChange"
import { isSelectedPrefix } from "../../../ui/base/NavButton"
import { lang } from "../../../ui/utils/LanguageViewModel"
import { onForkModalRender } from "../../../ui/fork/ForkModal"
import { theme } from "../../../ui/theme"
import { getMailSetName } from "../mail/model/MailUtils"
import type { MailModel } from "../mail/model/MailModel"
import type { MailFilterType } from "../mail/view/MailViewerUtils"

interface NativeShell {
	postState(json: string): void
}

declare global {
	interface Window {
		forkShell?: NativeShell
		forkShellCommand?: (json: string) => void
	}
}

/** Whether the native shell is there: only in the fork's Android app. */
export function isForkShell(): boolean {
	return isForkApp() && window.forkShell != null
}

/** What the mail list hands the native search bar, compose button and drawer. */
export interface ForkMailListAttrs {
	/** false while another column (an open mail, the folders) covers the list */
	visible: boolean
	title: string
	/** the active filter, or null for all mails */
	filter: MailFilterType | null
	setFilter: (filter: MailFilterType | null) => unknown
	enterMultiselect: () => unknown
	/** null when the user can't write mail (external users) */
	newMail: (() => unknown) | null
	/** opens the web client's own folder column, with folder editing and the mailbox menu */
	openFolders: () => unknown
	mailModel: MailModel
	/** the mail last opened per folder, so a folder opens where the user left it */
	selectedMails: ReadonlyMap<Id, Id>
}

/**
 * An opened mail's native reader bars. ForkReader.ts registers it: it lives in the mail viewer's
 * bundle, which this boot-time module must not import.
 */
export interface ForkReaderHandle {
	/** the actions the mail allows, named as the native side's commands */
	actions(): string[]
	run(action: string): unknown
	back(): unknown
}

/** One row in the native drawer. */
interface FolderEntry {
	id: string
	name: string
	/** MailSetKind, which picks the icon */
	kind: string
	level: number
	unread: number
	selected: boolean
	href: string
	color: string | null
}

interface FolderSection {
	title: string
	folders: FolderEntry[]
	labels: FolderEntry[]
}

/** The theme colors the native bars use, so they match whichever theme the user picked. */
const SHELL_COLORS = [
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
	"error",
	"scrim",
] as const

function colors(): Record<string, string> {
	return Object.fromEntries(SHELL_COLORS.map((key) => [key, theme[key]]))
}

let bottomNavCount = 0
let mailList: ForkMailListAttrs | null = null
let reader: ForkReaderHandle | null = null
let lastSent = ""

function labels(): Record<string, string> {
	return {
		mail: lang.get("emails_label"),
		search: lang.get("search_label"),
		contacts: lang.get("contacts_label"),
		calendar: lang.get("calendar_label"),
		settings: lang.get("settings_label"),
		newMail: lang.get("newMail_action"),
		filterAll: lang.get("filterAllMails_label"),
		filterUnread: lang.get("filterUnread_label"),
		filterRead: lang.get("filterRead_label"),
		filterAttachments: lang.get("filterWithAttachments_label"),
		select: lang.get("selectMultiple_action"),
		folders: lang.get("folderTitle_label"),
		labelsTitle: lang.get("labels_label"),
		editFolders: lang.get("edit_action"),
		logout: lang.get("logout_label"),
		back: lang.get("back_action"),
		reply: lang.get("reply_action"),
		replyAll: lang.get("replyAll_action"),
		forward: lang.get("forward_action"),
		editDraft: lang.get("edit_action"),
		unschedule: lang.get("cancelSend_action"),
		notSpam: lang.get("reportNotSpam_action"),
		trash: lang.get("trash_action"),
		delete: lang.get("delete_action"),
		move: lang.get("move_action"),
		labels: lang.get("assignLabel_action"),
		read: lang.get("markRead_action"),
		unread: lang.get("markUnread_action"),
		more: lang.get("more_label"),
	}
}

function entry(attrs: ForkMailListAttrs, groupCounters: Record<string, number>, mailSet: MailSet, level: number): FolderEntry {
	const id = getElementId(mailSet)
	const mailId = attrs.selectedMails.get(id)
	return {
		id,
		name: getMailSetName(mailSet),
		kind: mailSet.folderType,
		level,
		unread: groupCounters[id] ?? 0,
		selected: isSelectedPrefix(MAIL_PREFIX + "/" + id),
		href: mailId ? `${MAIL_PREFIX}/${id}/${mailId}` : `${MAIL_PREFIX}/${id}`,
		color: mailSet.color,
	}
}

function folderSections(attrs: ForkMailListAttrs): FolderSection[] {
	const details = locator.mailboxModel.mailboxDetails() ?? []
	return details.map((detail) => {
		const groupId = elementIdToId(detail.mailGroup._id)
		const groupCounters = attrs.mailModel.mailboxCounters()[groupId] ?? {}
		const folderSystem = attrs.mailModel.getFolderSystemByGroupId(groupId)
		const folders = (folderSystem?.getIndentedList() ?? []).map(({ mailSet, level }) => entry(attrs, groupCounters, mailSet, level))
		const labelSets = Array.from(attrs.mailModel.getLabelsByGroupId(groupId).values()).sort((a, b) => getMailSetName(a).localeCompare(getMailSetName(b)))
		return {
			title: detail.mailGroupInfo.mailAddress ?? "",
			folders,
			labels: labelSets.map((label) => entry(attrs, groupCounters, label, 0)),
		}
	})
}

/**
 * Whether a dialog or menu is open. Reads the modal layer's element: Mithril renders `modal` through a
 * copy that inherits from it, and Modal sets `visible` on that copy, so `modal.visible` stays false.
 */
function isModalShown(): boolean {
	const layer = document.getElementById("modal")
	return layer != null && layer.style.display !== "none"
}

/** Sends the shell state to the native side when it changed. */
function sendState() {
	const shell = window.forkShell
	if (shell == null) return
	const loggedIn = locator.logins.isUserLoggedIn()
	const state = {
		route: m.route.get() ?? "",
		loggedIn,
		bottomNav: bottomNavCount > 0,
		/** a dialog (the mail editor, a menu) covers the web client; the native bars dim */
		modal: isModalShown(),
		mailList:
			mailList == null || !mailList.visible
				? null
				: {
						title: mailList.title,
						filter: mailList.filter,
						canWrite: mailList.newMail != null,
						sections: folderSections(mailList),
					},
		/** set while an opened mail fills the screen: its actions go into the native bars */
		reader: reader == null ? null : { actions: reader.actions() },
		labels: labels(),
		colors: colors(),
	}
	const json = JSON.stringify(state)
	if (json === lastSent) return
	lastSent = json
	shell.postState(json)
}

let sendScheduled = false

/** Sends after the current redraw settles, so the modal and route are final. */
function scheduleSend() {
	if (sendScheduled) return
	sendScheduled = true
	requestAnimationFrame(() => {
		sendScheduled = false
		sendState()
	})
}

type Command =
	| { cmd: "navigate"; href: string }
	| { cmd: "tab"; tab: "mail" | "search" | "contacts" | "calendar" | "settings" }
	| { cmd: "newMail" }
	| { cmd: "filter"; value: MailFilterType | null }
	| { cmd: "multiselect" }
	| { cmd: "editFolders" }
	| { cmd: "logout" }
	| { cmd: "back" }
	| { cmd: "reader"; action: string }

const TAB_ROUTES = {
	mail: MAIL_PREFIX,
	search: "/search/mail",
	contacts: CONTACTS_PREFIX,
	calendar: CALENDAR_PREFIX,
	settings: SETTINGS_PREFIX,
}

function runCommand(json: string) {
	const command = JSON.parse(json) as Command
	switch (command.cmd) {
		case "navigate":
			m.route.set(command.href)
			break
		case "tab":
			m.route.set(TAB_ROUTES[command.tab])
			break
		case "newMail":
			mailList?.newMail?.()
			break
		case "filter":
			mailList?.setFilter(command.value)
			break
		case "multiselect":
			mailList?.enterMultiselect()
			break
		case "editFolders":
			mailList?.openFolders()
			break
		case "logout":
			m.route.set(LogoutUrl)
			break
		case "back":
			reader?.back()
			break
		case "reader":
			reader?.run(command.action)
			break
	}
	m.redraw()
}

function listen() {
	if (window.forkShellCommand != null) return
	window.forkShellCommand = runCommand
	onForkModalRender(scheduleSend)
}

/** Rendered instead of upstream's bottom navigation: the native navigation bar takes its place. */
export class ForkBottomNavMarker implements Component {
	oncreate() {
		listen()
		bottomNavCount++
		scheduleSend()
	}

	onupdate() {
		scheduleSend()
	}

	onremove() {
		bottomNavCount--
		scheduleSend()
	}

	view(): Children {
		return m(".fork-shell-marker", { "aria-hidden": "true", style: { display: "none" } })
	}
}

/** Puts an opened mail's actions into the native bars. */
export function setForkReader(handle: ForkReaderHandle) {
	listen()
	reader = handle
	scheduleSend()
}

/** Takes an opened mail's actions out of the native bars again, unless another mail took over. */
export function clearForkReader(handle: ForkReaderHandle) {
	if (reader === handle) reader = null
	scheduleSend()
}

/** Rendered instead of an opened mail's web header; the native top bar draws it. */
export function forkHiddenHeader(): Children {
	return m(".fork-shell-marker", { "aria-hidden": "true", style: { display: "none" } })
}

/** Rendered instead of the mail list's header: the native search bar takes its place. */
export class ForkMailListMarker implements Component<ForkMailListAttrs> {
	oncreate(vnode: Vnode<ForkMailListAttrs>) {
		listen()
		mailList = vnode.attrs
		scheduleSend()
	}

	onupdate(vnode: Vnode<ForkMailListAttrs>) {
		mailList = vnode.attrs
		scheduleSend()
	}

	onremove() {
		mailList = null
		scheduleSend()
	}

	view(): Children {
		return m(".fork-shell-marker", { "aria-hidden": "true", style: { display: "none" } })
	}
}
