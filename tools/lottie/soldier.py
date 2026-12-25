"""
The Helm Soldier as a jointed puppet, drawn after Kyle's character sheets.

Every number for the body is in "sheet units": x grows right, y grows down, the
feet stand on y = 342 and the body's middle is x = 828. The root layer scales
that up to a 400 x 500 canvas.

A figure is a body (see BODIES), a face, and tracks. A track is one value,
{moment: value} with moments from 0 to 1, or a function of the moment. Moment 1 always equals moment 0, so
every animation loops without a jump. Hands and feet are given as places to
reach, and the elbows and knees follow by themselves.
"""
import math

from rage_lottie import *

INK = "#120B0B"
SKIN, SKIN_SHADE, SKIN_LINE = "#F6BC93", "#DE9670", "#8A4A33"
TUNIC, TUNIC_SHADE, TUNIC_LINE = "#8A2831", "#671A24", "#4C0F19"
HELM, HELM_SHADE, HELM_LINE = "#E9DFD0", "#B9A795", "#7C6A5E"
CREST, CREST_SHADE, CREST_TOP = "#E8302C", "#A81A22", "#FF7A36"
SCARF, SCARF_SHADE = "#C3262E", "#8E1822"
CAPE_IN, LEATHER, LEATHER_SHADE = "#5E1421", "#6B4237", "#49291F"
GLOVE, PLATE, PIN = "#3F3836", "#CF2F36", "#F2C14E"
GLOW, GLOW_EDGE = "#FFE04A", "#FF8A00"
FIRE = ("#EE4A1F", "#FF9417", "#FFDD4F")
W = 2.9  # outline
CX, GROUND = 828, 342
SCALE = 136

# Half widths, except belly (how far it hangs out, 0 to 1).
BODIES = {
    #            shoulders chest waist hips  upper arm, thigh, calf
    "lean":     dict(sh=38, ch=40, wa=34, hip=1.0, arm=11.5, thigh=12.5, calf=10.5),
    "fit":      dict(sh=40, ch=44, wa=36, hip=1.02, arm=14, thigh=13.5, calf=11.5),
    "weak":     dict(sh=27, ch=28, wa=22, hip=.78, arm=6, thigh=7.5, calf=7, bare=True, ribs=True),
    "skinnyfat": dict(sh=28, ch=30, wa=29, hip=.86, arm=6.8, thigh=8, calf=7, bare=True, belly=.45),
    "heavy":    dict(sh=43, ch=49, wa=47, hip=1.24, arm=15.5, thigh=17, calf=13, belly=1),
    "full":     dict(sh=38, ch=41, wa=39, hip=1.06, arm=11.5, thigh=12.5, calf=10.5, belly=.6),
    "topheavy": dict(sh=54, ch=55, wa=36, hip=.88, arm=23, thigh=5.5, calf=4.6, bare=True, pecs=1.2, abs=True, wraps=False),
    "legs":     dict(sh=28, ch=30, wa=28, hip=1.08, arm=7, thigh=20, calf=13.5, bare=True, pecs=.55),
    "arms":     dict(sh=37, ch=39, wa=33, hip=.98, arm=17, thigh=9.5, calf=8.5),
    "bellyarms": dict(sh=43, ch=49, wa=47, hip=1.2, arm=19, thigh=14, calf=12, belly=1),
    "beginner": dict(sh=25, ch=26, wa=23, hip=.82, arm=6.2, thigh=7, calf=6.2, bare=True, pecs=.45),
    "toned":    dict(sh=33, ch=35, wa=29, hip=.92, arm=11.5, thigh=11, calf=9.5, bare=True, pecs=.8, abs=True),
    "hyper":    dict(sh=45, ch=47, wa=33, hip=1.0, arm=18, thigh=14.5, calf=12, bare=True, pecs=1.05, abs=True),
    "titan":    dict(sh=48, ch=50, wa=34, hip=1.04, arm=20.5, thigh=16.5, calf=13, bare=True, pecs=1.12, abs=True, veins=True),
    "ecto":     dict(sh=26, ch=26, wa=21, hip=.76, arm=5.8, thigh=6.4, calf=5.6, bare=True, pecs=.4),
    "endo":     dict(sh=43, ch=48, wa=45, hip=1.2, arm=16, thigh=17, calf=13.5, bare=True, belly=.7, soft=True),
    "shredded": dict(sh=43, ch=44, wa=30, hip=.95, arm=15.5, thigh=13.5, calf=10.5, bare=True, pecs=1, abs=True, veins=True, wraps=False),
    "strongman": dict(sh=57, ch=58, wa=46, hip=1.16, arm=24, thigh=18, calf=14.5, bare=True, pecs=1.25, abs=True),
    "runner":   dict(sh=30, ch=32, wa=26, hip=.88, arm=8, thigh=9.5, calf=8, bare=True, pecs=.65, abs=True, wraps=False, sandals=True),
    "vtaper":   dict(sh=48, ch=50, wa=29, hip=.93, arm=17.5, thigh=12.5, calf=9.5, bare=True, pecs=1.08, abs=True, wraps=False),
    "rusty":    dict(sh=31, ch=34, wa=34, hip=.98, arm=8.5, thigh=10, calf=9.5, belly=.35),
}


# ============================================================ time

def at(track, t):
    """The value of a track at moment t, easing in and out of every key."""
    if callable(track):
        return track(t)
    if not isinstance(track, dict):
        return track
    keys = sorted(track.items())
    if keys[-1][0] < 1:
        keys.append((1, keys[0][1]))
    for (t0, a), (t1, b) in zip(keys, keys[1:]):
        if t <= t1:
            u = (t - t0) / (t1 - t0)
            u = u * u * (3 - 2 * u)
            return tuple(x + (y - x) * u for x, y in zip(a, b)) if isinstance(a, tuple) else a + (b - a) * u
    return keys[-1][1]


def wave(low, high, n=1, start=0.0):
    """A track that swings between two values n times."""
    out = {}
    for i in range(2 * n + 1):
        out[round(i / (2 * n), 4)] = high if i % 2 else low
    if start:
        base = dict(out)
        out = {round(k / 8, 4): at(base, (k / 8 + start) % 1) for k in range(9)}
    return out


def close(a, b, tol):
    if isinstance(a, tuple):
        return all(abs(x - y) <= tol for x, y in zip(a, b))
    return abs(a - b) <= tol


