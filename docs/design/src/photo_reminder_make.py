#!/usr/bin/env python3
# File: photo_reminder_make.py
# Purpose: Makes the drawing SINNOGRAM_PHOTO_REMINDER_ver004.html (SIN-A28) for Ismail's approval.
# What it does: Writes one self-contained page with five phone screens (reminder, unlock, reading, settings, schedule), each with a
#               title and an explanation; the version stands on every screen. With --png it also takes the picture.
# Created: 2026-12-30 (SIN-A28)
# Changed: 2026-12-30 (ver004): a deep sound while the phone is open, and two buttons to hear both sounds (owner, by voice, 08:05).
# Changed: 2026-12-30 (ver003): also when a photo arrives (owner, by voice, 08:02).
# Changed: 2026-12-30 (ver002): every 1 hour, and a screen to change the schedule (owner, by voice, 07:58). ver001 stays beside it.
import base64, pathlib, sys
ROOT = pathlib.Path(__file__).resolve().parents[3]
OUT = ROOT / "docs/design/SINNOGRAM_PHOTO_REMINDER_ver004.html"
VER = "SIN-A28 · ver004 · 30 Des 2026"

def fonts():
    css = ""
    for f in sorted((ROOT / "app/src/main/res/font").glob("*jakarta*.ttf")):
        w = 800 if "extra" in f.name else 700 if "bold" in f.name and "semi" not in f.name else 600 if "semi" in f.name else 400
        css += f"@font-face{{font-family:P;font-weight:{w};src:url(data:font/ttf;base64,{base64.b64encode(f.read_bytes()).decode()})}}"
    return css

CSS = """
*{box-sizing:border-box}body{margin:0;background:#EEF2F7;color:#0F1923;font:16px/1.5 P,system-ui,sans-serif}
main{max-width:1240px;margin:0 auto;padding:28px 16px 48px}h1{font-size:28px;line-height:1.2;margin:0 0 6px}
h2{font-size:19px;line-height:1.3;margin:0 0 6px}.ver{color:#1558A8;font-weight:700;font-size:14px}.lead{max-width:70ch;margin:10px 0 24px}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(272px,1fr));gap:28px 22px}
.phone{background:#FAF9F6;border:8px solid #17212E;border-radius:34px;height:700px;overflow:hidden;position:relative;margin-bottom:14px;max-width:320px}
.tag{position:absolute;bottom:7px;left:0;right:0;text-align:center;font-size:11px;font-weight:700;color:#536070}
.dark .tag{color:#C9D5E2}.dark{background:#122036;color:#fff}.pad{padding:14px}
.bar{background:#1C3557;color:#fff;padding:14px;font-weight:700}.card{background:#fff;color:#0F1923;border:1px solid #E6ECF3;border-radius:16px;padding:12px;margin-bottom:10px}
.s{font-size:13px;color:#536070;line-height:1.4}.b{font-weight:700}.btn{display:block;text-align:center;border-radius:12px;padding:11px;font-weight:700;font-size:14px;background:#1558A8;color:#fff}
.btn.o{background:#fff;color:#1558A8;border:1px solid #1558A8}.two{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:10px}
.row{display:flex;justify-content:space-between;align-items:center;gap:10px;padding:7px 0}.row+.row{border-top:1px solid #E6ECF3}
.sw{width:42px;height:24px;border-radius:12px;background:#3F7D12;position:relative;flex:none}.sw:after{content:"";position:absolute;right:3px;top:3px;width:18px;height:18px;border-radius:9px;background:#fff}
.val{font-weight:700;color:#1558A8;font-size:14px;text-align:right}.wa{background:#E9E2D8;height:100%}.wh{background:#0B6B5C;color:#fff;padding:12px 14px;font-weight:700}
.bub{background:#fff;border-radius:12px;padding:8px;width:76%;margin:14px}.pic{height:170px;border-radius:8px;background:#C9D3DE;display:grid;place-items:center;font-weight:700;color:#2B3A4C;font-size:14px}
.over{position:absolute;left:8px;right:8px;bottom:28px;background:#1C3557;color:#fff;border-radius:18px;padding:12px}.over .s{color:#D9E3EE}
.clock{text-align:center;padding:42px 0 26px;font-size:54px;font-weight:700;line-height:1}.clock div{font-size:14px;font-weight:400;margin-top:8px}
.panel{background:#fff;border:1px solid #D5DEE8;border-radius:16px;padding:18px;margin-top:26px}.snd{display:flex;flex-wrap:wrap;gap:10px;margin-top:12px}.snd button{font:700 15px P,system-ui,sans-serif;min-height:48px;padding:10px 18px;border:0;border-radius:12px;background:#1558A8;color:#fff;cursor:pointer}.snd button:focus-visible{outline:3px solid #80CE28;outline-offset:2px}.panel ul{margin:6px 0 0;padding-left:20px}.panel li{margin:6px 0;max-width:80ch}
"""
def phone(inner, cls=""): return f'<div class="phone {cls}">{inner}<div class="tag">{VER}</div></div>'
def item(title, text, ph): return f"<section>{ph}<h2>{title}</h2><div>{text}</div></section>"

