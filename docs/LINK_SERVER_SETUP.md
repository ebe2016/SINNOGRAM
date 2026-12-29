# Link server – setting it up once (SIN-A20, B13)

Purpose : Put SINNOGRAM's link server on the web so that Link tools can make short links such as `link.svt.ac.tz/kampuni`.
What    : Four steps in cPanel and one in SINNOGRAM. About ten minutes.
Created : 2026-12-29 (B13). Address chosen by the owner: link.svt.ac.tz.

## 1. Make the address
cPanel › Domains › Create a new domain: `link.svt.ac.tz`. Untick "Share document root", and note the folder it gets
(for example `link.svt.ac.tz/`). If svt.ac.tz's DNS is kept somewhere else, add an A record for `link` that points to
this server. Turn on SSL for it (cPanel › SSL/TLS Status › Run AutoSSL): the app talks to https only.

## 2. Upload three files into that folder
From the repository folder `server/links/`: `index.php`, `.htaccess`, `config.sample.php`.

## 3. Write the code (the owner does this himself)
In cPanel's File Manager copy `config.sample.php` to `config.php`, open it and replace the words in capitals with
your own secret code: at least 16 characters, letters and digits. Save. Never send the code by WhatsApp and never
put it in GitHub.

## 4. Check
Open `https://link.svt.ac.tz/` in a browser: a small page "Links" shows. Open `https://link.svt.ac.tz/config.php`:
it must be refused.

## 5. In SINNOGRAM
Messages › Tools › Link tools › Set up: the address `https://link.svt.ac.tz` is already there; paste the same code;
Save. Then try "Shorten a link" with any link.

## Good to know
- Links are small files in the folder `data/` beside `index.php`. Back that folder up with the site.
- Whoever has the code can make and delete links. To change it, change `config.php` and paste the new one in SINNOGRAM.
- Deleting a link makes it stop for everybody who has it.
- A short link shows where it leads only after it is pressed: never shorten a link you would not send openly.
