"""
Tiny Lottie toolkit used by build.py. Standard library only.

A Lottie file is JSON: a list of layers, each holding shapes (paths, circles,
rectangles) plus a transform. Any number in it can be a list of keyframes.
"""
import json
import re

VOID, COAL, EMBER, SCAR = "#0B0909", "#151112", "#1F1718", "#3A2A2C"
MAROON_DEEP, MAROON, BLOOD, RAGE = "#4A0E12", "#7A1419", "#B3141B", "#E3192B"
NEON, GOLD, AMBER, BONE, ASH = "#FF3B47", "#F5B700", "#FF8A00", "#F2ECE4", "#A89A9B"


def rgb(hex_color):
    return [round(int(hex_color[i:i + 2], 16) / 255, 4) for i in (1, 3, 5)] + [1]


def _r(v):
    return [round(x, 2) for x in v] if isinstance(v, (list, tuple)) else round(v, 2)


def _is_keys(v):
    return isinstance(v, dict)


def val(v, ease=0.42):
    """A plain value, or a dict {frame: value} which becomes eased keyframes."""
    if _is_keys(v) and "k" in v:
        return v  # already a finished Lottie value
    if not _is_keys(v):
        return {"a": 0, "k": _r(v)}
    items = sorted(v.items())
    keys = []
    for i, (t, x) in enumerate(items):
        x = list(x) if isinstance(x, (list, tuple)) else [x]
        k = {"t": t, "s": _r(x)}
        if i < len(items) - 1:
            k["o"] = {"x": [ease], "y": [0]}
            k["i"] = {"x": [1 - ease], "y": [1]}
        keys.append(k)
    return {"a": 1, "k": keys}


# ---------- paths ----------

def parse(d):
    """SVG path text (absolute M L H V C Q Z) -> list of Lottie beziers."""
    tokens = re.findall(r"[MLHVCQZ]|-?\d*\.?\d+", d)
    out, cur, cmd, i = [], None, None, 0
    x = y = 0.0

    def num():
        nonlocal i
        i += 1
        return float(tokens[i - 1])

    while i < len(tokens):
        if tokens[i].isalpha():
            cmd = tokens[i]
            i += 1
        if cmd == "Z":
            cur["c"] = True
            # a closing point drawn on top of the start point would make a corner spike
            if len(cur["v"]) > 1 and all(abs(a - b) < 0.01 for a, b in zip(cur["v"][0], cur["v"][-1])):
                cur["i"][0] = cur["i"][-1]
                for k in "vio":
                    cur[k].pop()
            x, y = cur["v"][0]
            continue
        if cmd == "M":
            x, y = num(), num()
            cur = {"c": False, "v": [[x, y]], "i": [[0, 0]], "o": [[0, 0]]}
            out.append(cur)
            cmd = "L"
            continue
        c1 = c2 = None
        if cmd == "L":
            nx, ny = num(), num()
        elif cmd == "H":
            nx, ny = num(), y
        elif cmd == "V":
            nx, ny = x, num()
        elif cmd == "C":
            c1, c2 = (num(), num()), (num(), num())
            nx, ny = num(), num()
        elif cmd == "Q":
            q = (num(), num())
            nx, ny = num(), num()
            c1 = (x + (q[0] - x) * 2 / 3, y + (q[1] - y) * 2 / 3)
            c2 = (nx + (q[0] - nx) * 2 / 3, ny + (q[1] - ny) * 2 / 3)
        if c1:
            cur["o"][-1] = [c1[0] - x, c1[1] - y]
        cur["v"].append([nx, ny])
        cur["i"].append([c2[0] - nx, c2[1] - ny] if c2 else [0, 0])
        cur["o"].append([0, 0])
        x, y = nx, ny
    for b in out:
        for k in "vio":
            b[k] = [_r(p) for p in b[k]]
    return out


def path(d):
    return [{"ty": "sh", "ks": {"a": 0, "k": b}} for b in parse(d)]


def morph(keys, ease=0.42):
    """{frame: path text}: every text must have the same commands."""
    items = sorted(keys.items())
    ks = []
    for i, (t, d) in enumerate(items):
        k = {"t": t, "s": parse(d)[:1]}
        if i < len(items) - 1:
            k["o"] = {"x": ease, "y": 0}
            k["i"] = {"x": 1 - ease, "y": 1}
        ks.append(k)
    return [{"ty": "sh", "ks": {"a": 1, "k": ks}}]


def circle(cx, cy, r, ry=None):
    return [{"ty": "el", "p": val([cx, cy]), "s": val([2 * r, 2 * (ry or r)]), "d": 1}]


def rect(x, y, w, h, r=0):
    return [{"ty": "rc", "p": val([x + w / 2, y + h / 2]), "s": val([w, h]), "r": val(r), "d": 1}]


# ---------- paint, groups, layers ----------

def fill(color, opacity=100):
    return {"ty": "fl", "c": val(rgb(color)), "o": val(opacity), "r": 1}


def stroke(color, width, opacity=100):
    return {"ty": "st", "c": val(rgb(color)), "o": val(opacity), "w": val(width), "lc": 2, "lj": 2}


def trim(start=0, end=100, offset=0):
    return {"ty": "tm", "s": val(start), "e": val(end), "o": val(offset), "m": 1}


def transform(p=(0, 0), a=(0, 0), s=(100, 100), r=0, o=100):
    return {"p": val(p), "a": val(a), "s": val(s), "r": val(r), "o": val(o)}


def group(items, **tr):
    # "ty" has to come first: the Android player skips whatever it reads before it
    t = {"ty": "tr", **transform(**tr)}
    return {"ty": "gr", "it": items + [t]}


def shape(geometry, *paint, **tr):
    """Geometry + paint. The first paint is drawn on top, as in Lottie."""
    return group(geometry + list(paint), **tr)


class Anim:
    """Collects layers. Add them from front to back."""

    def __init__(self, name, w, h, frames, fps=30):
        self.name, self.w, self.h, self.frames, self.fps = name, w, h, frames, fps
        self.layers = []

    def layer(self, name, shapes, parent=None, **tr):
        ind = len(self.layers) + 1
        layer = {
            "ddd": 0, "ind": ind, "ty": 4 if shapes is not None else 3, "nm": name, "sr": 1,
            "ks": transform(**tr), "ao": 0, "ip": 0, "op": self.frames, "st": 0, "bm": 0,
        }
        if shapes is not None:
            layer["shapes"] = shapes
        if parent:
            layer["parent"] = parent
        self.layers.append(layer)
        return ind

    def save(self, folder):
        # a parent can be added after its children, by name
        ids = {l["nm"]: l["ind"] for l in self.layers}
        for l in self.layers:
            if isinstance(l.get("parent"), str):
                l["parent"] = ids[l["parent"]]
        doc = {
            "v": "5.7.4", "fr": self.fps, "ip": 0, "op": self.frames, "w": self.w, "h": self.h,
            "nm": self.name, "ddd": 0, "assets": [], "layers": self.layers,
        }
        with open(f"{folder}/{self.name}.json", "w") as f:
            json.dump(doc, f, separators=(",", ":"))
            f.write("\n")
