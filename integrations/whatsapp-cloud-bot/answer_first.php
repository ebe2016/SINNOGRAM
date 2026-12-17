<?php
/*
 * File: integrations/whatsapp-cloud-bot/answer_first.php
 * Purpose: AI-11.07 and LRN-01.08 (SIN-CR-20261216-001, A087) – the same answer-first rule and the same approved
 *          AI instructions for the WhatsApp Cloud API bot (bot.sinnovateinstitute.ac.tz) as for SINNOGRAM.
 * What it does:
 *   - sinno_is_question() / sinno_greeting_only(): same rules as AnswerFirst.kt (English + Swahili).
 *   - sinno_answer_first_rule(): the ANSWER-FIRST text to add to the bot's system prompt.
 *   - sinno_menu_only(): true when a draft reply is only a numbered menu (used to stop a menu-only reply to a question).
 *   - sinno_first_contact_reply(): for a new customer, a greeting, an unclear message or "menu"/"0"/"orodha" gets the
 *     menu; a real question gets the AI answer ONLY (SIN-173, A088 – replaces AI-11.03 "menu after the answer").
 *   - SIN-173 (A088): sinno_wants_menu(), sinno_show_menu(), sinno_strip_menu(), sinno_strip_greeting_opener(),
 *     sinno_finalize() (answer only + optional "Reply 0 for the menu." line), sinno_strip_bot_fragments(),
 *     sinno_customer_questions() and sinno_questions_directive() – same rules as AnswerFirst.kt.
 *   - sinno_approved_rules(): reads the approved rules (scope all or cloud-bot) from the AI Instruction Register web
 *     app, cached for 30 minutes in a local file, so the bot and SINNOGRAM always use the same approved rules.
 * How to use (in webhook.php / flow.php, after the existing config include):
 *     require_once __DIR__ . '/answer_first.php';
 *     $system = $system . sinno_approved_rules_text() . sinno_answer_first_rule();   // before the language rule
 *     // the chat given to the AI: drop old bot menus / greetings / "Reply 0" lines; list the customer's questions
 *     $system .= sinno_questions_directive(sinno_customer_questions($unansweredTexts));
 *     // first message of a new customer:
 *     $reply = sinno_first_contact_reply($text, $menuText, function () use (...) { return ask_ai(...); });
 *     // before sending any AI reply (SIN-173: answer only, no menu after it, no greeting opener):
 *     if (sinno_is_question($text) && sinno_menu_only($reply)) { $reply = ask_ai_again_with_rule(...); }
 *     $reply = sinno_finalize($text, $reply, false);
 *   config.php needs: define('SINNO_REGISTER_URL', 'https://script.google.com/macros/s/…/exec');
 *                     define('SINNO_REGISTER_TOKEN', '<same secret as the Apps Script TOKEN>');
 * Created: 2026-12-16 (A087)
 */

// [AFP_P001] Question / request words (English and Swahili) – keep in step with AnswerFirst.kt
const SINNO_Q_WORDS = ['what', 'how', 'when', 'where', 'which', 'who', 'why', 'can i', 'can you', 'could', 'do you', 'does',
    'is there', 'are there', 'price', 'fee', 'fees', 'cost', 'how much', 'register', 'enrol', 'enroll', 'pay', 'payment',
    'date', 'start', 'duration', 'certificate', 'available', 'offer', 'tell me', 'send me', 'i want', 'i would like', 'need',
    'nini', 'vipi', 'lini', 'wapi', 'gani', 'ngapi', 'kiasi', 'bei', 'ada', 'gharama', 'naomba', 'nataka', 'nahitaji',
    'je', 'nawezaje', 'inaanza', 'inaisha', 'kujiandikisha', 'kujisajili', 'kulipa', 'malipo', 'cheti', 'tarehe',
    'mnatoa', 'mna', 'kuna', 'nipe', 'niambie', 'nitumie'];

// [AFP_P002] Greetings that are not a question on their own
const SINNO_GREETINGS = ['hi', 'hello', 'hey', 'hallo', 'good morning', 'good afternoon', 'good evening', 'morning',
    'habari', 'habari yako', 'habari zenu', 'mambo', 'vipi', 'salama', 'shikamoo', 'hujambo', 'hamjambo',
    'asalaam aleykum', 'assalamu alaikum', 'salaam', 'niaje', 'sasa', 'mzima', 'poa', 'ok', 'okay', 'sawa', 'asante',
    'thanks', 'thank you'];

