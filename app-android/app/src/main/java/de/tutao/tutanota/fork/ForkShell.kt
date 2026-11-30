package de.tutao.tutanota.fork

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.ReplyAll
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.CancelScheduleSend
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ReportOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.alpha
import org.json.JSONObject

/**
 * The native Material 3 shell around the web client: the navigation bar, the mail list's search bar,
 * the compose button and the folder drawer. The web client decides when each one shows
 * (src/applications/mail-app/fork/ForkShell.ts) and gets the taps back as commands. Server traffic
 * stays the web client's: the shell only shows state and forwards taps.
 *
 * Layout: the WebView sits between the top and bottom bars, so it never draws under them. The
 * compose button and the drawer float in an overlay above everything; with neither showing, the
 * overlay draws nothing and touches pass through to the WebView.
 */
class ForkShell(private val activity: ComponentActivity, private val webView: WebView) {
	private var state by mutableStateOf(ShellState())
	private var drawerOpen by mutableStateOf(false)
	private var imeVisible by mutableStateOf(false)
	private var bottomBarHeightPx by mutableIntStateOf(0)

	/** The system bar insets in dp: left, top, right, bottom. */
	private var safeArea = intArrayOf(0, 0, 0, 0)
	private var sentSafeArea = ""

	// A dialog dims the bars instead of hiding them: hiding would resize the WebView under the dialog.
	private val topBarVisible get() = state.mailList != null || state.reader != null
	private val bottomBarVisible get() = state.bottomNav && !imeVisible
	private val fabVisible get() = state.mailList?.canWrite == true && !imeVisible && !state.modal
	private val readerToolbarVisible get() = state.reader?.let { replyActions(it).isNotEmpty() } == true && !imeVisible

	private val drawerBack = object : OnBackPressedCallback(true) {
		override fun handleOnBackPressed() = closeDrawer()
	}