def thin(samples, tol):
    """Drops the frames that a straight line between their neighbours already gives."""
    keep, last = [samples[0]], 0
    for i in range(2, len(samples) + 1):
        if i < len(samples):
            t0, a = samples[last]
            t1, b = samples[i]
            fits = True
            for t, v in samples[last + 1:i]:
                u = (t - t0) / (t1 - t0)
                mid = tuple(x + (y - x) * u for x, y in zip(a, b)) if isinstance(a, tuple) else a + (b - a) * u
                fits = fits and close(mid, v, tol)
            if fits:
                continue
        keep.append(samples[i - 1])
        last = i - 1
    if len(keep) == 2 and close(keep[0][1], keep[1][1], tol):
        return keep[0][1]
    return dict(keep)


# ============================================================ geometry

def warp(d, fn):
    """Moves every point of an absolute M L C Q Z path."""
    out, nums = [], []
    for tok in re.findall(r"[MLCQZ]|-?\d*\.?\d+", d):
        if tok.isalpha():
            out.append(tok)
        else:
            nums.append(float(tok))
            if len(nums) == 2:
                x, y = fn(*nums)
                out.append(f"{x:.1f} {y:.1f}")
                nums = []
    return " ".join(out)


def bone(dx, dy):
    """Rotation that points a limb drawn downwards along (dx, dy)."""
    return math.degrees(math.atan2(-dx, dy))


def reach(joint, target, l1, l2, bend):
    """Two-bone reach: the angles of both bones. bend is +1 or -1, the side the elbow goes."""
    dx, dy = target[0] - joint[0], target[1] - joint[1]
    dist = max(abs(l1 - l2) + .5, min(l1 + l2 - .3, math.hypot(dx, dy)))
    inner = math.degrees(math.acos((l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist)))
    outer = math.degrees(math.acos((l1 * l1 + l2 * l2 - dist * dist) / (2 * l1 * l2)))
    line = bone(dx, dy)
    first = line + bend * inner
    return first, first - bend * (180 - outer)


def limb(half0, half1, half2, length, cap=1.0):
    """A limb hanging down from (0, 0): joint, muscle and end half widths."""
    a, b, c, n = half0, half1, half2, length
    return (f"M{-a} 0C{-a} {-a * 1.25 * cap} {a} {-a * 1.25 * cap} {a} 0C{a} {n * .2} {b} {n * .26} {b} {n * .48}"
            f"C{b} {n * .74} {c} {n * .8} {c} {n}C{c} {n + c * .9} {-c} {n + c * .9} {-c} {n}"
            f"C{-c} {n * .8} {-b} {n * .74} {-b} {n * .48}C{-b} {n * .26} {-a} {n * .2} {-a} 0Z")


def limb_shade(half0, half1, half2, length):
    a, b, c, n = half0, half1, half2, length
    return (f"M{a * .9} {-a * .3}C{a} {n * .2} {b} {n * .26} {b} {n * .48}C{b} {n * .74} {c} {n * .8} {c} {n}L{c * .35} {n}"
            f"C{c * .4} {n * .75} {b * .5} {n * .6} {b * .45} {n * .44}C{b * .42} {n * .2} {a * .6} {n * .1} {a * .9} {-a * .3}Z")


def ln(d, color=INK, w=1.4, **tr):
    return shape(path(d), stroke(color, w), **tr)


def solid(d, color, w=W, **tr):
    return shape(path(d), fill(color), stroke(INK, w), **tr)


def flat(d, color, opacity=100, **tr):
    return shape(path(d), fill(color, opacity), **tr)


# ============================================================ head

PLATE_D = ("M779 119.5L821.5 93.5C842 105 860 115 883 121.5C884 140 882 156 877 171C867 183 852 190 837 198"
           "C828 194 818 193 808 196C796 189 786 180 779.5 170C782 160 782 152 780 144C778.5 136 778.5 128 779 119.5Z")
HOLES = {
    "angry": "M785 129.5L815.5 142L815.5 162L821.5 167L827.5 163L827 142L865 129L863 151L841 159L837 197C828 193 818 193 808 195.5L805 158L788 150Z",
    "sad":   "M785 139L815.5 133L815.5 162L821.5 167L827.5 163L827 133L865 137L863 152L841 159L837 197C828 193 818 193 808 195.5L805 158L788 151Z",
}


def crest(color=CREST, shade=CREST_SHADE, top=CREST_TOP):
    return [
        flat("M806 41L812 48L810 41Z M839 37L840 49L843 36Z M868 65L872 63L865 68Z", INK),
        ln("M812 47C815 56 817 66 818 74 M824 46C825 56 825 66 825 74", shade, 1.6),
        flat("M833 44C837 52 836 66 835 74L831 76V41Z", shade),
        flat("M846 72C848 62 852 54 857 48C855 58 854 66 853 74Z M862 80C864 72 867 68 870 66C870 74 869 82 868 88Z", shade),
        solid("M800 41C810 34.5 824 33 842 35L833 41Z", top, 2),
        solid("M800 41L833 41L832 78H813C811 63 806 51 800 41Z".replace("H813", "L813 78"), color),
        solid("M832 41L842 35L844 36C856 40 866 48 870 58L868 65L872 63C878 74 881 92 879 110C874 96 866 86 860 81C852 74 842 73 831 78Z", color),
    ]


def helm():
    return [
        ln("M821.5 98L820 131", HELM_LINE, 1),
        ln("M797 121L800 116 M842 128L846 134 M847 110V116 M852 172L853 178 M850 97L853 95", HELM_LINE, .9),
        ln("M801 161L804 187C797 183 790 177 785 170 M846 161L843 189C855 185 866 179 873 170", HELM_LINE, 1),
        flat("M797 92C801 88 807 90 806 95C805 101 799 105 796 103C794 100 795 95 797 92Z", "#FFFFFF", 70),
        solid("M880 149C881 156 885 161 888.5 165C886 168 881 170 876 171.5C874 163 875 154 880 149Z", HELM_SHADE, 2),
    ]


def helm_back():
    return [
        solid("M811 77.5L832 78L831 90L815 90Z", HELM, 2.2),
        solid("M831 78C836 75 839 73 843 73C851 74 859 79 863 88C857 84 851 82 846 82C841 83 837 86 834 90L830 90Z", HELM_SHADE, 2.2),
    ]


EYES = {
    "angry":  ("M795 139C801 141 808 144 812 147C811 150 806 151 801 149C797 147 795 143 795 139Z", "M833 147C839 143 847 140 855 138C854 145 850 149 844 150C839 151 835 149 833 147Z"),
    "sad":    ("M793 148C798 144 805 142 811 142C812 146 808 149 803 150C799 151 795 150 793 148Z", "M832 142C839 142 847 144 853 148C850 151 846 152 841 150C836 149 832 146 832 142Z"),
    "happy":  ("M793 148C796 138 808 138 812 149C806 144 799 144 793 148Z", "M832 149C836 138 851 137 856 147C849 143 839 144 832 149Z"),
    "asleep": ("M794 145C799 149 806 150 812 149C806 153 798 152 794 145Z", "M833 149C839 150 848 149 854 144C850 152 840 154 833 149Z"),
}


