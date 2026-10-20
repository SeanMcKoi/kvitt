"""Generate mock Norwegian grocery receipts for exercising the OCR upload.

Each receipt is written as a clean PNG "scan", and some also as a JPG that
imitates a phone photo (tilt, keystone, uneven light, noise). expected.json
holds what is printed on each receipt so parser output can be compared to it.

Usage:
    pip install pillow
    python generate_mock_receipts.py [out_dir]

Store chains are real (merchant detection depends on them); addresses,
org numbers, phone numbers and receipt numbers are made up.
"""

import json
import random
import sys
from dataclasses import dataclass, field
from datetime import datetime
from decimal import Decimal, ROUND_HALF_UP
from pathlib import Path

from PIL import Image, ImageDraw, ImageEnhance, ImageFilter, ImageFont

WIDTH = 42  # characters per line, typical for 80mm thermal paper
FONT_SIZE = 36
LINE_SPACING = 1.0
# Thermal printer fonts are tall and narrow. Loose, wide text makes Tesseract's
# default page segmentation split names and prices into separate columns.
SQUEEZE = 0.7
MARGIN = 48
MAX_TILT = 4  # degrees, photo variants
KEYSTONE = (0.02, 0.05)  # top-edge inset as a share of width

DEFAULT_OUT = Path(__file__).resolve().parents[1] / "src/test/resources/mock-receipts"

# Monospace fonts with an unslashed zero, like thermal printers use. A slashed
# zero (Consolas, DejaVu) gets read as Ø by Tesseract's Norwegian model.
FONT_CANDIDATES = ["C:/Windows/Fonts/lucon.ttf", "/usr/share/fonts/truetype/liberation/LiberationMono-Regular.ttf",
                   "/Library/Fonts/Courier New.ttf"]


def load_font(size):
    for path in FONT_CANDIDATES:
        if Path(path).exists():
            return ImageFont.truetype(path, size)
    raise SystemExit("No monospace font found; add one to FONT_CANDIDATES")


def money(value):
    return Decimal(value).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)


def fmt(value):
    return f"{money(value):.2f}".replace(".", ",")


# ---------- receipt model ----------

@dataclass
class Item:
    name: str
    price: Decimal          # line total, excluding pant
    vat: int = 15
    quantity: Decimal = Decimal(1)
    detail: str | None = None
    pant: Decimal | None = None


def item(name, price, vat=15, pant=None):
    return Item(name, money(price), vat, pant=money(pant) if pant else None)


def weighed(name, kg, per_kg, vat=15):
    kg = Decimal(kg)
    return Item(name, money(kg * Decimal(per_kg)), vat, quantity=kg,
                detail=f"{str(kg).replace('.', ',')} kg x kr {fmt(per_kg)}")


def multi(name, qty, unit, vat=15, pant_each=None):
    pant = money(Decimal(pant_each) * qty) if pant_each else None
    return Item(name, money(Decimal(unit) * qty), vat, quantity=Decimal(qty),
                detail=f"{qty} X {fmt(unit)}", pant=pant)


@dataclass
class Receipt:
    slug: str
    merchant: str
    when: datetime
    layout: str
    items: list
    store: dict = field(default_factory=dict)
    photo: bool = False

    @property
    def total(self):
        return sum((i.price + (i.pant or 0) for i in self.items), Decimal(0))

    @property
    def count(self):
        # weighed goods count as one article
        return sum(int(i.quantity) if i.detail and "kg" not in i.detail else 1 for i in self.items)

    def vat_groups(self):
        groups = {}
        for i in self.items:
            groups[i.vat] = groups.get(i.vat, Decimal(0)) + i.price
            if i.pant:
                groups[25] = groups.get(25, Decimal(0)) + i.pant
        rows = []
        for rate in sorted(groups):
            gross = groups[rate]
            base = money(gross / (1 + Decimal(rate) / 100))
            rows.append((rate, base, gross - base, gross))
        return rows


# ---------- text layout ----------

def lr(left, right):
    return f"{left}{right:>{WIDTH - len(left)}}"


def rule(ch="-"):
    return ch * WIDTH


