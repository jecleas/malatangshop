"""Makes the shop's pictures out of Christmas Town's paintings and Microsoft's Fluent 3D food pictures (MIT).
usage: python3 stand_ins.py <christmas_town assets/art> <folder with udon4.png, pot4.png, counter4.png> <folder with fluent pngs> <out>
Those three are 4x enlargements (Real-ESRGAN anime) of the painted udon bowl, syrup pot and counter."""
import sys, os
import numpy as np, cv2
from PIL import Image, ImageFilter
CT, BIG, FL, OUT = [a.rstrip("/") + "/" for a in sys.argv[1:5]]
BROWN = np.array([104, 62, 52])

def load(p): return np.asarray(Image.open(p).convert("RGBA")).copy()
def save(a, name, size=None, q=88):
    im = Image.fromarray(a.clip(0, 255).astype(np.uint8), "RGBA")
    if size: im.thumbnail((size, size), Image.LANCZOS)
    im.save(OUT + name + ".webp", quality=q, method=6)
def ellipse(shape, cx, cy, rx, ry):
    y, x = np.mgrid[0:shape[0], 0:shape[1]]
    return ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
def soft(m, s=1.2): return cv2.GaussianBlur(m.astype(np.float32), (0, 0), s)
def ramp(rgb, dark, mid, light, lo=0.25, hi=0.95):
    """Repaint: the picture's own light and shade, in new colours."""
    v = (rgb[..., :3] @ np.array([.3, .59, .11]) / 255 - lo) / (hi - lo); v = v.clip(0, 1)[..., None]
    d, m, l = (np.array(c, float) for c in (dark, mid, light))
    return np.where(v < .5, d + (m - d) * v * 2, m + (l - m) * (v - .5) * 2)
def largest(m):
    n, lab, st, _ = cv2.connectedComponentsWithStats(m.astype(np.uint8)); return lab == 1 + st[1:, 4].argmax()
def clean_edge(a, w=11):
    """One smooth, even, warm outline."""
    m = largest(a[..., 3] > 128); m[-4:] = False; al = soft(soft(m, 5) > .5, 1.2)
    inner = soft(cv2.erode((al > .5).astype(np.uint8), cv2.getStructuringElement(2, (2 * w + 1,) * 2), borderType=cv2.BORDER_CONSTANT, borderValue=0) > 0, 1.2)[..., None]
    a[..., :3] = a[..., :3] * inner + BROWN * (1 - inner); a[..., 3] = al * 255
    return a

# --- the bowl: back (with its inside), broths, front ---
bowl = load(BIG + "udon4.png"); noodle_src = bowl.copy(); H, W = bowl.shape[:2]
bowl[:138, :, 3] = 0; bowl = clean_edge(bowl)
RIM = ellipse(bowl.shape, 487, 391, 447, 221); SOUP = ellipse(bowl.shape, 487, 436, 425, 190)
x = np.linspace(0, 1, W)[None, :, None]; y = (np.linspace(0, 1, H)[:, None, None] * H - 170) / 440
wall = np.array([222, 190, 182]) * (1 - x) + np.array([252, 232, 214]) * x - 26 * (1 - y.clip(0, 1)) * (x < .55) * (1 - x * 1.8).clip(0, 1)
shade = (ellipse(bowl.shape, 487, 455, 400, 165) < 1); wall = wall - soft(shade, 3)[..., None] * np.array([12, 18, 18])
ins = soft(RIM < 1)[..., None]
empty = bowl.astype(float); empty[..., :3] = empty[..., :3] * (1 - ins) + wall * ins
TOP = 128
save(empty[TOP:], "bowl")
front = bowl.astype(float); fm = soft(RIM >= 1); fm[:391] = 0; front[..., 3] *= fm
save(front[TOP:], "bowl_front")

