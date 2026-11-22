import pathlib
import re

for ch in sorted(pathlib.Path("thesis-output/chapters").glob("*.md")):
    txt = ch.read_text(encoding="utf-8")
    parens = re.findall(r'\([^)\n]{3,60}\)', txt)
    print(f"\n=== {ch.name} (Total parens: {len(parens)}) ===")
    clean_p = [p for p in parens if not p.startswith("(@") and not p.startswith("(:") and not p.startswith("(`") and not p.startswith('(VD')]
    for p in clean_p[:15]:
        print("  *", p)