// [AFP_P003] Lower case, letters/digits/? only, single spaces
function sinno_clean($t) {
    $t = mb_strtolower((string)$t, 'UTF-8');
    $t = preg_replace('/[^\p{L}\p{Nd}? ]/u', ' ', $t);
    return trim(preg_replace('/\s+/u', ' ', $t));
}

// [AFP_P004] Greeting only
function sinno_greeting_only($text) {
    $t = trim(str_replace('?', '', sinno_clean($text)));
    if ($t === '' || in_array($t, SINNO_GREETINGS, true)) return true;
    $words = explode(' ', $t);
    if (count($words) > 4) return false;
    $starts = false;
    foreach (SINNO_GREETINGS as $g) { if (strpos($t, $g) === 0) { $starts = true; break; } }
    if (!$starts) return false;
    $extra = ['sir', 'madam', 'dada', 'kaka', 'boss', 'team', 'sinnovate', 'there'];
    foreach ($words as $w) {
        $ok = in_array($w, $extra, true);
        foreach (SINNO_GREETINGS as $g) { if (in_array($w, explode(' ', $g), true)) { $ok = true; break; } }
        if (!$ok) return false;
    }
    return true;
}

// [AFP_P005] Does the message ask something that needs an answer?
function sinno_is_question($text) {
    $t = sinno_clean($text);
    if ($t === '' || sinno_greeting_only($text)) return false;
    if (strpos($t, '?') !== false) return true;
    $p = ' ' . $t . ' ';
    foreach (SINNO_Q_WORDS as $w) { if (strpos($p, ' ' . $w . ' ') !== false) return true; }
    return count(explode(' ', $t)) >= 6;
}

// [AFP_P006] Is a draft reply only a menu?
function sinno_menu_only($reply) {
    $lines = array_values(array_filter(array_map('trim', preg_split('/\R/u', (string)$reply)), 'strlen'));
    if (count($lines) < 3) return false;
    $opt = 0; $otherWords = 0;
    foreach ($lines as $l) {
        if (preg_match('/^(\d{1,2}|[a-zA-Z])[.)]\s+\S/u', $l) || preg_match('/^\d{1,2}\s*[-–:]\s*\S/u', $l)) $opt++;
        else $otherWords += count(preg_split('/\s+/u', $l));
    }
    return $opt >= 3 && $opt / count($lines) >= 0.6 && $otherWords <= 25;
}

// [AFP_P007] The rule added to the bot's system prompt (same words as AnswerFirst.kt, SIN-173)
function sinno_answer_first_rule() {
    return "\n\nANSWER-FIRST RULE: Answer the customer's actual question directly, in your first sentence, from the knowledge base. " .
        "When the customer has asked something, do not open with a greeting or 'How can we help you?'. " .
        "Never reply with a menu, a numbered list of options, buttons or 'reply with a number' when the customer asked a question, " .
        "never ask them to pick from a menu instead of answering, and never add the menu after your answer. " .
        "If you cannot answer from the knowledge base, say so honestly first.";
}

// [AFP_P008] First message of a new customer (SIN-173): greeting / unclear / "menu" → menu; question → the answer only
function sinno_first_contact_reply($text, $menuText, callable $askAi) {
    if (sinno_show_menu($text)) return $menuText;
    $answer = (string)$askAi();
    if ($answer === '') return $menuText;
    return sinno_finalize($text, $answer, false, [$menuText]);
}

// [AFP_P009] Approved rules from the AI Instruction Register (cached 30 min); [] when not set up / offline
function sinno_approved_rules() {
    if (!defined('SINNO_REGISTER_URL') || !defined('SINNO_REGISTER_TOKEN') || SINNO_REGISTER_URL === '') return [];
    $cache = __DIR__ . '/data/instruction_rules.json';
    if (is_file($cache) && time() - filemtime($cache) < 1800) {
        $j = json_decode((string)file_get_contents($cache), true);
        if (is_array($j)) return $j;
    }
    $url = SINNO_REGISTER_URL . '?action=rules&scope=cloud-bot&agent=cloud-bot&token=' . rawurlencode(SINNO_REGISTER_TOKEN);
    $ch = curl_init($url);
    curl_setopt_array($ch, [CURLOPT_RETURNTRANSFER => true, CURLOPT_FOLLOWLOCATION => true, CURLOPT_TIMEOUT => 15]);
    $raw = curl_exec($ch);
    curl_close($ch);
    $res = json_decode((string)$raw, true);
    if (!is_array($res) || empty($res['ok'])) {
        // offline or not authorised: keep using the last good copy
        $j = is_file($cache) ? json_decode((string)file_get_contents($cache), true) : [];
        return is_array($j) ? $j : [];
    }
    $rules = [];
    foreach ($res['rules'] as $r) {
        if (($r['status'] ?? '') === 'approved') $rules[] = ['id' => $r['id'], 'text' => $r['text']];
    }
    if (!is_dir(__DIR__ . '/data')) @mkdir(__DIR__ . '/data', 0750, true);
    @file_put_contents($cache, json_encode($rules));
    return $rules;
}

