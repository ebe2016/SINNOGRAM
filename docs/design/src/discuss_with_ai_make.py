#!/usr/bin/env python3
# File: discuss_with_ai_make.py
# Purpose: Makes the drawing SINNOGRAM_DISCUSS_WITH_AI_ver001.html (SIN-A29) for Ismail's approval.
# What it does: Writes one self-contained page with eight phone screens in the app's own colours (Look.kt) and fonts, light and dark, with a
#               title and an explanation for each; the discussion can be pressed. The version and PROPOSED stand on every screen.
#               With --png it also takes the pictures, light and dark, and checks the width of a phone. Made-up people and prices only.
# Created: 2026-12-30 (SIN-A29)
import base64, pathlib, sys
ROOT = pathlib.Path(__file__).resolve().parents[3]
OUT = ROOT / "docs/design/SINNOGRAM_DISCUSS_WITH_AI_ver001.html"
VER = "SIN-A29 · ver001 · 30 Des 2026 · PROPOSED"

def font(name, fam, w):
    d = base64.b64encode((ROOT / f"app/src/main/res/font/{name}.ttf").read_bytes()).decode()
    return f"@font-face{{font-family:{fam};font-weight:{w};src:url(data:font/ttf;base64,{d})}}"
FONTS = font("jakarta_regular", "P", 400) + font("jakarta_bold", "P", 700) + font("sora_semibold", "S", 600)