def item_line(name, vat, price):
    vat_col = f"{vat}%" if vat is not None else ""
    return f"{name[:26]:<26}{vat_col:>5}{price:>11}"


def item_lines(items, with_vat=True, pant_label="+ PANT"):
    out = []
    for i in items:
        out.append(item_line(i.name, i.vat if with_vat else None, fmt(i.price)))
        if i.detail:
            out.append("  " + i.detail)
        if i.pant:
            out.append(item_line(pant_label, 25 if with_vat else None, fmt(i.pant)))
    return out


def mva_table(r, with_sum):
    rows = r.vat_groups()
    lines = [f"{'Mva%':<8}{'Grunnlag':>12}{'Mva':>10}{'Totalt':>12}"]
    for rate, base, vat, gross in rows:
        lines.append(f"{fmt(rate):<8}{fmt(base):>12}{fmt(vat):>10}{fmt(gross):>12}")
    if with_sum and len(rows) > 1:
        base_sum = sum(row[1] for row in rows)
        vat_sum = sum(row[2] for row in rows)
        lines.append(f"{'':<8}{'--------':>12}{'-------':>10}{'--------':>12}")
        lines.append(f"{'SUM':<8}{fmt(base_sum):>12}{fmt(vat_sum):>10}{fmt(r.total):>12}")
    return lines


# Each layout returns (text, font, align) tuples; font is reg/bold/logo/title.

def norgesgruppen_layout(r):
    s = r.store
    d = r.when
    L = [("Salgskvittering", "bold", "center"),
         (s["name"], "reg", "center"),
         (f"ORG.NR. {s['org']} MVA", "reg", "center"),
         ("Foretaksregisteret", "reg", "center"),
         (s["address"], "reg", "center"),
         ("", "reg", "left"),
         (lr(d.strftime("%d.%m.%y %H:%M"), f"Kasse:{s['till']}"), "reg", "left"),
         (lr(f"Kvitt:{s['receipt_no']}", "OperNr:014"), "reg", "left"),
         (lr(f"Serienr.:{s['serial']}", f"Id:{s['id']}"), "reg", "left"),
         (rule(), "reg", "left")]
    L += [(t, "reg", "left") for t in item_lines(r.items)]
    if s.get("trumf"):
        L.append(("TRUMF REGISTRERT", "reg", "left"))
    L += [(rule(), "reg", "left"),
          (lr(f"Sum {r.count} varer", fmt(r.total)), "reg", "left"),
          (lr("", "======="), "reg", "left"),
          ("", "reg", "left"),
          (lr("BANK", fmt(r.total)), "bold", "left"),
          ("", "reg", "left")]
    L += [(t, "reg", "left") for t in mva_table(r, with_sum=True)]
    if s.get("trumf"):
        L.append((f"Trumf-grunnlag denne handel: {fmt(r.total)}", "bold", "left"))
    L += [("", "reg", "left"), ("Takk for handelen!", "reg", "center")]
    return L


def rema_layout(r):
    s = r.store
    d = r.when
    L = [("REMA 1000", "logo", "center"),
         ("", "reg", "left"),
         (s["name"], "reg", "center"),
         (s["owner"], "reg", "center"),
         (s["address"], "reg", "center"),
         (f"ORG NR. {s['org']} MVA", "reg", "center"),
         ("Foretaksregisteret", "reg", "center"),
         (f"TLF: {s['phone']}", "reg", "center"),
         ("", "reg", "left"),
         (lr(d.strftime("%d.%m.%y %H:%M"), f"Kasse:{s['till']}"), "reg", "left"),
         (lr(f"Kvitt:{s['receipt_no']}", "OperNr:002"), "reg", "left"),
         (rule(), "reg", "left")]
    L += [(t, "reg", "left") for t in item_lines(r.items, pant_label="PANT")]
    L += [(rule(), "reg", "left"),
          (f"Sum {r.count} varer", "reg", "left"),
          (lr("", fmt(r.total)), "reg", "left"),
          (lr("", "======="), "reg", "left"),
          ("BANK", "bold", "left"),
          (lr("", fmt(r.total)), "reg", "left"),
          ("", "reg", "left")]
    L += [(t, "reg", "left") for t in mva_table(r, with_sum=True)]
    L += [("", "reg", "left"),
          (f"BAX: {s['bax']}", "reg", "left"),
          (d.strftime("%d/%m/%Y %H:%M"), "reg", "left")]
    return L


