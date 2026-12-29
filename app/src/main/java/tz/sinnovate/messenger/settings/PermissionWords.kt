/*
 * File: PermissionWords.kt
 * Purpose: SIN-A23 – every word of the part Permissions / Ruhusa, in English and Kiswahili.
 * What it does: Holds the names and reasons of the ten permissions, the lines "where to press" of each Android page, and the
 *               words on the buttons. The same words stand in the drawing (docs/design/src/permissions_words.json);
 *               tools/test_permissions_b16.py checks that the two agree. Words between quotation marks are Android's own.
 * Created: 2026-12-29 (B16)
 */
package tz.sinnovate.messenger

object PermissionWords {
    // Index 0 = English, 1 = Kiswahili
    class Perm(val name: List<String>, val why: List<String>)
    class Step(val name: List<String>, val why: List<String>, val press: List<List<String>>)

    val PERMS: Map<String, Perm> = linkedMapOf(
        "notif" to Perm(listOf("Notification access", "Kusoma arifa"),
            listOf("Reads the WhatsApp messages that come in. Without it no reply is sent.",
                "Inasoma ujumbe wa WhatsApp unaoingia. Bila hii hakuna jibu linalotumwa.")),
        "a11y" to Perm(listOf("Accessibility", "Accessibility"),
            listOf("Reads and writes the WhatsApp chat or group that is open.",
                "Inasoma na kuandika kwenye chat au group la WhatsApp lililo wazi.")),
        "overlay" to Perm(listOf("Display over other apps", "Kuonekana juu ya app nyingine"),
            listOf("Shows the floating SINNOGRAM button over WhatsApp.",
                "Inaonyesha kitufe kinachoelea cha SINNOGRAM juu ya WhatsApp.")),
        "usage" to Perm(listOf("Usage access", "Kujua app iliyo wazi"),
            listOf("Knows when WhatsApp is open, so the button shows only there.",
                "Inajua WhatsApp ikiwa wazi, ili kitufe kionekane hapo tu.")),
        "battery" to Perm(listOf("Running in the background", "Kufanya kazi nyuma"),
            listOf("Keeps replies going when the screen is off.",
                "Majibu yanaendelea hata skrini ikiwa imezimwa.")),
        "post" to Perm(listOf("Notifications", "Kutuma arifa"),
            listOf("Tells you about problems and updates.",
                "Inakujulisha matatizo na matoleo mapya.")),
        "contacts" to Perm(listOf("Contacts", "Majina ya simu"),
            listOf("Finds the number of a saved name, and who is not saved yet.",
                "Inapata namba ya jina ulilohifadhi, na nani hajahifadhiwa.")),
        "photos" to Perm(listOf("Photos", "Picha"),
            listOf("Lets the AI see a photo that a customer sends.",
                "AI inaona picha ambayo mteja ametuma.")),
        "mic" to Perm(listOf("Microphone", "Kipaza sauti"),
            listOf("Records your voice only when you press the microphone.",
                "Inarekodi sauti yako pale tu unapobonyeza kipaza sauti.")),
        "install" to Perm(listOf("Install updates", "Kuweka matoleo mapya"),
            listOf("Installs a new SINNOGRAM when you press Update.",
                "Inaweka SINNOGRAM mpya unapobonyeza Update."))
    )

