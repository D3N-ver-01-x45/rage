"""
The 32 soldier animations, numbered like Kyle's character sheets.

Each function poses one Figure and saves it. Body and hand positions are in the
sheet units explained in soldier.py; props and effects use the same units.
"""
import math

from rage_lottie import *
from soldier import *

TAU = 2 * math.pi


# ============================================================ effects

def frames_of(fig, track):
    """{moment: value} to {frame: value}."""
    return {round(k * fig.frames): v for k, v in track.items()} if isinstance(track, dict) else track


def add(fig, where, name, shapes, parent="root", **tr):
    where.append((name, shapes, parent, {k: frames_of(fig, v) for k, v in tr.items()}))


def rays(fig, spots, color=GOLD, pulses=2, parent="root", edge=True):
    """Pointed ticks that flash. spots = [(x, y, angle, length)]; the angle is where they point."""
    items = [shape(path(f"M-2.4 0L0 {-n}L2.4 0C1.5 1.5 -1.5 1.5 -2.4 0Z"), fill(color), *([stroke(INK, 1.1)] if edge else []), p=(x, y), r=a) for x, y, a, n in spots]
    cx, cy = sum(s[0] for s in spots) / len(spots), sum(s[1] for s in spots) / len(spots)
    o, s = {}, {}
    for i in range(pulses):
        a, w = i / pulses, 1 / pulses
        o.update({a: 0, a + w * .2: 100, a + w * .6: 100, a + w * .9: 0})
        s.update({a: (70, 70), a + w * .25: (108, 108), a + w * .9: (116, 116), a + w * .97: (70, 70)})
    o[1], s[1] = 0, (70, 70)
    add(fig, fig.front, f"rays_{len(fig.front)}", items, parent, p=(cx, cy), a=(cx, cy), o=o, s=s)


def sweat(fig, x, y, start, fall=26, drift=0, size=1.0, color="#A9DDF2", parent="root", edge=True):
    drop = [flat("M-1.4 1C-1.6 3 -.6 4.2 .4 4.2", "#FFFFFF"), shape(path("M0 -5C2 -1 3.6 .6 3.6 2.8C3.6 5 2 6.4 0 6.4C-2 6.4 -3.6 5 -3.6 2.8C-3.6 .6 -2 -1 0 -5Z"), fill(color), *([stroke("#2F5E78", 1.2)] if edge else []))]
    e = min(.98, start + .42)
    o = {0: 0, start: 0, start + .06: 100, e - .1: 100, e: 0, 1: 0} if start else {0: 0, .06: 100, e - .1: 100, e: 0, 1: 0}
    p = {0: (x, y), start: (x, y), e: (x + drift, y + fall), 1: (x + drift, y + fall)} if start else {0: (x, y), e: (x + drift, y + fall), 1: (x + drift, y + fall)}
    add(fig, fig.front, f"drop_{len(fig.front)}", drop, parent, p=p, o=o, s=(100 * size, 100 * size))


def sparkle(fig, x, y, size, start, color="#FFC629"):
    d = f"M0 {-size}C{size * .12} {-size * .2} {size * .2} {-size * .12} {size} 0C{size * .2} {size * .12} {size * .12} {size * .2} 0 {size}C{-size * .12} {size * .2} {-size * .2} {size * .12} {-size} 0C{-size * .2} {-size * .12} {-size * .12} {-size * .2} 0 {-size}Z"
    on = lambda lo, hi: {**({} if start == 0 else {0: lo}), start: lo, start + .2: hi, start + .4: lo, 1: lo}
    add(fig, fig.front, f"sparkle_{len(fig.front)}", [shape(path(d), fill(color), stroke("#FF9A1F", 1))], p=(x, y), s=on((0, 0), (100, 100)), r=on(-20, 20))


def cloud(fig, x, y, start, to, size=1.0, color="#E9DDC9", ink=None, where=None):
    """A puff that grows, drifts and fades."""
    art = [ln("M-6 1C-4 -3 1 -3 2 0 M3 -4C6 -6 9 -4 9 -1", ink or "#C9B79C", 1.2),
           shape(path("M-12 6C-17 5 -17 -2 -12 -3C-12 -9 -4 -11 -1 -7C3 -12 11 -9 10 -3C15 -3 16 5 11 6C6 8 -6 8 -12 6Z"), fill(color), *([stroke(ink, 1.6)] if ink else []))]
    e = min(.99, start + .5)
    pre = {0: 0} if start else {}
    o = {**pre, start: 0, start + .07: 100, e - .15: 100, e: 0, 1: 0}
    s0, s1 = (30 * size, 30 * size), (105 * size, 105 * size)
    s = {**({0: s0} if start else {}), start: s0, e: s1, 1: s1}
    p = {**({0: (x, y)} if start else {}), start: (x, y), e: to, 1: to}
    add(fig, fig.front if where is None else where, f"puff_{len(fig.front) + len(fig.behind)}", art, p=p, s=s, o=o)