CSS = """
:root{--ground:#FAF9F6;--card:#fff;--soft:#F7FAFD;--tint:#EAF3FD;--line:#E6ECF3;--edge:#D5DEE8;--ink:#0F1923;--sub:#536070;--brand:#1558A8;--ok:#366E0F;--okbg:#EAF3DE;--warn:#8A5200;--warnbg:#FFF4E0;--warnedge:#B26A00;--red:#C0392B;--fill:#1558A8;--head:#1C3557;--page:#EEF2F7;--mark:#FFE7A8}
.night{--ground:#0D151E;--card:#182431;--soft:#1D2B3A;--tint:#1D3856;--line:#2A3A4A;--edge:#2A3A4A;--ink:#EEF3F8;--sub:#A9B8C7;--brand:#A6CFF8;--ok:#A5DD62;--okbg:#22361A;--warn:#FFCB7D;--warnbg:#3A2C12;--warnedge:#B98232;--red:#FF9C8F;--fill:#2A6CB8;--head:#1A2C4A;--page:#070C12;--mark:#5A4510}
*{box-sizing:border-box}body{margin:0;background:var(--page);color:var(--ink);font:16px/1.5 P,system-ui,sans-serif}
main{max-width:1560px;margin:0 auto;padding:28px 16px 48px}h1,h2,h3{font-family:S,P,sans-serif;font-weight:600;margin:0;text-wrap:balance}h1{font-size:28px;line-height:1.2}h2{font-size:19px;line-height:1.3;margin-bottom:6px}
.ver{color:var(--brand);font-weight:700;font-size:14px}.lead{max-width:72ch;margin:10px 0 16px}
.sw{display:inline-flex;gap:4px;background:var(--card);border:1px solid var(--edge);border-radius:14px;padding:4px;margin-bottom:24px}.sw button{font:700 15px P;min-height:44px;padding:0 18px;border:0;border-radius:10px;background:none;color:var(--ink);cursor:pointer}.sw button[aria-pressed=true]{background:var(--fill);color:#fff}
button:focus-visible{outline:3px solid #80CE28;outline-offset:2px}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,340px),1fr));gap:34px 26px;align-items:start}section{max-width:380px;width:100%;margin:0 auto}
.phone{background:var(--ground);border:7px solid #17212E;border-radius:32px;min-height:760px;overflow:hidden;margin-bottom:14px;display:flex;flex-direction:column}.night .phone{border-color:#3A4A5C}
.bar{background:var(--head);color:#fff;padding:14px;font:600 17px S,P;display:flex;gap:10px;align-items:center}.bar small{font:400 12.5px P;color:#D9E3EE;display:block}.bar svg{flex:none}
.body{padding:12px;flex:1;display:flex;flex-direction:column;gap:10px}.tag{text-align:center;font-size:11px;font-weight:700;color:var(--sub);padding:4px 0 8px}
.card{background:var(--card);border:1px solid var(--edge);border-radius:16px;padding:12px}.s{font-size:13px;color:var(--sub);line-height:1.45}.b{font-weight:700}.h{font:600 15px S,P;margin-bottom:4px}
.cust{background:var(--tint);border:1px solid var(--edge);border-radius:16px;padding:10px 12px;font-size:14.5px}.cust .s{font-weight:700}
.two{display:grid;grid-template-columns:1fr 1fr;gap:8px}.col{background:var(--card);border:1px solid var(--edge);border-radius:16px;padding:10px;font-size:13.5px;line-height:1.45;min-width:0}.col .who{font:600 14px S,P}.col .role{font-size:12px;color:var(--sub);margin-bottom:6px}.col .l{font-size:12px;font-weight:700;color:var(--sub);margin-top:8px}.col.pick{border-color:var(--ok)}
mark{background:var(--mark);color:inherit;border-radius:4px;padding:0 3px;font-weight:700}
.btn{display:grid;align-content:center;width:100%;text-align:center;border-radius:12px;padding:10px 12px;font:700 14.5px/1.35 P;background:var(--fill);color:#fff;border:1px solid var(--fill);min-height:48px}.btn small{display:block;font-weight:400;font-size:12.5px}.btn.o{background:var(--card);color:var(--brand);border-color:var(--fill)}.btn.q{background:none;border-color:transparent;color:var(--red)}
.state{border-radius:12px;padding:10px 12px;font-size:14px;line-height:1.45}.state.w{background:var(--warnbg);border:1px solid var(--warnedge);color:var(--warn)}.state.g{background:var(--okbg);color:var(--ok);border:1px solid var(--ok)}
.push{margin-top:auto;display:grid;gap:8px}.seg{display:grid;grid-template-columns:1fr 1fr 1fr;background:var(--soft);border:1px solid var(--edge);border-radius:14px;padding:3px}.seg button{font:700 13px P;border:0;background:none;color:var(--ink);min-height:44px;border-radius:11px;cursor:pointer;padding:0 2px}.seg button[aria-pressed=true]{background:var(--fill);color:#fff}
.talk{display:flex;flex-direction:column;gap:8px}.m{border-radius:14px;padding:8px 11px;font-size:14px;line-height:1.45;max-width:90%;background:var(--card);border:1px solid var(--edge)}.m.me{align-self:flex-end;background:var(--tint)}.m .s{font-weight:700}
.chips{display:flex;flex-wrap:wrap;gap:6px}.chips button{font:700 13px P;border:1px solid var(--fill);background:var(--card);color:var(--brand);border-radius:22px;min-height:44px;padding:0 13px;cursor:pointer}
.field{border:1px solid var(--edge);background:var(--card);border-radius:12px;padding:11px;font-size:14px;color:var(--sub);display:flex;justify-content:space-between}
.line{display:flex;justify-content:space-between;gap:10px;padding:7px 0;font-size:14px}.line+.line{border-top:1px solid var(--line)}
.panel{background:var(--card);border:1px solid var(--edge);border-radius:16px;padding:18px;margin-top:28px}.panel li{margin:7px 0;max-width:85ch}.panel ul,.panel ol{margin:6px 0 0;padding-left:22px}
.tw{overflow-x:auto}table{border-collapse:collapse;width:100%;min-width:620px;font-size:15px}th,td{text-align:left;vertical-align:top;padding:9px 10px;border-top:1px solid var(--line)}th{border:0;color:var(--sub);font-size:13.5px}
"""
BACK = '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M19 12H5M11 6l-6 6 6 6"/></svg>'
def phone(title, sub, body): return f'<div class="phone"><div class="bar">{BACK}<div>{title}<small>{sub}</small></div></div><div class="body">{body}</div><div class="tag">{VER}</div></div>'
def item(title, text, ph): return f"<section>{ph}<h2>{title}</h2><div>{text}</div></section>"
def btn(t, sub="", c=""): return f'<div class="btn {c}">{t}{f"<small>{sub}</small>" if sub else ""}</div>'
CUST = '<div class="cust"><div class="s">Asha Mfano wrote, 09:12</div>Habari, kozi ya mfano inaanza lini na ada ni kiasi gani?</div>'

S1 = phone("Officer", "2 replies wait for you", f"""
<div class="card"><div class="h">Asha Mfano</div><div style="font-size:14.5px">Habari, kozi ya mfano inaanza lini na ada ni kiasi gani?</div>
<div class="state w" style="margin:10px 0"><b>Not sent.</b> The two AIs do not agree on the date.</div>{btn("See both replies and decide")}</div>
<div class="card"><div class="h">Juma Mfano</div><div style="font-size:14.5px">Naomba ratiba ya jioni.</div>
<div class="state w" style="margin:10px 0"><b>Not sent.</b> Nobody has checked this reply yet: Claude's answer could not be read.</div>{btn("See the reply and decide")}</div>
<div class="s">Nothing goes to a customer from this list. A reply goes only after you have seen its words.</div>""")

