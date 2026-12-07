from __future__ import annotations

import math
import os
import shutil
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent

# Palette: Ink & Amber Atelier
OBSIDIAN = (13, 14, 18)
OBSIDIAN_ELEV = (21, 23, 30)
SLATE_CARD = (29, 32, 42)
SLATE_BORDER = (48, 53, 68)
AMBER = (242, 184, 75)
AMBER_DEEP = (201, 140, 38)
AMBER_SOFT = (255, 226, 158)
AMBER_TINT = (42, 34, 20)
JADE = (92, 214, 192)
JADE_TINT = (20, 42, 40)
CORAL = (240, 114, 114)
PURPLE = (167, 139, 250)
TEXT_MAIN = (244, 245, 248)
TEXT_MUTED = (158, 165, 184)
TEXT_DIM = (112, 120, 140)

PAPER_BG = (248, 245, 238)
PAPER_CARD = (255, 255, 255)
PAPER_BORDER = (226, 219, 205)
PAPER_INK = (24, 26, 36)
PAPER_MUTED = (82, 86, 98)
PAPER_AMBER = (181, 116, 20)


def load_font(size: int, weight: str = "regular") -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    font_dir = ROOT / "core" / "ui" / "src" / "main" / "res" / "font"
    candidates = {
        "bold": [
            font_dir / "readex_pro_bold.ttf",
            font_dir / "ibm_plex_sans_arabic_bold.ttf",
            Path("C:/Windows/Fonts/segoeuib.ttf"),
            Path("C:/Windows/Fonts/arialbd.ttf"),
        ],
        "semibold": [
            font_dir / "readex_pro_semibold.ttf",
            font_dir / "ibm_plex_sans_arabic_semibold.ttf",
            Path("C:/Windows/Fonts/seguisb.ttf"),
            Path("C:/Windows/Fonts/segoeuib.ttf"),
        ],
        "medium": [
            font_dir / "ibm_plex_sans_arabic_medium.ttf",
            font_dir / "readex_pro_regular.ttf",
            Path("C:/Windows/Fonts/segoeui.ttf"),
            Path("C:/Windows/Fonts/arial.ttf"),
        ],
        "regular": [
            font_dir / "ibm_plex_sans_arabic_regular.ttf",
            font_dir / "readex_pro_regular.ttf",
            Path("C:/Windows/Fonts/segoeui.ttf"),
            Path("C:/Windows/Fonts/arial.ttf"),
        ],
    }
    for p in candidates.get(weight, candidates["regular"]):
        if p.exists():
            return ImageFont.truetype(str(p), size=size)
    return ImageFont.load_default()


