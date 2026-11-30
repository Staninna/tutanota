package de.tutao.tutanota.fork

import org.json.JSONArray
import org.json.JSONObject

/**
 * What the web client tells the native shell (src/applications/mail-app/fork/ForkShell.ts): which
 * native bars belong on screen, the mail list's folders, and the labels and colors to draw them with.
 */
data class ShellState(
	val route: String = "",
	val loggedIn: Boolean = false,
	/** the web client would show its bottom navigation here */
	val bottomNav: Boolean = false,
	/** a web dialog (the mail editor, a menu) covers the screen */
	val modal: Boolean = false,
	/** set while the mail list is on screen */
	val mailList: ShellMailList? = null,
	/** set while an opened mail fills the screen */
	val reader: ShellReader? = null,
	val labels: Map<String, String> = emptyMap(),
	/** the web theme's colors by Tuta's token names, like "surface" */
	val colors: Map<String, String> = emptyMap(),
) {
	fun label(key: String, fallback: String) = labels[key] ?: fallback

	val tab: ShellTab?
		get() = when {
			route.startsWith("/mail") || route.startsWith("/search") -> ShellTab.MAIL
			route.startsWith("/contact") -> ShellTab.CONTACTS
			route.startsWith("/calendar") -> ShellTab.CALENDAR
			route.startsWith("/settings") -> ShellTab.SETTINGS
			else -> null
		}
}

enum class ShellTab(val command: String) {
	MAIL("mail"), CALENDAR("calendar"), CONTACTS("contacts"), SETTINGS("settings")
}

data class ShellMailList(
	val title: String,
	/** a MailFilterType (0 unread, 1 read, 2 with attachments), or null for all mail */
	val filter: Int?,
	val canWrite: Boolean,
	val sections: List<ShellMailbox>,
)

/**
 * An opened mail's actions, by their command names: reply, replyAll, forward, editDraft, unschedule,
 * notSpam, trash, delete, move, labels, read, unread, more.
 */
data class ShellReader(val actions: Set<String>)

data class ShellMailbox(val title: String, val folders: List<ShellFolder>, val labels: List<ShellFolder>)

data class ShellFolder(
	val id: String,
	val name: String,
	/** a MailSetKind: "1" inbox, "2" sent, "3" trash, "4" archive, "5" spam, "6" drafts, "8" label, "10" scheduled */
	val kind: String,
	val level: Int,
	val unread: Int,
	val selected: Boolean,
	val href: String,
	val color: String?,
)

fun parseShellState(json: String): ShellState {
	val o = JSONObject(json)
	return ShellState(
		route = o.optString("route"),
		loggedIn = o.optBoolean("loggedIn"),
		bottomNav = o.optBoolean("bottomNav"),
		modal = o.optBoolean("modal"),
		mailList = o.optJSONObject("mailList")?.let(::parseMailList),
		reader = o.optJSONObject("reader")?.let { reader ->
			val actions = reader.optJSONArray("actions")
			ShellReader(if (actions == null) emptySet() else (0 until actions.length()).map { actions.optString(it) }.toSet())
		},
		labels = o.optJSONObject("labels")?.toStringMap() ?: emptyMap(),
		colors = o.optJSONObject("colors")?.toStringMap() ?: emptyMap(),
	)
}

private fun parseMailList(o: JSONObject) = ShellMailList(
	title = o.optString("title"),
	filter = if (o.isNull("filter")) null else o.optInt("filter"),
	canWrite = o.optBoolean("canWrite"),
	sections = o.optJSONArray("sections").objects().map { section ->
		ShellMailbox(
			title = section.optString("title"),
			folders = section.optJSONArray("folders").objects().map(::parseFolder),
			labels = section.optJSONArray("labels").objects().map(::parseFolder),
		)
	},
)

private fun parseFolder(o: JSONObject) = ShellFolder(
	id = o.optString("id"),
	name = o.optString("name"),
	kind = o.optString("kind"),
	level = o.optInt("level"),
	unread = o.optInt("unread"),
	selected = o.optBoolean("selected"),
	href = o.optString("href"),
	color = if (o.isNull("color")) null else o.optString("color").ifEmpty { null },
)

private fun JSONArray?.objects(): List<JSONObject> =
	if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

private fun JSONObject.toStringMap(): Map<String, String> =
	keys().asSequence().associateWith { optString(it) }