// [AFP_P010] Approved rules as a block for the system prompt
function sinno_approved_rules_text() {
    $rules = sinno_approved_rules();
    if (!$rules) return '';
    $s = "\n\nAPPROVED INSTRUCTIONS (central register, same for every Sinnovate AI):";
    foreach ($rules as $r) $s .= "\n- " . $r['text'];
    return $s;
}

// ---------------- SIN-173 (A088) – same rules as AnswerFirst.kt ----------------

// [AFP_P011] SIN-173.02: an explicit request for the menu
const SINNO_MENU_WORDS = ['menu', 'main menu', 'the menu', 'show menu', 'show me the menu', 'send menu', 'send the menu',
    'menu please', 'options', '0', '00', 'menyu', 'orodha', 'orodha kuu', 'chaguo', 'naomba menu', 'naomba menyu',
    'nipe menu', 'nipe menyu', 'nionyeshe menu', 'nionyeshe menyu', 'tuma menu', 'tuma menyu', 'naomba orodha'];

function sinno_wants_menu($text) {
    return in_array(trim(str_replace('?', '', sinno_clean($text))), SINNO_MENU_WORDS, true);
}

function sinno_show_menu($text) { return sinno_wants_menu($text) || !sinno_is_question($text); }

const SINNO_MENU_CHROME = '/(reply with (a|the) number|reply with one of|reply 0\b|choose a number|pick a number|select a number|how can (we|i) help( you)?( today)?\s*\?|how may (we|i) (help|assist)( you)?\s*\?|just type your question|to see this menu|jibu kwa namba|jibu 0\b|chagua namba|tuma namba|tunaweza kukusaidiaje|nikusaidie (nini|vipi)|andika swali lako|kuona menyu)/iu';
const SINNO_OPTION = '/(?:^|\s)(\d{1,2})[.)]\s+\S/u';
const SINNO_OPENER = '/^\s*(?:(?:hello|hi|hey|dear|greetings|good (?:morning|afternoon|evening)|habari(?: yako| zenu)?|hujambo|salaam|karibu|welcome)\b[^.!?,\n]{0,40}[.!?,]|how (?:can|may) (?:we|i) (?:help|assist)(?: you)?(?: today)?\s*\?|tunaweza kukusaidiaje\s*\??|nikusaidie (?:nini|vipi)\s*\??|thank you for (?:contacting|reaching out to|your interest in)[^.!?\n]{0,60}[.!]|asante kwa kuwasiliana[^.!?\n]{0,60}[.!])\s*/iu';
const SINNO_MENU_LABELS = ['List of courses', 'Next sessions', 'View course content', 'How to pay', 'Register',
    'Talk to an officer', 'Main menu', 'Login', 'Orodha ya kozi', 'Ratiba', 'Jinsi ya kulipa', 'Jisajili', 'Ongea na afisa'];
const SINNO_URL = '/\b(?:https?:\/\/|www\.)\S+|\b(?:facebook\.com|fb\.me|fb\.watch|fb\.com|wa\.me)\/\S*/iu';

// byte offset where the sentence holding $at starts
function sinno_sentence_start($t, $at) {
    for ($i = $at - 1; $i >= 0; $i--) {
        $c = $t[$i];
        $next = $i + 1 < strlen($t) ? $t[$i + 1] : ' ';
        if ($c === "\n" || (strpos('.!?:', $c) !== false && ctype_space($next))) return $i + 1;
    }
    return 0;
}

function sinno_count_options($t) { return preg_match_all(SINNO_OPTION, $t); }