	/** Builds the view tree around the WebView; MainActivity shows it instead of the bare WebView. */
	@SuppressLint("JavascriptInterface")
	fun install(): View {
		webView.addJavascriptInterface(Bridge(), "forkShell")
		val bars = LinearLayout(activity).apply {
			orientation = LinearLayout.VERTICAL
			addView(composeView { DimmedByDialogs { TopBar() } }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
			addView(webView, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
			addView(
				composeView { DimmedByDialogs { BottomBar() } }.apply {
					addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> bottomBarHeightPx = v.height }
				},
				LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT),
			)
		}
		return FrameLayout(activity).apply {
			addView(bars, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
			addView(composeView { Overlay() }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
		}
	}

	/**
	 * Takes the WebView's insets. The web client pads itself for the system bars, except where a
	 * native bar already sits between it and the system bar. Returns true: the shell has sent them.
	 */
	fun onInsets(left: Int, top: Int, right: Int, bottom: Int, imeHeight: Int): Boolean {
		safeArea = intArrayOf(left, top, right, bottom)
		imeVisible = imeHeight > 0
		sendSafeArea()
		return true
	}

	private fun sendSafeArea() {
		val (left, top, right, bottom) = safeArea
		val webTop = if (topBarVisible) 0 else top
		// the reader's floating toolbar keeps the end of the mail clear of itself
		val webBottom = if (bottomBarVisible) 0 else if (readerToolbarVisible) bottom + READER_TOOLBAR_SPACE else bottom
		val js = """
			document.documentElement.style.setProperty('--safe-area-inset-left', '${left}px');
			document.documentElement.style.setProperty('--safe-area-inset-right', '${right}px');
			document.documentElement.style.setProperty('--safe-area-inset-top', '${webTop}px');
			document.documentElement.style.setProperty('--safe-area-inset-bottom', '${webBottom}px');
		""".trimIndent()
		if (js == sentSafeArea) return
		sentSafeArea = js
		webView.evaluateJavascript(js, null)
	}

	private inner class Bridge {
		@JavascriptInterface
		fun postState(json: String) {
			val parsed = try {
				parseShellState(json)
			} catch (e: Exception) {
				return
			}
			activity.runOnUiThread {
				state = parsed
				if (parsed.mailList == null) closeDrawer()
				sendSafeArea()
				updateBack()
			}
		}
	}

	private fun command(vararg pairs: Pair<String, Any?>) {
		val json = JSONObject().apply { pairs.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } }.toString()
		webView.evaluateJavascript("window.forkShellCommand && window.forkShellCommand(${JSONObject.quote(json)})", null)
	}

	private fun openDrawer() {
		if (drawerOpen) return
		drawerOpen = true
		// added last, so it runs before MainActivity's back handling
		activity.onBackPressedDispatcher.addCallback(activity, drawerBack)
		updateBack()
	}

	private fun closeDrawer() {
		drawerOpen = false
		drawerBack.remove()
		updateBack()
	}

	/** MainActivity's back callback, which asks the web client what back does. */
	private var appBack: OnBackPressedCallback? = null

	fun manageBack(callback: OnBackPressedCallback) {
		appBack = callback
		updateBack()
	}

	/**
	 * On the inbox with nothing over it, the web client sends back to the system, which leaves the app.
	 * There the callback turns off, so Android plays its predictive back-to-home animation.
	 */
	private fun updateBack() {
		val atInbox = state.mailList?.sections?.any { mailbox -> mailbox.folders.any { it.selected && it.kind == "1" } } == true
		appBack?.isEnabled = !(atInbox && !state.modal && !drawerOpen)
	}

	private fun composeView(content: @Composable () -> Unit) = ComposeView(activity).apply {
		// the WebView next to it needs the insets too
		consumeWindowInsets = false
		setContent { ShellTheme(content) }
	}

	@OptIn(ExperimentalMaterial3ExpressiveApi::class)
	@Composable
	private fun ShellTheme(content: @Composable () -> Unit) {
		MaterialExpressiveTheme(colorScheme = colorScheme(state.colors), motionScheme = MotionScheme.expressive(), content = content)
	}

	/**
	 * While the web client shows a dialog, a scrim like the web's dims the bar and takes its taps.
	 * It lets taps through as soon as the dialog is gone, while it is still fading out.
	 */
	@Composable
	private fun DimmedByDialogs(bar: @Composable () -> Unit) {
		Box {
			bar()
			AnimatedVisibility(visible = state.modal, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.matchParentSize()) {
				val interactions = remember { MutableInteractionSource() }
				Box(
					Modifier
						.fillMaxSize()
						.background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
						.then(if (state.modal) Modifier.clickable(interactionSource = interactions, indication = null) {} else Modifier)
				)
			}
		}
	}

	@Composable
	private fun TopBar() {
		state.reader?.let { ReaderTopBar(it) }
		val mailList = state.mailList ?: return
		val haptics = LocalHapticFeedback.current
		var filterMenu by remember { mutableStateOf(false) }
		Box(
			Modifier
				.fillMaxWidth()
				.background(MaterialTheme.colorScheme.surface)
				.windowInsetsPadding(WindowInsets.statusBars)
				.padding(horizontal = 12.dp, vertical = 8.dp)
		) {
			Surface(
				onClick = {
					haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
					command("cmd" to "navigate", "href" to "/search/mail")
				},
				shape = CircleShape,
				color = MaterialTheme.colorScheme.surfaceContainerHigh,
				modifier = Modifier
					.fillMaxWidth()
					.height(56.dp),
			) {
				Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
					IconButton(onClick = {
						haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
						openDrawer()
					}) {
						Icon(Icons.Filled.Menu, contentDescription = mailList.title)
					}
					Text(
						"${state.label("search", "Search")}: ${mailList.title}",
						style = MaterialTheme.typography.bodyLarge,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
						modifier = Modifier.weight(1f),
					)
					Box {
						IconButton(onClick = { filterMenu = true }) {
							Icon(
								Icons.Filled.FilterList,
								contentDescription = state.label("filterAll", "Filter"),
								tint = if (mailList.filter != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
							)
						}
						FilterMenu(filterMenu, mailList.filter, onDismiss = { filterMenu = false })
					}
					IconButton(onClick = { command("cmd" to "multiselect") }) {
						Icon(Icons.Filled.Checklist, contentDescription = state.label("select", "Select"))
					}
				}
			}
		}
	}

	/** An opened mail's top bar: back on the left, the mail's actions on the right. */
	@Composable
	private fun ReaderTopBar(reader: ShellReader) {
		val haptics = LocalHapticFeedback.current
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.background(MaterialTheme.colorScheme.surfaceContainer)
				.windowInsetsPadding(WindowInsets.statusBars)
				.height(64.dp)
				.padding(horizontal = 4.dp),
		) {
			IconButton(onClick = {
				haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
				command("cmd" to "back")
			}) {
				Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = state.label("back", "Back"))
			}
			Spacer(Modifier.weight(1f))
			topBarActions(reader).forEach { action ->
				IconButton(onClick = {
					haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
					command("cmd" to "reader", "action" to action)
				}) {
					Icon(readerIcon(action), contentDescription = state.label(action, action))
				}
			}
		}
	}

	/** Reply, reply all and forward, in an Expressive floating toolbar at thumb height. */
	@OptIn(ExperimentalMaterial3ExpressiveApi::class)
	@Composable
	private fun ReaderToolbar(reader: ShellReader) {
		val haptics = LocalHapticFeedback.current
		// a web dialog on screen fades the toolbar and takes its taps, as the dimmed bars do
		HorizontalFloatingToolbar(
			expanded = true,
			colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
			modifier = Modifier.alpha(if (state.modal) 0.38f else 1f),
		) {
			replyActions(reader).forEach { action ->
				TextButton(
					enabled = !state.modal,
					onClick = {
						haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
						command("cmd" to "reader", "action" to action)
					},
					colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
				) {
					Icon(readerIcon(action), contentDescription = null, modifier = Modifier.size(20.dp))
					Spacer(Modifier.width(8.dp))
					Text(state.label(action, action), maxLines = 1)
				}
			}
		}
	}

	@Composable
	private fun FilterMenu(expanded: Boolean, current: Int?, onDismiss: () -> Unit) {
		val options = listOf(
			null to state.label("filterAll", "All"),
			0 to state.label("filterUnread", "Unread"),
			1 to state.label("filterRead", "Read"),
			2 to state.label("filterAttachments", "With attachments"),
		)
		DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
			options.forEach { (value, label) ->
				DropdownMenuItem(
					text = { Text(label) },
					onClick = {
						onDismiss()
						command("cmd" to "filter", "value" to value)
					},
					trailingIcon = if (value == current) {
						{ Icon(Icons.Filled.Check, contentDescription = null) }
					} else null,
				)
			}
		}
	}

	@Composable
	private fun BottomBar() {
		if (!bottomBarVisible) return
		val haptics = LocalHapticFeedback.current
		val current = state.tab
		NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
			ShellTab.entries.forEach { tab ->
				val selected = tab == current
				NavigationBarItem(
					selected = selected,
					onClick = {
						haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
						if (!selected) command("cmd" to "tab", "tab" to tab.command)
					},
					icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
					label = { Text(state.label(tab.command, tab.command), maxLines = 1) },
				)
			}
		}
	}

	@Composable
	private fun Overlay() {
		val density = LocalDensity.current
		val navBottom = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
		val barHeight = with(density) { bottomBarHeightPx.toDp() }
		Box(Modifier.fillMaxSize()) {
			AnimatedVisibility(
				visible = fabVisible,
				enter = scaleIn() + fadeIn(),
				exit = scaleOut() + fadeOut(),
				modifier = Modifier
					.align(Alignment.BottomEnd)
					.padding(end = 16.dp, bottom = 16.dp + if (bottomBarVisible) barHeight else navBottom),
			) {
				val haptics = LocalHapticFeedback.current
				ExtendedFloatingActionButton(
					text = { Text(state.label("newMail", "New email")) },
					icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
					onClick = {
						haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
						command("cmd" to "newMail")
					},
				)
			}
			AnimatedVisibility(
				visible = readerToolbarVisible,
				enter = slideInVertically { it } + fadeIn(),
				exit = slideOutVertically { it } + fadeOut(),
				modifier = Modifier
					.align(Alignment.BottomCenter)
					.padding(bottom = 16.dp + navBottom),
			) {
				// keeps the last actions on screen while the toolbar slides away
				var shown by remember { mutableStateOf(ShellReader(emptySet())) }
				state.reader?.let { shown = it }
				ReaderToolbar(shown)
			}
			AnimatedVisibility(visible = drawerOpen, enter = fadeIn(), exit = fadeOut()) {
				Box(
					Modifier
						.fillMaxSize()
						.background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
						.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { closeDrawer() }
				)
			}
			AnimatedVisibility(
				visible = drawerOpen,
				enter = slideInHorizontally { -it },
				exit = slideOutHorizontally { -it },
			) {
				FolderDrawer()
			}
		}
	}

	@Composable
	private fun FolderDrawer() {
		val mailList = state.mailList
		ModalDrawerSheet(modifier = Modifier.fillMaxHeight().width(320.dp)) {
			LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)) {
				mailList?.sections?.forEach { mailbox ->
					item {
						Text(
							mailbox.title,
							style = MaterialTheme.typography.titleSmall,
							fontWeight = FontWeight.SemiBold,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
							modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
						)
					}
					mailbox.folders.forEach { folder -> item(key = folder.id) { FolderItem(folder) } }
					if (mailbox.labels.isNotEmpty()) {
						item {
							Text(
								state.label("labelsTitle", "Labels"),
								style = MaterialTheme.typography.titleSmall,
								color = MaterialTheme.colorScheme.onSurfaceVariant,
								modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
							)
						}
						mailbox.labels.forEach { label -> item(key = label.id) { FolderItem(label) } }
					}
					item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
				}
				item {
					NavigationDrawerItem(
						label = { Text(state.label("editFolders", "Edit")) },
						icon = { Icon(Icons.Filled.Folder, contentDescription = null) },
						selected = false,
						onClick = {
							closeDrawer()
							command("cmd" to "editFolders")
						},
					)
				}
				item {
					NavigationDrawerItem(
						label = { Text(state.label("logout", "Log out")) },
						icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
						selected = false,
						onClick = {
							closeDrawer()
							command("cmd" to "logout")
						},
					)
				}
				item { Spacer(Modifier.height(16.dp)) }
			}
		}
	}

	@Composable
	private fun FolderItem(folder: ShellFolder) {
		val haptics = LocalHapticFeedback.current
		val labelColor = folder.color?.let(::parseColor)
		NavigationDrawerItem(
			label = { Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
			icon = {
				Icon(
					folderIcon(folder.kind),
					contentDescription = null,
					tint = if (folder.kind == "8" && labelColor != null) labelColor else MaterialTheme.colorScheme.onSurfaceVariant,
				)
			},
			badge = if (folder.unread > 0) {
				{ Text(folder.unread.toString(), style = MaterialTheme.typography.labelLarge) }
			} else null,
			selected = folder.selected,
			onClick = {
				haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
				closeDrawer()
				command("cmd" to "navigate", "href" to folder.href)
			},
			modifier = Modifier.padding(start = (folder.level * 16).dp),
		)
	}
}

