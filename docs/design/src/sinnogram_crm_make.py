"""
File: sinnogram_crm_make.py
Purpose: puts the drawing of Customers (CRM) into one HTML file and takes its picture.
What it does: takes the look of SINNONOTE_ver002.html (the app's own fonts and colours), adds its own style, writes SINNOGRAM_CRM_ver001.html;
              with --png it also writes the picture of the eight main screens (needs playwright).
Run: python3 docs/design/src/sinnogram_crm_make.py [--png]
Created: 2026-12-29 (ver001)
"""
import sys
from pathlib import Path

here = Path(__file__).resolve().parent
style = (here.parent / "SINNONOTE_ver002.html").read_text().split("<style>")[1].split("</style>")[0]
more = """header{padding:8px 10px 8px 18px}header>div{flex:1;min-width:0}header b,header small{display:block;line-height:1.25}header small{color:#D9E3EE;font-size:14px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}header button{margin:0;flex:none}header>button:first-child{margin-left:-12px}.lang{border:1px solid #6F8BB0;border-radius:12px;font-weight:700;font-size:14px}
.pt{margin:8px 2px -4px}.pt p{color:#46535F;font-size:14.5px}.st{font-style:normal;flex:none}.s0{background:#EDF1F7;color:#46535F;border-color:#C3CEDB}
.fo{display:flex;align-items:center;gap:10px;padding:10px 0;border-bottom:1px solid #E8EDF4}.fo:last-child{border:0}.fo>button:first-child{flex:1;min-width:0}.fo b,.fo small{display:block;line-height:1.4}.late,.now,.pg small{display:flex!important;gap:5px;align-items:center;flex-wrap:wrap}.late{color:#A32A1E}.now{color:#7A4A00}.go{min-width:62px;min-height:52px;border-radius:14px;background:#1557A8;color:#fff;display:grid;justify-items:center;align-content:center;font-size:13px;font-weight:600}
.fnd input{border:0;outline-offset:6px;background:none;flex:1;min-width:0;min-height:44px;color:#0F1923}.sq{flex:0 0 56px!important}.three{display:flex;gap:8px}.three button,.acts button{flex:1;min-height:52px;border:1px solid #BBD2EE;border-radius:14px;background:#EAF2FD;color:#134A8E;font-weight:600;display:flex;align-items:center;justify-content:center;gap:7px}.acts{display:flex;gap:8px}.lt{border-color:#E0A39C}.pg .btn{width:100%}
main textarea{min-height:0}.bub{background:#F1F4F8;max-width:92%}.tabs{display:flex;background:#EDF1F7;border-radius:14px;padding:4px;gap:2px}.tabs button{flex:1;min-height:50px;line-height:1.25;border-radius:11px;text-align:center;font-size:13.5px;font-weight:600;color:#46535F;padding:0 2px}.tabs [aria-pressed=true]{background:#1557A8;color:#fff}.cnt{display:flex;gap:8px}.cnt div{flex:1;background:#fff;border:1px solid #D5DEEA;border-radius:16px;padding:10px;text-align:center}.cnt b{display:block;font-size:24px;line-height:1.2}.red{color:#A32A1E}.red b{color:#A32A1E}.red .tile{background:#FDECEA;color:#A32A1E;border-color:#E0A39C}.nb{font-weight:400!important}.row:disabled{opacity:.6}
.br{display:grid;grid-template-columns:128px 1fr 22px;gap:10px;align-items:center;font-size:14.5px}.br i{height:12px;border-radius:6px;background:#EDF1F7;overflow:hidden}.br u{display:block;height:100%;background:#1557A8;border-radius:6px}.br b{text-align:right}
.sw{width:52px;height:30px;border-radius:15px;background:#8494A6;position:relative;flex:none}.sw:after{content:"";position:absolute;left:3px;top:3px;width:24px;height:24px;border-radius:50%;background:#fff}[aria-checked=true] .sw{background:#1557A8}[aria-checked=true] .sw:after{left:25px}nav button{font-size:12.5px}"""
js = (here / "sinnogram_crm_ver001.js").read_text()
page = f"""<!doctype html><html lang="sw"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>SINNOGRAM Wateja (CRM)</title><meta name="claude:search" content="A clickable drawing of a WhatsApp CRM for a phone, in Kiswahili and English: who to follow up today, stages, one page for each customer, planning a step, writing a message, adding people, the week in numbers and settings. A proposal with made-up people; nothing is saved or sent.">
<!-- SINNOGRAM_CRM_ver001.html. Purpose: drawing for Ismail's approval, made by docs/design/src/sinnogram_crm_make.py. Created: 2026-12-29 -->
<style>{style}{more}</style></head><body><div id="bar"><span id="ver"></span><select id="pick" aria-label="Screen"></select></div><div id="ph"></div><div id="to" role="status" hidden></div><script>{js}</script></body></html>"""
out = here.parent / "SINNOGRAM_CRM_ver001.html"
out.write_text(page)
print(out, len(page) // 1024, "KB")

if "--png" in sys.argv:
    from io import BytesIO
    from PIL import Image
    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        b = p.chromium.launch(); g = b.new_page(viewport={"width": 390, "height": 860}, device_scale_factor=2); g.goto(out.as_uri())
        shots = []
        for v in ("front", "card", "plan", "write", "add", "week", "set", "same"):
            g.select_option("#pick", v); g.wait_for_timeout(150); shots.append(Image.open(BytesIO(g.screenshot())).convert("RGB"))
        b.close()
    w, h = shots[0].size; sheet = Image.new("RGB", (w * 4 + 100, h * 2 + 60), "#9AA9BC")
    for k, s in enumerate(shots): sheet.paste(s, (20 + (k % 4) * (w + 20), 20 + (k // 4) * (h + 20)))
    sheet.save(out.with_suffix(".png"), optimize=True)
