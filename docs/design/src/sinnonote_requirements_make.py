"""
File: sinnonote_requirements_make.py
Purpose: puts the drawing of the requirements part of SINNONOTE into one HTML file, in the look of SINNONOTE_ver002.
What it does: takes the style (font and colours) from SINNONOTE_ver002.html, adds its own, and writes SINNONOTE_REQUIREMENTS_ver003.html.
Run: python3 docs/design/src/sinnonote_requirements_make.py
Created: 2026-12-29 (ver003)
"""
from pathlib import Path

here = Path(__file__).resolve().parent
old = (here.parent / "SINNONOTE_ver002.html").read_text()
style = old.split("<style>")[1].split("</style>")[0]
more = """.sum{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}.sum div{background:#fff;border:1px solid #D5DEEA;border-radius:16px;padding:10px;text-align:center}.sum b{display:block;font-size:24px;line-height:1.2}.sum .w{background:#FFF1D6;border-color:#E6C585}.sum .d{background:#EAF7DA;border-color:#B5D597}
.th{width:58px;height:58px;border-radius:12px;border:1px solid #D5DEEA;background:#F2F5F9 center/cover;flex:none}.th.tx{display:grid;place-items:center;font:700 18px P;color:#46535F}.row .no{color:#134A8E;font-weight:700;font-size:13px}.row b{font-size:15px}
.q{font:600 13px P;border-radius:9px;padding:4px 8px;display:flex;align-items:center;gap:4px;white-space:nowrap;background:#FFF1D6;color:#7A4A00;border:1px solid #E6C585}.q1{background:#EAF2FD;color:#134A8E;border-color:#BBD2EE}.q2{background:#EAF7DA;color:#345C0B;border-color:#B5D597}
.cv{position:relative;border-radius:16px;overflow:hidden;border:1px solid #A9BCD2;line-height:0}.cv img{width:100%;display:block}.cv canvas{position:absolute;inset:0;width:100%;height:100%;touch-action:none}.mk{position:absolute;transform:translate(-50%,-50%);width:34px;height:34px;border-radius:50%;background:#D6263B;color:#fff;border:3px solid #fff;display:grid;place-items:center;font:700 16px/1 P;pointer-events:none;box-shadow:0 2px 6px rgba(0,0,0,.3)}.mk.s{position:static;transform:none;flex:none}
.tl button[aria-pressed=true]{background:#1557A8;color:#fff;border-color:#1557A8}.tl strong{font:700 17px/22px P}.ln{display:flex;gap:6px;align-items:center}.ln textarea{min-height:56px;flex:1;padding:8px 10px;font-size:15px}.ln button{width:44px;height:44px;display:grid;place-items:center;color:#134A8E;flex:none}
.drop{display:grid;justify-items:center;gap:4px;padding:34px 12px;border:2px dashed #1557A8;border-radius:18px;background:#EAF2FD;color:#134A8E;width:100%}.two{display:grid;grid-template-columns:1fr 1fr;gap:8px}.kv2{display:grid;grid-template-columns:auto 1fr;gap:12px;border-top:1px solid #E8EDF4;padding-top:10px}.kv2 b{color:#134A8E}.sc{overflow:auto;background:#fff;border:1px solid #D5DEEA;border-radius:14px}table{border-collapse:collapse;font-size:13.5px;width:100%}td,th{border-bottom:1px solid #E8EDF4;padding:9px 8px;text-align:left;vertical-align:top}th{background:#EAF2FD}td:first-child,td:last-child{white-space:nowrap;font-weight:600}.pg p{font-size:15px}
footer{position:relative}main:has(+footer){padding-bottom:20px}"""
js = (here / "sinnonote_requirements_ver003.js").read_text()
page = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>SINNONOTE requirements</title>
<!-- SINNONOTE_REQUIREMENTS_ver003.html. Purpose: drawing for Ismail's approval, made by docs/design/src/sinnonote_requirements_make.py. Created: 2026-12-29 -->
<style>{style}{more}</style></head><body><div id="bar"><span>PENDEKEZO, toleo la 3, 29 Des 2026. Haijajengwa.</span><select id="pick" aria-label="Screen"><option value="list">1 The list</option><option value="add">2 New requirement</option><option value="one">3 Follow one</option><option value="sheet">4 What Claude reads</option></select></div><div id="ph"></div><div id="to" role="status" hidden></div><script>{js}</script></body></html>"""
out = here.parent / "SINNONOTE_REQUIREMENTS_ver003.html"
out.write_text(page)
print(out, len(page) // 1024, "KB")