def shakes(fig, spots, pulses=3, color=INK, w=1.6):
    """Little curved lines that flicker beside a trembling or moving part."""
    for i, d in enumerate(spots):
        o = {}
        for k in range(pulses):
            a = k / pulses
            o.update({round(a, 4): 0 if (k + i) % 2 else 100, round(a + .5 / pulses, 4): 100 if (k + i) % 2 else 0})
        o[1] = o[0]
        add(fig, fig.front, f"shake_{i}", [ln(d, color, w)], o=o)


def embers(fig, spots, color="#FF6A1F"):
    """Sparks rising off a fire. spots = [(x, y, start)]"""
    for x, y, st in spots:
        e = min(.98, st + .55)
        pre = lambda v: {0: v} if st else {}
        add(fig, fig.front, f"ember_{len(fig.front)}", [flat("M0 -7C2 -3 4.5 0 3 4C1.5 6.5 -2.5 6 -3 3C-3.4 0 -1 -2 0 -7Z", color)],
            p={**pre((x, y)), st: (x, y), e: (x + 5, y - 42), 1: (x + 5, y - 42)}, o={**pre(0), st: 0, st + .1: 100, e - .15: 100, e: 0, 1: 0},
            s={**pre((110, 110)), st: (110, 110), e: (40, 40), 1: (40, 40)})


def shake(size, n):
    """A tremble: n quick back-and-forths that fit the loop."""
    return lambda t: (size * math.sin(TAU * n * t), 0)


# ============================================================ 1 to 8: moods and actions

def weak():
    f = Figure("01_weak", "weak", 72, eyes="sad", crest="short", hands=("open", "open"), step=2, 
               lean=wave(-7, -9), head=wave((-12, 6), (-13, 10)), head_r=wave(-9, -13), shift=lambda t: (.8 * math.sin(TAU * 12 * t), 6 + 1.2 * math.sin(TAU * t)),
               hand_l=wave((779, 270), (777, 273)), hand_r=wave((876, 270), (874, 273)), foot_l=(803, 330), foot_r=(853, 330), cape_amp=3,
               eye_s=wave((100, 80), (100, 55)), blink=False)
    sweat(f, 846, 92, 0, 22, 2, parent="head"), sweat(f, 868, 122, .45, 24, 1, parent="head")
    shakes(f, ["M752 226C748 230 756 233 752 238C748 242 756 245 752 249", "M893 262C889 266 897 269 893 274", "M776 306C772 310 780 313 776 318", "M886 308C882 312 890 315 886 320"], 6)
    return f


def lean():
    return Figure("02_lean", "lean", 60, shift=wave((0, 0), (0, 1.5)), hand_l=wave((763, 262), (761, 258)), hand_r=wave((895, 262), (897, 258)))


def fit():
    return Figure("03_fit", "fit", 66, shift=wave((0, 0), (0, 1.6)), breath=wave((100, 100), (103, 102.5)), lean=wave(-.8, .8),
                  hand_l={0: (762, 262), .35: (755, 252), .55: (755, 252), .8: (762, 262)}, hand_r={0: (896, 262), .35: (903, 252), .55: (903, 252), .8: (896, 262)}, cape_amp=6)


def heavy():
    rub = lambda x, y, s: lambda t: (x + s * 3 * math.sin(TAU * t), y + 3 * math.cos(TAU * t))
    return Figure("04_heavy", "heavy", 66, hands=("open", "open"), shift=wave((0, 0), (0, 2)), belly_s=wave((100, 100), (104, 105)),
                  hand_l=rub(794, 256, 1), hand_r=rub(864, 256, -1), turn_l=-38, turn_r=38, lean=wave(-1, 1), head_r=wave(-1.5, 1))