S1 = phone("""<div class="pad"><div class="clock">10:00<div>Jumatano 30 Desemba</div></div>
<div class="card"><div class="b">3 customer photos are waiting</div><div class="s">Please unlock the phone so that SINNOGRAM can read them.</div>
<div class="two"><span class="btn">Unlock</span><span class="btn o">Later</span></div></div>
<div class="card"><div class="b" style="font-size:14px">🔔 Beep, then the voice says:</div><div class="s">“Kuna picha tatu za wateja zinasubiri. Tafadhali fungua simu.”</div></div></div>""", "dark")
S2 = phone("""<div class="bar">Home screen</div><div class="pad"><div class="s">Whatever you opened stays here.</div></div>
<div class="over"><div class="b">Reading 3 photos in 5 seconds</div><div class="s">WhatsApp will open for about half a minute, then you come back here.</div>
<div class="two"><span class="btn" style="background:#80CE28;color:#13290A">Start now</span><span class="btn o">Not now</span></div></div>""")
S3 = phone("""<div class="wa"><div class="wh">Mteja wa mfano</div><div class="bub"><div class="pic">Photo opened and saved</div><div class="s" style="margin-top:6px">Naomba msaada wa hii barua</div></div></div>
<div class="over"><div class="b">Reading photo 1 of 3</div><div class="s">Touch the screen or press Stop and SINNOGRAM leaves WhatsApp to you.</div><div class="two" style="grid-template-columns:1fr"><span class="btn o">Stop</span></div></div>""")
S4 = phone("""<div class="bar">Photo reminder</div><div class="pad">
<div class="card"><div class="row"><span class="b">Remind me to unlock</span><span class="sw"></span></div><div class="s">Only when a photo is waiting. No photo, no sound.</div></div>
<div class="card"><div class="b">When</div><div class="row"><span>When a photo arrives</span><span class="sw"></span></div><div class="row"><span>Schedule</span><span class="val">Every 1 hour ›</span></div><div class="row"><span>Extra repeat</span><span class="val">Off</span></div></div>
<div class="card"><div class="b">Sound</div><div class="row"><span>Phone locked</span><span class="val">Beep and voice</span></div><div class="row"><span>Phone open</span><span class="val">Deep sound</span></div><div class="row"><span>Voice</span><span class="val">Kiswahili</span></div><div class="row"><span>Phone on silent</span><span class="val">Stay silent</span></div></div>
<span class="btn o">Try the sounds</span></div>""")

S5 = phone("""<div class="bar">Change the schedule</div><div class="pad">
<div class="card"><div class="b">Every</div><div class="two"><span class="btn o">30 min</span><span class="btn">✓ 1 hour</span><span class="btn o">2 hours</span><span class="btn o">3 hours</span></div></div>
<div class="card"><div class="b">Or at times I choose</div><div class="s">Add as many times as you want.</div><div class="two" style="grid-template-columns:1fr"><span class="btn o">+ Add a time</span></div></div>
<div class="card"><div class="row"><span>From</span><span class="val">07:00</span></div><div class="row"><span>Until</span><span class="val">22:00</span></div></div>
<span class="btn">Save</span></div>""")

