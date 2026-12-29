# Genera los iconos a partir del logo real de PadelPulse (logo.png 512x512 del movil).
# Uso: python3 tools/make_icons.py <ruta a logo.png>
import sys
from PIL import Image, ImageDraw

src = Image.open(sys.argv[1]).convert("RGBA")

# Tienda: el logo completo
src.resize((500, 500), Image.LANCZOS).convert("RGB").save("store/icon_500x500.png")
src.resize((128, 128), Image.LANCZOS).convert("RGB").save("store/icon_128x128.png")

# Reloj: solo la cabeza de la pala (el texto no se leeria a 70 px), en circulo negro
crop = src.crop((18, 0, 358, 340)).resize((280, 280), Image.LANCZOS)
big = Image.new("RGBA", (280, 280), (0, 0, 0, 0))
mask = Image.new("L", (280, 280), 0)
ImageDraw.Draw(mask).ellipse((0, 0, 279, 279), fill=255)
big.paste(crop, (0, 0), mask)
big.resize((70, 70), Image.LANCZOS).save("resources/drawables/launcher_icon.png")
print("ok")
