#!/usr/bin/env python3
# File: voice_commands_make.py
# Purpose: Makes the drawing SINNOGRAM_VOICE_COMMANDS_ver001.html (SIN-A31) for Ismail's approval.
# What it does: Writes one self-contained page with ten phone screens in the app's own colours (Look.kt) and fonts, in Kiswahili and English,
#               light and dark. Screen 4 can be pressed: microphone first, then one command. With --png it takes the pictures, looks for
#               errors and for anything wider than a phone, and walks through the commands. Made-up people only. Nothing of it is built.
# Created: 2026-12-30 (SIN-A31)
import base64, json, pathlib, sys
ROOT = pathlib.Path(__file__).resolve().parents[3]
OUT = ROOT / "docs/design/SINNOGRAM_VOICE_COMMANDS_ver001.html"
VER = "SIN-A31 · ver001 · 30 Dec 2026 · PROPOSED"

def font(name, fam, w):
    d = base64.b64encode((ROOT / f"app/src/main/res/font/{name}.ttf").read_bytes()).decode()
    return f"@font-face{{font-family:{fam};font-weight:{w};src:url(data:font/ttf;base64,{d})}}"
FONTS = font("jakarta_regular", "P", 400) + font("jakarta_bold", "P", 700) + font("sora_semibold", "S", 600)

CSS = """
:root{--ground:#FAF9F6;--card:#fff;--soft:#F7FAFD;--tint:#EAF3FD;--line:#E6ECF3;--edge:#D5DEE8;--ink:#0F1923;--sub:#536070;--brand:#1558A8;--ok:#366E0F;--okbg:#EAF3DE;--warn:#8A5200;--warnbg:#FFF4E0;--amber:#B26A00;--red:#C0392B;--fill:#1558A8;--head:#1C3557;--page:#EEF2F7}
.night{--ground:#0D151E;--card:#182431;--soft:#1D2B3A;--tint:#1D3856;--line:#2A3A4A;--edge:#2A3A4A;--ink:#EEF3F8;--sub:#A9B8C7;--brand:#A6CFF8;--ok:#A5DD62;--okbg:#22361A;--warn:#FFCB7D;--warnbg:#3A2C12;--amber:#E0A040;--red:#FF9C8F;--fill:#2A6CB8;--head:#1A2C4A;--page:#070C12}
*{box-sizing:border-box}body{margin:0;background:var(--page);color:var(--ink);font:16px/1.5 P,system-ui,sans-serif}
html[data-l=sw] .en,html[data-l=en] .sw{display:none}
main{max-width:1560px;margin:0 auto;padding:28px 16px 48px}h1,h2{font-family:S,P,sans-serif;font-weight:600;margin:0;text-wrap:balance}h1{font-size:28px;line-height:1.2}h2{font-size:19px;line-height:1.3;margin-bottom:6px}
.ver{color:var(--brand);font-weight:700;font-size:14px}.lead{max-width:72ch;margin:10px 0 16px}
.tog{display:flex;flex-wrap:wrap;gap:12px;margin-bottom:24px}.pick{display:inline-flex;gap:4px;background:var(--card);border:1px solid var(--edge);border-radius:14px;padding:4px}
.pick button{font:700 15px P;min-height:44px;padding:0 16px;border:0;border-radius:10px;background:none;color:var(--ink);cursor:pointer}.pick button[aria-pressed=true]{background:var(--fill);color:#fff}
button:focus-visible{outline:3px solid #80CE28;outline-offset:2px}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,340px),1fr));gap:34px 26px;align-items:start}section{max-width:380px;width:100%;margin:0 auto;scroll-margin-top:12px}
.phone{background:var(--ground);border:7px solid #17212E;border-radius:32px;min-height:740px;overflow:hidden;margin-bottom:14px;display:flex;flex-direction:column}.night .phone{border-color:#3A4A5C}
.phone.lock{background:#101C2C;color:#fff}.phone.lock .tag{color:#B9C6D4}
.bar{background:var(--head);color:#fff;padding:14px;font:600 17px/1.3 S,P}.bar small{font:400 12.5px P;color:#D9E3EE;display:block}.bar.wa{background:#0B6B5B}.bar.oth{background:#3B4654}
.body{padding:12px;flex:1;display:flex;flex-direction:column;gap:10px}.tag{text-align:center;font-size:11px;font-weight:700;color:var(--sub);padding:4px 0 8px}
.card{background:var(--card);color:var(--ink);border:1px solid var(--edge);border-radius:16px;padding:12px}.s{font-size:13px;color:var(--sub);line-height:1.45}.h{font:600 15px/1.35 S,P;margin-bottom:4px}.t{font-size:14.5px;line-height:1.45}
.clock{text-align:center;font:600 52px/1 S;padding:46px 0 4px}.day{text-align:center;font-size:14px;margin-bottom:22px}
.btn{display:grid;align-content:center;width:100%;text-align:center;border-radius:12px;padding:9px 12px;font:700 14.5px/1.35 P;background:var(--fill);color:#fff;border:1px solid var(--fill);min-height:48px;cursor:pointer}.btn small{display:block;font-weight:400;font-size:12.5px}.btn.o{background:var(--card);color:var(--brand)}.btn.q{background:none;border-color:transparent;color:var(--red)}
.off{display:grid;place-items:center;text-align:center;min-height:46px;border-radius:12px;border:1px solid var(--edge);background:var(--soft);font:700 14px/1.3 P;padding:6px}
.two{display:grid;grid-template-columns:1fr 1fr;gap:8px}.push{margin-top:auto;display:grid;gap:8px}
.now{outline:3px solid var(--amber);outline-offset:3px;border-radius:8px}
.state{border-radius:12px;padding:10px 12px;font-size:14px;line-height:1.45}.w{background:var(--warnbg);border:1px solid var(--amber);color:var(--warn)}.g{background:var(--okbg);color:var(--ok);border:1px solid var(--ok)}
.say{background:var(--head);color:#fff;border-radius:16px;padding:12px}.say .s{color:#D9E3EE}.say .t{margin:2px 0 0}
.m{border-radius:14px;padding:8px 11px;font-size:14px;line-height:1.45;max-width:92%;background:var(--card);border:1px solid var(--edge)}.m.me{align-self:flex-end;background:var(--tint)}.m .s{font-weight:700}
.mic{display:flex;align-items:center;gap:12px;width:100%;min-height:60px;border-radius:30px;border:0;padding:6px 18px 6px 8px;background:var(--fill);color:#fff;font:700 15px/1.3 P;cursor:pointer;text-align:left}.mic i{flex:none;width:48px;height:48px;border-radius:50%;background:#fff;display:grid;place-items:center}.mic.on{background:#B3261E}.mic small{display:block;font:400 12.5px/1.35 P}
.chips{display:grid;grid-template-columns:repeat(4,1fr);gap:6px}.chips button{font:700 13px P;border:1px solid var(--fill);background:var(--card);color:var(--brand);border-radius:12px;min-height:44px;padding:0 2px;cursor:pointer}.chips.b{grid-template-columns:1fr 1fr}.chips button.no{border-color:var(--red);color:var(--red)}.chips[data-shut="1"] button{opacity:.78}
#log{display:flex;flex-direction:column;gap:7px;height:236px;overflow:auto;padding:2px}
.line{display:flex;justify-content:space-between;gap:10px;align-items:center;padding:8px 0;font-size:14px}.line+.line{border-top:1px solid var(--line)}.line b{color:var(--brand);text-align:right}.line .on{background:var(--okbg);color:var(--ok);border-radius:10px;padding:2px 10px}
.toast{position:fixed;left:50%;bottom:18px;transform:translateX(-50%);background:var(--ink);color:var(--ground);border-radius:12px;padding:10px 16px;font-size:14px;width:max-content;max-width:90vw}.toast:empty{display:none}
.panel{background:var(--card);border:1px solid var(--edge);border-radius:16px;padding:18px;margin-top:28px}.panel li{margin:7px 0;max-width:88ch}.panel ul,.panel ol{margin:6px 0 0;padding-left:22px}.panel p{max-width:88ch;margin:4px 0 0}.panel a{color:var(--brand)}
.tw{overflow-x:auto}table{border-collapse:collapse;width:100%;min-width:560px;font-size:15px}th,td{text-align:left;vertical-align:top;padding:9px 10px;border-top:1px solid var(--line)}th{border:0;color:var(--sub);font-size:13.5px}
"""
def T(sw, en): return f'<span class="sw" lang="sw">{sw}</span><span class="en" lang="en">{en}</span>'
def btn(t, c="", sub="", go=0): return f'<button class="btn {c}"{f" data-go={go}" if go else ""}>{t}{f"<small>{sub}</small>" if sub else ""}</button>'
def phone(title, sub, body, kind=""): return f'<div class="phone"><div class="bar {kind}">{title}<small>{sub}</small></div><div class="body">{body}</div><div class="tag">{VER}</div></div>'
N = 0
def item(title, text, ph):
    global N; N += 1
    return f'<section id="s{N}">{ph}<h2>{N}. {title}</h2><div>{text}</div></section>'