def coop_layout(r):
    s = r.store
    d = r.when
    L = [(s["chain"], "title", "center"),
         (s["name"], "reg", "center"),
         (s["address"], "reg", "center"),
         (f"Org.nr: NO {s['org']} MVA", "reg", "center"),
         (f"Tlf: {s['phone']}", "reg", "center"),
         (rule("="), "reg", "left"),
         (lr(f"Dato: {d.strftime('%d.%m.%Y')}", f"Kl: {d.strftime('%H:%M')}"), "reg", "left"),
         (lr(f"Kasse: {s['till']}", f"Kvittering: {s['receipt_no']}"), "reg", "left"),
         (rule("="), "reg", "left")]
    L += [(t, "reg", "left") for t in item_lines(r.items, with_vat=False, pant_label="Pant")]
    L += [(rule(), "reg", "left"),
          (lr(f"TOTALT {r.count} VARER", fmt(r.total)), "bold", "left"),
          ("", "reg", "left"),
          (lr("Bankkort", fmt(r.total)), "reg", "left"),
          ("Kort: ************4471  BankAxept", "reg", "left"),
          ("", "reg", "left")]
    L += [(t, "reg", "left") for t in mva_table(r, with_sum=False)]
    L += [("", "reg", "left"),
          ("Medlem: Kjøpeutbytte opptjent", "reg", "left"),
          (lr("denne handelen", fmt(r.total * Decimal("0.015"))), "reg", "left"),
          ("", "reg", "left"),
          ("Takk for handelen!", "reg", "center"),
          ("Velkommen igjen", "reg", "center")]
    return L


LAYOUTS = {"norgesgruppen": norgesgruppen_layout, "rema": rema_layout, "coop": coop_layout}


# ---------- rendering ----------

def render(lines, ink=(17, 17, 17), paper=(255, 255, 255)):
    fonts = {"reg": load_font(FONT_SIZE), "bold": load_font(FONT_SIZE),
             "title": load_font(44), "logo": load_font(76)}
    char_w = fonts["reg"].getlength("M")
    width = int(char_w * WIDTH) + 2 * MARGIN
    heights = [int(fonts[f].size * LINE_SPACING) for _, f, _ in lines]
    height = sum(heights) + 2 * MARGIN + 40

    img = Image.new("RGB", (width, height), paper)
    draw = ImageDraw.Draw(img)
    y = MARGIN + 20
    for (text, font_key, align), h in zip(lines, heights):
        font = fonts[font_key]
        x = MARGIN
        if align == "center":
            x = (width - font.getlength(text)) / 2
        if font_key == "logo":
            # outlined block letters like the REMA logo
            draw.text((x, y), text, font=font, fill=paper, stroke_width=4, stroke_fill=ink)
        else:
            # faux bold: the regular font stroked by a pixel
            stroke = 1 if font_key in ("bold", "title") else 0
            draw.text((x, y), text, font=font, fill=ink, stroke_width=stroke, stroke_fill=ink)
        y += h
    return img.resize((int(width * SQUEEZE), height), Image.Resampling.LANCZOS)