def eyes_glow(kind):
    a, b = EYES[kind]
    edge = 40 if kind == "asleep" else 85
    return [flat(a, GLOW), flat(b, GLOW), shape(path(a) + path(b), stroke(GLOW_EDGE, 3.4, edge))]


def eyes_skin(kind):
    arc = "M794 147C798 140 807 140 811 147 M834 147C839 139 850 139 855 146"
    if kind == "happy":
        return [ln(arc, INK, 2.4)]
    if kind == "dots":
        return [flat("M800 139C804 139 805 142 805 146C805 150 803 153 800 153C797 153 796 150 796 146C796 142 797 139 800 139Z"
                     "M846 139C850 139 851 142 851 146C851 150 849 153 846 153C843 153 842 150 842 146C842 142 843 139 846 139Z", INK),
                ln("M793 137C797 134 802 134 806 136 M840 135C845 133 850 133 855 135", INK, 2)]
    if kind == "strain":
        return [ln("M793 141L808 148L795 151 M857 140L837 148L853 152", INK, 2.6), ln("M791 135L812 144 M860 133L832 144", INK, 2.4)]
    if kind == "wince":
        return [ln("M794 149C800 145 806 146 811 149 M835 149C841 144 848 144 855 147", INK, 2.6), ln("M793 141L810 138 M836 138L856 142", INK, 2.2)]
    if kind == "wide":
        eye = lambda x: [shape(circle(x + 1.6, 146, 1.3), fill("#FFFFFF")), shape(circle(x + .5, 147.5, 3.6), fill(INK)),
                         shape(circle(x, 146, 6.6, 7.6), fill("#FFFFFF"), stroke(INK, 1.8))]
        return eye(802) + eye(846) + [ln("M793 137C797 133 803 133 807 137 M839 136C844 132 851 132 856 135", INK, 2)]
    if kind == "white":
        return [solid("M793 140L811 147C809 152 803 153 798 151C795 149 793 145 793 140Z M834 147L857 139C857 146 853 151 847 152C841 153 836 151 834 147Z", "#FFFFFF", 1.8),
                ln("M790 134L812 143 M861 132L833 143", INK, 2.8)]
    raise KeyError(kind)


def mouth(kind, dark):
    """Mouths sit around (822, 181)."""
    lip = "#E9DFD0" if dark else INK
    open_ = lambda d, tongue, teeth: [flat(teeth, "#FFFFFF"), flat(tongue, "#C8434A"), shape(path(d), fill("#3A0D12"), stroke(lip, 1.8))]
    return {
        "smile": [ln("M814 180C818 184 826 184 830 179", INK, 2)],
        "flat":  [ln("M815 181L829 180", INK, 2)],
        "chew":  [ln("M815 181C818 178 821 183 824 180C826 178 828 180 829 181", INK, 2), ln("M811 178C809 181 810 185 813 186", SKIN_LINE, 1.4)],
        "laugh": open_("M811 175C818 177 827 177 834 174C834 184 829 191 822 191C815 191 811 184 811 175Z",
                       "M815 186C818 183 826 183 830 185C828 189 825 190.5 822 190.5C819 190.5 816 189 815 186Z", "M812.5 176C818 178 827 178 832.5 175.5L831.5 179C826 181 819 181 813.5 179Z"),
        "roar":  open_("M811 172C818 174 827 174 834 171C836 182 831 193 822 193C813 193 809 183 811 172Z",
                       "M814 188C818 184 827 184 831 187C829 191 826 192.5 822 192.5C818 192.5 815 191 814 188Z", "M812 173C818 175 827 175 833 172.5L832.5 177C826 179 819 179 812.5 177Z"),
        "grin":  open_("M811 177C818 180 828 179 835 174C834 184 829 189 822 189C816 189 812 184 811 177Z",
                       "M817 186C820 184 826 184 829 185C827 188 824 188.5 822 188.5C820 188.5 818 188 817 186Z", "M813 178.5C819 181 828 180 833.5 176.5L832 181C826 183.5 819 183 814 181.5Z"),
        "grit":  [ln("M822 177V187 M816 178V186 M828 177V186 M811 182H833".replace("H833", "L833 182"), INK, 1.2), solid("M811 178C818 175 827 175 833 177C834 183 832 187 829 187C823 189 817 189 813 187C811 185 810 181 811 178Z", "#FFFFFF", 2)],
        "sad":   open_("M811 188C812 180 818 177 823 177C829 177 833 181 834 187C830 184 826 186 822 187C818 189 814 190 811 188Z",
                       "M816 186C819 183 826 183 830 184C827 186 820 188 816 186Z", "M817 180C820 178.5 826 178.5 829 180L828 181.5C825 180.5 821 180.5 818 181.5Z"),
        "drink": [solid("M813 180C815 176 819 176 820 179C821 183 818 187 815 186C812 185 812 182 813 180Z", "#C8434A", 1.8), ln("M826 176C830 179 830 184 827 187", SKIN_LINE, 1.4)],
        "none":  [],
    }[kind]


# ============================================================ fire

def tongues(cx, base, tips, bottom, t, sway, valley=.38):
    """Fire as a row of tongues. tips = [(x, y, half width)], left to right."""
    n = len(tips)
    pts = []
    for i, (x, y, w) in enumerate(tips):
        ph = 2 * math.pi * (t * (1 + i % 2) + i * .37)
        pts.append((x + sway * math.sin(ph), y + sway * 1.3 * math.cos(ph * 1 + i), w))
    left = tips[0][0] - tips[0][2]
    d = f"M{left:.1f} {base:.1f}"
    x0, y0 = left, base
    for i, (x, y, w) in enumerate(pts):
        d += f"C{x0 - w * .5:.1f} {(y0 + y) / 2 + w * .2:.1f} {x - w * .1:.1f} {(y0 + y) / 2:.1f} {x:.1f} {y:.1f}"
        if i < n - 1:
            nx, ny, nw = pts[i + 1]
            vx, vy = (x + w * .5 + nx - nw * .5) / 2, max(y, ny) + (base - max(y, ny)) * valley
        else:
            vx, vy = tips[-1][0] + w, base
        d += f"C{x + w * .35:.1f} {y + (vy - y) * .4:.1f} {vx + w * .3:.1f} {y + (vy - y) * .6:.1f} {vx:.1f} {vy:.1f}"
        x0, y0 = vx, vy
    right = tips[-1][0] + tips[-1][2]
    return d + f"C{right:.1f} {bottom:.1f} {left:.1f} {bottom:.1f} {left:.1f} {base:.1f}Z"