private val ShellTab.icon: ImageVector
	get() = when (this) {
		ShellTab.MAIL -> Icons.Outlined.Mail
		ShellTab.CALENDAR -> Icons.Outlined.CalendarMonth
		ShellTab.CONTACTS -> Icons.Outlined.People
		ShellTab.SETTINGS -> Icons.Outlined.Settings
	}

private val ShellTab.selectedIcon: ImageVector
	get() = when (this) {
		ShellTab.MAIL -> Icons.Filled.Mail
		ShellTab.CALENDAR -> Icons.Filled.CalendarMonth
		ShellTab.CONTACTS -> Icons.Filled.People
		ShellTab.SETTINGS -> Icons.Filled.Settings
	}

/** The floating toolbar's height plus the gap under it, in dp. */
private const val READER_TOOLBAR_SPACE = 88

/** The reader's main actions, for the floating toolbar; the first that applies leads. */
internal fun replyActions(reader: ShellReader): List<String> =
	listOf("editDraft", "unschedule", "notSpam", "reply", "replyAll", "forward").filter { it in reader.actions }

/** The reader's other actions, for the top bar. Upstream offers delete instead of trash where it can. */
internal fun topBarActions(reader: ShellReader): List<String> =
	listOf(if ("delete" in reader.actions) "delete" else "trash", "move", "labels", "read", "unread", "more").filter { it in reader.actions }