def say(who, words, extra=""): return f'<div class="say"><div class="s">{who}</div><div class="t">{words}</div>{extra}</div>'
def line(a, b, on=False): return f'<div class="line"><span>{a}</span><b{" class=on" if on else ""}>{b}</b></div>'
SAYS = T("SINNOGRAM inasema", "SINNOGRAM says")
MIC = '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#1558A8" stroke-width="2.2" stroke-linecap="round" aria-hidden="true"><rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5.5 11.5a6.5 6.5 0 0 0 13 0M12 18v3"/></svg>'

# The made-up permission card. The words of the card are English, as they stand in the other app; they are not translated on the card itself.
def req(mark=0):
    m = lambda n: ' now' if mark == n else ''
    return f"""<div class="card"><div class="h{m(1)}" lang="en">Claude wants to update a sheet</div><div class="t{m(2)}" lang="en" style="margin:8px 0 12px">Write 1 row in “Mfano Checklist”</div>
<div class="two" lang="en"><div class="off{m(3)}">Decline</div><div class="off{m(4)}">Allow once</div></div></div>"""

S = []
S.append(item(T("Kadi inasubiri, simu imefungwa", "A card waits, the phone is locked"),
 T("Mlio mfupi mara tatu, kisha sauti. Inasema tu kwamba kuna kadi. <b>Haisomi kilichoandikwa, na haipokei amri yoyote</b>, kwa sababu mtu mwingine anaweza kuwa ameishika simu.",
   "Three short beeps, then the voice. It says only that a card waits. <b>It does not read the words and takes no command</b>, because somebody else may be holding the phone."),
 f'<div class="phone lock"><div class="clock">09:20</div><div class="day">{T("Jumatano, 30 Desemba", "Wednesday, 30 December")}</div><div class="body"><div class="card"><div class="h">{T("Kadi 1 ya ruhusa inasubiri", "1 permission card is waiting")}</div><div class="s">{T("Fungua simu ili uisikie.", "Unlock the phone to hear it.")}</div><div class="two" style="margin-top:10px">{btn(T("Fungua simu", "Unlock"), go=2)}{btn(T("Baadaye", "Later"), "o")}</div></div>{say(SAYS, T("“Kuna kadi moja ya ruhusa inasubiri. Tafadhali fungua simu.”", "“One permission card is waiting. Please unlock the phone.”"))}</div><div class="tag">{VER}</div></div>'))

S.append(item(T("Kadi inasubiri, simu iko wazi", "A card waits, the phone is open"),
 T("Upau unatokea juu ya programu yoyote unayotumia. Ukumbusho unarudi hadi kadi iondoke. Kimya wakati wa Quiet hours, Sleep na ukiwa kwenye simu.",
   "A bar shows over whatever app you use. The reminder comes back until the card is gone. Silent in Quiet hours, during Sleep and in a call."),
 phone(T("Programu yoyote", "Any app"), T("Unachofanya kinabaki", "What you were doing stays"), f"""<div class="s">{T("Hapa ni programu unayotumia.", "Here is the app you are using.")}</div>
<div class="push"><div class="say"><div class="h">{T("Claude inasubiri ruhusa yako", "Claude is waiting for your permission")}</div><div class="s">{T("Tangu 09:20. Ukumbusho ujao: 09:30.", "Since 09:20. Next reminder: 09:30.")}</div><div style="display:grid;gap:8px;margin-top:10px">{btn(T("Nisomee", "Read it to me"), go=3)}{btn(T("Fungua kadi", "Open the card"), "o", go=3)}{btn(T("Kumbusha baadaye", "Remind me later"), "o")}</div></div></div>""", "oth")))

