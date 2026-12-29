"""
File: sinnogram_tools_make.py
Purpose: puts the drawing of Tools, templates, links for everybody and the website tab into one HTML file.
What it does: takes the style of SINNONOTE_ver002.html, adds its own and the look of svt.ac.tz/tools.html, writes SINNOGRAM_TOOLS_ver001.html.
Run: python3 docs/design/src/sinnogram_tools_make.py
Created: 2026-12-29 (ver001)
"""
from pathlib import Path

here = Path(__file__).resolve().parent
style = (here.parent / "SINNONOTE_ver002.html").read_text().split("<style>")[1].split("</style>")[0]
more = """.hero{text-align:center;display:grid;justify-items:center;gap:8px;padding:18px 8px}.tile.big{width:72px;height:72px;border-radius:22px}.lnk{min-height:44px;color:#134A8E;text-align:center;text-decoration:underline}
.me{display:flex;align-items:center;gap:12px}.me span{flex:1;min-width:0}.me b,.me small{display:block}.me button{width:44px;height:44px;display:grid;place-items:center;color:#134A8E}.big2{font-size:17px;color:#134A8E;overflow-wrap:anywhere}.cut{overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.eye{display:flex;gap:6px;align-items:center}
.acts{display:flex;gap:8px}.acts button{flex:1;min-height:46px;border:1px solid #BBD2EE;border-radius:12px;background:#EAF2FD;color:#134A8E;font-weight:600;display:flex;align-items:center;justify-content:center;gap:6px}.acts .sv{background:#EAF7DA;border-color:#B5D597;color:#345C0B}.pg.ok{border-color:#B5D597}
.pre{display:flex;align-items:center;border:1.5px solid #8494A6;border-radius:14px;background:#fff;overflow:hidden}.pre span{padding:0 4px 0 14px;color:#46535F}.pre input{flex:1;min-width:0;min-height:50px;border:0;outline-offset:-3px;font-weight:600;background:none}.free{color:#345C0B;display:flex;gap:6px;align-items:center;margin-top:-6px}.ch .gr{padding:0;width:46px;display:grid;place-items:center;color:#134A8E}.bubble{background:#D9FDD3;border-radius:14px;padding:12px 14px;overflow-wrap:anywhere}.bubble u{color:#0B5CAD}
main textarea{min-height:0;flex:none}#ph.web{background:#0A1A33;color:#DCE6F5}.web main{padding:0;gap:0;display:block}.wt{display:flex;align-items:center;gap:10px;padding:14px 16px;border-bottom:1px solid #22385E}.wt i{width:34px;height:34px;border-radius:9px;background:#2EC4B6;color:#0A1A33;display:grid;place-items:center;font:700 16px P}.wt b{flex:1;color:#fff}.wt em{font-style:normal;color:#2EC4B6}.wt span{border:1px solid #2C4673;border-radius:10px;padding:6px 12px;font-weight:600;font-size:14px}
.wh{padding:22px 16px;background:linear-gradient(120deg,#0C1D3A,#142B50);border-bottom:1px solid #22385E}.wh small{color:#F2A93B;font-weight:700}.wh h1{color:#fff;margin:4px 0 6px;font-size:32px}.wn{display:flex;gap:8px;overflow:auto;padding:10px 16px;border-bottom:1px solid #22385E}.wn button{flex:none;min-height:44px;padding:0 15px;border:1px solid #2C4673;border-radius:22px;font-weight:600;font-size:14.5px}.wn .on{background:#2EC4B6;color:#0A1A33}
.wb{padding:18px 16px 30px;display:grid;gap:12px}.wb h2{color:#fff;margin:4px 0 0}.wb h3{color:#fff;margin:0;display:flex;gap:8px;align-items:center}.wk{display:flex;gap:12px;align-items:center}.wk i{width:54px;height:54px;border-radius:14px;background:#15294D;border:1px solid #2C4673;color:#2EC4B6;display:grid;place-items:center;font:700 18px P}.wk em{font-style:normal;color:#F2A93B;font-size:14px;font-weight:600}
.wc{background:#15294D;border:1px solid #22385E;border-radius:14px;padding:14px;display:flex;gap:12px;align-items:center;color:#2EC4B6}.wc div{flex:1;min-width:0}.wc b{color:#fff;display:block;overflow-wrap:anywhere}.wc small,.web p{color:#C2D0E6}.wc small{display:block}.wc button{width:44px;height:44px;display:grid;place-items:center;color:#2EC4B6}.wg,.wo{min-height:50px;border-radius:14px;font-weight:700;display:flex;align-items:center;justify-content:center;gap:8px;background:#2EC4B6;color:#0A1A33}.wo{background:none;border:1.5px solid #2EC4B6;color:#2EC4B6}.wl{border:1px dashed #3B5C93;border-radius:14px;padding:14px;display:grid;gap:10px}.wm{display:flex;justify-content:space-between;align-items:center}.wm button{min-height:44px;color:#2EC4B6;font-weight:600}"""
opts = [("tools", "1 Tools today"), ("sign", "2 Sign in"), ("links", "3 Your links"), ("short", "4 Shorten a link"), ("done", "5 Saved and Share"), ("tpl", "6 Templates"), ("web", "7 Website tab"), ("mine", "8 Website, signed in")]
sel = "".join(f'<option value="{k}">{w}</option>' for k, w in opts) + '<option value="edit" hidden>Template</option>'
js = (here / "sinnogram_tools_ver001.js").read_text()
page = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>SINNOGRAM tools</title>
<!-- SINNOGRAM_TOOLS_ver001.html. Purpose: drawing for Ismail's approval, made by docs/design/src/sinnogram_tools_make.py. Created: 2026-12-29 -->
<style>{style}{more}</style></head><body><div id="bar"><span>PENDEKEZO, toleo la 1, 29 Des 2026. Haijajengwa.</span><select id="pick" aria-label="Screen">{sel}</select></div><div id="ph"></div><div id="to" role="status" hidden></div><script>{js}</script></body></html>"""
out = here.parent / "SINNOGRAM_TOOLS_ver001.html"
out.write_text(page)
print(out, len(page) // 1024, "KB")
