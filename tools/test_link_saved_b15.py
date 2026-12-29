#!/usr/bin/env python3
"""B15 / SIN-A22: after Save the page says Saved with Edit, Copy and Share; the message and the unsaved words stay;
Link tools stands first on the page Tools. Static checks of the Kotlin source.
Created: 2026-12-29"""
import pathlib, sys

S = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
bad = []
def ok(c, s):
    if not c: bad.append(s)

u, b, p = rd("links/LinkToolActivity.kt"), rd("overlay/FloatingBubble.kt"), rd("core/Prefs.kt")
done = u[u.index("private fun drawDone()"):u.index("private fun drawSetup()")]
ok(done.index("Saved") < done.index('"Edit"') < done.index('"Copy the new link"') < done.index('"Share"'), "Saved, Edit, Copy, Share in this order")
ok("isEnabled = false" in done, "Saved cannot be pressed")
saved = u[u.index("private fun saved("):u.index("private fun drawTree()")]
ok(saved.index("if (!ok)") < saved.index("dropDraft(draftKey())") < saved.index("replacing = true"), "a refused save keeps the draft; the right draft is dropped")
ok("keepMessage(name, message)" in saved, "each link keeps its message")
ok("override fun onPause()" in u and "private fun home() { keepDraft();" in u, "leaving the page keeps what was written")
s = rd("links/LinkServer.kt")
php = (S.parents[6] / "server/links/index.php").read_text(encoding="utf-8")
ok(s.count('.put("message", message)') == 2 and "'message' => $r['message']" in php and "$in['message']" in php, "the message is kept on the server, so it survives a new installation")
ok("rows = LinkServer.kept(this)" in u and "linkRows = a.toString()" in s, "the list stays in sight without internet")
ok("hideSoftInputFromWindow" in saved and 'button(this, "Set up"' in u, "the keyboard closes after Save; Set up can be opened again")
for k in ("name = it", "longLink = it", "message = it", "treeTitle = it", "treeNote = it"): ok(k in u, "typed words are followed: " + k)
ok('str("link_messages", "{}")' in p and 'str("link_drafts", "{}")' in p, "safe defaults")
r = b[b.index("private fun renderTools("):b.index("private fun navTap(")]
ok(r.index('"drawer_link_tools"') < r.index("renderApps(b)") < r.index('group("Notes"'), "Link tools stands first on Tools")
ok(r.count('"drawer_link_tools"') == 1 and r.count('"drawer_group_info"') == 1, "each tool stands once on Tools")
if bad:
    print("FAILED:"); [print(" -", x) for x in bad]; sys.exit(1)
print("B15 link tools saved page: all checks passed")