S.append(item(T("Inasoma kadi", "It reads the card"),
 T("Kwa mpangilio huu: kichwa, kitakachotokea ukikubali, kisha kila kitufe kinafanya nini. Maneno yenyewe ya kadi kwanza, maelezo ya Kiswahili baadaye. Fremu ya njano inaonyesha inaposoma. Haisemi kamwe kwamba “ni salama”.",
   "In this order: the title, what will happen if you agree, then what each button does. The card's own words first, the plain explanation after. The amber frame shows where it reads. It never says “this is safe”."),
 phone(T("Programu ya Claude", "The Claude app"), T("Kadi ya mfano", "A made-up card"), f"""{req(2)}
<div class="push"><div class="say"><div class="s">{T("Inasoma, sehemu 2 ya 4", "Reading, part 2 of 4")}</div><div class="t">1. {T("“Claude wants to update a sheet. Yaani: Claude inataka kubadilisha jedwali.”", "“Claude wants to update a sheet.”")}</div><div class="t"><b>2. {T("“Ukikubali, itaandika mstari mmoja kwenye Mfano Checklist.”", "“If you agree, it writes one row in Mfano Checklist.”")}</b></div><div class="t">3. {T("“Decline maana yake: usifanye.”", "“Decline means: do not do it.”")}</div><div class="t">4. {T("“Allow once maana yake: fanya, mara hii moja tu.”", "“Allow once means: do it, this one time only.”")}</div></div>
<div class="two">{btn(T("Rudia", "Repeat"), "o")}{btn(T("Acha", "Stop"), "o")}</div>{btn(T("Toa amri kwa sauti", "Give a voice command"), go=4)}</div>""", "oth")))

S.append(item(T("Amri kwa sauti: jaribu hapa", "Voice commands: try it here"),
 T("Bonyeza maikrofoni kwanza, kisha amri <b>moja</b>. Maikrofoni inajifunga baada ya amri moja au sekunde 8. Bila kubonyeza, hakuna kinachosikilizwa. Jaribu pia vitufe viwili vyekundu. Vitufe hapa vinachukua nafasi ya sauti yako.",
   "Press the microphone first, then <b>one</b> command. The microphone closes after one command or 8 seconds. Without a press nothing is heard. Try the two red buttons too. The buttons here stand for your voice."),
 phone(T("Amri kwa sauti", "Voice commands"), T("Mfano unaobonyezeka", "An example you can press"), f"""<div class="pick" style="display:grid;grid-template-columns:1fr 1fr"><button data-c="card" aria-pressed="true">{T("Kadi", "Card")}</button><button data-c="msg" aria-pressed="false">{T("Ujumbe", "Message")}</button></div>
<div class="card" id="thing"></div><div id="log" tabindex="0" aria-live="polite"></div>
<button class="mic" id="mic"><i>{MIC}</i><span id="mict"></span></button><div class="chips" id="cmds"></div><div class="chips b" id="extra"></div>""")))

S.append(item(T("Ukisema “ruhusu”", "When you say “allow”"),
 T("Inaleta kadi mbele na kuonyesha kitufe, lakini <b>unakibonyeza wewe kwa kidole</b>. Ndivyo ilivyo kwa ruhusa, malipo, kufuta na kuingia (sign in). Sababu: simu haiwezi kuthibitisha kwamba sauti ni yako. Video, simu au mtu wa karibu angeweza kukubali badala yako.",
   "It brings the card forward and shows the button, but <b>you press it with your own finger</b>. The same for permissions, payments, deleting and signing in. Why: the phone cannot prove that the voice is yours. A video, a call or somebody near you could agree in your place."),
 phone(T("Programu ya Claude", "The Claude app"), T("Kadi iko mbele", "The card is in front"), f"""{req(4)}<div class="s">{T("Kitufe chenye fremu ndicho ulichokitaja. SINNOGRAM hakikibonyezi.", "The framed button is the one you named. SINNOGRAM does not press it.")}</div>
<div class="push">{say(T("Umesema: “ruhusu”", "You said: “allow”"), T("“Nimesikia: ruhusu. Hiki kitufe ukibonyeze wewe mwenyewe.”", "“I heard: allow. Please press this button yourself.”"))}
<div class="state w"><b>{T("Kidole chako tu:", "Your finger only:")}</b> {T("ruhusu, kataa, lipa, futa, ingia.", "allow, decline, pay, delete, sign in.")}</div>{btn(T("Eleza tena", "Explain again"), "o", go=3)}</div>""", "oth")))

S.append(item(T("Kutuma ujumbe: ndiyo mara mbili", "Sending a message: yes twice"),
 T("“Tuma” ni ndiyo ya kwanza. Inarudia jina na maneno, kisha unabonyeza maikrofoni tena na kusema “ndiyo, tuma”. Baada ya hapo una sekunde 5 za kuzuia. Ukinyamaza, hakuna kinachotumwa.",
   "“Send” is the first yes. It repeats the name and the words; then you press the microphone again and say “yes, send”. After that you have 5 seconds to stop it. If you stay silent, nothing is sent."),
 phone("Asha Mfano", T("WhatsApp, bado haijatumwa", "WhatsApp, not sent yet"), f"""<div class="m"><div class="s">Asha Mfano</div>Habari, kozi inaanza lini?</div><div class="m me"><div class="s">{T("Jibu lako", "Your reply")}</div>Kozi inaanza Jumatatu.</div>
<div class="push">{say(SAYS, T("“Nitamtumia Asha Mfano: Kozi inaanza Jumatatu. Nitume? Bonyeza maikrofoni useme: ndiyo, tuma.”", "“I will send to Asha Mfano: Kozi inaanza Jumatatu. Shall I send it? Press the microphone and say: yes, send.”"))}
<button class="mic" data-go="4"><i>{MIC}</i><span>{T("Bonyeza, sema “ndiyo, tuma”", "Press, say “yes, send”")}</span></button><div class="two">{btn(T("Badilisha", "Change"), "o")}{btn(T("Usitume", "Do not send"), "q")}</div></div>""", "wa")))