def eating():
    bite = {0: (0, 0), .14: (0, -11), .24: (0, -11), .4: (0, 0)}
    go = lambda x, y: {k: (x, y + v[1]) for k, v in bite.items()}
    f = Figure("05_eating", "lean", 60, flip=True, face="skin", eyes="happy", mouth="chew", arms="front", blink=False,
               hands=("grip", "grip"), hand_l=go(764, 221), hand_r=go(869, 217), arm_longer=-7, turn_l=0, turn_r=0, shift=wave((0, 0), (0, 1.5), 2),
               head_r={0: 0, .14: -5, .24: -3, .4: 0, .55: 1.5, .7: -1, .85: 1.5}, mouth_s={0: (100, 100), .14: (100, 180), .24: (90, 60), .4: (112, 90), .5: (90, 130), .6: (112, 90), .7: (90, 130), .8: (112, 90), .9: (95, 120)})
    meat = [ln("M806 216C812 210 822 208 830 210", "#E08A4E", 2.4),
            flat("M811 206C817 203 823 204 827 207C822 212 815 213 809 211Z", "#F2A08C"),
            flat("M846 209C852 220 848 234 836 238C822 243 806 238 797 230C808 246 836 250 850 237C860 227 858 214 846 209Z", "#8A4420"),
            solid("M794 226C796 214 804 206 811 206C814 211 822 211 827 207C840 203 853 208 856 220C859 233 848 244 832 245C818 246 806 240 797 233C794 231 793 229 794 226Z", "#B5622F")]
    bone_ = [solid("M797 222L772 223C770 217 762 216 760 221C756 222 756 228 760 229C761 234 768 235 771 230L797 232Z", "#F6EBD6", 2.2),
             solid("M852 220L876 216C877 210 885 209 887 214C892 215 892 221 888 222C888 228 880 229 877 224L852 230Z", "#F6EBD6", 2.2)]
    fingers = [solid(f"M{x - 3.4} {y - 6}C{x - 3.4} {y - 10} {x + 3.4} {y - 10} {x + 3.4} {y - 6}L{x + 3.4} {y + 5}C{x + 3.4} {y + 8} {x - 3.4} {y + 8} {x - 3.4} {y + 5}Z", SKIN, 1.6) for x, y in ((776, 227), (782.5, 227), (789, 227), (862, 223), (868.5, 222), (875, 221))]
    f.front.append(("meat", fingers + meat + bone_, "torso", dict(p=f.sampled(lambda t: (0, at(bite, t)[1] - 9)))))
    rays(f, [(760, 176, -60, 11), (767, 166, -40, 12), (778, 159, -20, 10)], pulses=2)
    return f


def full():
    f = Figure("06_full", "full", 72, flip=True, face="skin", eyes="happy", mouth="laugh", blink=False, hands=("open", "open"),
               hand_l=wave((800, 250), (803, 254), 3), hand_r=lambda t: (858 + 3 * math.sin(TAU * 2 * t), 252 + 4 * math.cos(TAU * 2 * t)), turn_l=-45, turn_r=45,
               belly_s={0: (100, 100), .16: (107, 108), .24: (96, 95), .34: (102, 103), .44: (100, 100)}, shift={0: (0, 0), .16: (0, 3), .24: (0, -2), .4: (0, 0)},
               lean={0: 0, .16: 3, .24: -3, .45: 0}, head_r={0: 0, .16: 5, .24: -5, .45: 0, .7: 2},
               mouth_s={0: (80, 45), .16: (70, 30), .24: (112, 115), .42: (108, 108), .6: (100, 80), .75: (100, 95)})
    cloud(f, 782, 182, .2, (726, 162), 1.35, "#F4D98B", "#C79A3A")
    rays(f, [(760, 142, -35, 11), (770, 134, -18, 13), (781, 130, -4, 11)], pulses=1)
    return f


def lift():
    dip = {0: 0, .35: 26, .45: 26, .72: -1, .82: 0}
    b = lambda t: (0, at(dip, t) + 1)
    f = Figure("07_lift", "fit", 72, face="skin", eyes="strain", mouth="grit", blink=False, arms="front", hands=("grip", "grip"), step=2, cape_shape="both",
               arm_longer=24, bend_l=-1, bend_r=1, hand_l=(749, 128), hand_r=(911, 128), shift=b, foot_l=(782, 330), foot_r=(876, 330), knee_l=1, knee_r=-1,
               head=lambda t: (.5 * math.sin(TAU * 12 * t), 2), head_r=0, mouth_s=wave((100, 100), (106, 112), 4))
    plate = lambda x, h, w: [flat(f"M{x + w * .2} {128 - h + 3}L{x + w - 1.5} {128 - h + 3}L{x + w - 1.5} {128 + h - 3}L{x + w * .2} {128 + h - 3}Z", "#7D1D25"),
                             shape(rect(x, 128 - h, w, 2 * h, 4), fill("#B8343C"), stroke(INK, W))]
    f.front.append(("bar", [shape(path(f"M{x} 122V133"), stroke(SKIN, 7)) for x in ()] +
                    [solid(f"M{x - 3.4} 122C{x - 3.4} 118 {x + 3.4} 118 {x + 3.4} 122L{x + 3.4} 133C{x + 3.4} 137 {x - 3.4} 137 {x - 3.4} 133Z", SKIN, 1.6) for x in (742, 748.7, 755.4, 762, 898, 904.7, 911.4, 918)] +
                    plate(722, 24, 10) + plate(711, 30, 12) + plate(928, 24, 10) + plate(937, 30, 12) +
                    [flat("M694 125H966V126.8H694Z", "#D5D8DC"), shape(rect(692, 124.5, 276, 7, 3), fill("#8A9097"), stroke(INK, 2.2))], "torso", {}))
    shakes(f, ["M724 176C730 190 738 200 748 206", "M716 184C721 195 727 203 734 208", "M932 176C926 190 918 200 908 206", "M940 184C935 195 929 203 922 208", "M752 292C748 300 748 308 752 316", "M908 292C912 300 912 308 908 316"], 4, "#8D7A74")
    sweat(f, 780, 100, .3, -18, -14), sweat(f, 876, 100, .45, -18, 14)
    return f