def photograph(scan, rng):
    """Make a clean scan look like a phone photo of a slightly crumpled thermal receipt."""
    w, h = scan.size
    paper = scan.convert("RGB")

    # faded thermal print: lighten towards the bottom
    fade = Image.linear_gradient("L").resize((w, h)).point(lambda v: int(v * 0.35))
    paper = Image.composite(Image.new("RGB", (w, h), (244, 242, 236)), paper, fade)
    paper = paper.filter(ImageFilter.GaussianBlur(0.7))

    # keystone: top edge slightly narrower than the bottom
    inset = int(w * rng.uniform(*KEYSTONE))
    paper = paper.transform((w, h), Image.Transform.QUAD,
                            (-inset, 0, 0, h, w, h, w + inset, 0),
                            resample=Image.Resampling.BICUBIC, fillcolor=(0, 0, 0))
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).polygon([(inset, 0), (0, h), (w, h), (w - inset, 0)], fill=255)
    paper.putalpha(mask)

    angle = rng.uniform(-MAX_TILT, MAX_TILT)
    paper = paper.rotate(angle, expand=True, resample=Image.Resampling.BICUBIC)

    pad = 90
    bg_w, bg_h = paper.width + 2 * pad, paper.height + 2 * pad
    bg = Image.linear_gradient("L").rotate(90).resize((bg_w, bg_h)).point(lambda v: 70 + v // 4)
    bg = Image.merge("RGB", (bg, bg.point(lambda v: v - 6), bg.point(lambda v: v - 14)))
    bg.paste(paper, (pad, pad), paper)

    # uneven lighting from one corner
    light = Image.radial_gradient("L").resize((bg_w * 2, bg_h * 2))
    ox, oy = rng.randint(0, bg_w), rng.randint(0, bg_h)
    light = light.crop((ox, oy, ox + bg_w, oy + bg_h)).point(lambda v: int(v * 0.55))
    bg = Image.composite(ImageEnhance.Brightness(bg).enhance(0.55), bg, light)

    noise = Image.effect_noise((bg_w, bg_h), 22).convert("RGB")
    bg = Image.blend(bg, noise, 0.07)
    return bg.filter(ImageFilter.GaussianBlur(0.5))


# ---------- receipts ----------

RECEIPTS = [
    Receipt("kiwi_solli", "KIWI", datetime(2026, 10, 18, 17, 42), "norgesgruppen", photo=True, store={
        "name": "KIWI 512 SOLLI", "org": "912 345 678", "address": "THOMAS HEFTYES GATE 2",
        "till": "002", "receipt_no": "118204", "serial": "504112", "id": "000512-002", "trumf": True,
    }, items=[
        item("TINE LETTMELK 1L", "22.90"),
        item("GROVBRØD HJEMMEBAKT 750G", "39.90"),
        item("NORVEGIA 1KG", "129.90"),
        item("EGG 12STK FRITTGÅENDE", "54.90"),
        item("KYLLINGFILET 1KG F.PRICE", "119.00"),
        weighed("BANANER", "0.846", "27.90"),
        item("COCA-COLA ZERO 1,5L", "32.90", pant="3.00"),
        item("TACOKRYDDER 28G", "9.90"),
        item("TORTILLA 8STK ORIGINAL", "24.90"),
        item("RØMME LETT 300G", "21.90"),
        item("FREIA MELKESJOKOLADE 200G", "44.90"),
        item("TOALETTPAPIR 8PK", "64.90", vat=25),
    ]),
    Receipt("rema_grunerlokka", "REMA 1000", datetime(2026, 10, 12, 10, 50), "rema", photo=True, store={
        "name": "REMA 1000 GRÜNERLØKKA", "owner": "Matsenteret Øst AS", "address": "THORVALD MEYERS GATE 64",
        "org": "923 456 789", "phone": "22 00 00 00", "till": "004", "receipt_no": "38296",
        "bax": "452193-71404767",
    }, items=[
        item("LETTMELK 1,75L", "29.90"),
        item("KNEKKEBRØD GROVT 520G", "32.40"),
        item("PÅLEGGSKINKE 200G", "34.90"),
        item("GULROT 1 KG BEGER", "19.90"),
        item("AVOKADO 2PK", "29.90"),
        item("PASTA PENNE 1KG", "22.90"),
        item("TOMATSAUS BASILIKUM 500G", "18.90"),
        item("KAFFE FILTERMALT 500G", "69.90"),
        item("PEPSI MAX 0,5L", "22.90", pant="2.00"),
        item("OPPVASKMIDDEL 500ML", "27.90", vat=25),
        item("TANNKREM 75ML", "24.90", vat=25),
    ]),
    Receipt("meny_majorstuen", "MENY", datetime(2026, 10, 15, 18, 5), "norgesgruppen", store={
        "name": "MENY 1103 MAJORSTUEN", "org": "934 567 890", "address": "KIRKEVEIEN 64",
        "till": "006", "receipt_no": "90417", "serial": "771203", "id": "001103-006", "trumf": True,
    }, items=[
        weighed("LAKSEFILET FERSK", "0.412", "249.00"),
        weighed("POTET ALMUE", "1.135", "24.90"),
        weighed("EPLER RØDE", "0.688", "39.90"),
        multi("YOGHURT VANILJE 4X125G", 2, "26.90"),
        item("SURDEIGSBRØD", "52.00"),
        item("JARLSBERG 450G", "79.90"),
        item("SMØR 250G", "39.90"),
        multi("SITRON", 2, "7.90"),
        item("KVIKK LUNSJ 6PK", "49.90"),
        multi("FARRIS NATURELL 1,5L", 3, "24.90", pant_each="3.00"),
        item("SERVIETTER 50STK", "29.90", vat=25),
    ]),
    Receipt("coop_extra_lillestrom", "COOP EXTRA", datetime(2026, 10, 8, 16, 24), "coop", store={
        "chain": "Coop Extra", "name": "Coop Extra Lillestrøm", "address": "Lillestrøm torg 2, 2000 Lillestrøm",
        "org": "945 678 901", "phone": "64 00 00 00", "till": "3", "receipt_no": "77812",
    }, items=[
        item("HELMELK 1L", "21.90"),
        item("FULLKORNSPASTA 500G", "19.90"),
        item("KJØTTDEIG 400G", "49.90"),
        item("LØK GUL 1KG", "17.90"),
        item("HVITLØK 3PK", "14.90"),
        multi("KNUSTE TOMATER 400G", 2, "11.90"),
        item("PARMESAN 100G", "44.90"),
        item("APPELSINJUICE 1L", "32.90"),
        item("VASKEPULVER COLOR 1KG", "89.90", vat=25),
        item("KATTEMAT 12X85G", "79.90", vat=25),
    ]),
    Receipt("bunnpris_moldegata", "BUNNPRIS", datetime(2026, 10, 3, 21, 17), "norgesgruppen", photo=True, store={
        "name": "BUNNPRIS MOLDEGATA", "org": "956 789 012", "address": "KONGENS GATE 9",
        "till": "001", "receipt_no": "20931", "serial": "118840", "id": "000377-001",
    }, items=[
        item("SOLO 0,5L", "24.90", pant="2.00"),
        multi("SKOLEBRØD", 2, "18.90"),
        item("GRILLPØLSER 600G", "54.90"),
        item("PØLSEBRØD 8STK", "22.90"),
        item("SENNEP 490G", "26.90"),
        item("KETCHUP 1KG", "39.90"),
        item("POTETGULL SALT 250G", "39.90"),
    ]),
]


def expected(r, files):
    return {
        "files": files,
        "merchant": r.merchant,
        "date": r.when.date().isoformat(),
        "total": str(r.total),
        "items": [{
            "name": i.name,
            "price": str(i.price),
            "quantity": str(i.quantity),
            "vat": i.vat,
            **({"pant": str(i.pant)} if i.pant else {}),
        } for i in r.items],
    }


def main():
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_OUT
    out.mkdir(parents=True, exist_ok=True)
    rng = random.Random(1830)  # fixed seed: regenerating gives identical files

    manifest = {}
    for r in RECEIPTS:
        scan = render(LAYOUTS[r.layout](r))
        files = [f"{r.slug}.png"]
        scan.save(out / files[0])
        if r.photo:
            files.append(f"{r.slug}_photo.jpg")
            photograph(scan, rng).save(out / files[1], quality=82)
        manifest[r.slug] = expected(r, files)
        print(f"{r.slug:<24} {len(r.items):>2} lines  total {fmt(r.total):>8}  -> {', '.join(files)}")

    (out / "expected.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n",
                                       encoding="utf-8")
    print(f"Wrote {sum(len(m['files']) for m in manifest.values())} images and expected.json to {out}")


if __name__ == "__main__":
    main()