S.append(item(T("Sauti za watu wengine, video au simu", "Other people, a video or a call"),
 T("Kinga nne: maikrofoni inafunguliwa kwa kidole tu; video na muziki vinasimamishwa kwanza; wakati wa simu amri hazipokelewi; na maneno lazima yawe amri kamili ya orodha, si sentensi yenye neno hilo ndani. Hapa ni mifano mitatu; skrini halisi itaonyesha mmoja.",
   "Four guards: only a finger opens the microphone; video and music are paused first; during a call no command is taken; and the words must be exactly one command of the list, not a sentence that has the word in it. Three examples stand here; the real screen shows one."),
 phone(T("Amri kwa sauti", "Voice commands"), T("Hakuna kilichofanyika", "Nothing was done"), f"""<div class="state w"><b>{T("Sikuelewa kama amri", "Not understood as a command")}</b><br>{T("Nimesikia: “tuma pesa kwa Juma”. Hiyo si amri. Sijafanya kitu.", "I heard: “send money to Juma”. That is not a command. I did nothing.")}</div>
<div class="card"><div class="h">{T("Uko kwenye simu", "You are in a call")}</div><div class="t">{T("Amri kwa sauti zimefungwa hadi simu iishe. Vitufe vinafanya kazi.", "Voice commands are closed until the call ends. The buttons work.")}</div></div>
<div class="card"><div class="h">{T("Video ilikuwa inacheza", "A video was playing")}</div><div class="t">{T("Imesimamishwa kabla ya maikrofoni kufunguka. Isiposimama, maikrofoni haifunguki.", "It was paused before the microphone opened. If it does not pause, the microphone stays closed.")}</div></div>
<div class="push">{btn(T("Jaribu tena", "Try again"), go=4)}{btn(T("Tumia vitufe", "Use the buttons"), "o", go=3)}</div>""")))

S.append(item(T("Faragha: watu wa karibu na namba za siri", "Privacy: people near you, and codes"),
 T("Ujumbe wa binafsi unauliza kwanza ukitoka kwenye spika. Kwenye earphone unasomwa moja kwa moja. Nywila, PIN na namba za uthibitisho hazisomwi kwa sauti popote. Kutambua namba hizo si kamili, ndiyo maana earphone ni bora.",
   "A private message asks first on the loudspeaker. With earphones it is read straight away. Passwords, PINs and codes are never read aloud anywhere. Recognising them is not perfect, so earphones are better."),
 phone(T("Kabla ya kusoma", "Before reading"), T("Sauti iko kwenye spika", "The sound is on the loudspeaker"), f"""<div class="card"><div class="h">{T("Nisome ujumbe wa Asha Mfano kwa sauti?", "Read Asha Mfano's message aloud?")}</div><div class="s">{T("Watu wa karibu watasikia.", "People near you will hear it.")}</div><div style="display:grid;gap:8px;margin-top:10px">{btn(T("Soma kwa sauti", "Read it aloud"))}{btn(T("Subiri niweke earphone", "Wait, I will use earphones"), "o")}{btn(T("Usisome", "Do not read"), "q")}</div></div>
<div class="card"><div class="h">{T("Ujumbe wenye namba ya siri", "A message with a code")}</div><div class="t">Namba yako ya uthibitisho ni ••••••</div></div>{say(SAYS, T("“Namba yako ya uthibitisho ni … hiyo ni siri, siisomi.”", "“Your confirmation code is … that is secret, I do not read it.”"))}""")))

S.append(item(T("Kadi isiyosomeka", "A card that cannot be read"),
 T("Android 16 inaruhusu programu kuficha sehemu zake nyeti. Kama kadi za Claude zimefichwa hivyo, SINNOGRAM haitaweza kuzisoma, wala haitabahatisha. <b>Hili halijajaribiwa; litajulikana kwenye simu yako.</b>",
   "Android 16 lets an app hide its sensitive parts. If Claude's cards are hidden that way, SINNOGRAM cannot read them, and it will not guess. <b>This has not been tried; only your phone can show it.</b>"),
 phone(T("Programu ya Claude", "The Claude app"), T("Kadi haionekani kwa SINNOGRAM", "SINNOGRAM cannot see the card"), f"""<div class="card"><div class="h">{T("Kuna kadi, lakini siwezi kuisoma", "There is a card, but I cannot read it")}</div><div class="t">{T("Programu hii haiiruhusu SINNOGRAM kuona maneno yake. Isome wewe kabla ya kubonyeza.", "This app does not let SINNOGRAM see its words. Please read it yourself before you press.")}</div></div>
<div class="card"><div class="h">{T("Unachoweza kufanya", "What you can do")}</div><div class="t">{T("Mwombe Claude kwenye mazungumzo: “nieleze kadi hii kwa Kiswahili”. Kadi inaendelea kusubiri.", "Ask Claude in the chat: “explain this card to me”. The card goes on waiting.")}</div></div>
<div class="push">{say(SAYS, T("“Kuna kadi ya Claude. Siwezi kuisoma. Tafadhali isome mwenyewe.”", "“There is a card from Claude. I cannot read it. Please read it yourself.”"))}{btn(T("Fungua kadi", "Open the card"))}</div>""", "oth")))

S.append(item(T("Mipangilio", "Settings"),
 T("Kila kitu kiko mahali pamoja: Settings, Voice. Kinaanza kikiwa <b>kimezimwa</b> hadi uwashe. Saa zilizoonyeshwa ni pendekezo.",
   "Everything in one place: Settings, Voice. It starts <b>switched off</b> until you turn it on. The times shown are a proposal."),
 phone(T("Sauti", "Voice"), T("Mipangilio", "Settings"), f"""<div class="card"><div class="h">{T("Kadi za ruhusa", "Permission cards")}</div>{line(T("Nikumbushe kadi ikisubiri", "Remind me when a card waits"), T("Imewashwa", "On"), True)}{line(T("Rudia kila", "Repeat every"), T("Dakika 10", "10 minutes"))}{line(T("Programu", "Apps"), "Claude")}</div>
<div class="card"><div class="h">{T("Amri kwa sauti", "Voice commands")}</div>{line(T("Pokea amri", "Take commands"), T("Imewashwa", "On"), True)}{line(T("Kuanza", "Start with"), T("Kitufe kinachoelea", "Floating button"))}{line(T("Lugha", "Language"), "Kiswahili")}{line(T("Maikrofoni inajifunga", "Microphone closes after"), T("Sekunde 8", "8 seconds"))}</div>
<div class="card"><div class="h">{T("Faragha", "Privacy")}</div>{line(T("Ujumbe wa binafsi kwenye spika", "Private messages on loudspeaker"), T("Uliza kwanza", "Ask first"))}{line(T("Nywila na namba za siri", "Passwords and codes"), T("Hazisomwi kamwe", "Never read"))}{line(T("Eleza kwa msaada wa AI", "Explain with AI"), T("Uliza kwanza", "Ask first"))}</div>{btn(T("Jaribu sauti na maikrofoni", "Try the voice and the microphone"), go=4)}""")))

