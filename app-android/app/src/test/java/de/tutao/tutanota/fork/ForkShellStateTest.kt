package de.tutao.tutanota.fork

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class ForkShellStateTest {
	private val mailListJson = """
		{
		  "route": "/mail/abc",
		  "loggedIn": true,
		  "bottomNav": true,
		  "modal": false,
		  "mailList": {
		    "title": "Inbox",
		    "filter": 0,
		    "canWrite": true,
		    "sections": [{
		      "title": "me@tutamail.com",
		      "folders": [
		        {"id": "in", "name": "Inbox", "kind": "1", "level": 0, "unread": 3, "selected": true, "href": "/mail/in", "color": null},
		        {"id": "sub", "name": "Receipts", "kind": "0", "level": 1, "unread": 0, "selected": false, "href": "/mail/sub/m1", "color": null}
		      ],
		      "labels": [
		        {"id": "imp", "name": "Important", "kind": "8", "level": 0, "unread": 0, "selected": false, "href": "/mail/imp", "color": "#FFD700"}
		      ]
		    }]
		  },
		  "labels": {"mail": "Emails"},
		  "colors": {"primary": "#4c5d8d", "surface": "#fbf8ff"}
		}
	""".trimIndent()

	@Test
	fun `reads the mail list with its folders and labels`() {
		val state = parseShellState(mailListJson)
		val mailList = state.mailList!!
		assertEquals("Inbox", mailList.title)
		assertEquals(0, mailList.filter)
		assertTrue(mailList.canWrite)
		val mailbox = mailList.sections.single()
		assertEquals(listOf("Inbox", "Receipts"), mailbox.folders.map { it.name })
		assertEquals(3, mailbox.folders[0].unread)
		assertEquals(1, mailbox.folders[1].level)
		assertEquals("/mail/sub/m1", mailbox.folders[1].href)
		assertNull(mailbox.folders[0].color)
		assertEquals("#FFD700", mailbox.labels.single().color)
	}

	@Test
	fun `no filter and no mail list read as null`() {
		val filterless = parseShellState(mailListJson.replace("\"filter\": 0", "\"filter\": null"))
		assertNull(filterless.mailList!!.filter)
		val login = parseShellState("""{"route": "/login", "loggedIn": false, "bottomNav": false, "modal": false, "mailList": null}""")
		assertNull(login.mailList)
		assertFalse(login.bottomNav)
		assertNull(login.tab)
	}

	@Test
	fun `the route picks the tab`() {
		fun tab(route: String) = ShellState(route = route).tab
		assertEquals(ShellTab.MAIL, tab("/mail/abc"))
		assertEquals(ShellTab.MAIL, tab("/search/mail"))
		assertEquals(ShellTab.CONTACTS, tab("/contact"))
		assertEquals(ShellTab.CONTACTS, tab("/contactlist/x"))
		assertEquals(ShellTab.CALENDAR, tab("/calendar/month"))
		assertEquals(ShellTab.SETTINGS, tab("/settings/appearance"))
	}

	@Test
	fun `web labels win over the fallback`() {
		val state = parseShellState(mailListJson)
		assertEquals("Emails", state.label("mail", "Mail"))
		assertEquals("Search", state.label("search", "Search"))
	}

	@Test
	fun `an opened mail splits its actions between the toolbar and the top bar`() {
		val state = parseShellState("""{"route":"/mail/a/b","reader":{"actions":["forward","reply","replyAll","trash","delete","move","unread","more"]}}""")
		val reader = state.reader!!
		assertEquals(listOf("reply", "replyAll", "forward"), replyActions(reader))
		assertEquals(listOf("delete", "move", "unread", "more"), topBarActions(reader))
		assertNull(parseShellState(mailListJson).reader)
	}

	@Test
	fun `a draft leads with edit`() {
		val reader = ShellReader(setOf("forward", "editDraft", "trash"))
		assertEquals(listOf("editDraft", "forward"), replyActions(reader))
		assertEquals(listOf("trash"), topBarActions(reader))
	}

	@Test
	fun `the web theme colors become the color scheme`() {
		val scheme = colorScheme(parseShellState(mailListJson).colors)
		assertEquals(parseColor("#4c5d8d"), scheme.primary)
		assertEquals(parseColor("#fbf8ff"), scheme.surface)
		assertNull(parseColor("not a color"))
	}
}
