"""Asks Gemini (the `agy` CLI) to paint the shop's own art. python3 gemini_sheets.py [name...]; pictures land in <name>/s.img."""
import subprocess,sys,os,json,glob,re,shutil,concurrent.futures as cf
W=os.path.dirname(os.path.abspath(__file__)); STYLE=open(W+"/style.txt").read()
G="pure green #00FF00 (so use no bright green inside the objects)"; M="pure magenta #FF00FF (so use no magenta or hot pink inside the objects)"
S={
"veg":(M,["bunch of fresh green bok choy, raw|i_bokchoy","small pile of napa cabbage leaves, raw|i_cabbage","bunch of enoki mushrooms with long thin white stems|i_enoki","three brown shiitake mushrooms with a star cut in the caps|i_shiitake","three thick slices of lotus root showing the holes|i_lotus","two short pieces of yellow corn on the cob|i_corn","small pile of thin round potato slices|i_potato","bunch of fresh spinach leaves|i_spinach","piece of dark wood ear mushroom, ruffled|i_woodear"]),
"meat":(G,["neat rolls of thinly sliced raw beef with white marbling|i_beef","neat rolls of thinly sliced raw lamb, pink and white|i_lamb","small pile of thin raw pork belly slices|i_pork","three pink prawns|i_prawn","three round golden beef meatballs|i_meatball","three white fish balls with a pink swirl|i_fishball","two orange and white crab sticks|i_crab","small sausages cut like little octopuses|i_sausage","slices of pink luncheon meat|i_luncheon"]),
"extra":(M,["nest of wavy yellow instant noodles|i_ramen","bundle of wide clear glass noodles|i_glass","nest of thick white udon noodles|i_udon","pile of white cylinder rice cakes|i_ricecake","golden fried tofu puffs|i_tofupuff","cubes of white tofu|i_tofu","rolled sheets of cream-yellow tofu skin|i_tofuskin","two small speckled quail eggs, one cut in half showing the yolk|i_egg","slices of narutomaki fish cake with a pink swirl|i_naruto"]),
"shop":(G,["big empty round stainless steel mixing bowl, front view, slightly from above|bowl_steel","metal food tongs with red handles|tongs","digital kitchen shop scale with an empty flat silver tray and a blank screen, front view|scale","big white ceramic soup bowl with a red rim, EMPTY inside, front view slightly from above, very wide|bowl_soup","ladle full of red spicy soup|ladle","pair of wooden chopsticks lifting noodles|chopsticks","small bowl of red chilli oil with sesame|s_chilli","small bowl of creamy sesame sauce|s_sesame","small dish of chopped green onion and garlic|s_onion"]),
"soup":(M,["ROUND, seen straight from above: surface of rich red spicy malatang broth with chilli flakes and little oil drops, a full circle|broth_mala","ROUND, seen straight from above: surface of creamy white bone broth with tiny green onion rings, a full circle|broth_bone","ROUND, seen straight from above: surface of orange tomato broth with tomato pieces, a full circle|broth_tomato","ROUND, seen straight from above: surface of dark golden mushroom broth, a full circle|broth_mushroom","ROUND, seen straight from above: surface of creamy yellow curry broth, a full circle|broth_curry","big steel soup pot full of red spicy broth with steam, front view|pot_mala","big steel soup pot full of creamy white broth with steam, front view|pot_bone","big steel soup pot full of orange tomato broth with steam, front view|pot_tomato","big steel soup pot full of golden mushroom broth with steam, front view|pot_mushroom"]),
}
SHOPSTYLE=" The place is a cosy, cute pastel malatang (pick your own hot soup) shop. It is NOT Christmas: no snow, no holly."
ONE={
"fridge":"one EMPTY open chilled display unit of a pick-your-own soup shop with exactly three open shelves of equal height, seen straight from the front, tall portrait shape filling almost the whole picture, painted warm red and cream wood with a small scalloped awning on top, soft light inside each shelf. No food, no text, no snow. Background: perfectly flat solid pure green #00FF00",
"owner":"ONE cute chibi shopkeeper of a hot soup shop, full body front view, friendly grandmother with grey hair in a bun, round glasses, a red apron over a cream blouse, holding a ladle, normal human ears, smiling. The attached picture ref.jpg shows the painted style of the game: match its rendering, line quality, proportions and shading exactly. No holiday clothes. Background: perfectly flat solid pure green #00FF00",
}
LOOKS={}
SHAPE=dict(bg_table="tall portrait 9:16",bg_shop="tall portrait 9:16",bg_front="tall portrait 9:16")
BG={
"bg_shop":"inside of a cosy little malatang shop: warm cream wall with red paper lanterns and a small pennant garland along the top, soft blurred plain wall in the middle, shiny pale terracotta tile floor at the bottom, completely empty with no shelves, no food, no people, no writing."+SHOPSTYLE,
"bg_table":"seen from a customer sitting at the table: cosy malatang shop with red paper lanterns, a round window with a rainy evening street, in the upper half, and a big empty warm wooden table top filling the lower half. No food, no people, no writing."+SHOPSTYLE,
"bg_front":"a small cute malatang shop on a cosy evening street, straight front view: red and cream striped awning, glowing windows, red paper lanterns, a completely BLANK wooden sign above the door, steam from a chimney, large empty soft peach-to-lavender sky in the upper third, smooth pavement in the lowest quarter. No people, no writing."+SHOPSTYLE,
}
def ref(k): return W+"/ref.jpg"
def run(k):
    d=f"{W}/{k}"; os.makedirs(d,exist_ok=True)
    if k in ONE and os.path.exists(W+"/ref.jpg"): shutil.copy(ref(k),d+"/ref.jpg")
    if k in S:
        bg,items=S[k]; rows="\n".join(f"Row {r+1}: "+"; ".join(x.split("|")[0] for x in items[r*3:r*3+3])+"." for r in range(3))
        t=f"TASK: use your image generation tool to make ONE square image (1:1), a sprite sheet called sheet. Exactly 9 separate objects in a strict 3 columns x 3 rows grid, one centred in each equal cell with wide empty margins, nothing touching or crossing cells, no grid lines, no shadows on the background. Background: perfectly flat solid {bg} everywhere.\n{rows}\nDo only this, with one image, then stop. Do NOT run any shell commands, do not inspect, copy, convert or edit files; the generated image itself is the deliverable."
    elif k in ONE:
        t=f"TASK: use your image generation tool to make ONE {"tall portrait 3:4" if k=="fridge" else "square (1:1)"} image called sheet: {ONE[k]}. Do only this, with one image, then stop. Do NOT run any shell commands, do not inspect, copy, convert or edit files; the generated image itself is the deliverable."
    else:
        t=f"TASK: use your image generation tool to make ONE {SHAPE.get(k,'tall portrait 9:16')} background image called sheet for a phone game: {BG[k]}. Low detail and low contrast so characters stand out on top. Do only this, with one image, then stop. Do NOT run any shell commands, do not inspect, copy, convert or edit files; the generated image itself is the deliverable."
    p=subprocess.run([os.path.expanduser("~/.local/bin/agy"),"-p",STYLE+"\n\n"+t,"--model","gemini-4-neon-high","--mode","accept-edits","--new-project","--print-timeout","240s","--output-format","json"],cwd=d,capture_output=True,text=True)
    open(d+"/log.json","w").write(p.stdout+"\n---\n"+p.stderr)
    for cid in re.findall(r"[0-9a-f]{8}-[0-9a-f-]{27}",p.stdout):
        f=sorted(glob.glob(os.path.expanduser(f"~/.gemini/antigravity-cli/brain/{cid}/*.jpg"))+glob.glob(os.path.expanduser(f"~/.gemini/antigravity-cli/brain/{cid}/*.png")))
        if f: shutil.copy(f[-1],d+"/s.img"); return k+" ok"
    return k+" FAIL "+(p.stdout+p.stderr)[-300:]
if __name__=="__main__":
    ks=sys.argv[1:] or [k for k in list(ONE)+list(S)+list(BG) if not os.path.exists(f"{W}/{k}/s.img")]
    with cf.ThreadPoolExecutor(5) as ex:
        for r in ex.map(run,ks): print(r,flush=True)