S2 = phone("Asha Mfano", "Not sent. You decide", f"""{CUST}
<div class="two"><div class="col"><div class="who">ChatGPT</div><div class="role">wrote the reply</div>Ada ni TSh 100,000. Kozi inaanza <mark>11 Januari</mark>.<div class="l">Why</div>It has not been asked yet. Press Discuss.</div>
<div class="col pick"><div class="who">Claude</div><div class="role">checked it</div>Ada ni TSh 100,000. Kozi inaanza <mark>18 Januari</mark>.<div class="l">Why</div>The timetable says 18 January. 11 January is a different course.</div></div>
<div class="s">The marked words are where the two differ.</div>
<div class="push">{btn("Discuss with the AI first", "Nothing is sent")}{btn("Send Claude's corrected reply", "Asha is told 18 Januari", "o")}{btn("Send ChatGPT's reply as it is", "Asha is told 11 Januari", "o")}{btn("Write my own reply", "", "o")}{btn("Send nothing and close", "", "q")}</div>""")

S3 = phone("Discuss this reply", "Asha cannot see this", f"""{CUST}
<div class="seg" role="group" aria-label="Whom to ask"><button data-w="c" aria-pressed="true">Claude<br>checked</button><button data-w="g" aria-pressed="false">ChatGPT<br>wrote</button><button data-w="b" aria-pressed="false">Ask<br>both</button></div>
<div class="talk" id="talk"></div>
<div class="push"><div class="chips"><button data-q="0">Why?</button><button data-q="1">Where did you read it?</button><button data-q="2">Are you certain?</button></div>
<div class="field"><span>Write your own question</span><b style="color:var(--brand)">Ask</b></div>{btn("I have decided: back to the replies", "", "o")}</div>""")

S4 = phone("Send to Asha Mfano?", "The last look", f"""{CUST}
<div class="card"><div class="h">Asha will get exactly these words</div><div style="font-size:15px">Ada ni TSh 100,000. Kozi inaanza 18 Januari.</div><div class="s" style="margin-top:8px">Claude's corrected reply</div></div>
<div class="s">Your yes is for this one message to this one person. It does not change any rule and does not allow other replies.</div>
<div class="push">{btn("Yes, send these words to Asha")}{btn("Change the words", "", "o")}{btn("Go back, do not send", "", "o")}</div>""")

S5 = phone("Juma Mfano", "Not sent. Not checked", f"""<div class="cust"><div class="s">Juma Mfano wrote, 09:20</div>Naomba ratiba ya jioni.</div>
<div class="state w"><b>Nobody has checked this reply.</b><br>Claude did answer, but SINNOGRAM could not read the answer. It does not mean that the reply is wrong, and it does not mean that it is right.</div>
<div class="card"><div class="h">The reply ChatGPT wrote</div><div style="font-size:14.5px">Darasa la jioni ni saa 12 hadi saa 2, Jumatatu hadi Ijumaa.</div></div>
<div class="card"><div class="line"><span>Prices, course numbers, links</span><b style="color:var(--ok)">Checked by the app</b></div><div class="line"><span>Everything else</span><b style="color:var(--warn)">Not checked</b></div><div class="line"><span>Claude was asked</span><b>2 times</b></div><div class="line"><span>What came back from Claude</span><b style="color:var(--brand)">See it ›</b></div></div>
<div class="push">{btn("Ask Claude again", "Nothing is sent")}{btn("Discuss with ChatGPT", "Nothing is sent", "o")}{btn("Send it to Juma without a check", "", "o")}{btn("Send nothing and close", "", "q")}</div>""")

S6 = phone("Claude was asked again", "Juma Mfano", f"""<div class="s">One of these three comes back. Each says what it means.</div>
<div class="state g"><b>Claude has read it and agrees.</b><br>The reply still waits for your yes.</div>{btn("Send ChatGPT's reply to Juma", "Checked by Claude")}
<div class="state w"><b>Claude found a mistake.</b><br>You see both replies beside each other, as on screen 2.</div>{btn("See both replies and decide", "", "o")}
<div class="state w"><b>Still not readable.</b><br>The fault is between SINNOGRAM and Claude, not in the reply. The reply stays unchecked.</div>{btn("Discuss with ChatGPT", "Nothing is sent", "o")}{btn("Write my own reply", "", "o")}""")

