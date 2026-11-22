"""
Utility to render PlantUML (.puml) files to PNG using plantuml.com server.
"""
import sys
import os
import zlib
import urllib.request

def encode6bit(b):
    if b < 10:
        return chr(48 + b)
    b -= 10
    if b < 26:
        return chr(65 + b)
    b -= 26
    if b < 26:
        return chr(97 + b)
    b -= 26
    if b == 0:
        return '-'
    if b == 1:
        return '_'
    return '?'

def append3bytes(b1, b2, b3):
    c1 = b1 >> 2
    c2 = ((b1 & 0x3) << 4) | (b2 >> 4)
    c3 = ((b2 & 0xF) << 2) | (b3 >> 6)
    c4 = b3 & 0x3F
    return encode6bit(c1 & 0x3F) + encode6bit(c2 & 0x3F) + encode6bit(c3 & 0x3F) + encode6bit(c4 & 0x3F)

def plantuml_encode(text):
    zlibbed = zlib.compress(text.encode('utf-8'))[2:-4]
    res = ''
    i = 0
    while i < len(zlibbed):
        b1 = zlibbed[i]
        b2 = zlibbed[i+1] if i+1 < len(zlibbed) else 0
        b3 = zlibbed[i+2] if i+2 < len(zlibbed) else 0
        res += append3bytes(b1, b2, b3)
        i += 3
    return res

def render_puml(puml_path, output_png_path):
    with open(puml_path, 'r', encoding='utf-8') as f:
        content = f.read()
    encoded = plantuml_encode(content)
    url = f"https://www.plantuml.com/plantuml/png/{encoded}"
    req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)'})
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            data = resp.read()
            os.makedirs(os.path.dirname(os.path.abspath(output_png_path)), exist_ok=True)
            with open(output_png_path, 'wb') as out_f:
                out_f.write(data)
            print(f"[OK] Rendered {puml_path} -> {output_png_path} ({len(data)} bytes)")
            return True
    except Exception as e:
        print(f"[ERROR] Failed to render {puml_path}: {e}")
        return False

if __name__ == '__main__':
    if len(sys.argv) < 3:
        print("Usage: python render_plantuml.py <file.puml> <output.png>")
        sys.exit(1)
    success = render_puml(sys.argv[1], sys.argv[2])
    sys.exit(0 if success else 1)

