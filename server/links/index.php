<?php
/*
 * File: server/links/index.php  (SINNOGRAM link server, version 2)
 * Purpose: SIN-A20 – short links with a chosen name, and link pages ("link tree"), for SINNOGRAM's Link tools.
 * What it does: GET /<name> opens the long link kept under that name (a redirect), or shows the page of links
 *               kept under it. POST / with JSON and the secret code saves, lists or deletes names: only the
 *               SINNOGRAM that knows the code can write. Names are letters, digits and dashes. Only http and
 *               https links are kept. Everything is stored as small files in the folder data/ beside this file.
 *               The code lives in config.php, which the owner writes himself; without it nothing can be saved.
 *               Version 2 (B15, SIN-A22): keeps the message of each link too, so it survives a new installation of the app.
 * Created: 2026-12-29 (B13)
 */

// [links_P001] Settings: where the files are, and the limits
define('DATA', __DIR__ . '/data');
define('NAME_RULE', '/^[a-z0-9][a-z0-9-]{1,39}$/');
define('MAX_URL', 2000);
define('MAX_ITEMS', 30);
$RESERVED = ['index', 'data', 'config', 'api', 'admin', 'login'];

// [links_P002] Small helpers: safe text for a page, an answer in JSON, the file of a name
function h($s) { return htmlspecialchars((string)$s, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8'); }
function answer($o, $status = 200) {
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store');
    echo json_encode($o, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
    exit;
}
function fileOf($name) { return DATA . '/' . $name . '.json'; }
function goodUrl($u) {
    $u = trim((string)$u);
    if ($u === '' || strlen($u) > MAX_URL) return '';
    if (!preg_match('#^https?://[^\s<>"\']+$#i', $u)) return '';
    return $u;
}
function page($title, $body, $status = 200) {
    http_response_code($status);
    header('Content-Type: text/html; charset=utf-8');
    echo '<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">'
       . '<meta name="robots" content="noindex"><title>' . h($title) . '</title><style>'
       . 'body{margin:0;font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;background:#F3F6FB;color:#0B1F3A}'
       . 'main{max-width:460px;margin:0 auto;padding:32px 16px}h1{font-size:22px;margin:0 0 6px}p{color:#4A5B73;margin:0 0 20px;line-height:1.45}'
       . 'a.b{display:block;background:#fff;border:1px solid #D5DEEA;border-radius:14px;padding:16px 18px;margin:0 0 12px;color:#176DC2;'
       . 'font-weight:600;text-decoration:none;font-size:17px;word-break:break-word}a.b:active{background:#EAF2FB}small{color:#7A889B}'
       . '</style></head><body><main>' . $body . '</main></body></html>';
    exit;
}

header('X-Robots-Tag: noindex');
header('Referrer-Policy: no-referrer');
header('X-Content-Type-Options: nosniff');

// [links_P003] Reading: somebody pressed a short link
if ($_SERVER['REQUEST_METHOD'] === 'GET' || $_SERVER['REQUEST_METHOD'] === 'HEAD') {
    $path = trim((string)parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH), '/');
    $name = strtolower(basename($path));
    if ($name === '' || $name === 'index.php') page('Links', '<h1>Links</h1><p>Short links made with SINNOGRAM.</p>');
    $row = null;
    if (preg_match(NAME_RULE, $name) && is_file(fileOf($name))) $row = json_decode((string)file_get_contents(fileOf($name)), true);
    if (!is_array($row)) page('Link not found', '<h1>This link does not exist</h1><p>It may have been removed, or the name was typed differently.</p>', 404);
    if (($row['kind'] ?? '') === 'tree') {
        $body = '<h1>' . h($row['title'] ?? $name) . '</h1>' . (trim((string)($row['note'] ?? '')) !== '' ? '<p>' . h($row['note']) . '</p>' : '<p></p>');
        foreach (($row['items'] ?? []) as $it) {
            $u = goodUrl($it['url'] ?? '');
            if ($u !== '') $body .= '<a class="b" rel="noopener noreferrer" href="' . h($u) . '">' . h($it['label'] ?? $u) . '</a>';
        }
        page($row['title'] ?? $name, $body);
    }
    $u = goodUrl($row['url'] ?? '');
    if ($u === '') page('Link not found', '<h1>This link does not exist</h1>', 404);
    header('Cache-Control: no-store');
    header('Location: ' . $u, true, 302);
    exit;
}

// [links_P004] Writing: only with the secret code from config.php
if ($_SERVER['REQUEST_METHOD'] !== 'POST') answer(['ok' => false, 'error' => 'method'], 405);
$cfg = is_file(__DIR__ . '/config.php') ? (include __DIR__ . '/config.php') : null;
$code = is_array($cfg) ? (string)($cfg['code'] ?? '') : '';
if (strlen($code) < 16) answer(['ok' => false, 'error' => 'not_set_up'], 503);
$in = json_decode((string)file_get_contents('php://input'), true);
if (!is_array($in)) answer(['ok' => false, 'error' => 'bad_request'], 400);
if (!hash_equals($code, (string)($in['code'] ?? ''))) { sleep(1); answer(['ok' => false, 'error' => 'unauthorized'], 401); }
if (!is_dir(DATA)) { @mkdir(DATA, 0700, true); @file_put_contents(DATA . '/.htaccess', "Require all denied\n"); }
$do = (string)($in['do'] ?? '');

// [links_P005] The list of names, newest first
if ($do === 'list') {
    $rows = [];
    foreach (glob(DATA . '/*.json') ?: [] as $f) {
        $r = json_decode((string)file_get_contents($f), true);
        if (!is_array($r)) continue;
        $rows[] = ['name' => basename($f, '.json'), 'kind' => $r['kind'] ?? 'link', 'url' => $r['url'] ?? '', 'title' => $r['title'] ?? '',
                   'note' => $r['note'] ?? '', 'items' => $r['items'] ?? [], 'message' => $r['message'] ?? '', 'made' => $r['made'] ?? 0];
    }
    usort($rows, function ($a, $b) { return ($b['made'] ?? 0) <=> ($a['made'] ?? 0); });
    answer(['ok' => true, 'rows' => $rows]);
}

$name = strtolower(trim((string)($in['name'] ?? '')));
if (!preg_match(NAME_RULE, $name) || in_array($name, $RESERVED, true)) answer(['ok' => false, 'error' => 'bad_name'], 400);

// [links_P006] Taking a name away
if ($do === 'delete') {
    if (is_file(fileOf($name))) @unlink(fileOf($name));
    answer(['ok' => true]);
}

// [links_P007] Saving a short link or a page of links; a name in use is kept unless "replace" is sent
if ($do !== 'save') answer(['ok' => false, 'error' => 'bad_request'], 400);
if (is_file(fileOf($name)) && empty($in['replace'])) answer(['ok' => false, 'error' => 'taken'], 409);
$kind = (($in['kind'] ?? 'link') === 'tree') ? 'tree' : 'link';
$row = ['kind' => $kind, 'made' => time(), 'message' => mb_substr(trim((string)($in['message'] ?? '')), 0, 2000)];
if ($kind === 'link') {
    $row['url'] = goodUrl($in['url'] ?? '');
    if ($row['url'] === '') answer(['ok' => false, 'error' => 'bad_url'], 400);
} else {
    $row['title'] = mb_substr(trim((string)($in['title'] ?? '')), 0, 80);
    $row['note'] = mb_substr(trim((string)($in['note'] ?? '')), 0, 200);
    $row['items'] = [];
    foreach ((array)($in['items'] ?? []) as $it) {
        if (count($row['items']) >= MAX_ITEMS) break;
        $u = goodUrl(is_array($it) ? ($it['url'] ?? '') : '');
        if ($u === '') continue;
        $label = mb_substr(trim((string)($it['label'] ?? '')), 0, 80);
        $row['items'][] = ['label' => $label !== '' ? $label : $u, 'url' => $u];
    }
    if ($row['title'] === '' || !$row['items']) answer(['ok' => false, 'error' => 'bad_page'], 400);
}
if (file_put_contents(fileOf($name), json_encode($row, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE), LOCK_EX) === false)
    answer(['ok' => false, 'error' => 'not_saved'], 500);
answer(['ok' => true, 'name' => $name]);