// [AFP_P012] SIN-173.05: remove a numbered menu added after an answer
function sinno_strip_menu($reply, array $extraChrome = []) {
    $t = trim((string)$reply);
    $cut = -1;
    $starts = [];
    if (preg_match_all(SINNO_MENU_CHROME, $t, $m, PREG_OFFSET_CAPTURE)) foreach ($m[0] as $x) $starts[] = $x[1];
    foreach ($extraChrome as $h) {
        $h = trim((string)$h);
        if (strlen($h) >= 8 && ($k = stripos($t, $h)) !== false) $starts[] = $k;
    }
    rsort($starts);   // the LAST header word that still has 3+ options after it
    foreach ($starts as $k) {
        if (sinno_count_options(substr($t, $k)) >= 3) { $cut = sinno_sentence_start($t, $k); break; }
    }
    if ($cut < 0) {
        $lines = preg_split('/\n/u', $t);
        $j = count($lines);
        while ($j > 0 && (trim($lines[$j - 1]) === '' || preg_match('/^\s*\d{1,2}[.)]\s+\S/u', $lines[$j - 1]))) $j--;
        $opts = array_values(array_filter(array_slice($lines, $j), function ($l) { return trim($l) !== ''; }));
        $known = 0;
        foreach ($opts as $l) foreach (SINNO_MENU_LABELS as $lab) { if (stripos($l, $lab) !== false) { $known++; break; } }
        if (count($opts) >= 3 && $known >= 2) $cut = strlen(implode("\n", array_slice($lines, 0, $j)));
    }
    if ($cut <= 0) return $t;
    $head = rtrim(substr($t, 0, $cut));
    if (trim($head) === '' || sinno_is_opener_only($head)) return $t;
    $out = sinno_strip_trailing_greeting($head);
    return trim($out) === '' ? $t : $out;
}

// [AFP_P013] SIN-173.04: remove a greeting / "How can we help you?" opener
function sinno_strip_greeting_opener($reply) {
    $t = trim((string)$reply);
    for ($n = 0; $n < 3; $n++) {
        if (!preg_match(SINNO_OPENER, $t, $m)) break;
        $rest = trim(substr($t, strlen($m[0])));
        if ($rest === '') return $t;
        $t = mb_strtoupper(mb_substr($rest, 0, 1, 'UTF-8'), 'UTF-8') . mb_substr($rest, 1, null, 'UTF-8');
    }
    return $t;
}

function sinno_is_opener_only($s) {
    $t = trim((string)$s);
    for ($n = 0; $n < 3; $n++) { if (preg_match(SINNO_OPENER, $t, $m)) $t = trim(substr($t, strlen($m[0]))); }
    return $t === '';
}

function sinno_strip_trailing_greeting($t) {
    $s = rtrim($t);
    for ($n = 0; $n < 2; $n++) {
        $k = sinno_sentence_start($s, strlen($s) - 1);
        $last = trim(substr($s, $k));
        if ($last !== '' && $k > 0 && preg_match(SINNO_OPENER, $last . ' ', $m) && strlen($m[0]) === strlen($last . ' ')) $s = rtrim(substr($s, 0, $k));
    }
    return $s;
}

// [AFP_P014] SIN-173.03: the one short line (only when the bot's setting is on)
const SINNO_SW_WORDS = ['ni', 'ya', 'na', 'kwa', 'za', 'wa', 'kozi', 'bei', 'ada', 'gani', 'nini', 'je', 'lini', 'naomba',
    'nataka', 'habari', 'kiasi', 'muda', 'siku', 'mafunzo', 'darasa', 'tafadhali', 'asante', 'gharama', 'inachukua',
    'mnatoa', 'kuna', 'jinsi', 'kulipa', 'kujisajili', 'vipi', 'wapi', 'ngapi'];

function sinno_looks_swahili($text) {
    $w = array_values(array_filter(explode(' ', str_replace('?', ' ', sinno_clean($text))), 'strlen'));
    if (!$w) return false;
    $hits = count(array_filter($w, function ($x) { return in_array($x, SINNO_SW_WORDS, true); }));
    return $hits >= 2 || (count($w) <= 3 && $hits >= 1);
}

function sinno_hint_line($customer) { return sinno_looks_swahili($customer) ? 'Jibu 0 kupata menyu.' : 'Reply 0 for the menu.'; }