HTML = f"""<!doctype html><html lang="sw"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>SINNOGRAM Photo reminder ver004</title>
<!-- File: SINNOGRAM_PHOTO_REMINDER_ver004.html. Purpose: drawing for Ismail's approval (SIN-A28). What it does: shows five screens. Made by docs/design/src/photo_reminder_make.py. Created: 2026-12-30 -->
<style>{fonts()}{CSS}</style></head><body><main><div class="ver">{VER} · Mchoro, haujajengwa</div><h1>Kikumbusho cha kufungua simu, ili AI isome picha za wateja</h1>
<p class="lead">Picha ambayo WhatsApp haijaihifadhi inaingia kwenye foleni. Picha ikiingia, na kila baada ya saa moja hadi isomwe, simu inalia na sauti inakukumbusha. Ukifungua simu, SINNOGRAM inasoma picha zote za foleni kwa mara moja.</p>
<div class="grid">
{item("1. Kikumbusho, simu ikiwa imefungwa", "Mlio, kisha sauti. Skrini inataja idadi tu; haionyeshi jina wala ujumbe wa mteja. <b>Later</b> inanyamazisha hadi muda unaofuata.", S1)}
{item("2. Umefungua simu", "Sekunde tano za kukataa, ili isikukatize ghafla. Picha ikiingia simu ikiwa tayari wazi, unasikia <b>mlio mzito</b> bila sauti ya maneno, kisha unaona ujumbe huu. <b>Not now</b> inaacha picha kwenye foleni.", S2)}
{item("3. Inasoma picha", "Inafungua chat, inagusa picha ipakuliwe na inaisoma. Screenshot inatumika picha isipohifadhiwa. Inaenda kwa AI, kisha screenshot inafutwa.", S3)}
{item("4. Mipangilio", "Simu inalia picha inapoingia, kisha kila baada ya saa moja hadi isomwe. Picha zikiingia pamoja ndani ya dakika mbili, mlio ni mmoja. Gusa <b>Schedule</b> kubadilisha. <b>Extra repeat</b> ni mlio wa ziada kati ya saa; umezimwa, na unaweza kuuwasha.", S4)}
{item("5. Kubadilisha ratiba", "Chagua kila baada ya muda gani, au weka saa zako mwenyewe. <b>From</b> na <b>Until</b> ni mwanzo na mwisho wa siku; saa zilizoonyeshwa ni pendekezo.", S5)}
</div>
<div class="panel"><h2>Sikiliza milio miwili</h2><div>Bonyeza ulinganishe. Sauti ya maneno haimo hapa; itatoka kwenye simu yako.</div>
<div class="snd"><button onclick="play(0)">▶ Simu imefungwa: beep</button><button onclick="play(1)">▶ Simu iko wazi: mlio mzito</button></div></div>
<div class="panel"><h2>Mambo ya kujua kabla ya kukubali</h2><ul>
<li><b>Tiki za bluu:</b> SINNOGRAM ikifungua chat, mteja ataona ujumbe wake umesomwa, kama umewasha tiki hizo WhatsApp.</li>
<li><b>PIN au alama ya kidole:</b> Android hairuhusu app kufungua simu. Lazima ufungue wewe.</li>
<li><b>Usiku:</b> hakuna mlio ndani ya Quiet hours na Sleep ulizoweka tayari.</li>
<li><b>Sauti ya Kiswahili:</b> inategemea simu yako. Isipokuwepo, sauti itasema Kiingereza: “Please unlock the phone”.</li>
<li><b>View once:</b> picha hizo hazisomwi, kwa sababu WhatsApp imezizuia.</li>
<li><b>Auto-download:</b> ukiiwasha, picha nyingi zitasomwa bila kikumbusho hiki.</li></ul></div></main><script>
// Plays the two proposed sounds: 0 = two short high beeps (locked), 1 = one long deep tone (open)
let ac;function play(k){{ac=ac||new (window.AudioContext||window.webkitAudioContext)();ac.resume();
const notes=k?[[196,0,.9,.5],[392,0,.7,.22],[588,0,.45,.1]]:[[1175,0,.14,.35],[1175,.24,.14,.35]];
for(const [f,at,len,vol] of notes){{const o=ac.createOscillator(),g=ac.createGain(),t=ac.currentTime+.03+at;o.frequency.value=f;
g.gain.setValueAtTime(0,t);g.gain.linearRampToValueAtTime(vol,t+.015);g.gain.exponentialRampToValueAtTime(.001,t+len);o.connect(g).connect(ac.destination);o.start(t);o.stop(t+len+.05)}}}}
</script></body></html>"""
OUT.write_text(HTML, encoding="utf-8")
if "--png" in sys.argv:
    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        b = p.chromium.launch(); pg = b.new_page(viewport={"width": 1280, "height": 900}, device_scale_factor=2)
        pg.goto(OUT.as_uri()); pg.screenshot(path=str(OUT.with_suffix(".png")), full_page=True)
        pg.set_viewport_size({"width": 390, "height": 800}); print("phone overflow:", pg.evaluate("document.documentElement.scrollWidth"))
        b.close()
print(OUT)