S7 = phone("Mfano Tax Group", "A group. Not sent", f"""<div class="cust"><div class="s">Neema Mfano wrote in the group</div>Mkutano wa kesho ni saa ngapi?</div>
<div class="state w"><b>No reply has been written yet.</b><br>A group gets an answer only after your yes.</div>{btn("Write a reply and show it to me", "Nothing is sent")}
<div class="card"><div class="h">Then the words stand here</div><div style="font-size:14.5px">Mkutano wa kesho ni saa 4 asubuhi.</div><div class="s" style="margin-top:6px">ChatGPT wrote it. Claude checked it.</div></div>
<div class="push">{btn("Send these words to the whole group", "Everybody in the group sees them")}{btn("Discuss with the AI first", "Nothing is sent", "o")}{btn("Send nothing and close", "", "q")}</div>""")

S8 = phone("Example helper", "Work, not a customer", f"""<div class="card"><div class="s">Minutes, ERM-X01</div><div class="h">Take the example key out of the code</div><div class="line"><span class="s">Does it</span><b>Claude</b></div><div class="line"><span class="s">Checks it</span><b>ChatGPT</b></div></div>
<div class="card"><div class="h">What your yes means</div><div style="font-size:14.5px">Claude may start this work. Nothing is released and no message is sent.</div></div>
<div class="push">{btn("Yes, Claude may start this work")}{btn("Ask Claude a question first", "The work waits for the answer", "o")}{btn("No, do not do this work", "", "q")}</div>""")

ROWS = [("Approve &amp; send (kundi)", "Write a reply and show it to me, kisha Send these words to the whole group", "Leo AI inaandika jibu <b>baada</b> ya wewe kubonyeza, na linaondoka bila wewe kuliona. Kwenye mchoro unaliona kwanza."),
 ("Let AI answer now (mteja)", "Write a reply and show it to me", "Leo ni vilevile: jibu jipya linaandikwa na kuondoka."),
 ("Draft reply, kwa jibu lililozuiwa", "See both replies and decide", "Unaona jibu la kila AI na sababu yake."),
 ("Approve (kazi ya mradi)", "Yes, Claude may start this work", "Unakubali kazi ianze. Hakuna kinachotolewa."),
 ("Accept the work", "Yes, the work is done well", "Unakubali kazi iliyokamilika."),
 ("Reject", "No, do not do this work", "Kazi haifanyiki."),
 ("Resolve", "Send nothing and close", "Mteja hapati jibu; mazungumzo yanatoka kwenye orodha.")]
