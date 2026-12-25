#!/usr/bin/env python3
"""Static regression invariants for app-only appearance and all declared activities."""
from pathlib import Path
import re
root=Path(__file__).resolve().parent.parent
src=root/'app/src/main/java/tz/sinnovate/messenger'
look=(src/'ui/Look.kt').read_text()
activity=(src/'ui/LookActivity.kt').read_text()
settings=(src/'settings/SettingsActivity.kt').read_text()
manifest=(root/'app/src/main/AndroidManifest.xml').read_text()
assert 'Build.VERSION.SDK_INT < 31 && ctx is Activity' in look
assert 'ctx.recreate()' in look and 'createConfigurationContext(override)' in look
assert 'setApplicationNightMode' in look and '.setNightMode(' not in look
assert 'Look.canChoose()' not in settings
for mode in ('MODE_LIGHT', 'MODE_DARK', 'MODE_DEVICE'):
    assert mode in settings and mode in look
assert 'appliedMode != Prefs(this).lookMode' in activity
classes={m.group(1):m.group(2) for p in src.rglob('*.kt') for m in re.finditer(r'class\s+(\w+Activity)\s*:\s*(\w+)\(',p.read_text())}
for name in re.findall(r'<activity\b[^>]*android:name="\.([^"]+)"',manifest):
    assert classes.get(name) == 'LookActivity', (name,classes.get(name))
print('PASS: app-only selection, saved themes and manifest activity coverage')
