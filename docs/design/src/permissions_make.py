"""
File: permissions_make.py
Purpose: puts the drawing of the part Permissions / Ruhusa into one HTML file.
What it does: takes the style of SINNONOTE_ver002.html, the words of permissions_words.json and permissions_ver001.js, writes SINNOGRAM_PERMISSIONS_ver001.html.
Run: python3 docs/design/src/permissions_make.py
Created: 2026-12-29 (ver001)
"""
import json
from pathlib import Path

here = Path(__file__).resolve().parent
style = (here.parent / "SINNONOTE_ver002.html").read_text().split("<style>")[1].split("</style>")[0]
more = """#bar button{min-height:44px;min-width:52px;border:1px solid #6F8296;border-radius:12px;text-align:center;font-weight:700}#bar select{max-width:150px}
.lang{display:flex;border:1px solid rgba(255,255,255,.4);border-radius:12px;overflow:hidden;font-size:14px;margin-left:auto;flex:none}.lang button{min-width:44px;min-height:44px;width:auto;margin:0;text-align:center;font-weight:700}.lang .on{background:#F3E7D3;color:#1C3557}
header b{flex:1}.pr{display:flex;gap:12px;align-items:flex-start;padding:11px 0;border-bottom:1px solid #E8EDF4}.pr:last-child{border:0}.pr>span{flex:1;min-width:0}.pr b,.pr small{display:block}.pr small{line-height:1.35}.pr>.tile{width:38px;height:38px;flex:none}.hero{text-align:center;display:grid;justify-items:center;gap:8px;padding:18px 8px}.tile.big{width:72px;height:72px;border-radius:22px}
.pr button.go{align-self:center;min-height:44px;padding:0 14px;border-radius:12px;background:#1557A8;color:#fff;font-weight:600;white-space:nowrap}.pr .ok{align-self:center;color:#345C0B;font-weight:600;font-size:14px;display:flex;gap:5px;align-items:center;min-height:44px}.pr .no{color:#8A2B12;font-weight:600;font-size:14px}
.big{font-size:22px;font-weight:700;line-height:1.25}.barp{height:8px;border-radius:4px;background:#DCE5F0;overflow:hidden}.barp i{display:block;height:100%;background:#3F7D12}
ol{margin:0;padding:0;list-style:none;display:grid;gap:10px}ol li{display:flex;gap:10px}ol i{flex:none;width:28px;height:28px;border-radius:50%;background:#1557A8;color:#fff;font:700 14px/28px P;text-align:center}
.warn{background:#FFF1D6;border:1px solid #E6C585;border-radius:14px;padding:12px 14px;display:grid;gap:10px;color:#5E3A00}.mini{background:#F1F3F6;border:1px solid #CBD5E0;border-radius:14px;padding:10px 12px;display:grid;gap:8px;font-size:14px}.mini div{display:flex;align-items:center;gap:8px;background:#fff;border-radius:10px;padding:8px 10px}.mini div b{flex:1;font-weight:600}
.ring{outline:3px solid #D9480F;outline-offset:3px;border-radius:12px}.sw{width:42px;height:24px;border-radius:12px;background:#B8C2CE;position:relative;flex:none;display:inline-block}.sw:after{content:"";position:absolute;left:3px;top:3px;width:18px;height:18px;border-radius:50%;background:#fff}.sw.y{background:#1A73E8}.sw.y:after{left:21px}
#ph.an{background:#F1F3F6}.an header{background:#F1F3F6;color:#202124}.an main{gap:10px}.an .it{background:#fff;border-radius:16px;min-height:60px;padding:10px 16px;display:flex;align-items:center;gap:12px;width:100%}.an .it span{flex:1}.an .it small{display:block}.an .tagx{font-size:12.5px;color:#46535F;padding:0 18px}.dlg{background:#fff;border-radius:24px;padding:22px;display:grid;gap:12px;width:calc(100% - 36px);margin:auto}.dlg button{min-height:46px;border-radius:23px;background:#DCE9FB;text-align:center;font-weight:600;color:#174EA6}.ov.mid{align-items:center}.pop{position:absolute;right:12px;top:58px;background:#fff;border-radius:14px;box-shadow:0 8px 26px rgba(0,0,0,.25);z-index:4;padding:6px}.pop button{min-height:48px;padding:0 18px;display:block}
.btn[disabled]{opacity:.5}@media(prefers-reduced-motion:no-preference){.an .ring{animation:r 1.2s infinite alternate}@keyframes r{to{outline-offset:6px}}}"""
opts = [("ask", "1 One question"), ("step", "2 A step"), ("done", "3 The end"), ("list", "4 Settings"), ("group", "5 Group info")]
sel = "".join(f'<option value="{k}">{w}</option>' for k, w in opts)
words = json.dumps(json.loads((here / "permissions_words.json").read_text()), ensure_ascii=False)
js = (here / "permissions_ver001.js").read_text()
page = f"""<!doctype html><html lang="sw"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>SINNOGRAM Ruhusa ver001</title>
<!-- SINNOGRAM_PERMISSIONS_ver001.html. Purpose: drawing for Ismail's approval, made by docs/design/src/permissions_make.py. Created: 2026-12-29 -->
<style>{style}{more}</style></head><body><div id="bar"><span id="ver"></span><select id="pick" aria-label="Screen">{sel}</select></div><div id="ph"></div><script>const W={words};
{js}</script></body></html>"""
out = here.parent / "SINNOGRAM_PERMISSIONS_ver001.html"
out.write_text(page)
print(out, len(page) // 1024, "KB")
