"""Redraw the launcher artwork on an integer grid. Run with Python and Pillow."""
from pathlib import Path
import re
import zipfile
from PIL import Image, ImageColor, ImageDraw, ImageFont

here = Path(__file__).resolve().parent
res = here.parent / "res"
themes = [
    ("cream", "奶油麻薯", "ffe1c9 fff4dd edc9aa f7b9a4 674234", "paw"),
    ("strawberry", "草莓牛奶", "ffc8e0 ffe9ee e8a7bf fa91ac 69354e", "berry"),
    ("mint", "薄荷苏打", "c2ecdd e4fff1 9bcfba 71d8c4 25564c", "leaf"),
    ("blueberry", "蓝莓奶霜", "e4cdf9 f6edff c4aada b693db 4e3766", "berries"),
    ("lemon", "柠檬布丁", "ffe9a9 fff8d4 ebc58b ffb477 735332", "citrus"),
    ("sea", "海盐汽水", "c6e3ff eaf6ff abc9e4 83c0ed 325676", "bubble"),
    ("silver", "经典银", "dbdbe9 f2f2f9 bbbdce b4b8d1 434452", "paw"),
    ("midnight", "午夜蓝", "7982b8 7a83bb 525f98 f5c6ba 252c51", "moon"),
    ("peach", "蜜桃果冻", "ffd5ca fff1e7 ecc3b3 ffa597 793e37", "peach"),
]
sprite = (here.parents[1]/"src/render/v3-sprites.inc").read_text().split("[V3_MAMETCHI] = { 14, 16, {")[1].split("}")[0]
rows = [int(x, 16) for x in re.findall(r"0x[0-9a-f]+", sprite)]
assert len(rows) == 16
glyphs = dict(M="101 111 111 101 101", o="000 111 101 101 111",
              c="000 111 100 100 111", h="100 100 111 101 101",
              i="1 0 1 1 1", P="110 101 110 100 100", d="001 001 111 101 111")

def blend(a, b, ratio):
    return tuple(round(x+(y-x)*ratio) for x,y in zip(ImageColor.getrgb(a),ImageColor.getrgb(b) if isinstance(b,str) else b))

def star(d,x,y,r,color):
    d.polygon([(x,y-r),(x+1,y-1),(x+r,y),(x+1,y+1),(x,y+r),(x-1,y+1),(x-r,y),(x-1,y-1)],fill=color)