// [AFP_P015] SIN-173: the answer only (+ optional hint line); anything that is not a question is unchanged
function sinno_finalize($customer, $reply, $hint, array $extraChrome = []) {
    if (!sinno_is_question($customer) || trim((string)$reply) === '') return $reply;
    $t = sinno_strip_greeting_opener(sinno_strip_menu($reply, $extraChrome));
    if ($hint && stripos($t, sinno_hint_line($customer)) === false) $t = rtrim($t) . "\n\n" . sinno_hint_line($customer);
    return $t;
}

// [AFP_P016] SIN-173 (a): chatbot fragments in what the AI reads
function sinno_is_menu_option($line) {
    if (!preg_match('/^\s*\d{1,2}[.)]\s+(.+)$/u', $line, $m)) return false;
    $label = trim($m[1]);
    foreach (SINNO_MENU_LABELS as $lab) { if (stripos($label, $lab) === 0) return true; }
    return false;
}

function sinno_is_bot_line($line) {
    $l = trim((string)$line);
    if ($l === '') return true;
    if (sinno_is_menu_option($l)) return true;
    if (preg_match(SINNO_MENU_CHROME, $l) && mb_strlen($l, 'UTF-8') <= 160) {
        $rest = preg_replace(SINNO_OPENER, ' ', preg_replace(SINNO_MENU_CHROME, ' ', $l));
        $rest = trim(preg_replace('/[\s:.,!?–-]+/u', ' ', $rest));
        if ($rest === '' || (count(explode(' ', $rest)) <= 4 && strpos($rest, '?') === false)) return true;
    }
    return trim(preg_replace('/[\s:.,!?–|-]+/u', '', preg_replace(SINNO_URL, '', $l))) === '';
}

function sinno_strip_bot_fragments($text, $keepLinks = false) {
    $out = [];
    foreach (preg_split('/\n/u', (string)$text) as $line) {
        if (preg_match(SINNO_MENU_CHROME, $line, $m, PREG_OFFSET_CAPTURE) && sinno_count_options(substr($line, $m[0][1])) >= 3) {
            $line = rtrim(substr($line, 0, sinno_sentence_start($line, $m[0][1])));
            if (sinno_is_opener_only($line)) $line = '';
        }
        if (sinno_is_bot_line($line) && !($keepLinks && preg_match(SINNO_URL, $line))) continue;
        $out[] = $line;
    }
    return trim(implode("\n", $out));
}

function sinno_asks($q) {
    if (sinno_greeting_only($q)) return false;
    $t = sinno_clean($q);
    if (strpos($t, '?') !== false) return true;
    $p = ' ' . $t . ' ';
    foreach (SINNO_Q_WORDS as $w) { if (strpos($p, ' ' . $w . ' ') !== false) return true; }
    return false;
}

// [AFP_P017] The customer's actual questions in their unanswered messages (in a message with a link, only the part
//            after the last link counts – the rest is the preview / forwarded post)
function sinno_customer_questions(array $texts) {
    $out = [];
    foreach ($texts as $raw) {
        $lines = preg_split('/\n/u', (string)$raw);
        $last = -1;
        foreach ($lines as $i => $l) { if (preg_match(SINNO_URL, $l)) $last = $i; }
        if ($last >= 0) $lines = array_slice($lines, $last + 1);
        $clean = sinno_strip_bot_fragments(implode("\n", $lines));
        if ($clean === '') continue;
        foreach (preg_split('/(?<=\?)\s+|\n+/u', $clean) as $q) {
            $q = trim($q);
            if ($q === '' || !sinno_asks($q)) continue;
            $dup = false;
            foreach ($out as $o) { if (strcasecmp($o, $q) === 0) { $dup = true; break; } }
            if (!$dup) $out[] = mb_substr($q, 0, 300, 'UTF-8');
        }
    }
    return array_slice($out, -6);
}

// [AFP_P018] Added to the bot's system prompt: answer each question, ignore the bot fragments
function sinno_questions_directive(array $questions) {
    if (!$questions) return '';
    $s = "\n\nCUSTOMER QUESTIONS (SIN-173): The chat may contain chatbot menus, greetings, 'Reply 0' lines and link previews – ignore them and never respond to them. ";
    if (count($questions) === 1) return $s . 'Answer this question directly: ' . $questions[0];
    $s .= 'Answer each of these questions, in this order, briefly and directly (one short paragraph each):';
    foreach ($questions as $i => $q) $s .= "\n" . ($i + 1) . ') ' . $q;
    return $s;
}