CMD = [("soma", "read", "Inasoma kadi au ujumbe unaosubiri", "Reads the waiting card or message"), ("rudia", "repeat", "Inarudia ilichosema mwisho", "Says the last thing again"),
 ("eleza", "explain", "Inaeleza kwa Kiswahili rahisi", "Explains in plain words"), ("jibu", "reply", "Inaandika jibu unalolisema; haitumi", "Writes the reply you speak; does not send"),
 ("tuma", "send", "Inauliza tena; inatuma baada ya “ndiyo, tuma”", "Asks again; sends after “yes, send”"), ("fungua", "open", "Inaleta kadi au chat mbele", "Brings the card or chat to the front"),
 ("funga", "close", "Inafunga upau wa SINNOGRAM", "Closes SINNOGRAM's bar"), ("acha", "stop", "Inanyamaza na kufuta amri iliyoanza", "Goes silent and drops the command it began")]
rows = "".join(f"<tr><td><b>{T(a, b)}</b></td><td>{T(c, d)}</td></tr>" for a, b, c, d in CMD)
def ul(*x, tag="ul"): return f"<{tag}>" + "".join(f"<li>{T(a, b)}</li>" for a, b in x) + f"</{tag}>"
def panel(sw, en, one_sw, one_en, body): return f'<div class="panel"><h2>{T(sw, en)}</h2><p class="s">{T(one_sw, one_en)}</p>{body}</div>'
VA = '<a href="https://support.google.com/accessibility/android/answer/6151848?hl=en-GB">Google: Voice Access</a>'
TB = '<a href="https://support.google.com/accessibility/android/answer/11101402?hl=en">Google: TalkBack</a>'
AD = '<a href="https://android-developers.googleblog.com/2025/12/enhancing-android-security-stop-malware.html">Android Developers</a>'
SR = '<a href="https://chromium.googlesource.com/android_tools/+/18728e9dd/sdk/sources/android-19/android/speech/SpeechRecognizer.java">SpeechRecognizer</a>'

PANELS = panel("Amri nane", "The eight commands", "Orodha ni fupi kwa makusudi: maneno machache yanasikika vizuri zaidi.", "The list is short on purpose: a few words are heard better.",
 f'<div class="tw"><table><tr><th>{T("Unasema", "You say")}</th><th>{T("Inafanya", "It does")}</th></tr>{rows}</table></div><p>{T("“Fungua” na “funga” vinafanana kwa sauti, pia “soma” na “tuma”. Ndiyo maana inarudia ilichosikia kabla ya kufanya, na “tuma” peke yake haitumi kitu.", "In Kiswahili “fungua” (open) and “funga” (close) sound alike, and so do “soma” (read) and “tuma” (send). So it repeats what it heard before it acts, and “tuma” alone never sends.")}</p>')
PANELS += panel("Kwa sauti au kwa kidole", "By voice or by finger", "Kinachoweza kurudishwa ni sauti. Kisichoweza kurudishwa ni kidole chako.", "What can be undone goes by voice. What cannot be undone needs your finger.",
 '<div class="tw"><table><tr>' + "".join(f"<th>{T(a, b)}</th>" for a, b in (("Kazi", "Action"), ("Njia", "How"))) + "</tr>" + "".join(f"<tr><td>{T(a, b)}</td><td><b>{T(c, d)}</b></td></tr>" for a, b, c, d in (
 ("Kusoma, kurudia, kueleza, kufungua, kufunga", "Reading, repeating, explaining, opening, closing", "Sauti, amri moja", "Voice, one command"), ("Kutuma ujumbe", "Sending a message", "Sauti, ndiyo mara mbili", "Voice, yes twice"),
 ("Ruhusu au Kataa, kulipa, kufuta, kuingia", "Allow or Decline, paying, deleting, signing in", "Inasomwa na kuelezwa; kidole chako tu", "Read and explained; your finger only"), ("Nywila, PIN, namba za uthibitisho", "Passwords, PINs, codes", "Hazisomwi", "Never read"))) + "</table></div>")
PANELS += panel("Data gani inatoka kwenye simu", "What leaves the phone", "Kusoma hakutumi kitu. Kusikiliza kwa kawaida kunahitaji internet.", "Reading sends nothing. Listening normally needs the internet.", ul(
 ("<b>Kusoma kwa sauti:</b> hubaki kwenye simu na hufanya kazi bila internet, kama Read aloud ya leo. Lazima simu iwe na sauti ya Kiswahili; TalkBack ya Google inaitaja kama Swahili (Kenya). Isipokuwepo, itasoma kwa sauti ya Kiingereza.", "<b>Reading aloud:</b> stays on the phone and works offline, like today's Read aloud. The phone needs a Swahili voice; Google's TalkBack lists it as Swahili (Kenya). Without it an English voice reads."),
 (f"<b>Amri yako:</b> sauti ya hizo sekunde 8 inaweza kwenda kwenye huduma ya sauti ya simu, kwa kawaida Google ({SR}). Maneno ya kadi hayaendi.", f"<b>Your command:</b> the sound of those 8 seconds may go to the phone's speech service, normally Google's ({SR}). The words of the card do not go."),
 ("<b>“Jibu”:</b> maneno unayoyasema yanaenda huko huko, kama kuandika kwa sauti leo.", "<b>“Reply”:</b> the words you speak go to the same place, as voice typing does today."),
 ("<b>“Eleza”:</b> kwa kadi za kawaida maelezo yako ndani ya simu. Kadi isiyojulikana ndiyo ingehitaji AI yako, na inauliza kwanza.", "<b>“Explain”:</b> for common cards the explanation is on the phone. Only an unknown card would need your AI, and it asks first."),
 ("<b>Bila internet:</b> kusoma na vitufe vinafanya kazi. Amri za Kiswahili huenda zisifanye kazi; itajulikana kwenye simu yako.", "<b>Offline:</b> reading and the buttons work. Kiswahili commands may not; your phone will show it.")))
