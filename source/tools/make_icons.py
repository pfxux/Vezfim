import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SIZES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}

BG = (16, 19, 26, 255)
ACCENT = (86, 156, 255, 255)
ACCENT2 = (150, 210, 255, 255)
SCREEN = (8, 10, 14, 255)


def draw_icon(size):
    s = size * 4  # supersample
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = int(s * 0.22)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=r, fill=BG)
    # monitor body
    mx0, my0 = int(s * 0.16), int(s * 0.20)
    mx1, my1 = int(s * 0.84), int(s * 0.66)
    d.rounded_rectangle([mx0, my0, mx1, my1], radius=int(s * 0.05), fill=ACCENT)
    # inner screen
    pad = int(s * 0.035)
    d.rounded_rectangle([mx0 + pad, my0 + pad, mx1 - pad, my1 - pad],
                        radius=int(s * 0.03), fill=SCREEN)
    # V letter inside screen
    w = (mx1 - pad) - (mx0 + pad)
    h = (my1 - pad) - (my0 + pad)
    cx = (mx0 + mx1) // 2
    cy = (my0 + my1) // 2
    t = int(w * 0.13)
    left_top = (cx - int(w * 0.34), cy - int(h * 0.28))
    mid = (cx, cy + int(h * 0.34))
    right_top = (cx + int(w * 0.34), cy - int(h * 0.28))
    d.line([left_top, mid], fill=ACCENT2, width=t)
    d.line([right_top, mid], fill=ACCENT2, width=t)
    # stand
    d.rectangle([cx - int(s * 0.045), my1, cx + int(s * 0.045), int(s * 0.78)], fill=ACCENT)
    d.rounded_rectangle([int(s * 0.28), int(s * 0.76), int(s * 0.72), int(s * 0.84)],
                        radius=int(s * 0.02), fill=ACCENT)
    return img.resize((size, size), Image.LANCZOS)


def main():
    for folder, size in SIZES.items():
        out_dir = os.path.join(ROOT, "res", folder)
        os.makedirs(out_dir, exist_ok=True)
        icon = draw_icon(size)
        icon.save(os.path.join(out_dir, "ic_launcher.png"))
        round_icon = draw_icon(size)
        round_icon.save(os.path.join(out_dir, "ic_launcher_round.png"))
        print("wrote", folder, size)


if __name__ == "__main__":
    main()