def fire(tips, base, bottom, frames, sway=3.0, outline=True, colors=FIRE, cycles=1, valley=.38, nest=(1, .74, .46)):
    """Three nested flames, all moving."""
    cx = sum(t[0] for t in tips) / len(tips)
    items = []
    steps = 10 * cycles
    for k, (scale, color) in enumerate(zip(nest, colors)):
        inner = [(cx + (x - cx) * (scale ** .6), bottom + (y - bottom) * scale, w * (.55 + .45 * scale)) for x, y, w in tips]
        b, low = bottom + (base - bottom) * scale, bottom - (1 - scale) * 4
        keys = {round(frames * i / steps): tongues(cx, b, inner, low, i * cycles / steps + k * .17 if i < steps else k * .17, sway * scale, valley) for i in range(steps + 1)}
        items.insert(0, shape(morph(keys, 0), fill(color), *([stroke(INK, W)] if outline and k == 0 else [])))
    return items


# ============================================================ the figure

class Figure:
    def __init__(self, name, body="fit", frames=60, flip=False, face="glow", eyes="angry", mouth="none", hole=None,
                 crest="red", hands=("fist", "fist"), arms="mid", blink=True, step=3, cape_shape="side", legs=True, **tracks):
        self.b = {"belly": 0, "bare": False, "pecs": 0, "abs": False, "ribs": False, "wraps": True, "soft": False, "sandals": False, "veins": False, **BODIES[body]}
        self.an = Anim(f"soldier_{name}", 400, 500, frames)
        self.frames, self.step, self.tr = frames, step, tracks
        self.face, self.eyes, self.mouth_kind, self.crest_kind = face, eyes, mouth, crest
        self.hole = hole or ("sad" if eyes in ("sad", "asleep") else "angry")
        self.hands, self.arms_z, self.blink, self.cape_kind, self.legs = hands, arms, blink, cape_shape, legs
        self.flip = flip
        self.front, self.behind, self.mid, self.over_head = [], [], [], []
        b = self.b
        self.shoulder = {-1: (CX - b["sh"] - 1, 206), 1: (CX + b["sh"] + 6, 206)}
        apart = self.get("hips", 23) * b["hip"]
        self.hip = {-1: (CX - apart, 272), 1: (CX + apart, 272)}

    # ---------- tracks
    def get(self, key, default):
        return self.tr.get(key, default)

    def sampled(self, fn, tol=.12):
        n = max(1, round(self.frames / self.step))
        return thin([(round(self.frames * i / n), fn(i / n)) for i in range(n + 1)], tol)

    def layer(self, name, shapes, parent, **tr):
        """Layer whose sampled tracks move in straight lines between keys."""
        an = self.an
        an.layer(name, shapes, parent=parent)
        ks = an.layers[-1]["ks"]
        for k, v in tr.items():
            ks[k] = val(v, 0)

    # ---------- limbs
    def arm(self, side):
        b, name = self.b, "l" if side < 0 else "r"
        w = b["arm"]
        l1, l2 = 27 + w * .28 + self.get("arm_longer", 0), 40
        target = self.get("hand_" + name, {-1: (762 - max(0, b["sh"] - 40) * 1.25 - max(0, w - 14) * .5 + max(0, 36 - b["sh"]) * 1.3, 262),
                                           1: (896 + max(0, b["sh"] - 40) * 1.25 + max(0, w - 14) * .5 - max(0, 36 - b["sh"]) * 1.4, 262)}[side])
        bend = self.get("bend_" + name, -side)
        turn = self.get("turn_" + name, 0)
        angles = lambda t: reach(self.shoulder[side], at(target, t), l1, l2, bend)
        upper = self.unwrap(lambda t: angles(t)[0])
        lower = self.unwrap(lambda t: angles(t)[1] - angles(t)[0])
        a, m, e = w * 1.12, w * (1.0 if w > 10 else .92), w * .78 + 1.2
        u_d = limb(a, m, e, l1)
        f0, f1 = w * .8 + 1.2, max(6.2, w * .62 + 1)
        f_d = limb(f0, f0 * 1.04, f1, 17, .8)
        detail = []
        if w > 10:
            detail = [ln(f"M{-m * .9:.1f} {l1 * .42:.1f}C{-m * .3:.1f} {l1 * .62:.1f} {m * .3:.1f} {l1 * .6:.1f} {m * .75:.1f} {l1 * .34:.1f}", SKIN_LINE, 1.2)]
        if w > 14:
            detail.append(ln(f"M{-m * .55:.1f} {l1 * .7:.1f}C{-m * .5:.1f} {l1 * .98:.1f} {m * .3:.1f} {l1 * 1.02:.1f} {m * .55:.1f} {l1 * .78:.1f}", SKIN_LINE, 1.2))
        if b["veins"]:
            detail.append(ln(f"M{-m * .2:.1f} {l1 * .5:.1f}L{m * .05:.1f} {l1 * .64:.1f}L{-m * .1:.1f} {l1 * .8:.1f}", SKIN_SHADE, 1.3))
        gloss = [flat(f"M{-a * .62:.1f} {-a * .2:.1f}C{-a * .5:.1f} {-a * .75:.1f} {a * .1:.1f} {-a * .8:.1f} {a * .25:.1f} {-a * .55:.1f}C{-a * .1:.1f} {-a * .5:.1f} {-a * .35:.1f} {-a * .2:.1f} {-a * .62:.1f} {-a * .2:.1f}Z", "#FFDAB8")] if w > 10 else []
        glove = self.glove(self.hands[0 if side < 0 else 1], -side, max(9.5, f1 + 2.4))
        p1, p2 = self.shoulder[side], (0, l1)
        place = lambda n, shapes, bone_, **kw: self.layer(f"{n}_{name}", shapes, kw["parent"], p=kw["p"], r=bone_)
        # fills lie on top of both outlines, so the elbow has no line across it
        self.layer(f"glove_{name}", glove, f"fore_{name}", p=(0, 22), a=(0, 22), r=self.sampled(lambda t: at(turn, t)))
        place("fore", [flat(limb_shade(f0, f0 * 1.04, f1, 17), SKIN_SHADE), flat(f_d, SKIN)], lower, parent=f"upper_{name}", p=p2)
        place("upper", detail + gloss + [flat(limb_shade(a, m, e, l1), SKIN_SHADE), flat(u_d, SKIN)], upper, parent="torso", p=p1)
        place("fore_ink", [shape(path(f_d), stroke(INK, 1.5 * W))], lower, parent=f"upper_{name}", p=p2)
        place("upper_ink", [shape(path(u_d), stroke(INK, 1.5 * W))], upper, parent="torso", p=p1)

    def unwrap(self, fn):
        last = [None]

        def g(t):
            v = fn(t)
            if last[0] is not None:
                while v - last[0] > 180:
                    v -= 360
                while v - last[0] < -180:
                    v += 360
            last[0] = v
            return v
        return self.sampled(g)

    def glove(self, kind, inner, wc):
        """Hand at the end of a forearm. inner = the side the thumb is on."""
        s = inner
        cuff = [
            flat(f"M{-s * wc * .95:.1f} 15.5L{-s * wc * .1:.1f} 14.5L{-s * wc * .1:.1f} 24L{-s * wc * .95:.1f} 24.5Z", PLATE),
            solid(f"M{-wc} 13C{-wc * .4:.1f} 10 {wc * .4:.1f} 10 {wc} 13L{wc + .8:.1f} 26C{wc * .4:.1f} 29 {-wc * .4:.1f} 29 {-wc - .8:.1f} 26Z", GLOVE),
        ]
        palm = "M-13 31C-15 43 -11 53 0 54C10 54.5 15 47 14 35C13 26 -11 25 -13 31Z"
        plate = [shape(path(f"M{-s * 13:.1f} 31L{-s * 3:.1f} 30L{-s * 2:.1f} 39.5L{-s * 13:.1f} 41Z"), fill(PLATE), stroke(INK, 1.2))]
        if kind == "fist":
            tips = [solid(f"M{s * 8} 33C{s * 14} 31 {s * 17} 35 {s * 16} 40C{s * 14} 44 {s * 9} 43 {s * 8} 39Z", SKIN, 1.8),
                    solid(f"M{s * 3} 50C{s * 4} 44 {s * 11} 42 {s * 14} 45C{s * 14} 51 {s * 8} 55 {s * 4} 54Z", SKIN, 1.8)]
            return plate + tips + cuff[:1] + [solid(palm, GLOVE)] + cuff[1:]
        if kind == "open":
            fingers = [solid(f"M{x - 3.6} 44L{x - 3.4} 54C{x - 3} 59 {x + 3} 59 {x + 3.4} 54L{x + 3.6} 44Z", SKIN, 1.8) for x in (-9.6, -3.2, 3.2, 9.6)]
            thumb = [solid(f"M{s * 9} 34C{s * 16} 34 {s * 21} 39 {s * 20} 43C{s * 17} 46 {s * 12} 45 {s * 9} 42Z", SKIN, 1.8)]
            return plate + cuff[:1] + [solid("M-13 31C-15 39 -14 46 -12 48C-5 50 5 50 12 48C14 45 15 40 14 34C13 26 -11 25 -13 31Z", GLOVE)] + cuff[1:] + fingers + thumb
        if kind == "grip":  # knuckles round a bar that lies across the hand
            fingers = [solid(f"M{x - 3.6} 36L{x - 3.6} 47C{x - 3} 51 {x + 3} 51 {x + 3.6} 47L{x + 3.6} 36C{x + 3} 33 {x - 3} 33 {x - 3.6} 36Z", SKIN, 1.6) for x in (-9.6, -3.2, 3.2, 9.6)]
            return fingers + cuff[:1] + [solid(palm, GLOVE)] + cuff[1:]
        raise KeyError(kind)

    def leg(self, side):
        b, name = self.b, "l" if side < 0 else "r"
        th, ca = b["thigh"], b["calf"]
        l1, l2 = 30.5, 29
        foot = self.get("foot_" + name, {-1: (798 - (b["hip"] - 1) * 34 - max(0, th - 14) * .9, 330), 1: (862 + (b["hip"] - 1) * 34 + max(0, th - 14) * .9, 330)}[side])
        bend = self.get("knee_" + name, -side)
        hip = lambda t: tuple(a + d for a, d in zip(self.hip[side], at(self.get("shift", (0, 0)), t)))
        angles = lambda t: reach(hip(t), at(foot, t), l1, l2, bend)
        upper = self.unwrap(lambda t: angles(t)[0])
        lower = self.unwrap(lambda t: angles(t)[1] - angles(t)[0])
        tilt = self.get("foot_turn_" + name, 0)
        flatfoot = self.unwrap(lambda t: at(tilt, t) - angles(t)[1])
        t_d = limb(th, th, max(ca * .92, th * .72), l1, .6)
        c_top = max(ca, th * .7)
        s_d = limb(c_top, ca * 1.02, ca * .86, l2, .7)
        knee = [ln(f"M{-ca * .45:.1f} {l1 - 3}C{-ca * .3:.1f} {l1 + 3} {ca * .3:.1f} {l1 + 3} {ca * .5:.1f} {l1 - 3}", SKIN_LINE, 1.2)]
        if th > 15:
            knee.append(ln(f"M{-th * .45:.1f} {l1 * .42:.1f}C{-th * .5:.1f} {l1 * .75:.1f} {-th * .1:.1f} {l1 * .86:.1f} 0 {l1 * .72:.1f} M{th * .5:.1f} {l1 * .4:.1f}C{th * .6:.1f} {l1 * .7:.1f} {th * .2:.1f} {l1 * .86:.1f} {th * .06:.1f} {l1 * .74:.1f}", SKIN_LINE, 1.2))
        shin_fill = [flat(limb_shade(c_top, ca * 1.02, ca * .86, l2), SKIN_SHADE), flat(s_d, SKIN)]
        if b["wraps"]:
            c = ca * 1.06
            wrap = f"M{-c:.1f} 4C{-c * .4:.1f} 7 {c * .4:.1f} 7 {c:.1f} 4L{c * .95:.1f} {l2 + 2}L{-c * .95:.1f} {l2 + 2}Z"
            shin_fill = [ln(f"M{-c:.1f} 10L{c:.1f} 16 M{-c:.1f} 18L{c:.1f} 11 M{-c:.1f} 21L{c:.1f} 25 M{-c:.1f} 27L{c:.1f} 21", LEATHER_SHADE, 1.5),
                         flat(f"M{c * .35:.1f} 6L{c:.1f} 4L{c * .95:.1f} {l2 + 2}L{c * .3:.1f} {l2 + 2}Z", LEATHER_SHADE, 60), solid(wrap, LEATHER)] + shin_fill
        f = max(.8, min(1.12, .55 + ca / 23)) * 100
        self.layer(f"foot_{name}", self.foot(b["wraps"] or b["sandals"]), f"shin_{name}", p=(0, l2), r=flatfoot, s=(self.get("foot_way", -side) * f, f))
        self.layer(f"shin_{name}", shin_fill, f"thigh_{name}", p=(0, l1), r=lower)
        self.layer(f"thigh_{name}", knee + [flat(limb_shade(th, th, max(ca * .92, th * .72), l1), SKIN_SHADE), flat(t_d, SKIN)], "pelvis", p=self.hip[side], r=upper)
        self.layer(f"shin_ink_{name}", [shape(path(s_d), stroke(INK, 1.5 * W))], f"thigh_{name}", p=(0, l1), r=lower)
        self.layer(f"thigh_ink_{name}", [shape(path(t_d), stroke(INK, 1.5 * W))], "pelvis", p=self.hip[side], r=upper)

    def foot(self, sandal):
        """Points to the left. The ankle is (0, 0), the sole is y = 12."""
        toes = ln("M-23 5L-22 9 M-18 3L-17 8 M-13 2.5L-12 7", SKIN_LINE, 1.1)
        skin = solid("M-9 -5L9 -5C10 1 11 6 10 11L-26 11C-30 7 -26 2 -20 0C-14 -2 -10 -2 -9 -5Z", SKIN, 2.4)
        if not sandal:
            return [toes, skin]
        return [
            solid("M-28 9L11 8.5L11.5 13C0 14.5 -20 14.5 -28 13Z", LEATHER_SHADE, 2),
            solid("M-10 -4L3 -5C2 1 -2 6 -6 9.5L-15 9.5C-14 4 -14 1 -16 -1.5Z", LEATHER, 1.8), toes, skin,
        ]

    # ---------- trunk
    def trunk(self):
        b = self.b
        sh, ch, wa = b["sh"], b["ch"], b["wa"]
        base, shade, line = (SKIN, SKIN_SHADE, SKIN_LINE) if b["bare"] else (TUNIC, TUNIC_SHADE, TUNIC_LINE)
        L = lambda v: f"{CX - v:.1f}"
        R = lambda v: f"{CX + v:.1f}"
        d = (f"M{L(sh)} 194C{L(ch + 1)} 203 {L(ch + 1)} 216 {L(ch - 2)} 225C{L(wa + 1)} 235 {L(wa)} 243 {L(wa)} 254"
             f"L{R(wa)} 254C{R(wa)} 243 {R(wa + 1)} 235 {R(ch - 2)} 225C{R(ch + 1)} 216 {R(ch + 1)} 203 {R(sh)} 194Z")
        side = (f"M{R(ch * .72)} 196C{R(ch * .8)} 215 {R(wa * .72)} 236 {R(wa * .7)} 254L{R(wa)} 254C{R(wa)} 243 {R(wa + 1)} 235 {R(ch - 2)} 225"
                f"C{R(ch + 1)} 216 {R(ch + 1)} 203 {R(sh)} 194Z")
        detail = []
        m = CX - 5
        if b["pecs"] or not b["bare"]:
            k = b["pecs"] or .95
            low = 219 + 10 * k
            reach_ = min(ch - 3, 40 * k)
            detail += [ln(f"M{m} {low - 13:.1f}L{m} {low - 3:.1f}", line, 1.4),
                       ln(f"M{m} {low - 3:.1f}C{m - reach_ * .35:.1f} {low + 3:.1f} {m - reach_ * .8:.1f} {low + 3:.1f} {m - reach_ * .9:.1f} {low - 9:.1f}", line, 1.6),
                       ln(f"M{m} {low - 3:.1f}C{m + reach_ * .4:.1f} {low + 4:.1f} {m + reach_ * .95:.1f} {low + 3:.1f} {m + reach_:.1f} {low - 10:.1f}", line, 1.6)]
        if b["abs"]:
            detail += [ln(f"M{m} 231L{m} 250 M{m - 15} 238.5C{m - 10} 241 {m - 5} 241 {m} 239C{m + 6} 241 {m + 13} 241 {m + 18} 238.5"
                          f"M{m - 13} 245.5C{m - 9} 247.5 {m - 4} 247.5 {m} 246C{m + 5} 247.5 {m + 11} 247.5 {m + 16} 245.5"
                          f"M{m - 18} 232C{m - 16} 238 {m - 15} 244 {m - 16} 249 M{m + 21} 232C{m + 19} 238 {m + 18} 244 {m + 19} 249", line, 1.3)]
        elif not b["bare"] and b["belly"] < .3:
            detail += [ln(f"M{m - 14} 243C{m - 13} 232 {m - 4} 230 {m} 230C{m + 8} 230 {m + 18} 233 {m + 20} 243 M{m} 233L{m} 246 M{m - 9} 240L{m + 11} 240", line, 1.3)]
        if b["ribs"]:
            detail += [ln(f"M{CX - 20} 214C{CX - 14} 217 {CX - 10} 217 {CX - 7} 215 M{CX - 19} 220C{CX - 14} 223 {CX - 10} 223 {CX - 7} 221 M{CX - 18} 226C{CX - 14} 229 {CX - 11} 229 {CX - 8} 227"
                          f"M{CX + 5} 215C{CX + 10} 217 {CX + 15} 217 {CX + 20} 214 M{CX + 5} 221C{CX + 10} 223 {CX + 15} 223 {CX + 19} 220 M{CX + 6} 227C{CX + 10} 229 {CX + 14} 229 {CX + 18} 226", line, 1.3),
                       shape(circle(CX - 1, 241, 1.3), fill(line))]
        if b["bare"] and b["soft"]:
            detail += [ln(f"M{CX - 34} 212C{CX - 26} 219 {CX - 12} 219 {CX - 5} 213 M{CX + 3} 213C{CX + 12} 220 {CX + 28} 219 {CX + 36} 211", line, 1.6)]
        belly = []
        if b["belly"]:
            k = b["belly"]
            rx, top, bot = wa + 3 + 3 * k, 226 - 8 * k, 251 + 13 * k
            blob = (f"M{CX - rx * .72:.1f} {top + 4:.1f}C{CX - rx * 1.12:.1f} {top + 14:.1f} {CX - rx * 1.1:.1f} {bot - 4:.1f} {CX - rx * .45:.1f} {bot:.1f}"
                    f"C{CX - rx * .1:.1f} {bot + 2:.1f} {CX + rx * .2:.1f} {bot + 2:.1f} {CX + rx * .5:.1f} {bot:.1f}"
                    f"C{CX + rx * 1.12:.1f} {bot - 5:.1f} {CX + rx * 1.12:.1f} {top + 14:.1f} {CX + rx * .74:.1f} {top + 4:.1f}")
            crescent = (f"M{CX - rx * .5:.1f} {bot - .8:.1f}C{CX - rx * .1:.1f} {bot + 1:.1f} {CX + rx * .2:.1f} {bot + 1:.1f} {CX + rx * .5:.1f} {bot - .5:.1f}C{CX + rx * 1.05:.1f} {bot - 5:.1f} {CX + rx * 1.05:.1f} {top + 14:.1f} {CX + rx * .74:.1f} {top + 6:.1f}"
                        f"C{CX + rx * .86:.1f} {top + 18:.1f} {CX + rx * .5:.1f} {bot - 9:.1f} {CX - rx * .5:.1f} {bot - .8:.1f}Z")
            belly = [ln(f"M{CX - 6} {top + (bot - top) * .66:.1f}C{CX - 4} {top + (bot - top) * .72:.1f} {CX - 1} {top + (bot - top) * .72:.1f} {CX + 1} {top + (bot - top) * .66:.1f}", line, 1.8),
                     flat(crescent, shade), shape(path(blob), fill(base), stroke(INK, W))]
        belt = [solid(f"M{L(wa + 1)} 243C{CX - wa * .4:.1f} 248 {CX + wa * .4:.1f} 248 {R(wa + 1)} 243L{R(wa + 2)} 254C{CX + wa * .4:.1f} 259 {CX - wa * .4:.1f} 259 {L(wa + 2)} 254Z", "#50342B", 2.4)]
        return detail, belly, belt, [flat(side, shade), shape(path(d), fill(base), stroke(INK, W))]

    def shorts(self):
        h = self.b["hip"]
        wa = self.b["wa"] + 1
        s = lambda d: warp(d, lambda x, y: (CX + (x - CX) * (h if y > 262 else wa / 36), y))
        legs_w = max(0, self.b["thigh"] - 13)
        grow = lambda d: warp(d, lambda x, y: (x + (0 if abs(x - CX) < 20 else math.copysign(legs_w * .6, x - CX)), y))
        d = grow(s("M792 250L864 250C866 264 871 273 874 281C861 287 847 290 834 289L828 279C825 284 824 287 822 290C808 289 794 286 782 281C787 272 790 264 792 250Z"))
        return [ln(s("M812 262C813 270 820 274 830 275"), TUNIC_LINE, 1.4),
                flat(grow(s("M848 256L864 254C866 264 871 273 874 281C868 284 862 286 856 287C856 276 853 266 848 256Z M812 270C816 276 820 278 827 279L822 290L808 288C810 282 812 276 812 270Z")), TUNIC_SHADE),
                solid(d, TUNIC)]

    # ---------- cape
    CAPES = {
        "side": ([("M893 186C903 190 908 205 920 225C935 248 950 262 950 281C949 294 942 304 936 311C935 296 934 286 931 276C922 250 912 225 900 205Z", SCARF)],
                 "M785 196L897 192C908 225 920 255 933 287L926 285L921 279L921 288L912 295L908 289L909 298C903 304 896 305 890 304L884 297L880 301L850 307C842 307 836 304 832 302L826 311L810 296L785 285Z"),
        "both": ([("M893 188C903 194 908 208 918 228C930 250 938 264 937 282C935 296 930 304 924 311C923 296 922 286 919 276C912 250 906 225 899 206Z", SCARF),
                  ("M772 188C762 194 756 208 746 228C734 250 726 264 727 282C729 296 734 304 740 311C741 296 742 286 745 276C752 250 758 225 766 206Z", SCARF)],
                 "M780 192L890 192C904 225 914 255 921 287L914 286L908 279L905 290L896 293L890 288L884 298C872 304 862 306 852 306L846 298L838 302L830 309L824 299L812 304C800 306 790 303 782 299L778 289L768 293L758 288L754 280L748 287L743 288C750 255 762 225 780 192Z"),
        "sit":  ([("M893 186C903 190 910 210 924 232C940 256 955 274 970 288C964 295 952 295 942 292C932 270 912 230 900 205Z", SCARF)],
                 "M785 196L897 192C912 220 928 255 950 291L940 294L930 291L916 297L890 298L850 299L790 299L745 298L730 293L716 296L694 289C730 270 768 235 785 196Z"),
        "run":  ([("M888 184C908 188 926 200 944 222C958 238 970 248 972 262C966 266 958 268 950 268C944 254 930 238 914 224C902 214 894 204 890 196Z", SCARF)],
                 "M800 194L892 186C912 212 934 236 952 266L944 270L936 264L934 274L922 276L914 268L906 278C894 276 884 270 876 262L868 266L846 252C826 236 806 220 800 194Z"),
    }

    def capes(self):
        edges, back = self.CAPES[self.cape_kind]
        amp, cycles = self.get("cape_amp", 5), self.get("cape_cycles", 1)
        spread = 1 + (self.b["sh"] - 40) / 60
        n = 8 * cycles

        def moved(d, t):
            def f(x, y):
                hang = max(0, y - 196) / 110
                far = max(0, x - 890) / 80 if self.cape_kind == "run" else 0
                push = amp * hang * math.sin(2 * math.pi * t * cycles - y * .035) * (1 if self.cape_kind != "both" else math.copysign(1, x - CX))
                return CX + (x - CX) * spread + push, y + amp * (.25 * hang + far) * math.sin(2 * math.pi * t * cycles - x * .045)
            return warp(d, f)

        keyed_ = lambda d: morph({round(self.frames * i / n): moved(d, i / n % 1) for i in range(n + 1)}, 0)
        self.layer("cape_edge", [shape(keyed_(d), fill(c), stroke(INK, W)) for d, c in edges], "torso")
        self.layer("cape_back", [shape(keyed_(d), stroke("#430C17", 1.6)) for d in ("M850 215C855 240 862 265 866 292", "M880 215C888 240 898 262 904 280")] + [
                                 shape(keyed_(back), fill(CAPE_IN), stroke(INK, W))], "torso")

    # ---------- head
    def head(self):
        skin = self.face == "skin"
        eyes = eyes_skin(self.eyes) if skin else eyes_glow(self.eyes)
        eye_s = (100, 100)
        if self.blink:
            f = self.frames
            b0 = round(f * .78)
            eye_s = {0: (100, 100), b0: (100, 100), b0 + 3: (100, 8), b0 + 6: (100, 100), f: (100, 100)}
        if "eye_s" in self.tr:
            eye_s = val(self.sampled(lambda t: at(self.tr["eye_s"], t), 1), 0)
        eyes = [group(eyes, p=(824, 146), a=(824, 146), s=eye_s)]
        m = mouth(self.mouth_kind, self.face == "glow")
        ms = self.get("mouth_s", None)
        if m:
            pivot = (822, 177)
            m = [group(m, p=pivot, a=pivot, s=val(self.sampled(lambda t: at(ms, t), 1), 0) if ms else (100, 100))]
        sway = self.get("crest_sway", wave(-1.6, 1.6))
        hole = HOLES[self.hole]
        face = [flat("M829 146C828 160 830 172 838 184L838 196C828 192 818 193 808 195.5L807.5 189C818 189 826 186 828 178Z", SKIN_SHADE, 55),
                shape(path(hole), fill(SKIN), stroke(INK, W))] if skin else [shape(path(hole), fill(INK), stroke(INK, W))]
        if self.face == "half":
            face = [flat("M806 164L821.5 168L839 163L837 196C828 192 818 193 808.5 195Z", SKIN)] + face
        helmet = helm() + [
            ln("M788.5 133L791 148.5L807 157.5L809.5 190 M861.5 132L860 149L839 157.5L836 192", HELM_SHADE, 1.6),
        ] + eyes + m + face + [
            flat("M868 117L883 121.5C884 140 882 156 877 171C870 179 862 184 853 189C863 165 869 145 868 117Z", HELM_SHADE),
            shape(path(PLATE_D), fill(HELM), stroke(INK, W)),
        ] + helm_back() + [
            flat("M860 93C870 100 877 110 880 121L866 116C867 107 865 100 860 93Z", HELM_SHADE),
            solid("M781.5 119C786 96 800 82 822 80C850 78 874 94 881 121L821 105Z", HELM),
        ]
        self.layer("helm", self.over_head + helmet, "head")
        top = (822, 80)
        kind = self.crest_kind
        plume = []
        if kind in ("red", "short", "rusty"):
            art = crest("#9A8576", "#6F5E53", "#B7A08E") if kind == "rusty" else crest()
            size = (72, 62) if kind == "short" else (100, 100)
            plume.append(("crest", art, dict(p=top, a=top, s=size, r=self.sampled(lambda t: at(sway, t)))))
        if kind == "front":
            art = [ln("M813 47L816 74 M822 46V74 M831 47L828 74", CREST_SHADE, 1.6), flat("M832 42L842 41L834 78L828 78Z", CREST_SHADE),
                   solid("M801 42C812 35.5 832 35.5 843 42L840 45L804 45Z", CREST_TOP, 2), solid("M801 42L843 42L834 79L812 79Z", CREST)]
            plume.append(("crest", art, dict(p=top, a=top, r=self.sampled(lambda t: at(sway, t)))))
        flames = {
            "short": ([(844, 50, 9), (856, 38, 9), (868, 58, 8)], 84, 96),
            "small": ([(808, 60, 9), (822, 38, 11), (836, 56, 9)], 84, 92),
            "fire":  ([(790, 66, 12), (806, 46, 12), (826, 20, 15), (848, 40, 13), (866, 62, 12)], 98, 124),
            "wind":  ([(-17, -44, 11), (0, -78, 13), (16, -52, 11)], 0, 14),
        }
        if self.tr.get("wind_flame"):
            kind_f = "wind"
        else:
            kind_f = kind
        if kind_f in flames:
            tips, base, bottom = flames[kind_f]
            big = kind_f == "fire"
            tr = dict(p=(866, 96), r=64) if kind_f == "wind" else {}
            plume.append(("flame", fire(tips, base, bottom, self.frames, 3 if big else 2.2, cycles=max(1, round(self.frames / 45)), nest=(1, .82, .62) if big else (1, .74, .46)), tr))
        for name, art, tr in plume:
            self.layer(name, art, "head", **tr)
        pivot = (826, 188)
        off = self.get("head", (0, 0))
        rot = self.get("head_r", wave(-1.2, 1.2))
        self.layer("head", None, "torso", p=self.sampled(lambda t: (pivot[0] + at(off, t)[0], pivot[1] + at(off, t)[1])), a=pivot, r=self.sampled(lambda t: at(rot, t)))

    # ---------- put it together, front to back
    def save(self, folder):
        for name, shapes, parent, tr in self.front:
            self.layer(name, shapes, parent, **tr)
        if self.arms_z == "front":
            self.arm(-1), self.arm(1)
        elif self.arms_z == "left_front":
            self.arm(-1)
        elif self.arms_z == "right_front":
            self.arm(1)
        for name, shapes, parent, tr in self.mid:
            self.layer(name, shapes, parent, **tr)
        self.head()
        b = self.b
        spread = max(.74, min(1.3, b["sh"] / 40))
        wide = lambda d: warp(d, lambda x, y: (CX - 2 + (x - CX + 2) * (spread if abs(x - CX) > 14 else 1), y))
        self.layer("scarf", [
            shape(circle(800, 199, 8), fill(PIN), stroke(INK, 2.2)),
            ln(wide("M812 201C826 205 842 203 858 195 M782 185L792 192"), SCARF_SHADE, 1.8),
            solid(wide("M776 185C779 179 786 180 791 184L806 195C816 199 832 199 844 195C858 190 868 183 880 180C891 178 899 186 903 199L897 201C893 192 886 190 878 194C864 201 850 209 830 209C814 209 800 203 790 196L777 189Z"), SCARF),
        ], "torso")
        if self.arms_z == "mid":
            self.arm(-1), self.arm(1)
        elif self.arms_z == "left_front":
            self.arm(1)
        elif self.arms_z == "right_front":
            self.arm(-1)
        detail, belly, belt, trunk = self.trunk()
        if not self.legs:
            self.layer("seated_legs", self.legs_art, "root")
        puff = self.get("belly_s", {0: (100, 100), .5: (101.5, 102)})
        if belly:
            self.layer("belly", belly, "torso", p=(CX, 240), a=(CX, 240), s=self.sampled(lambda t: at(puff, t), .2))
        self.layer("belt", belt, "torso")
        breath = self.get("breath", {0: (100, 100), .5: (101.4, 102)})
        self.layer("chest", detail + trunk, "torso", p=(CX, 254), a=(CX, 254), s=self.sampled(lambda t: at(breath, t), .2))
        self.layer("shorts", self.shorts(), "pelvis")
        if self.legs:
            self.leg(-1), self.leg(1)
        self.capes()
        lean, body = self.get("lean", 0), self.get("shift", (0, 0))
        self.layer("torso", None, "pelvis", p=(CX, 258), a=(CX, 258), r=self.sampled(lambda t: at(lean, t)))
        self.layer("pelvis", None, "root", p=self.sampled(lambda t: at(body, t)))
        for name, shapes, parent, tr in self.behind:
            self.layer(name, shapes, parent, **tr)
        sx = -SCALE if self.flip else SCALE
        lift = self.get("lift", 0)
        self.layer("root", None, None, p=self.sampled(lambda t: (200, 468 - at(lift, t))), a=(CX, GROUND), s=(sx, SCALE))
        self.an.save(folder)
        return self
