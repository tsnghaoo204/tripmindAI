import pathlib
import re

print("=== CHECK FRONTEND BUTTONS & LABELS ===")
for p in pathlib.Path("frontend/src").rglob("*.tsx"):
    txt = p.read_text(encoding="utf-8")
    for m in re.finditer(r'<Button[^>]*>(.*?)</Button>', txt, re.DOTALL):
        c = re.sub(r'<[^>]+>', '', m.group(1)).strip()
        if c and len(c) < 40 and any(w in c for w in ["AI", "Tạo", "Thêm", "Đăng", "Áp dụng", "Lưu", "Phân tích"]):
            print(f"{p.name}: {c}")

print("\n=== CHECK BACKEND CONTROLLER METHODS ===")
for p in pathlib.Path("backend/src/main/java").rglob("*Controller.java"):
    txt = p.read_text(encoding="utf-8")
    endpoints = re.findall(r'@(GetMapping|PostMapping|PutMapping|DeleteMapping)[^\n]*\n\s*public\s+[^\s]+\s+([a-zA-Z0-9_]+)\s*\(', txt)
    print(f"\n{p.name}:")
    for verb, method in endpoints:
        print(f"  - {verb}: {method}()")