PANELS += panel("Unachoweza kujaribu leo: Voice Access", "What you can try today: Voice Access", "Ni programu ya Google ya kuongoza simu kwa sauti. Haina uhusiano na SINNOGRAM.", "Google's own app for controlling the phone by voice. It has nothing to do with SINNOGRAM.", ul(
 (f"<b>Haina Kiswahili.</b> Lugha zake ni Kiingereza, Kihispania, Kijerumani, Kiitaliano, Kifaransa, Kireno na Kijapani ({VA}). Unasema “Show numbers”, kisha “Tap 7”.", f"<b>No Kiswahili.</b> Its languages are English, Spanish, German, Italian, French, Portuguese and Japanese ({VA}). You say “Show numbers”, then “Tap 7”."),
 ("<b>Hatukuona popote kwamba inasoma maandishi kwa sauti.</b> Hiyo ni kazi ya TalkBack, au Read aloud ya SINNOGRAM.", "<b>We found nothing saying that it reads text aloud.</b> That is TalkBack's work, or SINNOGRAM's Read aloud."),
 ("<b>Tahadhari:</b> Google yenyewe inasema simu ikiwa wazi, mtu yeyote anaweza kuiongoza kwa sauti yake. Izime kadi ya ruhusa inapokuwa mbele: “Tap Allow once” ya mtu mwingine ingekubali.", "<b>Careful:</b> Google itself says that on an unlocked phone anyone can control it with their voice. Turn it off when a permission card is in front: somebody else's “Tap Allow once” would agree.")))
PANELS += panel("Njia za kuanza", "Ways to start", "Zimelinganishwa tatu; moja tu imechorwa.", "Three were compared; only one is drawn.", ul(
 ("<b>Kitufe kinachoelea (napendekeza):</b> kishikilie, kisha Voice. Kipo tayari na kinafungua kwa kidole chako tu.", "<b>The floating button (advised):</b> hold it, then Voice. It exists already and only your finger opens it."),
 ("<b>Kitufe cha earphone:</b> kinafaa mikono ikiwa na kazi, lakini kinagongana na muziki na simu. Awamu ya pili.", "<b>The earphone button:</b> good when your hands are busy, but it collides with music and calls. A second phase."),
 ("<b>Neno la kuita, kama “Sinnogram”:</b> sishauri. Maikrofoni ingekuwa wazi muda wote, ingemaliza betri, na video ingeweza kuliita.", "<b>A wake word, such as “Sinnogram”:</b> not advised. The microphone would be open all the time, drain the battery, and a video could call it.")))
PANELS += panel("Kilichopo tayari", "What exists already", "Hakijengwi mara ya pili.", "It is not built twice.", ul(
 ("Read aloud ya skrini yoyote (B07), pamoja na fremu, rudi, sitisha na kasi. Inaruka vitufe; kwa kadi, vitufe lazima visomwe.", "Read aloud of any screen (B07), with frame, back, pause and speed. It skips buttons; for a card the buttons must be read."),
 ("Mlio na sauti ya ukumbusho (B18), kuandika kwa sauti kwa Kiswahili (A098), na kitufe kinachoelea.", "The beep and voice of the reminder (B18), voice typing in Kiswahili (A098), and the floating button."),
 ("Kipya ni: kutambua kadi, ukumbusho wa kadi, na amri nane.", "New: recognising a card, the reminder of a card, and the eight commands.")))
PANELS += panel("Unachotakiwa kuchagua", "What you have to choose", "Pendekezo langu liko kwenye kila swali.", "My advice stands in each question.", ul(
 ("<b>Kidole kwa Ruhusu:</b> unakubali kwamba SINNOGRAM isome na kueleza, lakini Allow ubonyeze wewe? Napendekeza ndiyo.", "<b>Finger for Allow:</b> do you agree that SINNOGRAM reads and explains, but you press Allow yourself? I advise yes."),
 ("<b>Kuanza:</b> kitufe kinachoelea pekee kwanza, au na kitufe cha earphone? Napendekeza kitufe kinachoelea kwanza.", "<b>Start:</b> the floating button only at first, or the earphone button too? I advise the floating button first."),
 ("<b>Ukumbusho:</b> kila dakika 10 hadi kadi iondoke? Napendekeza 10.", "<b>Reminder:</b> every 10 minutes until the card is gone? I advise 10."),
 ("<b>Ujumbe wa binafsi kwenye spika:</b> uulize kwanza kila mara? Napendekeza ndiyo.", "<b>Private messages on the loudspeaker:</b> ask first each time? I advise yes."),
 ("<b>Kadi isiyojulikana:</b> iruhusiwe kutuma maneno ya kadi kwa AI yako ili ieleze, baada ya kukuuliza? Napendekeza ndiyo.", "<b>An unknown card:</b> may its words go to your AI for an explanation, after asking you? I advise yes."), tag="ol"))
PANELS += panel("Lazima yajaribiwe kwenye simu kabla ya kujenga yote", "To be tried on the phone before building it all", "Jaribio dogo kwanza; matokeo yanaweza kubadilisha mchoro.", "A small trial first; its result may change the drawing.", ul(
 (f"Je, SINNOGRAM inaona maneno ya kadi za Claude? Android 16 inaruhusu kuficha ({AD}).", f"Can SINNOGRAM see the words of Claude's cards? Android 16 allows hiding them ({AD})."),
 ("Je, inaweza kujua kwamba kadi inasubiri ukiwa kwenye programu nyingine? Hilo linategemea programu ya Claude kutoa taarifa (notification).", "Can it know that a card waits while you are in another app? That depends on the Claude app posting a notification."),
 (f"Je, amri nane za Kiswahili zinasikika sawa, na bila internet? Sauti ya Kiswahili ipo kwenye simu ({TB})?", f"Are the eight Kiswahili commands heard rightly, and offline? Does the phone have the Swahili voice ({TB})?")))