private fun readerIcon(action: String): ImageVector = when (action) {
	"reply" -> Icons.AutoMirrored.Filled.Reply
	"replyAll" -> Icons.AutoMirrored.Filled.ReplyAll
	"forward" -> Icons.AutoMirrored.Filled.Forward
	"editDraft" -> Icons.Filled.Edit
	"unschedule" -> Icons.Filled.CancelScheduleSend
	"notSpam" -> Icons.Filled.ReportOff
	"trash" -> Icons.Outlined.Delete
	"delete" -> Icons.Outlined.DeleteForever
	"move" -> Icons.AutoMirrored.Outlined.DriveFileMove
	"labels" -> Icons.AutoMirrored.Outlined.Label
	"read" -> Icons.Outlined.MarkEmailRead
	"unread" -> Icons.Outlined.MarkEmailUnread
	else -> Icons.Filled.MoreVert
}

private fun folderIcon(kind: String): ImageVector = when (kind) {
	"1" -> Icons.Filled.Inbox
	"2" -> Icons.AutoMirrored.Filled.Send
	"3" -> Icons.Filled.Delete
	"4" -> Icons.Filled.Archive
	"5" -> Icons.Filled.Report
	"6" -> Icons.Filled.Drafts
	"8" -> Icons.AutoMirrored.Filled.Label
	"10" -> Icons.Filled.Schedule
	else -> Icons.Filled.Folder
}

