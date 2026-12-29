# Imagen de cabecera de la tienda (1440x720) y capturas redondas para la ficha.
# Uso: python3 tools/make_hero.py <logo.png>   (antes: node tools/capture.js)
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont

FONT = "/usr/share/fonts/opentype/inter/InterDisplay-Bold.otf"
def font(size, path=FONT):
    try: return ImageFont.truetype(path, size)
    except OSError: return ImageFont.truetype("DejaVuSans-Bold.ttf", size)

def round_watch(shot_path, d):
    """Captura dentro de una esfera redonda con bisel, como el reloj."""
    shot = Image.open(shot_path).convert("RGB").resize((d, d), Image.LANCZOS)
    pad = int(d * 0.09)
    out = Image.new("RGBA", (d + 2 * pad, d + 2 * pad), (0, 0, 0, 0))
    g = ImageDraw.Draw(out)
    g.ellipse((0, 0, d + 2 * pad - 1, d + 2 * pad - 1), fill=(34, 34, 34, 255))
    g.ellipse((pad // 3, pad // 3, d + 2 * pad - pad // 3, d + 2 * pad - pad // 3), fill=(18, 18, 18, 255))
    mask = Image.new("L", (d, d), 0); ImageDraw.Draw(mask).ellipse((0, 0, d - 1, d - 1), fill=255)
    out.paste(shot, (pad, pad), mask)
    return out

def lang_texts(lang):
    if lang == "es":
        return ("Marcador de pádel", "en tu reloj", "Gratis · Sin conexión · Sin anuncios")
    return ("Padel scoreboard", "on your wrist", "Free · Offline · No ads")

logo = Image.open(sys.argv[1]).convert("RGBA")
for lang in ("es", "en"):
    W, H = 1440, 720
    img = Image.new("RGB", (W, H), (5, 5, 5))
    glow = Image.new("RGB", (W, H), (0, 0, 0))
    ImageDraw.Draw(glow).ellipse((760, 40, 1440, 720), fill=(0, 120, 64))
    img = Image.blend(img, glow.filter(ImageFilter.GaussianBlur(160)), 0.55)
    img.paste(logo.resize((250, 250), Image.LANCZOS), (90, 70), logo.resize((250, 250), Image.LANCZOS))
    g = ImageDraw.Draw(img)
    t1, t2, t3 = lang_texts(lang)
    g.text((90, 360), t1, font=font(64), fill=(240, 240, 240))
    g.text((90, 435), t2, font=font(64), fill=(0, 253, 135))
    g.text((92, 530), t3, font=font(30), fill=(150, 150, 150))
    w1 = round_watch(f"store/screenshots/02_partido_{lang}_fr265.png", 330)
    w2 = round_watch(f"store/screenshots/04_tiebreak_{lang}_fr265.png", 270)
    img.paste(w2, (1100, 300), w2)
    img.paste(w1, (790, 120), w1)
    img.save(f"store/hero_1440x720_{lang}.png")

    # Capturas redondas para la ficha (fondo negro, 600x600)
    for name in ("01_inicio", "02_partido", "03_ventaja", "04_tiebreak", "06_fin"):
        wt = round_watch(f"store/screenshots/{name}_{lang}_fr265.png", 480)
        bg = Image.new("RGB", (600, 600), (5, 5, 5))
        bg.paste(wt, ((600 - wt.width) // 2, (600 - wt.height) // 2), wt)
        bg.save(f"store/screenshots/ficha_{name}_{lang}.png")
print("ok")