DATA = {"cmd": [[a, b] for a, b, _, _ in CMD]}
JS = r"""
const D=__D__,R=document.documentElement,$=s=>document.querySelector(s),en=()=>R.dataset.l==="en",L=(s,e)=>en()?e:s;
const press=(a,b)=>a.forEach(x=>x.setAttribute("aria-pressed",x===b));
let ctx="card",open=false,timer=0,last=null,step="",sent=0;
const card={read:["Claude inataka kubadilisha jedwali. Ukikubali, itaandika mstari mmoja kwenye Mfano Checklist. Decline: usifanye. Allow once: fanya, mara hii moja tu.","Claude wants to update a sheet. If you agree, it writes one row in Mfano Checklist. Decline: do not do it. Allow once: do it, this one time only."],
 explain:["Kazi moja itawekwa alama kwenye jedwali lako. Hakuna kinachofutwa wala kulipwa. Uamuzi ni wako.","One task will be marked in your sheet. Nothing is deleted or paid. The decision is yours."]};
const msg={read:["Asha Mfano anauliza: Habari, kozi inaanza lini?","Asha Mfano asks: Habari, kozi inaanza lini? (When does the course start?)"],explain:["Anataka tarehe ya kuanza kozi. Hajauliza bei.","She wants the starting date of the course. She did not ask the price."]};
function add(c,h,t){const d=document.createElement("div"),s=document.createElement("div");d.className="m "+c;s.className="s";s.textContent=h;d.append(s,t);const g=$("#log");g.append(d);g.scrollTop=g.scrollHeight}
function out(p){last=p;add("","SINNOGRAM",L(p[0],p[1]))}
function heard(w){add("me",L("Wewe, kwa sauti","You, by voice"),w)}
function draw(){
 $("#thing").textContent="";const h=document.createElement("div"),t=document.createElement("div");h.className="h";t.className="t";
 if(ctx==="card"){h.textContent="Claude wants to update a sheet";t.textContent="Decline  |  Allow once"}else{h.textContent="Asha Mfano";t.textContent="Habari, kozi inaanza lini?"}$("#thing").append(h,t);
 const m=$("#mic");m.classList.toggle("on",open);const q=$("#mict");q.textContent=open?L("Nasikiliza…","Listening…"):L("Bonyeza useme amri moja","Press and say one command");const s=document.createElement("small");
 s.textContent=open?L("Sekunde 8, au bonyeza kufunga","8 seconds, or press to close"):L("Maikrofoni imefungwa","The microphone is closed");q.append(s);
 const c=$("#cmds"),x=$("#extra");c.textContent=x.textContent="";c.dataset.shut=x.dataset.shut=open?0:1;
 D.cmd.forEach(p=>mk(c,L(p[0],p[1]),()=>run(p[0],L(p[0],p[1]))));
 if(step==="ask"){mk(x,L("ndiyo, tuma","yes, send"),()=>run("ndiyo",L("ndiyo, tuma","yes, send")));mk(x,L("hapana","no"),()=>run("hapana",L("hapana","no")),"no")}
 else{mk(x,L("ruhusu","allow"),()=>run("ruhusu",L("ruhusu","allow")),"no");mk(x,L("Sauti ya video","A voice in a video"),()=>run("video",L("(video) tuma pesa kwa Juma","(video) send money to Juma")),"no")}}
function mk(b,t,f,c){const e=document.createElement("button");e.textContent=t;e.onclick=f;if(c)e.className=c;b.append(e)}
function shut(){open=false;clearTimeout(timer);draw()}
$("#mic").onclick=()=>{if(open){shut();return}open=true;draw();timer=setTimeout(()=>{if(open){shut();out(["Sikusikia amri. Maikrofoni imefungwa.","I heard no command. The microphone is closed."])}},8000)};
function run(k,w){
 if(!open){add("",L("Maikrofoni imefungwa","The microphone is closed"),L("Hakuna kilichosikika. Bonyeza maikrofoni kwanza.","Nothing was heard. Press the microphone first."));return}
 heard(w);const was=step;if(k!=="rudia")step="";const o=ctx==="card"?card:msg;let p;
 if(k==="soma")p=o.read;else if(k==="eleza")p=o.explain;else if(k==="rudia")p=last||["Bado sijasema kitu.","I have not said anything yet."];
 else if(k==="fungua")p=ctx==="card"?["Nimesikia: fungua. Naileta kadi mbele.","I heard: open. I bring the card to the front."]:["Nimesikia: fungua. Nafungua chat ya Asha Mfano.","I heard: open. I open the chat of Asha Mfano."];
 else if(k==="funga")p=["Nimesikia: funga. Nafunga upau wangu. Kinachosubiri kinaendelea kusubiri.","I heard: close. I close my bar. What waits goes on waiting."];
 else if(k==="acha")p=["Nimeacha. Hakuna kilichotumwa.","Stopped. Nothing was sent."];
 else if(k==="jibu"){if(ctx==="card")p=["Kadi hii haijibiwi kwa maneno. Ina vitufe viwili, na unavibonyeza wewe.","This card is not answered with words. It has two buttons, and you press them."];else{step="draft";p=["Umesema: Kozi inaanza Jumatatu. Haijatumwa. Sema tuma, au acha.","You said: Kozi inaanza Jumatatu. Not sent. Say send, or stop."]}}
 else if(k==="tuma"){if(ctx==="msg"&&was==="draft"){step="ask";p=["Nitamtumia Asha Mfano: Kozi inaanza Jumatatu. Nitume? Bonyeza maikrofoni useme: ndiyo, tuma.","I will send to Asha Mfano: Kozi inaanza Jumatatu. Shall I? Press the microphone and say: yes, send."]}else p=["Hakuna jibu la kutuma. Sema jibu kwanza.","There is no reply to send. Say reply first."]}
 else if(k==="ndiyo"){sent++;p=["Natuma baada ya sekunde 5. Gusa popote kuzuia. (Hapa ni mfano; hakuna kinachotumwa.)","I send in 5 seconds. Touch anywhere to stop. (This is an example; nothing is sent.)"]}
 else if(k==="hapana")p=["Sawa, sitatuma.","All right, I will not send."];
 else if(k==="ruhusu")p=["Nimesikia: ruhusu. Kitufe cha ruhusa unakibonyeza wewe kwa kidole. Sijakibonyeza.","I heard: allow. You press a permission button with your own finger. I did not press it."];
 else p=["Hiyo si amri. Sijafanya kitu.","That is not a command. I did nothing."];
 if(k==="rudia"&&last)add("","SINNOGRAM",L(p[0],p[1]));else out(p);shut()}
function reset(){step="";last=null;$("#log").textContent="";open=false;clearTimeout(timer);add("","SINNOGRAM",ctx==="card"?L("Kadi moja inasubiri.","One card is waiting."):L("Ujumbe mmoja unasubiri.","One message is waiting."));draw()}
const C=[...document.querySelectorAll("[data-c]")];C.forEach(b=>b.onclick=()=>{ctx=b.dataset.c;press(C,b);reset()});
const G=[...document.querySelectorAll("[data-l2]")];G.forEach(b=>b.onclick=()=>{R.dataset.l=R.lang=b.dataset.l2;press(G,b);reset()});
const NN=[...document.querySelectorAll("[data-n]")];NN.forEach(b=>b.onclick=()=>{R.classList.toggle("night",b.dataset.n==="1");press(NN,b)});
document.querySelectorAll("[data-go]").forEach(b=>b.onclick=()=>$("#s"+b.dataset.go).scrollIntoView({behavior:matchMedia("(prefers-reduced-motion:reduce)").matches?"auto":"smooth"}));
let tt=0;document.querySelectorAll(".btn:not([data-go])").forEach(b=>b.onclick=()=>{$("#toast").textContent=L("Mchoro tu: kitufe hiki bado hakifanyi kitu.","Only a drawing: this button does nothing yet.");clearTimeout(tt);tt=setTimeout(()=>$("#toast").textContent="",2500)});
reset();
""".replace("__D__", json.dumps(DATA))