pot = load(BIG + "pot4.png")
hsv = cv2.cvtColor(pot[..., :3], cv2.COLOR_RGB2HSV)
liquid = (ellipse(pot.shape, 640, 397, 432, 156) < 1) & (hsv[..., 1] > 110)
liquid = largest(cv2.morphologyEx(liquid.astype(np.uint8), cv2.MORPH_CLOSE, np.ones((41, 41))) > 0) & (ellipse(pot.shape, 640, 397, 440, 163) < 1)
pot = clean_edge(pot)
ys, xs = np.where(liquid); y0, y1, x0, x1 = ys.min() + 6, ys.max(), xs.min(), xs.max()
fill = cv2.inpaint(cv2.resize(pot[y0:y1, x0:x1, :3], None, fx=.5, fy=.5), cv2.resize((~liquid[y0:y1, x0:x1]).astype(np.uint8), None, fx=.5, fy=.5), 5, cv2.INPAINT_TELEA)
src = np.where(cv2.erode(liquid[y0:y1, x0:x1].astype(np.uint8), np.ones((9, 9)))[..., None] > 0, pot[y0:y1, x0:x1, :3], cv2.resize(fill, (x1 - x0, y1 - y0)))
surface = np.zeros((H, W, 3), np.uint8); surface[246:626, 62:912] = cv2.resize(src, (850, 380), interpolation=cv2.INTER_CUBIC)
BROTH = {"mala": ((118, 14, 8), (212, 50, 30), (255, 196, 150)), "bone": ((196, 158, 118), (249, 232, 206), (255, 255, 252)),
         "tomato": ((176, 52, 18), (242, 122, 62), (255, 226, 186)), "mushroom": ((84, 50, 24), (168, 112, 60), (246, 218, 166)),
         "curry": ((178, 110, 8), (246, 196, 66), (255, 246, 196))}
px, py = xs.min() - 0, 0
for k, c in BROTH.items():
    b = np.zeros((H, W, 4)); b[..., :3] = ramp(surface, *c, lo=.33, hi=.98)
    b[..., :3] = b[..., :3] * (1 - .35 * soft((SOUP > .93) & (SOUP < 1.05), 2)[..., None])          # a line where soup meets bowl
    b[..., 3] = soft((SOUP < 1) & (RIM < 1)) * 255
    save(b[TOP:], "broth_" + k)
    p = pot.astype(float); m = soft(liquid, 1.5)[..., None]; p[..., :3] = p[..., :3] * (1 - m) + ramp(pot, *c, lo=.33, hi=.98) * m
    yy, xx = np.where(pot[..., 3] > 0); save(p[yy.min():yy.max(), xx.min():xx.max()], "pot_" + k, 460)

# --- noodles, lifted out of the painted udon bowl (the fish cake is covered with noodles from the other side) ---
n = noodle_src.astype(float); cy, cx = 436, 492
naruto = largest(ellipse(n.shape, 357, 405, 134, 116) < 1)
rot = np.zeros_like(n); r = n[cy - 180:cy + 180, cx - 385:cx + 385][::-1, ::-1]; rot[cy - 180:cy + 180, cx - 385:cx + 385] = r
nm = soft(naruto)[..., None]; n = n * (1 - nm) + rot * nm
g = n[..., :3]; cream = (g[..., 2] > 135) & (g[..., 0] > 200) & (ellipse(n.shape, 490, 434, 384, 176) < 1)
nest = largest(cv2.morphologyEx(cream.astype(np.uint8), cv2.MORPH_CLOSE, cv2.getStructuringElement(2, (45, 45))) > 0)
nest = (soft(nest, 6) > .5).astype(np.uint8); cv2.drawContours(nest, cv2.findContours(nest, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)[0], -1, 1, -1); nest = nest > 0; ring = cv2.dilate(nest.astype(np.uint8), cv2.getStructuringElement(2, (17, 17))) > 0
base = n.copy(); im = soft(nest)[..., None]
yy, xx = np.where(ring)
for k, c in {"i_udon": None, "i_ramen": ((166, 96, 20), (250, 204, 84), (255, 244, 176)), "i_glass": ((126, 146, 168), (220, 232, 240), (255, 255, 255)), "i_green": ((62, 104, 40), (160, 202, 104), (232, 248, 186))}.items():
    q = base.copy(); q[..., :3] = (g if c is None else ramp(g, *c, lo=.4, hi=.97))
    edge = BROWN if c is None else np.array(c[0]) * .75
    q[..., :3] = q[..., :3] * im + edge * (1 - im); q[..., 3] = soft(ring) * 255
    save(q[yy.min() - 2:yy.max() + 3, xx.min() - 2:xx.max() + 3], k, 420)