def pr():
    up = {0: (0, 0), .12: (0, 5), .24: (0, -5), .36: (0, 0), .62: (0, 4), .74: (0, -3), .86: (0, 0)}
    f = Figure("08_pr_roar", "fit", 60, mouth="roar", blink=False, step=2, arm_longer=10, bend_l=-1, bend_r=1, cape_shape="both",
               hand_l={0: (746, 146), .12: (752, 160), .24: (742, 136), .36: (746, 146), .62: (751, 156), .74: (743, 138), .86: (746, 146)},
               hand_r={0: (911, 146), .12: (905, 160), .24: (915, 136), .36: (911, 146), .62: (906, 156), .74: (914, 138), .86: (911, 146)},
               shift=up, head_r=lambda t: 1.6 * math.sin(TAU * 5 * t), mouth_s=wave((92, 82), (108, 112), 5), breath=wave((100, 100), (104, 103), 2))
    fire_ = fire([(718, 226, 17), (738, 196, 17), (760, 214, 18), (800, 230, 24), (858, 230, 24), (898, 214, 18), (920, 192, 17), (940, 226, 17)], 312, 350, 60, 4, False, ("#FFB11F", "#FFD24A", "#FFEFA0"), 2, .3, (1, .84, .64))
    f.behind.append(("fire", fire_, "root", {}))
    rays(f, [(742, 78, -40, 18), (758, 66, -26, 20), (722, 94, -58, 14)]), rays(f, [(914, 78, 40, 18), (898, 66, 26, 20), (934, 94, 58, 14)])
    embers(f, [(712, 230, 0), (944, 226, .3), (728, 190, .42)], "#FFB11F")
    return f


# ============================================================ 9 to 16

def skinny_fat():
    return Figure("09_skinny_fat", "skinnyfat", 72, eyes="angry", hole="sad", eye_s={0: (100, 62), .4: (100, 45), .7: (100, 62), .76: (100, 8), .82: (100, 62)}, hand_l=(792, 254), hand_r=(864, 254), turn_l=-20, turn_r=20,
                  shift=wave((0, 0), (2, 1)), belly_s={0: (100, 100), .3: (106, 106), .6: (100, 100)}, head_r=wave(1, -4), foot_l=(808, 330), foot_r=(850, 330))


def hydrating():
    sip = {0: 0, .3: 1, .75: 1}
    f = Figure("10_hydrating", "fit", 72, face="half", eyes="happy", mouth="drink", arms="left_front", wind_flame=True, blink=False,
               hand_l=lambda t: (765, 170 - 9 * at(sip, t)), bend_l=1, arm_longer=2, head_r=lambda t: 5 * at(sip, t), shift=wave((0, 0), (0, 1.5), 2),
               mouth_s=wave((92, 92), (108, 110), 4))
    bottle = ([solid(f"M{x - 3.4} -13C{x - 3.4} -17 {x + 3.4} -17 {x + 3.4} -13L{x + 3.4} -3C{x + 3.4} 0 {x - 3.4} 0 {x - 3.4} -3Z", SKIN, 1.6) for x in (-10, -3.4, 3.2, 9.8)] +
              [flat("M-32 -8L16 -8L16 -5L-32 -5Z", "#FFFFFF", 55), flat("M-14 11.6C-6 2 6 6 21 1L21 11.6Z", "#C23A4E"),
               solid("M-38 -9C-38 -12 -36 -13 -33 -13L20 -13L20 13L-33 13C-36 13 -38 12 -38 9Z", "#C5CCD6"), solid("M20 -14L33 -11L33 11L20 14Z", "#3A3F47"), solid("M32 -6L43 -4L43 4L32 6Z", "#23272D")])
    f.front.append(("bottle", bottle, "torso", dict(p=f.sampled(lambda t: (770, 170 - 9 * at(sip, t))), r=f.sampled(lambda t: 8 + 9 * at(sip, t)))))
    for i, (x, y, dx) in enumerate(((768, 142, -13), (780, 134, -4), (792, 136, 6))):
        sweat(f, x, y, .12 + i * .2, -20, dx, 1.05, "#7CCBEE")
    return f


