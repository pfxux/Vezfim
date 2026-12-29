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

WHITE = (255, 255, 255, 255)
BORDER = (226, 231, 240, 255)
ACCENT = (47, 107, 255, 255)


def draw_icon(size):
    s = size * 6  # supersample
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # 白底 + 极浅描边，保证在浅色桌面上也有边界
    r = int(s * 0.235)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=r, fill=WHITE)
    bw = max(1, int(s * 0.012))
    d.rounded_rectangle([bw // 2, bw // 2, s - 1 - bw // 2, s - 1 - bw // 2],
                        radius=r, outline=BORDER, width=bw)

    # 标准 V 字：左右对称折线，平头端点 + 圆角折点
    stroke = int(s * 0.135)
    left = (int(s * 0.305), int(s * 0.275))
    bottom = (int(s * 0.5), int(s * 0.735))
    right = (int(s * 0.695), int(s * 0.275))
    d.line([left, bottom, right], fill=ACCENT, width=stroke, joint="curve")

    return img.resize((size, size), Image.LANCZOS)


def main():
    for folder, size in SIZES.items():
        out_dir = os.path.join(ROOT, "res", folder)
        os.makedirs(out_dir, exist_ok=True)
        icon = draw_icon(size)
        icon.save(os.path.join(out_dir, "ic_launcher.png"))
        icon.save(os.path.join(out_dir, "ic_launcher_round.png"))
        print("wrote", folder, size)


if __name__ == "__main__":
    main()