    val STEPS: Map<String, Step> = linkedMapOf(
        "gate" to Step(listOf("Open Android's lock", "Fungua kizuizi cha Android"), listOf("SINNOGRAM is not from the Play Store, so Android first asks for this one permission.", "SINNOGRAM haitoki Play Store, kwa hiyo Android inataka ruhusa hii kwanza."), listOf(
            listOf("Press ⋮ at the top right.", "Press “Allow restricted settings”.", "Confirm with your PIN or fingerprint, then come back."),
            listOf("Bonyeza ⋮ juu kulia.", "Bonyeza “Allow restricted settings”.", "Thibitisha kwa PIN au alama ya kidole, kisha rudi."))),
        "notif" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Switch SINNOGRAM on.", "Press Allow, then come back."),
            listOf("Washa SINNOGRAM.", "Bonyeza Allow, kisha rudi."))),
        "a11y" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Press “Installed apps” or “Downloaded apps”, if you see it.", "Press SINNOGRAM and switch it on.", "Press Allow, then come back."),
            listOf("Bonyeza “Installed apps” au “Downloaded apps”, ukiiona.", "Bonyeza SINNOGRAM kisha iwashe.", "Bonyeza Allow, kisha rudi."))),
        "overlay" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Find SINNOGRAM, if a list opens.", "Switch it on, then come back."),
            listOf("Tafuta SINNOGRAM, orodha ikifunguka.", "Iwashe, kisha rudi."))),
        "usage" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Press SINNOGRAM in the list.", "Switch it on, then come back."),
            listOf("Bonyeza SINNOGRAM kwenye orodha.", "Iwashe, kisha rudi."))),
        "battery" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Press Allow in the question that opens."),
            listOf("Bonyeza Allow kwenye swali litakalofunguka."))),
        "bg" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Press Battery.", "Choose Unrestricted, then come back."),
            listOf("Bonyeza Battery.", "Chagua Unrestricted, kisha rudi."))),
        "quick" to Step(listOf("Android's short questions", "Maswali mafupi ya Android"), listOf("Android asks about each of these by itself.", "Android inauliza kila moja kati ya hizi yenyewe."), listOf(
            listOf("Press Allow on every question. For photos choose “Allow all”."),
            listOf("Bonyeza Allow kwenye kila swali. Kwa picha chagua “Allow all”."))),
        "one" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Press Allow in the question that opens."),
            listOf("Bonyeza Allow kwenye swali litakalofunguka."))),
        "postpage" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Switch notifications on, then come back."),
            listOf("Washa Notifications, kisha rudi."))),
        "blocked" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Press Permissions.", "Press the one named above, choose Allow, then come back."),
            listOf("Bonyeza Permissions.", "Bonyeza iliyotajwa hapo juu, chagua Allow, kisha rudi."))),
        "install" to Step(listOf("", ""), listOf("", ""), listOf(
            listOf("Switch on “Allow from this source”, then come back."),
            listOf("Washa “Allow from this source”, kisha rudi.")))
    )

    private val UI: Map<String, List<String>> = mapOf(
        "title" to listOf("Permissions", "Ruhusa"),
        "askHead" to listOf("May SINNOGRAM use these permissions?", "Unakubali SINNOGRAM itumie ruhusa hizi?"),
        "askLine" to listOf("Say yes once. SINNOGRAM then takes you to each page, one after another, and shows you where to press.", "Kubali mara moja. SINNOGRAM itakupeleka kwenye kila ukurasa, mmoja baada ya mwingine, na kukuonyesha pa kubonyeza."),
        "askFoot" to listOf("You switch each one on yourself. You can skip any of them, or switch it off later.", "Unawasha kila moja mwenyewe. Unaweza kuiruka yoyote, au kuizima baadaye."),
        "yes" to listOf("Yes, start", "Nakubali, tuanze"),
        "later" to listOf("Not now", "Si sasa"),
        "step" to listOf("Step {n} of {m}", "Hatua {n} ya {m}"),
        "where" to listOf("Where to press", "Pa kubonyeza"),
        "open" to listOf("Open the page", "Fungua ukurasa"),
        "askNow" to listOf("Ask me", "Niulize"),
        "skip" to listOf("Skip this one", "Iruke hii"),
        "still" to listOf("Not on yet. Open the page again and press as shown, or skip it.", "Bado haijawashwa. Fungua ukurasa tena ubonyeze kama inavyoonyeshwa, au iruke."),
        "gateAsk" to listOf("Did you allow it? Android does not tell SINNOGRAM.", "Umeiruhusu? Android haiiambii SINNOGRAM."),
        "gateYes" to listOf("Yes, go on", "Ndiyo, endelea"),
        "gateNo" to listOf("I do not see it under ⋮", "Siioni kwenye ⋮"),
        "gateHelp" to listOf("Do this once: press SINNOGRAM on the page that opens, close Android's refusal, and come back. Then look under ⋮ again. If it is still not there, press “Yes, go on”.", "Fanya hivi mara moja: bonyeza SINNOGRAM kwenye ukurasa utakaofunguka, funga ujumbe wa kukataa wa Android, kisha rudi. Halafu angalia tena kwenye ⋮. Kama bado haipo, bonyeza “Ndiyo, endelea”."),
        "gateTry" to listOf("Open that page", "Fungua ukurasa huo"),
        "refused" to listOf("Did Android say “App was denied access” or “Restricted setting”?", "Android imesema “App was denied access” au “Restricted setting”?"),
        "refusedGo" to listOf("Open Android's lock first", "Fungua kizuizi cha Android kwanza"),
        "doneAll" to listOf("All permissions are on", "Ruhusa zote zimewashwa"),
        "doneSome" to listOf("{n} of {m} permissions are on", "Ruhusa {n} kati ya {m} zimewashwa"),
        "doneLine" to listOf("You find them again under Settings, Permissions.", "Utazikuta tena kwenye Settings, Ruhusa."),
        "finish" to listOf("Finish", "Maliza"),
        "listLine" to listOf("See what is on and what is off. Press a button to go straight to its page.", "Ona ipi imewashwa na ipi haijawashwa. Bonyeza kitufe uende moja kwa moja kwenye ukurasa wake."),
        "rest" to listOf("Switch on the rest ({n})", "Washa zilizobaki ({n})"),
        "on" to listOf("On", "Imewashwa"),
        "off" to listOf("Off", "Haijawashwa"),
        "turnOn" to listOf("Switch on", "Washa"),
        "needHead" to listOf("This needs a permission: {p}", "Hapa inahitajika ruhusa: {p}"),
        "show" to listOf("Take me there", "Nipeleke")
    )

    fun ui(key: String, sw: Boolean, vararg put: Pair<String, Any>): String {
        var s = (UI[key] ?: return key)[if (sw) 1 else 0]
        put.forEach { (k, v) -> s = s.replace("{$k}", v.toString()) }
        return s
    }
}
