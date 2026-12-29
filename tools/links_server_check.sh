# File: tools/links_server_check.sh
# Purpose: SIN-A20 – runs the link server (server/links/index.php) on this computer with made-up links and checks its rules.
# What it does: saves, replaces, lists, opens and deletes names; tries a wrong code, bad names and bad links. Needs php and curl.
# Created: 2026-12-29 (B13)
set -e
D=$(mktemp -d "${TMPDIR:-/tmp}/sinno_links.XXXX"); cp "$(dirname "$0")/../server/links/index.php" $D/
echo "<?php return ['code' => 'made-up-test-code-0001'];" > $D/config.php
cat > $D/router.php <<'R'
<?php $p = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH); if (preg_match('#^/(config\.php|data)#', $p)) { http_response_code(403); exit; } require __DIR__ . '/index.php';
R
php -S 127.0.0.1:8791 -t $D $D/router.php >/dev/null 2>&1 & P=$!; sleep 1
U=http://127.0.0.1:8791
p(){ curl -s --noproxy '*' -o /dev/null -w "%{http_code}" -X POST -d "$1" $U/; }
j(){ curl -s --noproxy '*' -X POST -d "$1" $U/; }
C='"code":"made-up-test-code-0001"'
t(){ [ "$2" = "$3" ] && echo "ok   $1" || { echo "FAIL $1: got $2 want $3"; F=1; }; }
t "wrong code refused" $(p '{"code":"x","do":"save","name":"kampuni","url":"https://example.org/a"}') 401
t "save a link" $(p "{$C,\"do\":\"save\",\"name\":\"kampuni\",\"url\":\"https://example.org/very/long?x=1&y=2\"}") 200
t "taken name refused" $(p "{$C,\"do\":\"save\",\"name\":\"kampuni\",\"url\":\"https://example.org/b\"}") 409
t "replace allowed" $(p "{$C,\"do\":\"save\",\"name\":\"kampuni\",\"replace\":true,\"url\":\"https://example.org/very/long?x=1&y=2\"}") 200
t "javascript link refused" $(p "{$C,\"do\":\"save\",\"name\":\"bad\",\"url\":\"javascript:alert(1)\"}") 400
t "bad name refused" $(p "{$C,\"do\":\"save\",\"name\":\"../x\",\"url\":\"https://example.org\"}") 400
t "reserved name refused" $(p "{$C,\"do\":\"save\",\"name\":\"config\",\"url\":\"https://example.org\"}") 400
t "redirect" "$(curl -s --noproxy '*' -o /dev/null -w '%{http_code} %{redirect_url}' $U/kampuni)" "302 https://example.org/very/long?x=1&y=2"
t "capital letters open it too" $(curl -s --noproxy '*' -o /dev/null -w '%{http_code}' $U/KAMPUNI) 302
t "unknown name" $(curl -s --noproxy '*' -o /dev/null -w '%{http_code}' $U/nothing) 404
t "save a page" $(p "{$C,\"do\":\"save\",\"name\":\"huduma\",\"kind\":\"tree\",\"title\":\"Made-up <b>firm</b>\",\"items\":[{\"label\":\"Form <script>\",\"url\":\"https://example.org/f\"},{\"label\":\"bad\",\"url\":\"ftp://x\"}]}") 200
H=$(curl -s --noproxy '*' $U/huduma)
echo "$H" | grep -q 'href="https://example.org/f"' && ! echo "$H" | grep -q '<script>' && ! echo "$H" | grep -q 'ftp://' && echo "ok   page shows the good link, escapes words, drops the bad link" || { echo "FAIL page"; F=1; }
t "empty page refused" $(p "{$C,\"do\":\"save\",\"name\":\"tupu\",\"kind\":\"tree\",\"title\":\"x\",\"items\":[]}") 400
j "{$C,\"do\":\"list\"}" | grep -q '"name":"huduma"' && echo "ok   list" || { echo "FAIL list"; F=1; }
t "list needs the code" $(p '{"do":"list"}') 401
t "data folder closed" $(curl -s --noproxy '*' -o /dev/null -w '%{http_code}' $U/data/kampuni.json) 403
t "delete" $(p "{$C,\"do\":\"delete\",\"name\":\"kampuni\"}") 200
t "gone after delete" $(curl -s --noproxy '*' -o /dev/null -w '%{http_code}' $U/kampuni) 404
rm $D/config.php; t "no config, nothing saved" $(p "{$C,\"do\":\"save\",\"name\":\"a1\",\"url\":\"https://example.org\"}") 503
kill $P; rm -rf $D; [ -z "$F" ] && echo ALL PASSED
