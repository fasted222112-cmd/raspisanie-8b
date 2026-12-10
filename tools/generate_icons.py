from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "ad76dad3f299b40a42321b4fa8a99272.jpg"
if not SOURCE.is_file():
    raise SystemExit(f"App icon source image not found: {SOURCE}")

with Image.open(SOURCE) as original:
    image = original.convert("RGB")
    width, height = image.size
    side = min(width, height)
    left = (width - side) // 2
    # Keep the top of the portrait photo so the kitten's ears and face remain visible.
    top = 0 if height > width else (height - side) // 2
    square = image.crop((left, top, left + side, top + side))

# Windows executable and installer icon.
windows_icon = ROOT / "Windows" / "Raspisanie8B.Windows" / "app.ico"
windows_icon.parent.mkdir(parents=True, exist_ok=True)
square.resize((256, 256), Image.Resampling.LANCZOS).save(
    windows_icon,
    format="ICO",
    sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)],
)

# Android legacy launcher densities.
res = ROOT / "app" / "src" / "main" / "res"
for density, size in {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}.items():
    folder = res / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    square.resize((size, size), Image.Resampling.LANCZOS).save(folder / "ic_launcher.png")
    square.resize((size, size), Image.Resampling.LANCZOS).save(folder / "ic_launcher_round.png")

# Adaptive icon foreground: leave safe padding for Android's circle/squircle masks.
adaptive = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
foreground = square.resize((330, 330), Image.Resampling.LANCZOS).convert("RGBA")
adaptive.alpha_composite(foreground, ((432 - 330) // 2, (432 - 330) // 2))
drawable = res / "drawable-nodpi"
drawable.mkdir(parents=True, exist_ok=True)
adaptive.save(drawable / "ic_launcher_foreground.png")

anydpi = res / "mipmap-anydpi-v26"
anydpi.mkdir(parents=True, exist_ok=True)
adaptive_xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
"""
(anydpi / "ic_launcher.xml").write_text(adaptive_xml, encoding="utf-8")
(anydpi / "ic_launcher_round.xml").write_text(adaptive_xml, encoding="utf-8")

values = res / "values"
values.mkdir(parents=True, exist_ok=True)
color_file = values / "ic_launcher_background.xml"
color_file.write_text(
    """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#10192B</color>
</resources>
""",
    encoding="utf-8",
)
print(f"Generated Windows icon: {windows_icon}")
print(f"Generated Android launcher icons in: {res}")