def sleep():
    f = Figure("11_sleep", "lean", 90, eyes="asleep", crest="small", blink=False, legs=False, cape_shape="sit", arms="mid", hands=("open", "open"),
               shift=(0, 46), lean=wave(-2, 1), head=wave((-3, 4), (-4, 9)), head_r=wave(-9, -14), hand_l=wave((807, 256), (807, 257)), hand_r=wave((846, 256), (846, 257)), turn_l=-22, turn_r=22,
               bend_l=1, bend_r=-1, breath=wave((100, 100), (104, 105)), cape_amp=1.5)
    shin = lambda s: [ln(f"M{CX - s * 26} 318L{CX - s * 17} 334 M{CX - s * 14} 317L{CX - s * 6} 336 M{CX - s * 3} 319L{CX + s * 5} 338 M{CX - s * 26} 331L{CX - s * 12} 318", LEATHER_SHADE, 1.5),
                      solid(f"M{CX - s * 34} 316C{CX - s * 16} 313 {CX + s * 4} 316 {CX + s * 14} 323L{CX + s * 10} 341C{CX - s * 6} 337 {CX - s * 22} 336 {CX - s * 34} 336Z", LEATHER)]
    foot = lambda s: [solid(f"M{CX + s * 10} 322C{CX + s * 20} 322 {CX + s * 32} 330 {CX + s * 33} 336C{CX + s * 32} 342 {CX + s * 16} 344 {CX + s * 6} 341Z", SKIN), ]
    strap = lambda s: [solid(f"M{CX + s * 12} 321L{CX + s * 19} 323L{CX + s * 14} 343L{CX + s * 6} 342Z", LEATHER_SHADE, 1.6)]
    thigh = lambda s: [flat(f"M{CX + s * 30} 340C{CX + s * 50} 342 {CX + s * 66} 340 {CX + s * 69} 330C{CX + s * 60} 334 {CX + s * 46} 334 {CX + s * 30} 332Z", SKIN_SHADE),
                       solid(f"M{CX + s * 22} 308C{CX + s * 40} 304 {CX + s * 62} 312 {CX + s * 69} 324C{CX + s * 74} 336 {CX + s * 62} 342 {CX + s * 48} 342L{CX + s * 14} 342Z", SKIN)]
    f.legs_art = strap(-1) + foot(-1) + shin(-1) + strap(1) + foot(1) + shin(1) + thigh(-1) + thigh(1)
    for i, (x, y, k) in enumerate(((884, 122, 62), (900, 100, 85), (918, 74, 112))):
        st = i * .2
        add(f, f.front, f"z{i}", [ln("M-7 -8H7L-7 8H7", INK, 6.4), ln("M-7 -8H7L-7 8H7", BONE, 0.1)], p={0: (x - 6, y + 12), st + .001: (x - 6, y + 12), st + .35: (x, y), 1: (x + 4, y - 6)}, s=(k, k), r=wave(-8, 8),
            o={0: 0, st + .001: 0, st + .15: 100, .85: 100, .97: 0})
    return f


def sore():
    f = Figure("12_sore", "fit", 72, face="skin", eyes="wince", mouth="grit", arms="left_front", blink=False, hands=("open", "fist"),
               hand_l=lambda t: (869 + 3 * math.sin(TAU * 3 * t), 203 + 3 * math.cos(TAU * 3 * t)), arm_longer=9, bend_l=1, turn_l=20, lean=wave(-3, -5), head=wave((-4, 2), (-5, 4)), head_r=wave(-6, -9),
               shift=wave((0, 1), (0, 3)), hand_r=(903, 262), mouth_s=wave((100, 90), (104, 108), 3))
    sweat(f, 852, 108, 0, 24, 3, parent="head"), sweat(f, 866, 134, .4, 26, 2, parent="head")
    shakes(f, ["M902 170C910 176 915 184 917 193", "M911 164C921 172 927 182 929 193"], 3)
    cloud(f, 778, 206, .15, (742, 214), .85, "#FFFFFF", INK), cloud(f, 778, 206, .5, (744, 212), .7, "#FFFFFF", INK)
    return f


def run_cycle(back=45, high=34, turn=48):
    def foot(phase):
        def g(t):
            a = TAU * (t * 2 + phase)
            up = max(0, -math.sin(a))
            return (830 - back * math.cos(a) + 4, 328 - high * up ** .8 - 9 * math.cos(a) ** 2)
        return g

    def tilt(phase):
        return lambda t: -turn * max(0, math.cos(TAU * (t * 2 + phase) - 3.5)) + 12 * max(0, math.cos(TAU * (t * 2 + phase)))
    swing = lambda phase, x, y: lambda t: (x - 33 * math.cos(TAU * (t * 2 + phase)), y - 17 * math.cos(TAU * (t * 2 + phase)))
    return dict(foot_l=foot(0), foot_r=foot(.5), foot_turn_l=tilt(0), foot_turn_r=tilt(.5), knee_l=1, knee_r=1, foot_way=1, hips=9, bend_l=-1, bend_r=-1,
                hand_l=swing(.5, 776, 228), hand_r=swing(0, 886, 232), shift=lambda t: (0, -5 - 4 * math.cos(TAU * 4 * t)), step=1, cape_cycles=2)


def running():
    f = Figure("13_running", "lean", 40, flip=True, face="skin", eyes="dots", mouth="smile", cape_shape="run", lean=-13, head_r=wave(6, 9, 2), blink=False, cape_amp=8, **run_cycle())
    for i in range(3):
        cloud(f, 872, 336, i / 3 if i < 2 else .49, (918 + 8 * (i % 2), 326), .95, where=f.behind)
    return f