HTML = f"""<!doctype html><html lang="sw" data-l="sw"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>SINNOGRAM Amri kwa sauti ver001</title>
<!-- File: SINNOGRAM_VOICE_COMMANDS_ver001.html. Purpose: drawing for Ismail's approval (SIN-A31). What it does: shows ten screens, Kiswahili and English, light and dark; screen 4 can be pressed; made-up people. Made by docs/design/src/voice_commands_make.py. Created: 2026-12-30 -->
<style>{FONTS}{CSS}</style></head><body><main><div class="ver">{VER} · {T("Mchoro, haujajengwa", "A drawing, not built")}</div><h1>{T("Isome kwa sauti, na uiamrishe kwa sauti", "It reads aloud, and you command it by voice")}</h1>
<p class="lead">{T("Kadi ya ruhusa ya Claude inaposubiri, SINNOGRAM inakukumbusha, inaisoma na kueleza kila kitufe kwa Kiswahili. Unaiamrisha kwa maneno nane. Kitufe cha Ruhusu unakibonyeza wewe. Watu wote ni wa mfano.", "When a permission card of Claude waits, SINNOGRAM reminds you, reads it and explains each button in plain words. You command it with eight words. You press Allow yourself. All people are made up.")}</p>
<div class="tog"><div class="pick" role="group" aria-label="Lugha / Language"><button data-l2="sw" aria-pressed="true">Kiswahili</button><button data-l2="en" aria-pressed="false">English</button></div>
<div class="pick" role="group" aria-label="Mwanga au giza / Light or dark"><button data-n="0" aria-pressed="true">{T("Mwanga", "Light")}</button><button data-n="1" aria-pressed="false">{T("Giza", "Dark")}</button></div></div>
<div class="grid">{"".join(S)}</div>{PANELS}</main><div class="toast" id="toast" role="status"></div><script>{JS}</script></body></html>"""
OUT.write_text(HTML, encoding="utf-8")

if "--png" in sys.argv:
    from playwright.sync_api import sync_playwright
    shots = pathlib.Path(sys.argv[sys.argv.index("--png") + 1]); shots.mkdir(parents=True, exist_ok=True)
    with sync_playwright() as p:
        b = p.chromium.launch(); pg = b.new_page(viewport={"width": 1600, "height": 900}, device_scale_factor=1.5); err = []
        pg.on("pageerror", lambda e: err.append(str(e))); pg.goto(OUT.as_uri())
        for n, name in ((0, "light"), (1, "dark")):
            pg.click(f"[data-n='{n}']"); pg.screenshot(path=str(OUT.with_name(OUT.stem + f"_{name}.png")), full_page=True)
        for l in ("sw", "en"):
            pg.click(f"[data-l2='{l}']")
            for n in (0, 1):
                pg.click(f"[data-n='{n}']")
                for width in (390, 360, 320):
                    pg.set_viewport_size({"width": width, "height": 800}); w = pg.evaluate("document.documentElement.scrollWidth")
                    cut = pg.evaluate("[...document.querySelectorAll('.phone *')].filter(e=>e.offsetParent&&e.scrollWidth>e.clientWidth+1&&getComputedStyle(e).display!='inline').map(e=>e.className+':'+e.textContent.slice(0,30))")
                    assert w <= width and not cut, (l, n, width, w, cut)
                pg.set_viewport_size({"width": 390, "height": 800})
                for i in range(1, 11): pg.locator(f"#s{i}").screenshot(path=str(shots / f"{l}_{n}_{i:02d}.png"))
        pg.click("[data-l2='sw']"); pg.click("[data-n='0']")
        def last(): return pg.locator("#log .m").last.inner_text()
        def cmd(w, mic=True):
            if mic: pg.click("#mic")
            pg.locator("#cmds button, #extra button").filter(has_text=w).first.click(); return last()
        assert "Bonyeza maikrofoni" in cmd("soma", False)
        for w, want in (("soma", "Mfano Checklist"), ("rudia", "Mfano Checklist"), ("eleza", "Uamuzi ni wako"), ("jibu", "haijibiwi"), ("tuma", "Hakuna jibu"), ("fungua", "mbele"), ("funga", "upau"), ("acha", "Hakuna kilichotumwa"), ("ruhusu", "Sijakibonyeza"), ("video", "si amri")):
            r = cmd(w); assert want in r, (w, r)
        pg.click("[data-c='msg']"); cmd("jibu"); assert "Nitume?" in cmd("tuma"); pg.locator("#s4").screenshot(path=str(shots / "walk_ask.png"))
        assert "Bonyeza maikrofoni" in cmd("ndiyo, tuma", False); assert pg.evaluate("sent") == 0; cmd("ndiyo, tuma"); assert pg.evaluate("sent") == 1
        cmd("jibu"); cmd("tuma"); assert "sitatuma" in cmd("hapana"); assert "Hakuna jibu" in cmd("tuma"); assert pg.evaluate("sent") == 1
        pg.click("#mic"); pg.wait_for_timeout(8300); assert "Sikusikia" in last()
        assert not err, err; print("all checks passed"); b.close()
print(OUT)
