<?php
/*
 * File: integrations/whatsapp-cloud-bot/answer_first.php
 * Purpose: AI-11.07 and LRN-01.08 (SIN-CR-20261216-001, A087) – the same answer-first rule and the same approved
 *          AI instructions for the WhatsApp Cloud API bot (bot.sinnovateinstitute.ac.tz) as for SINNOGRAM.
 * What it does:
 *   - sinno_is_question() / sinno_greeting_only(): same rules as AnswerFirst.kt (English + Swahili).
 *   - sinno_answer_first_rule(): the ANSWER-FIRST text to add to the bot's system prompt.
 *   - sinno_menu_only(): true when a draft reply is only a numbered menu (used to stop a menu-only reply to a question).
 *   - sinno_first_contact_reply(): for a new customer, a greeting gets the menu; a real question gets the AI answer
 *     FIRST and the menu after it (the menu is supplementary, never a replacement).
 *   - sinno_approved_rules(): reads the approved rules (scope all or cloud-bot) from the AI Instruction Register web
 *     app, cached for 30 minutes in a local file, so the bot and SINNOGRAM always use the same approved rules.
 * How to use (in webhook.php / flow.php, after the existing config include):
 *     require_once __DIR__ . '/answer_first.php';
 *     $system = $system . sinno_approved_rules_text() . sinno_answer_first_rule();   // before the language rule
 *     // first message of a new customer:
 *     $reply = sinno_first_contact_reply($text, $menuText, function () use (...) { return ask_ai(...); });
 *     // before sending any AI reply:
 *     if (sinno_is_question($text) && sinno_menu_only($reply)) { $reply = ask_ai_again_with_rule(...); }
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

// [AFP_P007] The rule added to the bot's system prompt (same words as AnswerFirst.kt)
function sinno_answer_first_rule() {
    return "\n\nANSWER-FIRST RULE: Answer the customer's actual question directly, in your first sentence, from the knowledge base. " .
        "Never reply with only a menu, a numbered list of options, buttons or 'reply 1/2/3' when the customer asked a question, " .
        "and never ask them to pick from a menu instead of answering. If a menu, a list of options or a link would help, add it " .
        "only AFTER the answer, as an optional extra. If you cannot answer from the knowledge base, say so honestly first.";
}

// [AFP_P008] First message of a new customer: greeting → menu; question → AI answer first, then the menu
function sinno_first_contact_reply($text, $menuText, callable $askAi) {
    if (!sinno_is_question($text)) return $menuText;
    $answer = (string)$askAi();
    if ($answer === '') return $menuText;
    return rtrim($answer) . ($menuText !== '' ? "\n\n" . trim($menuText) : '');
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