def on_fire():
    f = Figure("14_on_fire", "fit", 60, crest="front", cape_shape="both", blink=False, bend_l=1, bend_r=-1, step=2,
               hand_l=lambda t: (752 + math.sin(TAU * 8 * t), 214 + 2 * math.sin(TAU * t)), hand_r=lambda t: (906 - math.sin(TAU * 8 * t), 214 + 2 * math.sin(TAU * t)), turn_l=0, turn_r=0,
               breath=wave((100, 100), (104, 103)), shift=wave((0, 0), (0, 2)), head_r=0, eye_s=wave((100, 100), (108, 116), 2))
    aura = fire([(712, 186, 20), (736, 112, 20), (772, 62, 22), (828, 14, 30), (884, 62, 22), (920, 108, 20), (946, 186, 20)], 296, 352, 60, 5, False, ("#F0431C", "#FF9A1C", "#FFD84E"), 2, .24, (1, .9, .78))
    f.behind.append(("aura", aura, "root", {}))
    embers(f, [(716, 170, 0), (762, 70, .3), (900, 78, .12), (944, 168, .42), (860, 40, .44)])
    return f


def weigh_in():
    f = Figure("15_weigh_in", "lean", 72, flip=True, face="skin", eyes="wide", mouth="grin", lift=14, hand_l=(785, 254), hand_r=(873, 254), turn_l=-20, turn_r=20,
               foot_l=(806, 330), foot_r=(850, 330), head={0: (0, 0), .2: (-2, 6), .5: (-2, 6), .65: (0, -3), .8: (0, 0)}, head_r={0: 0, .2: -8, .5: -8, .65: 4, .85: 0},
               shift={0: (0, 0), .55: (0, 0), .62: (0, 4), .7: (0, -3), .8: (0, 0)}, mouth_s={0: (90, 70), .5: (90, 70), .65: (112, 118), .85: (100, 95)})
    ticks = [ln(f"M{x} 346L{x + 1} 351", "#1C2A22", 1.6) for x in range(817, 842, 5)]
    add(f, f.behind, "needle", [ln("M828 351L828 345", "#C3262E", 2)], p=(828, 351), a=(828, 351), r={0: -70, .15: 70, .28: -35, .4: 30, .5: 8, .9: 8})
    add(f, f.behind, "scale", ticks + [solid("M809 343.5L847 343.5L850 353L806 353Z", "#CFE8D2", 1.8), flat("M782 344L874 344L872 346L784 346Z", "#7D8794"),
                                       solid("M778 341L878 341L893 357L763 357Z", "#4B535F"), solid("M763 356L893 356L893 361C893 364 891 365 888 365L768 365C765 365 763 364 763 361Z", "#2B3038")])
    sparkle(f, 742, 150, 13, .5), sparkle(f, 754, 176, 7, .59), sparkle(f, 914, 142, 8, .56)
    return f


def level_up():
    pump = {0: 0, .12: 5, .26: -9, .42: 0, .62: 3, .74: -5, .88: 0}
    hand = lambda t: (908, 140 + at(pump, t))
    f = Figure("16_level_up", "lean", 72, eyes="happy", mouth="roar", blink=False, step=2, cape_shape="both", arm_longer=8, bend_r=1, bend_l=1,
               hand_l={0: (752, 214), .12: (752, 222), .26: (748, 206), .42: (752, 214)}, hand_r=hand, shift=lambda t: (0, at(pump, t) * .5), lean=wave(1.5, -1.5), head_r=wave(-3, 3, 2), mouth_s=wave((94, 86), (106, 108), 4))
    medal = [flat("M0 -8L2.4 -2.6L8 -2.2L3.8 1.6L5.2 7.2L0 4.2L-5.2 7.2L-3.8 1.6L-8 -2.2L-2.4 -2.6Z", "#B87B12"), shape(circle(0, 0, 13), stroke("#C98B1A", 2)),
             shape(path("M-11 -8C-7 -13 -2 -14.5 2 -14"), stroke("#FFF3B8", 3)), shape(circle(0, 0, 18), fill("#F7C533"), stroke(INK, W)),
             solid("M-6 -20L6 -20L5 -15L-5 -15Z", "#D59A1E", 1.8), solid("M-19 -45L-7 -45L5 -19L-5 -19Z", "#C3262E", 2), solid("M19 -45L7 -45L-5 -19L5 -19Z", "#E8A02C", 2)]
    f.front.append(("medal", medal, "torso", dict(p=f.sampled(lambda t: (hand(t)[0], hand(t)[1] - 38)), r=f.sampled(lambda t: 7 * math.sin(TAU * 2 * t)))))
    rays(f, [(748, 92, -58, 15), (758, 78, -42, 18), (772, 67, -28, 16)]), rays(f, [(936, 92, 62, 14), (940, 108, 84, 14), (936, 124, 106, 13)])
    sparkle(f, 726, 150, 11, .1), sparkle(f, 938, 176, 9, .5)
    return f


# ============================================================ 17 to 24: training bodies and growth stages