# --- shelves without the snow and holly: the painted foot, turned over, makes a new top ---
for k in ("shelf_hot", "shelf_sweets", "shelf_drinks", "shelf_frozen"):
    s = load(CT + k + ".webp"); foot = s[922:983][::-1]; body = s[138:]
    save(np.concatenate([foot, body]), k)

# --- backgrounds: no snowflakes ---
for name, spots in {"bg_market": [(110, 52, 34), (645, 52, 34), (608, 183, 26), (46, 311, 34)]}.items():
    b = load(CT + name + ".webp"); m = np.zeros(b.shape[:2], np.uint8)
    for sx, sy, sr in spots: cv2.circle(m, (sx, sy), sr, 255, -1)
    b[..., :3] = cv2.inpaint(b[..., :3], m, 7, cv2.INPAINT_TELEA); save(b, name)

# --- food stickers: the painted outline round the 3D food ---
def sticker(name, src=None, fix=None):
    a = load(FL + (src or name) + ".png").astype(np.float32); a = cv2.copyMakeBorder(a, 14, 14, 14, 14, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0))
    if name == "star": a[..., 3] *= largest(a[..., 3] > 60)                 # just the star, no rays
    if fix is not None: a[..., :3] = fix(a[..., :3])
    al = a[..., 3] / 255; m = (al > .5).astype(np.uint8)
    w = soft(al, 9); near = np.stack([cv2.GaussianBlur(a[..., i] * al, (0, 0), 9) for i in range(3)], -1) / np.maximum(w, 1e-3)[..., None]
    edge = near * .42 + BROWN * .12
    ol = soft(cv2.dilate(m, cv2.getStructuringElement(2, (13, 13))) > 0, 1.1)
    out = np.zeros_like(a); t = al[..., None]
    lit = a[..., :3] + (255 - a[..., :3]) * .06
    out[..., :3] = lit * t + edge * (1 - t); out[..., 3] = ol * 255
    ys, xs = np.where(ol > .02); save(out[ys.min():ys.max() + 1, xs.min():xs.max() + 1], name)
def hue(dh, s=1.0, v=1.0):
    def f(c):
        h = cv2.cvtColor((c.clip(0, 255) / 255).astype(np.float32), cv2.COLOR_RGB2HSV); h[..., 0] = (h[..., 0] + dh) % 360; h[..., 1] = (h[..., 1] * s).clip(0, 1); h[..., 2] = (h[..., 2] * v).clip(0, 1)
        return cv2.cvtColor(h, cv2.COLOR_HSV2RGB) * 255
    return f
for k in "i_bokchoy i_broccoli i_corn i_potato i_tomato i_sweetpotato i_beef i_pork i_lamb i_chicken i_prawn i_crab i_naruto i_oden i_dumpling i_egg i_cheese chilli chopsticks star".split(): sticker(k)
sticker("i_mushroom", "i_shiitake", hue(32, .62, .82))
# meat that has been in the soup
for k in ("i_beef", "i_pork", "i_lamb"): sticker(k + "_cooked", k, lambda c: ramp(c, (92, 48, 30), (176, 112, 78), (250, 224, 196), .2, .95))

keep = "carrot m_mochi register bg_kitchen coin".split() + [f"elf_tinsel{p}" for p in ("", "_open")] + [f"look_{l}_{p}" for l in ("royal", "sleepy", "showtime", "snowday_boy") for p in ("happy", "open", "chew")]
c = load(BIG + "counter4.png"); yy, xx = np.where(c[..., 3] > 128); save(c[yy.min():yy.max() + 1, xx.min():xx.max() + 1], "counter")
for k in keep: open(OUT + k + ".webp", "wb").write(open(CT + k + ".webp", "rb").read())