def draw_radial_glow(canvas: Image.Image, center: tuple[int, int], radius: int, color: tuple[int, int, int], max_alpha: int) -> None:
    overlay = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    steps = 28
    cx, cy = center
    for i in range(steps, 0, -1):
        frac = i / steps
        r = int(radius * frac)
        alpha = int(max_alpha * ((1.0 - frac) ** 2.1))
        if alpha <= 0:
            continue
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(*color, alpha))
    overlay = overlay.filter(ImageFilter.GaussianBlur(radius=max(2, radius // 18)))
    canvas.alpha_composite(overlay)


def draw_pill(
    draw: ImageDraw.ImageDraw,
    x: int,
    y: int,
    text: str,
    font: ImageFont.ImageFont,
    fill: tuple[int, int, int, int],
    border: tuple[int, int, int, int],
    text_color: tuple[int, int, int, int],
    pad_x: int = 24,
    pad_y: int = 12,
    border_w: int = 2,
    center_x: int | None = None,
) -> tuple[int, int, int, int]:
    bbox = draw.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    w = tw + pad_x * 2
    h = th + pad_y * 2
    if center_x is not None:
        x = int(center_x - w / 2)
    r = h // 2
    draw.rounded_rectangle((x, y, x + w, y + h), radius=r, fill=fill, outline=border, width=border_w)
    tx = x + w / 2.0 - (bbox[0] + bbox[2]) / 2.0
    ty = y + h / 2.0 - (bbox[1] + bbox[3]) / 2.0
    draw.text((tx, ty), text, font=font, fill=text_color)
    return (x, y, x + w, y + h)


def draw_text_centered_xy(
    draw: ImageDraw.ImageDraw,
    cx: float,
    cy: float,
    text: str,
    font: ImageFont.ImageFont,
    fill: tuple[int, int, int, int] | tuple[int, int, int],
) -> tuple[int, int]:
    bbox = draw.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    tx = cx - (bbox[0] + bbox[2]) / 2.0
    ty = cy - (bbox[1] + bbox[3]) / 2.0
    draw.text((tx, ty), text, font=font, fill=fill)
    return tw, th


def draw_text_centered(
    draw: ImageDraw.ImageDraw,
    cx: float,
    y: float,
    text: str,
    font: ImageFont.ImageFont,
    fill: tuple[int, int, int, int] | tuple[int, int, int],
) -> tuple[int, int]:
    bbox = draw.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    draw.text((cx - tw / 2 - bbox[0], y - bbox[1]), text, font=font, fill=fill)
    return tw, th


def create_nib_emblem_layer(size: int, monochrome: bool = False) -> Image.Image:
    """Draws the Ink & Amber Atelier fountain-nib + AI spark emblem centered in a transparent RGBA canvas."""
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx = size * 0.5
    cy = size * 0.52
    s = size / 2048.0

    # Nib geometry (symmetrical architectural fountain nib pointing upward-right? Keep vertical symmetry for iconic clarity!)
    # Vertical nib pointing UP toward the 4-point AI spark.
    tip_y = cy - 390 * s
    shoulder_y = cy + 20 * s
    waist_y = cy + 280 * s
    base_y = cy + 365 * s
    shoulder_hw = 275 * s
    waist_hw = 155 * s
    base_hw = 175 * s

    # Full nib mask (for clean gradient + carved slit + breather hole)
    nib_mask = Image.new("L", (size, size), 0)
    md = ImageDraw.Draw(nib_mask)

    left_poly = [
        (cx, tip_y),
        (cx - 120 * s, tip_y + 180 * s),
        (cx - shoulder_hw, shoulder_y),
        (cx - waist_hw, waist_y),
        (cx, waist_y),
    ]
    right_poly = [
        (cx, tip_y),
        (cx + 120 * s, tip_y + 180 * s),
        (cx + shoulder_hw, shoulder_y),
        (cx + waist_hw, waist_y),
        (cx, waist_y),
    ]
    full_poly = [
        (cx, tip_y),
        (cx + 120 * s, tip_y + 180 * s),
        (cx + shoulder_hw, shoulder_y),
        (cx + waist_hw, waist_y),
        (cx - waist_hw, waist_y),
        (cx - shoulder_hw, shoulder_y),
        (cx - 120 * s, tip_y + 180 * s),
    ]
    md.polygon(full_poly, fill=255)

    # Carve central slit + circular breather hole cleanly out of alpha mask (never stamp flat color!)
    hole_y = cy - 45 * s
    hole_r = 44 * s
    slit_w = 18 * s
    md.rectangle((cx - slit_w / 2, tip_y + 38 * s, cx + slit_w / 2, hole_y), fill=0)
    md.ellipse((cx - hole_r, hole_y - hole_r, cx + hole_r, hole_y + hole_r), fill=0)

    # Carve subtle geometric side notches at shoulder-waist transition
    notch_r = 34 * s
    md.ellipse((cx - shoulder_hw - 6 * s, shoulder_y + 36 * s, cx - shoulder_hw + notch_r * 2 - 6 * s, shoulder_y + 36 * s + notch_r * 2), fill=0)
    md.ellipse((cx + shoulder_hw - notch_r * 2 + 6 * s, shoulder_y + 36 * s, cx + shoulder_hw + 6 * s, shoulder_y + 36 * s + notch_r * 2), fill=0)

    # Create nib fill (faceted gold gradient or pure white monochrome)
    nib_fill = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    fd = ImageDraw.Draw(nib_fill)
    if monochrome:
        fd.rectangle((0, 0, size, size), fill=(255, 255, 255, 255))
    else:
        # Left facet (burnished amber -> warm gold)
        for y_i in range(int(tip_y), int(waist_y) + 2):
            t = max(0.0, min(1.0, (y_i - tip_y) / max(1.0, waist_y - tip_y)))
            r_l = int(AMBER_SOFT[0] * (1 - t) + AMBER_DEEP[0] * t)
            g_l = int(AMBER_SOFT[1] * (1 - t) + AMBER_DEEP[1] * t)
            b_l = int(AMBER_SOFT[2] * (1 - t) + AMBER_DEEP[2] * t)
            fd.line([(0, y_i), (int(cx), y_i)], fill=(r_l, g_l, b_l, 255))

            r_r = int(255 * (1 - t) + AMBER[0] * t)
            g_r = int(238 * (1 - t) + AMBER[1] * t)
            b_r = int(190 * (1 - t) + AMBER[2] * t)
            fd.line([(int(cx), y_i), (size, y_i)], fill=(r_r, g_r, b_r, 255))

    nib_fill.putalpha(nib_mask)
    layer.alpha_composite(nib_fill)

    # Collar / ferrule bar beneath nib
    collar_top = waist_y + 26 * s
    collar_bot = base_y + 24 * s
    cd = ImageDraw.Draw(layer)
    collar_color = (255, 255, 255, 255) if monochrome else (*AMBER, 255)
    collar_accent = (255, 255, 255, 210) if monochrome else (*AMBER_DEEP, 255)
    cd.rounded_rectangle(
        (cx - base_hw, collar_top, cx + base_hw, collar_bot),
        radius=int(26 * s),
        fill=collar_color,
    )
    if not monochrome:
        cd.rounded_rectangle(
            (cx - base_hw + 14 * s, collar_top + 18 * s, cx + base_hw - 14 * s, collar_top + 34 * s),
            radius=int(8 * s),
            fill=(*OBSIDIAN, 150),
        )

    # Subtle golden atelier arch framing the lower half
    arch_r = 490 * s
    arch_box = (cx - arch_r, cy - arch_r + 30 * s, cx + arch_r, cy + arch_r + 30 * s)
    ring_col = (255, 255, 255, 195) if monochrome else (*AMBER, 150)
    cd.arc(arch_box, start=28, end=152, fill=ring_col, width=int(22 * s))
    if not monochrome:
        cd.arc(arch_box, start=205, end=335, fill=(*JADE, 120), width=int(14 * s))

    # 4-point luminous AI Spark above nib tip
    spark_cx = cx
    spark_cy = tip_y - 125 * s
    spark_outer = 112 * s
    spark_inner = 28 * s
    spark_pts = []
    for k in range(8):
        ang = k * math.pi / 4.0
        rad = spark_outer if k % 2 == 0 else spark_inner
        spark_pts.append((spark_cx + math.cos(ang) * rad, spark_cy + math.sin(ang) * rad))

    if not monochrome:
        draw_radial_glow(layer, (int(spark_cx), int(spark_cy)), int(190 * s), JADE, 135)
        cd = ImageDraw.Draw(layer)
        cd.polygon(spark_pts, fill=(*JADE, 255))
        # Inner bright core
        inner_pts = []
        for k in range(8):
            ang = k * math.pi / 4.0
            rad = (spark_outer * 0.48) if k % 2 == 0 else (spark_inner * 0.45)
            inner_pts.append((spark_cx + math.cos(ang) * rad, spark_cy + math.sin(ang) * rad))
        cd.polygon(inner_pts, fill=(235, 255, 250, 255))
    else:
        cd.polygon(spark_pts, fill=(255, 255, 255, 255))

    return layer


def generate_icons() -> None:
    hi = 2048
    # 1. Background canvas (deep obsidian radial gradient + subtle geometric grid rings)
    bg = Image.new("RGBA", (hi, hi), (*OBSIDIAN, 255))
    draw_radial_glow(bg, (int(hi * 0.5), int(hi * 0.36)), int(hi * 0.58), (36, 42, 58), 180)
    draw_radial_glow(bg, (int(hi * 0.5), int(hi * 0.72)), int(hi * 0.52), AMBER_DEEP, 75)
    draw_radial_glow(bg, (int(hi * 0.5), int(hi * 0.24)), int(hi * 0.32), JADE, 48)

    bd = ImageDraw.Draw(bg)
    # Concentric subtle architectural rings
    for r_frac, alpha in [(0.36, 26), (0.43, 18)]:
        r = int(hi * r_frac)
        bd.ellipse((hi // 2 - r, hi // 2 - r, hi // 2 + r, hi // 2 + r), outline=(*AMBER, alpha), width=6)

    # Save adaptive background (432x432)
    launcher_dir = ROOT / "app" / "src" / "main" / "res" / "drawable"
    launcher_dir.mkdir(parents=True, exist_ok=True)
    bg_432 = bg.resize((432, 432), Image.Resampling.LANCZOS).convert("RGB")
    bg_432.save(launcher_dir / "ic_launcher_background.png", optimize=True)

    # 2. Adaptive foreground (emblem scaled cleanly inside safe zone)
    emblem = create_nib_emblem_layer(hi, monochrome=False)
    # Scale slightly for adaptive icon safe zone (64%)
    fg_canvas = Image.new("RGBA", (hi, hi), (0, 0, 0, 0))
    scaled_w = int(hi * 0.78)
    emblem_fg = emblem.resize((scaled_w, scaled_w), Image.Resampling.LANCZOS)
    off = (hi - scaled_w) // 2
    fg_canvas.alpha_composite(emblem_fg, (off, off))
    fg_canvas.resize((432, 432), Image.Resampling.LANCZOS).save(launcher_dir / "ic_launcher_foreground.png", optimize=True)

    # 3. Monochrome foreground
    mono_emblem = create_nib_emblem_layer(hi, monochrome=True)
    mono_canvas = Image.new("RGBA", (hi, hi), (0, 0, 0, 0))
    mono_fg = mono_emblem.resize((scaled_w, scaled_w), Image.Resampling.LANCZOS)
    mono_canvas.alpha_composite(mono_fg, (off, off))
    mono_canvas.resize((432, 432), Image.Resampling.LANCZOS).save(launcher_dir / "ic_launcher_monochrome.png", optimize=True)

    # 4. Brand Icon (512x512 rounded squircle with subtle amber hairline rim)
    brand = bg.copy()
    brand_emblem = emblem.resize((int(hi * 0.88), int(hi * 0.88)), Image.Resampling.LANCZOS)
    boff = (hi - brand_emblem.width) // 2
    brand.alpha_composite(brand_emblem, (boff, boff))

    # Apply crisp squircle alpha mask + subtle golden rim
    mask = Image.new("L", (hi, hi), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle((36, 36, hi - 36, hi - 36), radius=420, fill=255)
    brand.putalpha(mask)

    rim = Image.new("RGBA", (hi, hi), (0, 0, 0, 0))
    rd = ImageDraw.Draw(rim)
    rd.rounded_rectangle((44, 44, hi - 44, hi - 44), radius=412, outline=(*AMBER, 130), width=14)
    brand.alpha_composite(rim)

    brand_512 = brand.resize((512, 512), Image.Resampling.LANCZOS)
    ui_drawable = ROOT / "core" / "ui" / "src" / "main" / "res" / "drawable"
    ui_drawable.mkdir(parents=True, exist_ok=True)
    brand_512.save(ui_drawable / "moriyumi_brand_icon.png", optimize=True)

    web_assets = ROOT / "website" / "assets"
    web_assets.mkdir(parents=True, exist_ok=True)
    brand_512.save(web_assets / "icon.png", optimize=True)


def draw_phone_shell(
    canvas: Image.Image,
    x: int,
    y: int,
    w: int,
    h: int,
    screen_bg: tuple[int, int, int],
    border_col: tuple[int, int, int] = (54, 60, 78),
    is_light: bool = False,
) -> tuple[int, int, int, int]:
    """Draws a crisp flagship smartphone bezel with soft drop shadow and returns inner screen rect (sx, sy, sw, sh)."""
    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle((x + 10, y + 18, x + w + 10, y + h + 22), radius=54, fill=(0, 0, 0, 145))
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=22))
    canvas.alpha_composite(shadow)

    d = ImageDraw.Draw(canvas)
    d.rounded_rectangle((x, y, x + w, y + h), radius=52, fill=(18, 20, 26, 255), outline=(*border_col, 255), width=4)
    pad = 14
    sx, sy, sw, sh = x + pad, y + pad, w - pad * 2, h - pad * 2
    d.rounded_rectangle((sx, sy, sx + sw, sy + sh), radius=40, fill=(*screen_bg, 255))

    # Top status bar + camera dot
    cam_r = 8
    d.ellipse((sx + sw // 2 - cam_r, sy + 16, sx + sw // 2 + cam_r, sy + 16 + cam_r * 2), fill=(26, 28, 36, 255))
    f_stat = load_font(18, "semibold")
    stat_col = PAPER_INK if is_light else TEXT_MUTED
    d.text((sx + 26, sy + 14), "09:41", font=f_stat, fill=(*stat_col, 255))
    d.rounded_rectangle((sx + sw - 54, sy + 18, sx + sw - 24, sy + 32), radius=4, outline=(*stat_col, 220), width=2)
    d.rounded_rectangle((sx + sw - 50, sy + 21, sx + sw - 30, sy + 29), radius=2, fill=(*(PAPER_AMBER if is_light else JADE), 255))
    return (sx, sy, sw, sh)


def generate_hero_banner() -> None:
    # 2x supersampled 3200x1280 -> 1600x640
    W, H = 3200, 1280
    img = Image.new("RGBA", (W, H), (*OBSIDIAN, 255))
    draw_radial_glow(img, (680, 320), 920, AMBER_DEEP, 85)
    draw_radial_glow(img, (2480, 660), 980, (34, 52, 68), 145)
    draw_radial_glow(img, (2680, 280), 560, JADE, 62)

    d = ImageDraw.Draw(img)
    # Subtle architectural vertical & horizontal hairlines
    for gx in range(160, W, 160):
        d.line([(gx, 0), (gx, H)], fill=(255, 255, 255, 8), width=2)
    for gy in range(160, H, 160):
        d.line([(0, gy), (W, gy)], fill=(255, 255, 255, 8), width=2)

    # Outer subtle border
    d.rounded_rectangle((28, 28, W - 28, H - 28), radius=44, outline=(*SLATE_BORDER, 180), width=4)

    # LEFT EDITORIAL COLUMN
    lx = 150
    f_badge = load_font(28, "bold")
    f_title = load_font(148, "bold")
    f_sub = load_font(54, "semibold")
    f_desc = load_font(38, "regular")
    f_pill = load_font(28, "semibold")

    # Small brand icon next to top pill
    icon_img = Image.open(ROOT / "core" / "ui" / "src" / "main" / "res" / "drawable" / "moriyumi_brand_icon.png").convert("RGBA")
    icon_sm = icon_img.resize((124, 124), Image.Resampling.LANCZOS)
    img.alpha_composite(icon_sm, (lx, 130))

    draw_pill(
        d,
        lx + 154,
        160,
        "v2.0.0  •  NATIVE KOTLIN + JETPACK COMPOSE",
        f_badge,
        fill=(*AMBER_TINT, 255),
        border=(*AMBER, 210),
        text_color=(*AMBER_SOFT, 255),
        pad_x=34,
        pad_y=16,
        border_w=3,
    )

    d.text((lx, 290), "Moriyumi", font=f_title, fill=(*TEXT_MAIN, 255))
    d.text((lx + 6, 476), "Ink & Amber Atelier", font=f_sub, fill=(*AMBER, 255))
    d.text((lx + 6, 578), "Offline-First Smart Notes, Multi-Provider AI", font=f_desc, fill=(*TEXT_MUTED, 255))
    d.text((lx + 6, 636), "Voice Memos, Gamification & Biometric Vault.", font=f_desc, fill=(*TEXT_MUTED, 255))

    # Metric Pills Row 1
    py1 = 760
    p1 = draw_pill(d, lx, py1, "Room SQLite Offline", f_pill, (*SLATE_CARD, 255), (*SLATE_BORDER, 255), (*TEXT_MAIN, 255), 32, 18, 3)
    p2 = draw_pill(d, p1[2] + 24, py1, "PBKDF2 + Biometric", f_pill, (*JADE_TINT, 255), (*JADE, 190), (*JADE, 255), 32, 18, 3)
    draw_pill(d, p2[2] + 24, py1, "AES-256-GCM Backup", f_pill, (*SLATE_CARD, 255), (*SLATE_BORDER, 255), (*TEXT_MAIN, 255), 32, 18, 3)

    # Metric Pills Row 2
    py2 = 860
    p4 = draw_pill(d, lx, py2, "Gemini • OpenAI • Groq • Offline", f_pill, (*AMBER_TINT, 255), (*AMBER, 175), (*AMBER_SOFT, 255), 32, 18, 3)
    draw_pill(d, p4[2] + 24, py2, "25 Collectible Stickers", f_pill, (*SLATE_CARD, 255), (*SLATE_BORDER, 255), (*TEXT_MAIN, 255), 32, 18, 3)

    # Footer craft line
    d.line([(lx, 1020), (1500, 1020)], fill=(*SLATE_BORDER, 200), width=3)
    f_foot = load_font(28, "medium")
    d.text((lx, 1058), "6 Modular Kotlin Packages  •  Zero Ads  •  Arabic RTL & English", font=f_foot, fill=(162, 170, 190, 255))

    # RIGHT VISUAL SHOWCASE: Flagship Phone + Non-overlapping Floating Spec Cards
    px, py, pw, ph = 2045, 118, 590, 1044
    sx, sy, sw, sh = draw_phone_shell(img, px, py, pw, ph, OBSIDIAN, border_col=(72, 78, 98))
    d = ImageDraw.Draw(img)

    f_ph_h = load_font(36, "bold")
    f_ph_s = load_font(23, "medium")
    f_ph_b = load_font(23, "regular")
    f_ph_t = load_font(20, "semibold")

    # Phone Header
    d.text((sx + 32, sy + 72), "Moriyumi Atelier", font=f_ph_h, fill=(*TEXT_MAIN, 255))
    d.text((sx + 32, sy + 122), "12 Notes  •  Lv.7  •  14d Streak", font=f_ph_s, fill=(*AMBER, 255))

    # Search pill
    d.rounded_rectangle((sx + 28, sy + 178, sx + sw - 28, sy + 240), radius=24, fill=(*OBSIDIAN_ELEV, 255), outline=(*SLATE_BORDER, 255), width=2)
    d.text((sx + 52, sy + 195), "Search notes, tags, folders...", font=f_ph_b, fill=(154, 162, 184, 255))

    # Filter chips
    c1 = draw_pill(d, sx + 28, sy + 266, "All", f_ph_t, (*AMBER, 255), (*AMBER, 255), (*OBSIDIAN, 255), 24, 10, 2)
    c2 = draw_pill(d, c1[2] + 12, sy + 266, "Pinned", f_ph_t, (*SLATE_CARD, 255), (*SLATE_BORDER, 255), (*TEXT_MUTED, 255), 20, 10, 2)
    draw_pill(d, c2[2] + 12, sy + 266, "Voice", f_ph_t, (*SLATE_CARD, 255), (*SLATE_BORDER, 255), (*TEXT_MUTED, 255), 20, 10, 2)

    # Featured Pinned Note Card (Clean inset Amber accent bar)
    nc1_y = sy + 336
    d.rounded_rectangle((sx + 28, nc1_y, sx + sw - 28, nc1_y + 225), radius=28, fill=(*SLATE_CARD, 255), outline=(*AMBER, 155), width=3)
    d.rounded_rectangle((sx + 44, nc1_y + 30, sx + 52, nc1_y + 195), radius=4, fill=(*AMBER, 255))
    d.text((sx + 70, nc1_y + 26), "Product Architecture v2", font=load_font(27, "bold"), fill=(*TEXT_MAIN, 255))
    d.text((sx + 70, nc1_y + 72), "Migrate localStorage → Room SQLite", font=f_ph_b, fill=(*TEXT_MUTED, 255))
    d.text((sx + 70, nc1_y + 106), "Salted PBKDF2-SHA256 + Biometric", font=f_ph_b, fill=(*TEXT_MUTED, 255))
    draw_pill(d, sx + 70, nc1_y + 154, "PINNED", f_ph_t, (*AMBER_TINT, 255), (*AMBER, 180), (*AMBER, 255), 18, 7, 2)
    draw_pill(d, sx + 202, nc1_y + 154, "420 words", f_ph_t, (*OBSIDIAN_ELEV, 255), (*SLATE_BORDER, 255), (*TEXT_MUTED, 255), 18, 7, 2)

    # Second Note Card (Jade AI summary tag)
    nc2_y = nc1_y + 250
    d.rounded_rectangle((sx + 28, nc2_y, sx + sw - 28, nc2_y + 195), radius=28, fill=(*OBSIDIAN_ELEV, 255), outline=(*SLATE_BORDER, 255), width=2)
    d.text((sx + 52, nc2_y + 24), "Evening Journal & Voice Memo", font=load_font(25, "bold"), fill=(*TEXT_MAIN, 255))
    d.text((sx + 52, nc2_y + 68), "AI Summary ready • 00:42 M4A audio", font=f_ph_b, fill=(*JADE, 255))
    # Mini waveform bars
    for bi in range(17):
        bh = 14 + int(22 * abs(math.sin(bi * 0.72 + 0.5)))
        bx = sx + 52 + bi * 22
        by_mid = nc2_y + 142
        d.rounded_rectangle((bx, by_mid - bh // 2, bx + 10, by_mid + bh // 2), radius=5, fill=(*JADE, 225))

    # Bottom Nav bar inside phone (high-legibility labels)
    ny = sy + sh - 92
    d.rounded_rectangle((sx + 22, ny, sx + sw - 22, sy + sh - 20), radius=30, fill=(*SLATE_CARD, 255), outline=(*SLATE_BORDER, 255), width=2)
    nav_labels = ["Notes", "AI Chat", "Folders", "Vault"]
    nav_step = (sw - 44) / 4.0
    for idx, nl in enumerate(nav_labels):
        ncx = sx + 22 + nav_step * (idx + 0.5)
        col = AMBER if idx == 0 else (188, 196, 214)
        draw_text_centered_xy(d, ncx, (ny + sy + sh - 20) / 2.0, nl, f_ph_t, (*col, 255))

    # Floating Card Top-Right (strictly outside phone bezel — ZERO overlap!)
    fc1_x, fc1_y, fc1_w, fc1_h = 2668, 220, 474, 224
    d.rounded_rectangle((fc1_x, fc1_y, fc1_x + fc1_w, fc1_y + fc1_h), radius=30, fill=(24, 31, 40, 250), outline=(*JADE, 210), width=3)
    d.text((fc1_x + 30, fc1_y + 28), "AI WRITING ENGINE", font=load_font(22, "bold"), fill=(*JADE, 255))
    d.text((fc1_x + 30, fc1_y + 68), "Improve • Summarize • Tasks", font=load_font(24, "semibold"), fill=(*TEXT_MAIN, 255))
    d.text((fc1_x + 30, fc1_y + 114), "Works 100% offline or with", font=load_font(22, "regular"), fill=(208, 214, 228, 255))
    d.text((fc1_x + 30, fc1_y + 148), "Gemini / OpenAI / Groq BYOK.", font=load_font(22, "regular"), fill=(208, 214, 228, 255))

    # Floating Card Left of Phone (strictly outside phone bezel — ZERO overlap!)
    fc2_x, fc2_y, fc2_w, fc2_h = 1555, 742, 456, 220
    d.rounded_rectangle((fc2_x, fc2_y, fc2_x + fc2_w, fc2_y + fc2_h), radius=30, fill=(34, 28, 20, 250), outline=(*AMBER, 215), width=3)
    d.text((fc2_x + 30, fc2_y + 28), "BIOMETRIC VAULT", font=load_font(22, "bold"), fill=(*AMBER, 255))
    d.text((fc2_x + 30, fc2_y + 68), "PBKDF2-SHA256 (120k)", font=load_font(25, "bold"), fill=(*TEXT_MAIN, 255))
    d.text((fc2_x + 30, fc2_y + 114), "Encrypted AES-256-GCM", font=load_font(22, "regular"), fill=(214, 218, 230, 255))
    d.text((fc2_x + 30, fc2_y + 148), "export & real inactivity lock.", font=load_font(22, "regular"), fill=(214, 218, 230, 255))

    out = img.resize((1600, 640), Image.Resampling.LANCZOS).convert("RGB")
    docs_img = ROOT / "docs" / "images"
    docs_img.mkdir(parents=True, exist_ok=True)
    out.save(docs_img / "moriyumi-v2-hero-banner.png", optimize=True)
    out.save(ROOT / "website" / "assets" / "moriyumi-v2-hero-banner.png", optimize=True)


def generate_screens_showcase() -> None:
    # 2x supersampled 3200x1520 -> 1600x760
    W, H = 3200, 1520
    img = Image.new("RGBA", (W, H), (*OBSIDIAN, 255))
    draw_radial_glow(img, (800, 450), 900, AMBER_DEEP, 60)
    draw_radial_glow(img, (2400, 950), 900, JADE, 50)

    d = ImageDraw.Draw(img)
    d.rounded_rectangle((28, 28, W - 28, H - 28), radius=42, outline=(*SLATE_BORDER, 180), width=4)

    # Top Title Strip
    f_hdr = load_font(44, "bold")
    f_sub = load_font(28, "medium")
    draw_text_centered(d, W / 2, 74, "MORIYUMI v2.0.0 — INK & AMBER ATELIER SHOWCASE", f_hdr, (*TEXT_MAIN, 255))
    draw_text_centered(d, W / 2, 138, "Four Core Pillars: Offline Notes Studio • Rich AI/Voice Editor • 25-Sticker Gamification • Biometric Paper Vault", f_sub, (*AMBER, 255))

    # 4 Phone frames
    pw, ph = 640, 1100
    gap = 110
    total_w = pw * 4 + gap * 3
    start_x = (W - total_w) // 2
    py = 224

    captions = [
        ("01 • NOTES ATELIER", "Room SQLite • Bento Cards • Pin & Search", AMBER),
        ("02 • RICH EDITOR & AI", "Markdown • Voice Memo • Offline/BYOK AI", JADE),
        ("03 • GAMIFICATION VAULT", "Atomic Streaks • XP Levels • 25 Stickers", PURPLE),
        ("04 • SECURITY & PAPER THEME", "PBKDF2-SHA256 • Biometric • AES-256-GCM", AMBER_SOFT),
    ]

    f_cap_t = load_font(28, "bold")
    f_cap_s = load_font(22, "regular")
    f_h = load_font(34, "bold")
    f_card_t = load_font(24, "bold")
    f_card_b = load_font(20, "regular")
    f_chip = load_font(19, "semibold")

    for i in range(4):
        px = start_x + i * (pw + gap)
        is_light = (i == 3)
        sx, sy, sw, sh = draw_phone_shell(
            img,
            px,
            py,
            pw,
            ph,
            PAPER_BG if is_light else OBSIDIAN,
            border_col=(86, 80, 68) if is_light else (58, 64, 82),
            is_light=is_light,
        )
        d = ImageDraw.Draw(img)

        if i == 0:
            # Screen 1: Notes Atelier (Dark)
            d.text((sx + 30, sy + 64), "Moriyumi", font=f_h, fill=(*TEXT_MAIN, 255))
            draw_pill(d, sx + sw - 170, sy + 66, "Lv.7 • 14d", f_chip, (*AMBER_TINT, 255), (*AMBER, 200), (*AMBER, 255), 18, 9, 2)
            # Search
            d.rounded_rectangle((sx + 28, sy + 132, sx + sw - 28, sy + 190), radius=22, fill=(*OBSIDIAN_ELEV, 255), outline=(*SLATE_BORDER, 255), width=2)
            d.text((sx + 50, sy + 148), "Search notes, tags...", font=f_card_b, fill=(*TEXT_DIM, 255))
            # Chips
            c1 = draw_pill(d, sx + 28, sy + 212, "All (18)", f_chip, (*AMBER, 255), (*AMBER, 255), (*OBSIDIAN, 255), 20, 9, 2)
            c2 = draw_pill(d, c1[2] + 12, sy + 212, "Pinned", f_chip, (*SLATE_CARD, 255), (*SLATE_BORDER, 255), (*TEXT_MUTED, 255), 18, 9, 2)
            draw_pill(d, c2[2] + 12, sy + 212, "Audio", f_chip, (*SLATE_CARD, 255), (*SLATE_BORDER, 255), (*TEXT_MUTED, 255), 18, 9, 2)

            # Card 1 (Full width pinned with clean inset accent bar)
            d.rounded_rectangle((sx + 28, sy + 278, sx + sw - 28, sy + 474), radius=26, fill=(*SLATE_CARD, 255), outline=(*AMBER, 170), width=3)
            d.rounded_rectangle((sx + 44, sy + 306, sx + 52, sy + 446), radius=4, fill=(*AMBER, 255))
            d.text((sx + 68, sy + 300), "Sprint Roadmap — Q4", font=f_card_t, fill=(*TEXT_MAIN, 255))
            d.text((sx + 68, sy + 340), "• Room SQLite reactive DAO", font=f_card_b, fill=(*TEXT_MUTED, 255))
            d.text((sx + 68, sy + 372), "• Zero localStorage data loss", font=f_card_b, fill=(*TEXT_MUTED, 255))
            draw_pill(d, sx + 68, sy + 414, "Work", f_chip, (*AMBER_TINT, 255), (*AMBER, 160), (*AMBER, 255), 16, 7, 2)

            # 2-column Bento row
            bw = (sw - 72) // 2
            d.rounded_rectangle((sx + 28, sy + 498, sx + 28 + bw, sy + 728), radius=26, fill=(*OBSIDIAN_ELEV, 255), outline=(*SLATE_BORDER, 255), width=2)
            d.text((sx + 48, sy + 522), "Book Notes", font=f_card_t, fill=(*TEXT_MAIN, 255))
            d.text((sx + 48, sy + 562), "Clean Architecture", font=f_card_b, fill=(*TEXT_MUTED, 255))
            d.text((sx + 48, sy + 592), "6 highlights saved", font=f_card_b, fill=(*TEXT_DIM, 255))
            draw_pill(d, sx + 48, sy + 662, "Reading", f_chip, (*JADE_TINT, 255), (*JADE, 160), (*JADE, 255), 16, 6, 2)

            rx = sx + 44 + bw
            d.rounded_rectangle((rx, sy + 498, rx + bw, sy + 728), radius=26, fill=(*OBSIDIAN_ELEV, 255), outline=(*SLATE_BORDER, 255), width=2)
            d.text((rx + 20, sy + 522), "Voice Idea", font=f_card_t, fill=(*TEXT_MAIN, 255))
            d.text((rx + 20, sy + 562), "01:18 M4A clip", font=f_card_b, fill=(*JADE, 255))
            for k in range(8):
                bh = 12 + int(22 * abs(math.sin(k * 0.9)))
                d.rounded_rectangle((rx + 22 + k * 24, sy + 626 - bh // 2, rx + 34 + k * 24, sy + 626 + bh // 2), radius=5, fill=(*AMBER, 220))
            draw_pill(d, rx + 20, sy + 662, "Ideas", f_chip, (*AMBER_TINT, 255), (*AMBER, 160), (*AMBER, 255), 16, 6, 2)

            # Card 3
            d.rounded_rectangle((sx + 28, sy + 752, sx + sw - 28, sy + 910), radius=26, fill=(*OBSIDIAN_ELEV, 255), outline=(*SLATE_BORDER, 255), width=2)
            d.text((sx + 52, sy + 776), "Daily Checklist", font=f_card_t, fill=(*TEXT_MAIN, 255))
            d.text((sx + 52, sy + 816), "[x] Export AES-256 backup", font=f_card_b, fill=(*JADE, 255))
            d.text((sx + 52, sy + 850), "[ ] Review AI summary notes", font=f_card_b, fill=(*TEXT_MUTED, 255))

            # Floating + FAB (exact XY centered)
            fab_cx = sx + sw - 78
            fab_cy = sy + sh - 78
            d.ellipse((fab_cx - 44, fab_cy - 44, fab_cx + 44, fab_cy + 44), fill=(*AMBER, 255))
            draw_text_centered_xy(d, fab_cx, fab_cy, "+", load_font(50, "bold"), (*OBSIDIAN, 255))

        elif i == 1:
            # Screen 2: Rich Editor + AI + Voice
            d.text((sx + 30, sy + 64), "Note Editor", font=f_h, fill=(*TEXT_MAIN, 255))
            draw_pill(d, sx + sw - 154, sy + 68, "SAVED", f_chip, (*JADE_TINT, 255), (*JADE, 190), (*JADE, 255), 18, 8, 2)

            d.text((sx + 30, sy + 138), "Designing Calm Software", font=load_font(30, "bold"), fill=(*AMBER_SOFT, 255))
            d.line([(sx + 30, sy + 188), (sx + sw - 30, sy + 188)], fill=(*SLATE_BORDER, 255), width=2)

            lines = [
                "Great note tools disappear when",
                "you start thinking. Fast local",
                "storage, tactile motion, and",
                "offline AI keep ideas private.",
                "",
                "Key Pillars:",
                "• Instant Room SQLite writes",
                "• Zero cloud lock-in (BYOK)",
            ]
            for li, ln in enumerate(lines):
                col = AMBER if ln.startswith("Key") else (TEXT_MAIN if li < 4 else TEXT_MUTED)
                d.text((sx + 30, sy + 210 + li * 36), ln, font=f_card_b, fill=(*col, 255))

            # Voice Recorder Capsule with crisp Play Triangle
            d.rounded_rectangle((sx + 28, sy + 530, sx + sw - 28, sy + 628), radius=26, fill=(*SLATE_CARD, 255), outline=(*JADE, 175), width=2)
            play_cx, play_cy = sx + 72, sy + 579
            d.ellipse((play_cx - 26, play_cy - 26, play_cx + 26, play_cy + 26), fill=(*JADE, 255))
            d.polygon([(play_cx - 7, play_cy - 11), (play_cx - 7, play_cy + 11), (play_cx + 12, play_cy)], fill=(*OBSIDIAN, 255))
            d.text((sx + 116, sy + 552), "Voice Memo • 00:24", font=f_card_t, fill=(*TEXT_MAIN, 255))
            d.text((sx + 116, sy + 584), "M4A AAC • TTS Read-Aloud Ready", font=f_chip, fill=(*JADE, 255))

            # AI Assistant Panel
            d.rounded_rectangle((sx + 28, sy + 656, sx + sw - 28, sy + 962), radius=28, fill=(22, 28, 36, 255), outline=(*AMBER, 165), width=3)
            d.text((sx + 52, sy + 680), "SMART AI STUDIO", font=load_font(22, "bold"), fill=(*AMBER, 255))
            draw_pill(d, sx + sw - 216, sy + 676, "Gemini / Offline", f_chip, (*AMBER_TINT, 255), (*AMBER, 175), (*AMBER_SOFT, 255), 14, 7, 2)

            ai_btns = [("Improve", AMBER), ("Summarize", JADE), ("Checklist", PURPLE), ("Translate", AMBER_SOFT)]
            for idx, (lbl, col) in enumerate(ai_btns):
                bx = sx + 48 + (idx % 2) * 260
                by = sy + 738 + (idx // 2) * 70
                d.rounded_rectangle((bx, by, bx + 240, by + 54), radius=18, fill=(*SLATE_CARD, 255), outline=(*col, 170), width=2)
                draw_text_centered_xy(d, bx + 120, by + 27, lbl, f_chip, (*TEXT_MAIN, 255))

            d.text((sx + 52, sy + 894), "6 AI transformations work offline too.", font=f_chip, fill=(*TEXT_MUTED, 255))

        elif i == 2:
            # Screen 3: Gamification & 25-Sticker Vault
            d.text((sx + 30, sy + 64), "Atelier Vault", font=f_h, fill=(*TEXT_MAIN, 255))
            draw_pill(d, sx + sw - 186, sy + 66, "14d Streak", f_chip, (*AMBER_TINT, 255), (*AMBER, 200), (*AMBER, 255), 18, 9, 2)

            # XP Card
            d.rounded_rectangle((sx + 28, sy + 136, sx + sw - 28, sy + 320), radius=28, fill=(*SLATE_CARD, 255), outline=(*PURPLE, 180), width=3)
            d.text((sx + 52, sy + 160), "Level 7 • Master Scribe", font=load_font(28, "bold"), fill=(*TEXT_MAIN, 255))
            d.text((sx + 52, sy + 202), "680 / 1,000 XP  •  Atomic DataStore", font=f_card_b, fill=(*TEXT_MUTED, 255))
            # Progress Bar
            d.rounded_rectangle((sx + 52, sy + 252, sx + sw - 52, sy + 278), radius=13, fill=(*OBSIDIAN, 255))
            d.rounded_rectangle((sx + 52, sy + 252, sx + 52 + int((sw - 104) * 0.68), sy + 278), radius=13, fill=(*AMBER, 255))

            # Sticker Grid Header
            d.text((sx + 30, sy + 354), "25 Collectible Stickers", font=load_font(26, "bold"), fill=(*TEXT_MAIN, 255))
            d.text((sx + 30, sy + 390), "Unlocked 11 / 25 across 4 rarity tiers", font=f_chip, fill=(*TEXT_MUTED, 255))

            tiers = [
                ("First Spark", "COMMON", JADE),
                ("Night Owl", "RARE", (96, 165, 250)),
                ("Golden Quill", "EPIC", PURPLE),
                ("Chronicle King", "LEGENDARY", AMBER),
                ("Voice Muse", "RARE", (96, 165, 250)),
                ("Vault Guard", "EPIC", PURPLE),
            ]
            cw = (sw - 72) // 2
            f_st_name = load_font(19, "bold")
            for ti, (st_name, rarity, col) in enumerate(tiers):
                cx_box = sx + 28 + (ti % 2) * (cw + 16)
                cy_box = sy + 436 + (ti // 2) * 168
                d.rounded_rectangle((cx_box, cy_box, cx_box + cw, cy_box + 150), radius=24, fill=(*OBSIDIAN_ELEV, 255), outline=(*col, 180), width=2)
                # Vector glyph inside collectible sticker medallion
                icx, icy = cx_box + 42, cy_box + 46
                d.ellipse((icx - 22, icy - 22, icx + 22, icy + 22), fill=(*col, 42), outline=(*col, 230), width=2)
                if ti == 0:
                    # 4-point spark
                    pts = [(icx, icy - 13), (icx + 4, icy - 4), (icx + 13, icy), (icx + 4, icy + 4), (icx, icy + 13), (icx - 4, icy + 4), (icx - 13, icy), (icx - 4, icy - 4)]
                    d.polygon(pts, fill=(*col, 255))
                elif ti == 1:
                    # Crescent moon
                    d.ellipse((icx - 11, icy - 11, icx + 11, icy + 11), fill=(*col, 255))
                    d.ellipse((icx - 4, icy - 13, icx + 14, icy + 7), fill=(*OBSIDIAN_ELEV, 255))
                elif ti == 2:
                    # Quill diamond nib
                    d.polygon([(icx, icy - 13), (icx + 9, icy + 2), (icx, icy + 12), (icx - 9, icy + 2)], fill=(*col, 255))
                    d.ellipse((icx - 2, icy - 1, icx + 2, icy + 3), fill=(*OBSIDIAN_ELEV, 255))
                elif ti == 3:
                    # Crown
                    d.polygon([(icx - 12, icy + 9), (icx - 12, icy - 6), (icx - 5, icy + 1), (icx, icy - 10), (icx + 5, icy + 1), (icx + 12, icy - 6), (icx + 12, icy + 9)], fill=(*col, 255))
                elif ti == 4:
                    # Audio wave bars
                    for bi, bh in enumerate([8, 18, 12, 20, 9]):
                        bx_w = icx - 12 + bi * 6
                        d.rounded_rectangle((bx_w, icy - bh // 2, bx_w + 3, icy + bh // 2), radius=1, fill=(*col, 255))
                else:
                    # Shield
                    d.polygon([(icx, icy - 13), (icx + 11, icy - 7), (icx + 9, icy + 5), (icx, icy + 13), (icx - 9, icy + 5), (icx - 11, icy - 7)], fill=(*col, 255))

                d.text((cx_box + 74, cy_box + 34), st_name, font=f_st_name, fill=(*TEXT_MAIN, 255))
                draw_pill(d, cx_box + 20, cy_box + 88, rarity, load_font(16, "bold"), (*SLATE_CARD, 255), (*col, 190), (*col, 255), 14, 7, 2)

            # Bottom note (exact XY centered)
            d.rounded_rectangle((sx + 28, sy + 952, sx + sw - 28, sy + 1020), radius=22, fill=(*JADE_TINT, 255), outline=(*JADE, 160), width=2)
            draw_text_centered_xy(d, sx + sw / 2.0, sy + 986, "Zero stale-streak bugs • Instant XP popups", f_chip, (*JADE, 255))

        else:
            # Screen 4: Paper Studio Light — Biometric Security & Encrypted Backup
            d.text((sx + 30, sy + 64), "Security Vault", font=f_h, fill=(*PAPER_INK, 255))
            draw_pill(d, sx + sw - 186, sy + 68, "PAPER LIGHT", f_chip, (245, 234, 212, 255), (*PAPER_AMBER, 200), (*PAPER_AMBER, 255), 16, 8, 2)

            # Hero Shield Card
            d.rounded_rectangle((sx + 28, sy + 136, sx + sw - 28, sy + 332), radius=28, fill=(*PAPER_CARD, 255), outline=(*PAPER_AMBER, 190), width=3)
            d.text((sx + 54, sy + 162), "Vault Protected", font=load_font(28, "bold"), fill=(*PAPER_INK, 255))
            d.text((sx + 54, sy + 206), "Salted PBKDF2-SHA256 (120,000 iters)", font=f_card_b, fill=(*PAPER_AMBER, 255))
            d.text((sx + 54, sy + 240), "Constant-time PIN verify + Biometric", font=f_card_b, fill=(*PAPER_MUTED, 255))
            draw_pill(d, sx + 54, sy + 278, "ZERO PLAINTEXT SECRETS", load_font(16, "bold"), (234, 248, 244, 255), (32, 138, 120, 210), (24, 118, 102, 255), 14, 6, 2)

            # Security controls list
            rows = [
                ("Biometric Unlock", "Fingerprint / Face via FragmentActivity", True),
                ("Auto-Lock Timer", "Real inactivity threshold (5 min)", True),
                ("Theme Atelier", "Dark • Paper Light • Pure AMOLED", False),
                ("Encrypted Backup", "AES-256-GCM JSON Export / Restore", True),
            ]
            for ri, (rt, rs, active) in enumerate(rows):
                ry = sy + 358 + ri * 142
                d.rounded_rectangle((sx + 28, ry, sx + sw - 28, ry + 124), radius=24, fill=(*PAPER_CARD, 255), outline=(*PAPER_BORDER, 255), width=2)
                d.text((sx + 52, ry + 26), rt, font=f_card_t, fill=(*PAPER_INK, 255))
                d.text((sx + 52, ry + 64), rs, font=load_font(19, "regular"), fill=(*PAPER_MUTED, 255))
                # Toggle pill
                tx = sx + sw - 116
                ty = ry + 42
                d.rounded_rectangle((tx, ty, tx + 68, ty + 38), radius=19, fill=(*PAPER_AMBER, 255) if active else (208, 202, 192, 255))
                knob_x = tx + 34 if active else tx + 4
                d.ellipse((knob_x, ty + 4, knob_x + 30, ty + 34), fill=(255, 255, 255, 255))

            # Action Button (exact XY centered)
            d.rounded_rectangle((sx + 28, sy + 942, sx + sw - 28, sy + 1018), radius=24, fill=(*PAPER_INK, 255))
            draw_text_centered_xy(d, sx + sw / 2.0, sy + 980, "Export AES-256-GCM Vault Backup", load_font(22, "bold"), (*AMBER_SOFT, 255))

        # Captions below each phone
        cap_t, cap_s, cap_col = captions[i]
        draw_text_centered(d, px + pw / 2, py + ph + 34, cap_t, f_cap_t, (*cap_col, 255))
        draw_text_centered(d, px + pw / 2, py + ph + 78, cap_s, f_cap_s, (*TEXT_MUTED, 255))

    out = img.resize((1600, 760), Image.Resampling.LANCZOS).convert("RGB")
    docs_img = ROOT / "docs" / "images"
    docs_img.mkdir(parents=True, exist_ok=True)
    out.save(docs_img / "moriyumi-v2-screens-showcase.png", optimize=True)
    out.save(ROOT / "website" / "assets" / "moriyumi-v2-screens-showcase.png", optimize=True)


def generate_svg_divider() -> None:
    svg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1200 32" width="1200" height="32" role="img" aria-label="Ink and Amber Atelier divider">
  <defs>
    <linearGradient id="amberFadeL" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#F2B84B" stop-opacity="0"/>
      <stop offset="100%" stop-color="#F2B84B" stop-opacity="0.72"/>
    </linearGradient>
    <linearGradient id="amberFadeR" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#F2B84B" stop-opacity="0.72"/>
      <stop offset="100%" stop-color="#F2B84B" stop-opacity="0"/>
    </linearGradient>
  </defs>
  <rect x="40" y="15.25" width="510" height="1.5" fill="url(#amberFadeL)"/>
  <rect x="650" y="15.25" width="510" height="1.5" fill="url(#amberFadeR)"/>
  <polygon points="600,4 612,16 600,28 588,16" fill="none" stroke="#F2B84B" stroke-width="1.8"/>
  <polygon points="600,9.5 606.5,16 600,22.5 593.5,16" fill="#5CD6C0"/>
  <circle cx="570" cy="16" r="2.2" fill="#F2B84B" opacity="0.8"/>
  <circle cx="630" cy="16" r="2.2" fill="#F2B84B" opacity="0.8"/>
</svg>
"""
    out = ROOT / "docs" / "images" / "divider-atelier.svg"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(svg, encoding="utf-8")


if __name__ == "__main__":
    generate_icons()
    generate_hero_banner()
    generate_screens_showcase()
    generate_svg_divider()
    print("Generated all Moriyumi v2.0.0 visual assets successfully.")