def skipped_legs():
    f = Figure("17_skipped_leg_day", "topheavy", 72, step=2, shift=lambda t: (3 * math.sin(TAU * t), 1.5 + 1.5 * math.cos(TAU * 2 * t)), lean=wave(-2.5, 2.5), cape_shape="both", cape_amp=4,
               breath=wave((100, 100), (103, 102)), foot_l=(804, 330), foot_r=(852, 330))
    shakes(f, ["M786 304C782 308 790 311 786 316", "M870 304C866 308 874 311 870 316"], 5)
    return f


def only_legs():
    return Figure("18_only_leg_day", "legs", 60, hand_l=(788, 254), hand_r=(870, 254), turn_l=-20, turn_r=20, cape_shape="both", shift={0: (0, 0), .4: (0, 15), .5: (0, 15), .85: (0, 0)},
                  foot_l=(787, 330), foot_r=(873, 330), knee_l=1, knee_r=-1)


def arms_only():
    f = Figure("19_curl_bro", "arms", 60, bend_l=-1, bend_r=1, cape_shape="both", step=2, head_r={0: -5, .25: -9, .5: 5, .75: 9},
               hand_l={0: (757, 160), .25: (764, 170), .5: (755, 156)}, hand_r={0: (901, 160), .25: (903, 156), .5: (901, 160), .75: (894, 170)}, shift=wave((0, 0), (0, 2), 2))
    rays(f, [(722, 172, -70, 12), (726, 158, -52, 12)], pulses=1), rays(f, [(936, 172, 70, 12), (932, 158, 52, 12)], pulses=1)
    return f


def belly_arms():
    return Figure("20_belly_big_arms", "bellyarms", 60, cape_shape="both", hand_l={0: (744, 256), .4: (738, 244), .6: (738, 244)}, hand_r={0: (914, 256), .4: (920, 244), .6: (920, 244)},
                  belly_s={0: (100, 100), .3: (105, 106), .5: (98, 98), .7: (102, 102)}, shift=wave((0, 0), (0, 2)))


def stage_1():
    return Figure("21_stage_1_beginner", "beginner", 72, crest="front", cape_shape="both", hands=("open", "open"), hand_l=wave((780, 268), (778, 266)), hand_r=wave((876, 268), (878, 266)),
                  foot_l=(808, 330), foot_r=(850, 330), shift=wave((-1.5, 0), (1.5, 0)), head_r=wave(-4, 4), cape_amp=3)


def stage_2():
    return Figure("22_stage_2_toned", "toned", 66, crest="front", cape_shape="both", hand_l={0: (769, 264), .4: (763, 254), .6: (763, 254)}, hand_r={0: (889, 264), .4: (895, 254), .6: (895, 254)},
                  shift=wave((0, 0), (0, 1.5)), foot_l=(802, 330), foot_r=(856, 330))


def stage_3():
    return Figure("23_stage_3_hypertrophy", "hyper", 66, cape_shape="both", hand_l={0: (753, 260), .35: (746, 244), .6: (746, 244), .85: (753, 260)}, hand_r={0: (905, 260), .35: (912, 244), .6: (912, 244), .85: (905, 260)},
                  breath={0: (100, 100), .35: (105, 104), .6: (105, 104), .85: (100, 100)}, shift={0: (0, 0), .35: (0, -1), .6: (0, -1), .85: (0, 1)}, cape_amp=6)


def stage_4():
    f = Figure("24_stage_4_titan", "titan", 60, crest="fire", mouth="roar", blink=False, cape_shape="both", step=2, hands=("fist", "fist"),
               hand_l=lambda t: (764 + 3 * math.sin(TAU * t) + .8 * math.sin(TAU * 10 * t), 250), hand_r=lambda t: (900 - 3 * math.sin(TAU * t) - .8 * math.sin(TAU * 10 * t), 250), lean=wave(-2, 0), shift=wave((0, 1), (0, 4)),
               head_r=lambda t: 1.2 * math.sin(TAU * 5 * t), mouth_s=wave((94, 84), (106, 110), 4), breath=wave((100, 100), (104, 103), 2), cape_amp=8)
    embers(f, [(786, 50, 0), (876, 54, .4), (838, 22, .2)])
    return f


# ============================================================ 25 to 32: body types

def ectomorph():
    f = Figure("25_ectomorph", "ecto", 72, crest="fire", cape_shape="both", hands=("open", "open"), hand_l=wave((781, 270), (779, 267)), hand_r=wave((875, 270), (877, 267)), foot_l=(808, 330), foot_r=(848, 330),
               shift=wave((0, 0), (0, 1.5)), head_r={0: 0, .3: -5, .5: -5, .75: 3})
    embers(f, [(792, 44, .1), (866, 46, .45)])
    return f


def endomorph():
    return Figure("26_endomorph", "endo", 66, cape_shape="both", shift={0: (0, 0), .25: (0, 4), .5: (0, 0), .75: (0, 4)}, belly_s={0: (100, 100), .25: (104, 96), .5: (99, 104), .75: (104, 96)}, lean=wave(-1.5, 1.5),
                  hand_l=wave((750, 256), (747, 252), 2), hand_r=wave((908, 256), (911, 252), 2))