HTML = f"""<!doctype html><html lang="sw"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>SINNOGRAM Jadili na AI ver001</title>
<!-- File: SINNOGRAM_DISCUSS_WITH_AI_ver001.html. Purpose: drawing for Ismail's approval (SIN-A29). What it does: shows eight screens, light and dark; made-up people. Made by docs/design/src/discuss_with_ai_make.py. Created: 2026-12-30 -->
<style>{FONTS}{CSS}</style></head><body><main><div class="ver">{VER} · Mchoro, haujajengwa</div><h1>Jadili na AI kabla ya kuamua</h1>
<p class="lead">Kila kitufe kinasema hasa unachokubali. Unaona maneno ya mteja, jibu la kila AI na sababu yake, na unaweza kuwauliza kabla ya kuamua. Watu, bei na tarehe zote ni za mfano.</p>
<div class="sw" role="group" aria-label="Mwanga au giza"><button data-n="0" aria-pressed="true">Mwanga</button><button data-n="1" aria-pressed="false">Giza</button></div>
<div class="grid">
{item("1. Orodha ya majibu yaliyozuiwa", "Kila jibu linasema kwa nini halijaenda. Hakuna Approve hapa; unaingia kwanza kuona.", S1)}
{item("2. Majibu mawili, bega kwa bega", "Maneno ya mteja yako juu. Panapotofautiana pamewekwa alama. Kila kitufe kinataja jibu la nani linakwenda na mteja ataambiwa nini.", S2)}
{item("3. Jadili na AI husika", "Chagua Claude, ChatGPT au wote wawili, kisha bonyeza swali. <b>Jaribu hapa:</b> vitufe vya maswali vinafanya kazi, kwa majibu ya mfano. Mteja haoni chochote.", S3)}
{item("4. Kuangalia mara ya mwisho", "Unaona maneno yenyewe yatakayokwenda. Ndiyo yako ni ya ujumbe huu mmoja tu.", S4)}
{item("5. Jibu la mkaguzi halikusomeka", "Hii ndiyo maana ya “The reviewer's answer was not valid”: jibu halijakaguliwa. Si kwamba lina kosa. <b>Ask Claude again</b> inamuuliza tena.", S5)}
{item("6. Baada ya kumuuliza tena", "Matokeo ni moja kati ya matatu. Skrini halisi itaonyesha moja tu.", S6)}
{item("7. Jibu la kundi", "Leo kitufe Approve &amp; send kinaandika jibu na kulituma bila kukuonyesha. Hapa unaliona kwanza.", S7)}
{item("8. Approve ya kazi za miradi", "Neno Approve liko pia kwenye kengele, kwa kazi za AI. Hapa ndiyo yako inasema ni kazi ya nani inaanza.", S8)}
</div>
<div class="panel"><h2>Vitufe vya leo na vipya</h2><div class="tw"><table><tr><th>Leo</th><th>Kwenye mchoro</th><th>Unakubali nini</th></tr>{"".join(f"<tr><td>{a}</td><td><b>{b}</b></td><td>{c}</td></tr>" for a, b, c in ROWS)}</table></div></div>
<div class="panel"><h2>Unachotakiwa kuchagua</h2><ol>
<li><b>Skrini uliyoimaanisha:</b> ni ya majibu ya wateja (1 hadi 7), ya kazi za miradi (8), au zote? Napendekeza zote.</li>
<li><b>Kuuliza tena kwa yenyewe:</b> jibu la mkaguzi lisiposomeka, SINNOGRAM imuulize mara moja zaidi kabla ya kukusumbua? Napendekeza ndiyo.</li>
<li><b>Skrini 4, kuangalia mara ya mwisho:</b> ibaki, ingawa ni bonyezo moja zaidi? Napendekeza ibaki.</li>
<li><b>Kutuma bila kukaguliwa (skrini 5):</b> kitufe hicho kiwepo? Napendekeza kiwepo, kwa sababu wewe ndiye mwenye uamuzi.</li></ol></div>
<div class="panel"><h2>Mambo ya kujua</h2><ul>
<li>Kila swali kwa AI linatumia key yako ya AI, kama jibu la kawaida.</li>
<li>AI ikiulizwa sababu, inaeleza upya. Inaweza kukosea hata kwenye maelezo, ndiyo maana tarehe na bei zinaonyeshwa zilipotoka.</li>
<li>Mazungumzo haya hayageuki kuwa kanuni kwa AI. Kanuni unaziweka kwenye Train AI kama leo.</li></ul></div></main><script>
// Light and dark, and the made-up discussion of screen 3
const T={{c:["Claude","The timetable has 18 January for this course. ChatGPT took 11 January, which belongs to a different course.","On the timetable of the website, read today at 09:00.","Yes for the date and the price: both stand on the timetable. I cannot see whether places are left."],
g:["ChatGPT","I took the first date on the list and did not look at which course it was for. Claude is right.","On the same timetable, in the line above.","No. Please use 18 January."]}};
const Q=["Why?","Where did you read it?","Are you certain?"];let w="c";const box=document.getElementById("talk");
const add=(c,h,t)=>{{const d=document.createElement("div");d.className="m "+c;const s=document.createElement("div");s.className="s";s.textContent=h;d.append(s,t);box.append(d)}};
const ask=q=>{{box.textContent="";add("me","You",Q[q]);for(const k of w==="b"?["c","g"]:[w])add("",T[k][0],T[k][q+1])}};let last=0;ask(0);
document.querySelectorAll("[data-q]").forEach(b=>b.onclick=()=>ask(last=+b.dataset.q));
const press=(all,b)=>all.forEach(x=>x.setAttribute("aria-pressed",x===b));
const W=[...document.querySelectorAll("[data-w]")];W.forEach(b=>b.onclick=()=>{{w=b.dataset.w;press(W,b);ask(last)}});
const N=[...document.querySelectorAll("[data-n]")];N.forEach(b=>b.onclick=()=>{{document.documentElement.classList.toggle("night",b.dataset.n==="1");press(N,b)}});
</script></body></html>"""
OUT.write_text(HTML, encoding="utf-8")
if "--png" in sys.argv:
    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        b = p.chromium.launch(); pg = b.new_page(viewport={"width": 1600, "height": 900}, device_scale_factor=1.5); err = []
        pg.on("pageerror", lambda e: err.append(str(e))); pg.goto(OUT.as_uri())
        for n, name in ((0, "light"), (1, "dark")):
            pg.click(f"[data-n='{n}']"); pg.screenshot(path=str(OUT.with_name(OUT.stem + f"_{name}.png")), full_page=True)
        for width in (390, 360, 320):
            pg.set_viewport_size({"width": width, "height": 800}); print(width, "page width:", pg.evaluate("document.documentElement.scrollWidth"))
        pg.click("[data-w='b']"); pg.click("[data-q='2']"); print("answers of both:", pg.locator("#talk .m").count(), "errors:", err)
        b.close()
print(OUT)
