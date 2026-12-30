<!--
  File: docs/message-from-svt.md
  Purpose: SIN-A30 – how SVT (or SINNOBOSS) hands one WhatsApp message to SINNOGRAM on the owner's phone.
  What it does: Gives the form of the link, the limits, and what the page may and may not say afterwards.
  Created: 2026-12-30 (B19)
-->
# A message from SVT

Link: `sinnogram://send-message?m=<packed>` with nothing after it.

`<packed>` is Base64 for addresses (`-` and `_`, no `=`) of this text in UTF-8:

```
To: +255700000001
The words of the message, as many lines as needed
```

On a web page in Chrome on Android, use the same form as the button "Open SINNOGRAM" (made-up number):

```js
const b = new TextEncoder().encode("To: +255700000001\n" + words);
const m = btoa(String.fromCharCode(...b)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
location.href = "intent://send-message?m=" + m + "#Intent;scheme=sinnogram;package=tz.sinnovate.messenger;end";
```

- One number and one text for each link. At most 1,500 characters; a longer text is refused, not cut.
- SINNOGRAM shows the number and the whole text. It sends only after Send is pressed on the phone.
- Nothing comes back to the page. SVT must not write "sent"; it may write "handed to SINNOGRAM".
- Needs SINNOGRAM B19 or newer. An older one does not know the link.