def shredded():
    f = Figure("27_shredded", "shredded", 72, cape_shape="both", hand_l={0: (756, 260), .35: (747, 246), .65: (747, 246)}, hand_r={0: (902, 260), .35: (911, 246), .65: (911, 246)},
               breath={0: (100, 100), .35: (95, 103), .65: (95, 103)}, lean=wave(-1.5, 1.5))
    sweat(f, 800, 214, .1, 22, 1, .7, parent="torso"), sweat(f, 856, 212, .5, 24, -1, .7, parent="torso")
    return f


def dirty_bulk():
    return Figure("28_dirty_bulk", "heavy", 60, face="skin", eyes="white", mouth="roar", blink=False, cape_shape="both", step=2, hand_l={0: (746, 254), .3: (739, 238), .6: (739, 238)}, hand_r={0: (912, 254), .3: (919, 238), .6: (919, 238)},
                  belly_s=wave((100, 100), (105, 106), 2), shift=wave((0, 0), (0, 3), 2), head_r=lambda t: 1.5 * math.sin(TAU * 4 * t), mouth_s=wave((94, 80), (106, 108), 4))


def strongman():
    stomp = {0: (787, 330), .2: (781, 312), .3: (781, 312), .38: (787, 330)}
    f = Figure("29_strongman", "strongman", 72, step=2, cape_shape="both", foot_l=stomp, shift={0: (0, 0), .2: (5, -2), .3: (5, -2), .38: (0, 6), .5: (0, 0)}, lean={0: 0, .25: 4, .38: -1, .5: 0}, breath={0: (100, 100), .6: (104, 104)})
    cloud(f, 768, 342, .38, (738, 336), .8), cloud(f, 806, 342, .38, (824, 338), .7)
    return f


def endurance():
    f = Figure("30_endurance", "runner", 36, cape_shape="run", lean=-11, head_r=wave(4, 7, 2), blink=False, cape_amp=8, **run_cycle(48, 36, 55))
    cloud(f, 876, 336, 0, (926, 326), .7, where=f.behind), cloud(f, 876, 336, .49, (922, 330), .7, where=f.behind)
    shakes(f, ["M912 150H950", "M920 300H962", "M926 178H948"], 2, "#B9A795", 2)
    return f


def calisthenics():
    hop = {0: 0, .15: 0, .32: 30, .42: 30, .58: 0}
    return Figure("31_calisthenics", "vtaper", 66, step=2, cape_shape="both", lift=lambda t: at(hop, t), foot_l={0: (798, 330), .32: (806, 334), .42: (806, 334), .58: (798, 330)}, foot_r={0: (862, 330), .32: (854, 334), .42: (854, 334), .58: (862, 330)},
                  foot_turn_l={0: 0, .32: -28, .42: -28, .58: 0}, foot_turn_r={0: 0, .32: 28, .42: 28, .58: 0}, shift={0: (0, 0), .14: (0, 13), .3: (0, 0), .58: (0, 0), .66: (0, 9), .82: (0, 0)},
                  hand_l={0: (748, 256), .14: (752, 260), .32: (730, 212), .42: (730, 212), .66: (750, 258), .85: (748, 256)}, hand_r={0: (910, 256), .14: (906, 260), .32: (928, 212), .42: (928, 212), .66: (908, 258), .85: (910, 256)}, cape_amp=7)


def rusty():
    f = Figure("32_rusty", "rusty", 84, crest="rusty", eyes="sad", mouth="sad", hands=("open", "open"), hand_l=wave((777, 270), (775, 274)), hand_r=wave((879, 270), (877, 274)), shift={0: (0, 1), .35: (0, -1), .7: (0, 5)},
               lean=wave(-3, -5), head={0: (-4, 5), .35: (-3, 0), .7: (-6, 9)}, head_r={0: -5, .35: -1, .7: -8}, mouth_s={0: (95, 60), .35: (90, 45), .55: (108, 108), .75: (95, 60)}, cape_amp=2.5, blink=False, eye_s=wave((100, 78), (100, 58)))
    for i, (x, y) in enumerate(((784, 74), (858, 66), (872, 92))):
        cloud(f, x, y, i * .22, (x - 12 + 12 * i, y + 26), .32, "#A59382")
    shakes(f, ["M778 84C772 82 776 76 770 74C765 72 768 67 763 66"], 2, "#A59382")
    return f


STATES = [weak, lean, fit, heavy, eating, full, lift, pr, skinny_fat, hydrating, sleep, sore, running, on_fire, weigh_in, level_up,
          skipped_legs, only_legs, arms_only, belly_arms, stage_1, stage_2, stage_3, stage_4,
          ectomorph, endomorph, shredded, dirty_bulk, strongman, endurance, calisthenics, rusty]


def soldiers(folder, only=None):
    for state in STATES:
        if not only or state.__name__ in only:
            state().save(folder)


if __name__ == "__main__":
    import sys
    soldiers(sys.argv[1], sys.argv[2:])