def artwork(palette, motif):
    bg,body,shadow,accent,ink=["#"+v for v in palette.split()]
    light=blend(body,"#ffffff",.66)
    face=Image.new("RGBA",(96,96))
    d=ImageDraw.Draw(face)
    def oval(box,fill,outline=ink,w=1):
        d.ellipse(box,fill=fill,outline=outline,width=w)
    # Metal loop, three linked beads and the dangling five-point charm.
    oval((52,8,69,25),light,ink,2)
    d.ellipse((57,12,65,20),fill=(0,0,0,0),outline=ink)
    for x,y in [(67,13),(72,17),(77,21),(81,26)]:
        oval((x-3,y-3,x+3,y+3),shadow);d.point((x-1,y-1),fill=light)
    d.polygon([(84,27),(86,31),(91,32),(88,36),(88,41),(83,39),(79,41),(79,36),(76,33),(81,32)],fill="#ffeb9a",outline=ink,width=2)
    # Cat-ear shell: flat, stepped rim and inset highlight.
    outline=[(12,60),(15,46),(20,34),(24,26),(28,18),(31,15),(36,15),(40,19),
             (53,18),(58,14),(63,15),(67,21),(69,29),(74,36),(79,48),(82,59),
             (82,68),(79,76),(74,82),(68,87),(59,91),(37,91),(27,87),(19,81),(14,73),(12,68)]
    d.polygon(outline,fill=shadow,outline=ink,width=2)
    d.polygon([(14,59),(18,45),(24,32),(29,21),(32,17),(36,17),(40,21),
               (55,20),(59,16),(62,17),(66,23),(67,30),(73,40),(78,53),(79,64),
               (76,73),(71,81),(61,86),(53,88),(38,88),(28,84),(20,78),(16,69)],fill=body)
    d.line([(16,58),(19,45),(24,35),(28,29)],fill=light,width=2)
    for pts in [[(27,27),(31,19),(34,19),(37,23)],[(55,22),(60,17),(62,18),(66,26)]]:
        d.polygon(pts,fill=accent);d.line(pts[:3],fill=light)
    x=30
    for j,ch in enumerate("MochiPod"):
        y=30+(abs(j-3)//2)
        for dy,line in enumerate(glyphs[ch].split()):
            for dx,bit in enumerate(line):
                if bit=="1": d.point((x+dx,y+dy),fill=ink if motif!="moon" else "#fff2cc")
        x+=len(line)+1
    d.polygon([(x,31),(x+2,32),(x+4,31),(x+4,33),(x+2,35),(x,33)],fill=accent)
    # The original 14 x 16 Mametchi bitmap is copied bit for bit at 2x.
    d.rounded_rectangle((24,38,69,75),radius=4,fill=shadow,outline=ink,width=2)
    d.rounded_rectangle((26,40,67,73),radius=2,fill="#ced5a8")
    d.line([(27,70),(27,42),(65,42)],fill="#bac396")
    for y,bits in enumerate(rows):
        for x in range(14):
            if bits & (1 << (13-x)):
                d.rectangle((33+2*x,42+2*y,34+2*x,43+2*y),fill="#35432f")
    for x,y in [(33,81),(47,84),(61,81)]:
        oval((x-4,y-4,x+4,y+4),shadow)
        oval((x-3,y-3,x+3,y+2),accent,None);d.line((x-2,y-2,x,y-2),fill=light)
    # Enamel motif beside the keys.
    x,y=21,72
    if motif=="paw":
        for dx,dy in [(-2,-2),(0,-3),(2,-2),(0,1)]: oval((x+dx-1,y+dy-1,x+dx+1,y+dy+1),accent,None)
    elif motif in ("berry","peach","citrus"):
        oval((18,70,24,75),accent,None);d.line((21,70,24,68),fill="#739766")
        if motif=="berry": d.point([(19,72),(22,73)],fill=light)
    elif motif=="berries":
        oval((18,70,22,74),accent,None);oval((21,72,25,76),ink,None)
    elif motif=="leaf":
        d.polygon([(18,74),(19,70),(25,68),(24,73)],fill=accent);d.line((19,74,23,70),fill=ink)
    elif motif=="bubble":
        for a,b in [(19,72),(24,69)]: oval((a-2,b-2,a+1,b+1),light,accent)
    else: star(d,21,72,4,"#ffebae")
    background=Image.new("RGB",(96,96),bg)
    g=ImageDraw.Draw(background)
    for y in range(0,96,8):
        for x in range((y//8%2)*8,96,16):g.rectangle((x,y,x+7,y+7),fill=blend(bg,light,.25))
    for x,y,r in [(12,20,5),(8,31,3),(82,80,4),(78,88,2)]:star(g,x,y,r,"#fff5c4")
    if motif=="moon":
        g.ellipse((5,7,14,17),fill="#fff0ac");g.ellipse((9,5,16,14),fill=bg)
    full=background.convert("RGBA");full.alpha_composite(face)
    mask=Image.new("L",full.size);ImageDraw.Draw(mask).rounded_rectangle((0,0,95,95),16,fill=255)
    full.putalpha(mask)
    return full,face,background,ink

def save(image,folder,name):
    folder.mkdir(exist_ok=True,parents=True);image.save(folder/(name+".png"))

def generate():
    sheet=Image.new("RGB",(828,915),"#fffaf4")
    text=ImageDraw.Draw(sheet)
    font=ImageFont.truetype("C:/Windows/Fonts/msyh.ttc",21)
    for i,(key,label,palette,motif) in enumerate(themes):
        icon,face,bg,ink=artwork(palette,motif)
        save(icon,res/"drawable-nodpi","pixel_"+key)
        tile=icon.resize((240,240),Image.Resampling.NEAREST)
        x=18+i%3*276;y=12+i//3*305
        sheet.paste(tile,(x,y),tile);text.text((x+120,y+264),label,font=font,anchor="mm",fill=ink)
        # Outer adaptive layer accommodates launcher parallax. Place the central
        # 96px composition in a 144px canvas; launcher viewport is its middle 2/3.
        for suffix,layer in [("fg",face),("bg",bg)]:
            layer_canvas=Image.new("RGBA",(144,144),bg.getpixel((0,0)) if suffix=="bg" else (0,0,0,0))
            layer_canvas.paste(layer,(24,24))
            save(layer_canvas,res/"drawable-nodpi",key+"_"+suffix)
        # White ink only, preserving the LCD pet and openings at themed sizes.
        mono=Image.new("RGBA",(144,144))
        for y in range(96):
            for x in range(96):
                v=face.getpixel((x,y))
                if v[3] and v[:3] in (ImageColor.getrgb(ink),(53,67,47)):
                    mono.putpixel((24+x,24+y),(255,255,255,255))
        save(mono,res/"drawable-nodpi",key+"_mono")
        circ=icon.copy();mask=Image.new("L",icon.size);ImageDraw.Draw(mask).ellipse((0,0,95,95),fill=255)
        circ.putalpha(mask)
        for dpi,size in [("mdpi",48),("hdpi",72),("xhdpi",96),("xxhdpi",144),("xxxhdpi",192)]:
            for suffix,img in [("",icon),("_round",circ)]:
                save(img.resize((size,size),Image.Resampling.NEAREST),res/("mipmap-"+dpi),key+suffix)
        for version in (26,33):
            folder=res/f"mipmap-anydpi-v{version}";folder.mkdir(exist_ok=True)
            layers=[("background","bg"),("foreground","fg")]
            if version==33:layers.append(("monochrome","mono"))
            xml='<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            for tag,suffix in layers:
                xml+=f'    <{tag}><bitmap android:src="@drawable/{key}_{suffix}" android:filter="false" android:gravity="fill"/></{tag}>\n'
            for suffix in ("","_round"):(folder/(key+suffix+".xml")).write_text(xml+'</adaptive-icon>\n',encoding="utf8")
    sheet.save(here/"preview.png")
    with zipfile.ZipFile(here/"MochiPod-pixels.zip","w") as archive:
        for i,(key,label,_,_) in enumerate(themes,1):
            entry=zipfile.ZipInfo(f"{i:02d}-{label}.png")
            pixels=(res/"drawable-nodpi"/("pixel_"+key+".png")).read_bytes()
            archive.writestr(entry,pixels,compress_type=zipfile.ZIP_DEFLATED)

if __name__=="__main__":
    generate()
