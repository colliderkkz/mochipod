"""Check the currently visible game shell. Usage: python display.py SERIAL (requires Pillow)."""
import io
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from PIL import Image

adb = ["adb", "-s", sys.argv[1]]
def read(*args):
    return subprocess.check_output([*adb, *args])

read("shell", "uiautomator", "dump", "/data/local/tmp/mochipod-layout.xml")
tree = ET.fromstring(read("exec-out", "cat", "/data/local/tmp/mochipod-layout.xml"))
nodes = [n for n in tree.iter("node") if n.get("package") == "org.mochipod.v3"]
buttons = [n for n in nodes if n.get("class") == "android.widget.Button"]
assert len(buttons) in (0,4), "Open a gameplay page and close any selector"
image = Image.open(io.BytesIO(read("exec-out", "screencap", "-p"))).convert("RGB")
rects = []
for button in buttons:
    l, t, r, b = map(int, re.findall(r"-?\d+", button.get("bounds")))
    assert 0 <= l < r <= image.width and 0 <= t < b <= image.height, button.attrib
    for x, y, right, bottom in rects:
        assert max(l,x) >= min(r,right) or max(t,y) >= min(b,bottom), button.attrib
    rects.append((l,t,r,b))

# Android exposes the unfiltered bitmap rectangle as a separate native View.
lcd_node, = [n for n in nodes if n.get("class") == "android.view.View"
             and not any(n) and n.get("resource-id", "") == ""]
bounds = tuple(map(int, re.findall(r"-?\d+", lcd_node.get("bounds"))))
lcd = image.crop(bounds)
assert lcd.width * 3 == lcd.height * 4, bounds
colors = lcd.getcolors(2)
assert colors is not None and len(colors) == 2, "Expected exactly two LCD colors"
if not buttons:
    shell = next(n for n in nodes if n.get("class")=="android.widget.FrameLayout"
                 and any(child is lcd_node for child in n))
    left,top,right,bottom=map(int,re.findall(r"-?\d+",shell.get("bounds")))
    unit=min((right-left)//4,(bottom-top)//3)
    assert (lcd.width,lcd.height)==(unit*4,unit*3)
    assert abs((bounds[0]-left)-(right-bounds[2]))<=1 and abs((bounds[1]-top)-(bottom-bounds[3]))<=1
    for band in [(left,top,right,bounds[1]),(left,bounds[3],right,bottom)]:
        if band[1]<band[3]:
            fill=image.crop(band).getcolors(1)
            assert fill and fill[0][1] in [color for _,color in colors]
print(f"{image.width}x{image.height}: LCD {lcd.width}x{lcd.height}, two colors, {len(buttons)} shell buttons")
