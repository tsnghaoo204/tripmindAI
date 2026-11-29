"""Render 18 PlantUML diagrams (ACT, SEQ, CLS for 6 modules) and slice tall ones cleanly along horizontal gaps."""
import math
from pathlib import Path
from PIL import Image
from render_plantuml import render_puml

ROOT = Path(__file__).resolve().parent.parent
PUML_DIR = ROOT / "diagrams" / "plantuml"
EXPORT_DIR = ROOT / "diagrams" / "export"

MODULES = [
    "001-xac-thuc",
    "002-chuyen-di-lich-trinh",
    "003-tro-ly-ai",
    "004-ngan-sach-hanh-ly",
    "005-dia-diem-cong-dong",
    "006-quan-tri",
]

OBSOLETE = [
    "002-tao-chuyen-di",
    "003-them-hoat-dong",
    "004-sinh-lich-trinh",
    "005-tro-ly-ai",
    "006-cong-dong",
    "007-tri-thuc",
]

TEXT_W_CM = 16.0
MAX_SLICE_CM = 16.5


def is_clean_gap_row(rgb_row, width):
    """True when row has only vertical lifelines/borders/lifeline fill — no text, arrows, or horizontal borders."""
    dark_run = 0
    max_dark_run = 0
    dark_count = 0
    # Wait: dark pixels include black text, black arrows, dark-blue borders (#0288D1 -> R=2,G=136,B=209), yellow notes
    for x in range(width):
        r, g, b = rgb_row[x]
        # Treat anything noticeably darker than light-blue lifeline fill (#E1F5FE = 225,245,254) as ink
        # Yellow note (#FEFFCC / #FBFB77) has B < 180; dark blue border has R < 150; black text has R,G,B < 180
        is_ink = (r < 195 and g < 195) or (b < 205 and r < 245)
        if is_ink:
            dark_count += 1
            dark_run += 1
            if dark_run > max_dark_run:
                max_dark_run = dark_run
        else:
            dark_run = 0
    # Vertical lines/borders across the row are <= 4 px wide each; allow up to ~12 thin vertical lines
    return max_dark_run <= 4 and dark_count <= 36


def find_clean_cut(img, target_y, min_y, max_y):
    w, h = img.size
    px = img.load()
    row_ok = []
    lo = max(10, min_y)
    hi = min(h - 10, max_y)
    for y in range(lo, hi):
        row = [px[x, y][:3] for x in range(w)]
        row_ok.append((y, is_clean_gap_row(row, w)))

    # Find contiguous clean bands of height >= 10 px
    bands = []
    cur_start = None
    for y, ok in row_ok:
        if ok:
            if cur_start is None:
                cur_start = y
        else:
            if cur_start is not None:
                if y - cur_start >= 10:
                    bands.append((cur_start, y - 1))
                cur_start = None
    if cur_start is not None and hi - cur_start >= 10:
        bands.append((cur_start, hi))

    if not bands:
        return target_y
    # Pick midpoint of clean band closest to target_y
    best = min(bands, key=lambda b: abs((b[0] + b[1]) // 2 - target_y))
    return (best[0] + best[1]) // 2


def slice_if_tall(png_path: Path):
    # Remove any old slices for this stem first
    stem = png_path.stem
    for old in EXPORT_DIR.glob(f"{stem}-p*.png"):
        old.unlink()

    with Image.open(png_path) as im:
        rgb = im.convert("RGB")
        w, h = rgb.size
        if w >= 4090 or h >= 4090:
            raise RuntimeError(f"{png_path.name} hit PlantUML 4096px limit: {w}x{h}")
        rendered_h_cm = TEXT_W_CM * h / w
        if rendered_h_cm <= 16.5:
            print(f"  [SINGLE] {png_path.name}: {w}x{h} ({rendered_h_cm:.1f} cm)")
            return

        n_parts = max(2, math.ceil(rendered_h_cm / MAX_SLICE_CM))
        cuts = [0]
        for k in range(1, n_parts):
            target = int(h * k / n_parts)
            band_pad = int(h * 0.14)
            cut = find_clean_cut(rgb, target, max(cuts[-1] + 200, target - band_pad), min(h - 200, target + band_pad))
            cuts.append(cut)
        cuts.append(h)

        for idx in range(len(cuts) - 1):
            y0, y1 = cuts[idx], cuts[idx + 1]
            # Add tiny white padding (12px) top/bottom so cuts never look clipped
            crop = rgb.crop((0, y0, w, y1))
            out = EXPORT_DIR / f"{stem}-p{idx + 1}.png"
            crop.save(out)
            part_cm = TEXT_W_CM * (y1 - y0) / w
            print(f"  [SLICE {idx+1}/{len(cuts)-1}] {out.name}: {w}x{y1-y0} ({part_cm:.1f} cm)")


def main():
    # Clean obsolete split diagrams
    for mod in OBSOLETE:
        for prefix in ("DGM-ACT-", "DGM-SEQ-", "DGM-CLS-"):
            for ext in (".puml", ".png"):
                d = PUML_DIR if ext == ".puml" else EXPORT_DIR
                p = d / f"{prefix}{mod}{ext}"
                if p.exists():
                    p.unlink()
                    print("Removed obsolete:", p.name)
            for p in EXPORT_DIR.glob(f"{prefix}{mod}-p*.png"):
                p.unlink()

    for prefix in ("DGM-ACT-", "DGM-SEQ-", "DGM-CLS-"):
        for mod in MODULES:
            puml = PUML_DIR / f"{prefix}{mod}.puml"
            out = EXPORT_DIR / f"{prefix}{mod}.png"
            if not render_puml(str(puml), str(out)):
                raise SystemExit(1)
            if prefix in ("DGM-SEQ-", "DGM-ACT-"):
                slice_if_tall(out)


if __name__ == "__main__":
    main()