internal fun parseColor(hex: String): Color? = try {
	Color(android.graphics.Color.parseColor(hex))
} catch (e: IllegalArgumentException) {
	null
}

/** The web theme's colors as a Material 3 color scheme; Material defaults fill the rest. */
internal fun colorScheme(colors: Map<String, String>): ColorScheme {
	fun c(key: String) = colors[key]?.let(::parseColor)
	val surface = c("surface")
	val base = if (surface != null && surface.luminance() < 0.5f) darkColorScheme() else lightColorScheme()
	return base.copy(
		primary = c("primary") ?: base.primary,
		onPrimary = c("on_primary") ?: base.onPrimary,
		primaryContainer = c("primary_container") ?: base.primaryContainer,
		onPrimaryContainer = c("on_primary_container") ?: base.onPrimaryContainer,
		secondaryContainer = c("secondary_container") ?: base.secondaryContainer,
		onSecondaryContainer = c("on_secondary_container") ?: base.onSecondaryContainer,
		surface = surface ?: base.surface,
		surfaceContainerLow = c("surface") ?: base.surfaceContainerLow,
		surfaceContainer = c("surface_container") ?: base.surfaceContainer,
		surfaceContainerHigh = c("surface_container_high") ?: base.surfaceContainerHigh,
		surfaceContainerHighest = c("surface_container_highest") ?: base.surfaceContainerHighest,
		onSurface = c("on_surface") ?: base.onSurface,
		onSurfaceVariant = c("on_surface_variant") ?: base.onSurfaceVariant,
		outline = c("outline") ?: base.outline,
		outlineVariant = c("outline_variant") ?: base.outlineVariant,
		error = c("error") ?: base.error,
		scrim = c("scrim") ?: base.scrim,
	)
}
