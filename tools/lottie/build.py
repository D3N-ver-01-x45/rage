"""
The Rage Lottie library. Draws every animation in the app and writes them to
app/src/main/res/raw as Lottie files.

    python3 tools/lottie/build.py

The 32 soldiers (soldier_01_weak to soldier_32_rusty) live in soldier_states.py,
and the puppet they share is in soldier.py.

To change a pose, edit the numbers in MOODS. To add an icon, add a function
under "icons". Then run the command again and rebuild the app.
"""
import math
import os

from rage_lottie import *
from soldier_states import soldiers

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../app/src/main/res/raw")
SKIN, SKIN_DARK, STEEL_DARK = "#D9A074", "#B0754C", "#C4B5A6"
INK = VOID
LINE = 6
TOP = 60  # room above the helm for the flame

# ============================================================ mascot
# 400 x 500 canvas. Coordinates below are before the TOP shift, feet on y = 412. An arm is shoulder -> elbow -> hand.

FLAME = ("M200 87.4C181.3 78 167.2 59.3 171.9 37.4C175 21.8 186 15.6 189.1 0C198.4 20.3 207.8 26.5 206.2 45.2"
         "C212.5 34.3 220.3 28.1 223.4 15.6C235.9 39 237.4 65.5 223.4 81.1C217.2 87.4 207.8 88.9 200 87.4Z")
FLAME_CORE = ("M200 85.8C192.2 78 189.1 65.5 195.3 54.6C198.4 62.4 203.1 65.5 204.7 71.8C207.8 65.5 210.9 62.4 212.5 56.2"
              "C217.2 67.1 215.6 79.6 209.4 85.8H200Z")
HELM = ("M200 62C148 62 118 100 117 152L113 206C113 219 121 227 133 230L178 243H222L267 230C279 227 287 219 287 206"
        "L283 152C282 100 252 62 200 62Z")
HELM_SHADE = ("M200 62C252 62 282 100 283 152L287 206C287 219 279 227 267 230L222 243L230 200C252 190 262 170 262 146"
              "C260 104 238 74 200 62Z")
FACE = ("M129 144L192 166V198L200 210L208 198V166L271 144L269 170C265 188 250 197 233 197L223 243H177L167 197"
        "C150 197 135 188 131 170Z")
EYE = "M141 158L183 173C181 184 170 190 159 186C149 182 143 172 141 158Z"
CAPE = "M152 236H248L294 352L270 344L246 368L200 352L154 368L130 344L106 352Z"
TORSO = "M142 246C158 230 242 230 258 246L244 300L256 340H144L156 300Z"
TORSO_SHADE = "M212 236C236 236 250 240 258 246L244 300L256 340H214L222 300Z"
SCARF = "M136 246C160 232 240 232 264 246L254 266Q200 292 146 266Z"


def mirror(p):
    return (400 - p[0], p[1])


def limb(a, b, c):
    return f"M{a[0]} {a[1]}Q{b[0]} {b[1]} {c[0]} {c[1]}"


def keyed(track, make):
    """track is one value, or {frame: value}. Applies make() to each."""
    return {t: make(v) for t, v in track.items()} if isinstance(track, dict) else make(track)


def limb_layer(an, name, start, track, width, color, parent="body"):
    d = keyed(track, lambda p: limb(start, p[0], p[1]))
    geo = morph(d) if isinstance(d, dict) else path(d)
    an.layer(name, [shape(geo, stroke(color, width), stroke(INK, width + 2 * LINE))], parent=parent)


def glove(an, name, track, extra=None):
    pad = [
        shape(path("M-9 -7V3 M0 -9V3 M9 -7V3"), stroke(RAGE, 6)),
        shape(circle(0, 0, 21), fill("#2B2021"), stroke(INK, LINE)),
    ]
    an.layer(name, (extra or []) + pad, parent="body", p=keyed(track, lambda p: p[1]))


def boot(an, name, track, side, turn=0):
    an.layer(name, [
        shape(path("M-17 -20H17"), stroke(RAGE, 6)),
        shape(path("M-17 -28H17V-8L24 6C26 12 24 16 18 16H-18C-24 16 -26 12 -24 6L-17 -8Z"), fill("#2B2021"), stroke(INK, LINE)),
    ], parent="body", p=keyed(track, lambda p: p[1]), r=turn)


BARBELL = [
    shape(rect(-172, -48, 22, 96, 8), fill(BLOOD), stroke(INK, LINE)),
    shape(rect(150, -48, 22, 96, 8), fill(BLOOD), stroke(INK, LINE)),
    shape(rect(-150, -34, 15, 68, 6), fill(RAGE), stroke(INK, LINE)),
    shape(rect(135, -34, 15, 68, 6), fill(RAGE), stroke(INK, LINE)),
    shape(path("M-184 0H184"), stroke(ASH, 9), stroke(INK, 9 + 2 * LINE)),
]
DRUMSTICK = [
    shape(path("M-14 -40C-34 -58 -26 -88 0 -90C26 -88 34 -58 14 -40Z"), fill(AMBER), stroke(INK, LINE)),
    shape(path("M-14 -62C-14 -72 -8 -78 0 -78"), stroke("#FFC27A", 6)),
    shape(path("M0 -44V26"), stroke(BONE, 10), stroke(INK, 10 + 2 * LINE)),
    shape(circle(-6, 30, 7) + circle(6, 30, 7), fill(BONE), stroke(INK, LINE)),
]
DRUMSTICK.insert(0, DRUMSTICK.pop(1))
SHIELD = [
    shape(path("M-24 -4L-4 6L-6 16L-22 10Z M24 -4L4 6L6 16L22 10Z"), fill(INK)),
    shape(path("M0 -34C-22 -34 -34 -20 -34 0L-35 24L-12 34L-6 20H6L12 34L35 24L34 0C34 -20 22 -34 0 -34Z"), fill(BONE)),
    shape(circle(0, 0, 56), fill(MAROON)),
    shape(circle(0, 0, 66), fill(GOLD), stroke(INK, LINE)),
]

MEDAL = [
    shape(path("M0 -4L6 9L20 11L10 21L12 35L0 28L-12 35L-10 21L-20 11L-6 9Z"), fill(MAROON)),
    shape(circle(0, 14, 40), fill(GOLD), stroke(INK, LINE)),
    shape(path("M-34 -52H-8L12 -14H-16Z M34 -52H8L-12 -14H16Z"), fill(RAGE), stroke(INK, LINE)),
]

ARM_DOWN = ((112, 284), (116, 326))
LEG = ((168, 368), (168, 396))
SHOULDER, HIP = (152, 252), (178, 330)


def same(track):
    return keyed(track, lambda p: (mirror(p[0]), mirror(p[1])))


def mascot(name, frames, arm_l=ARM_DOWN, arm_r=None, leg_l=LEG, leg_r=None, root=None, root_r=0, head=(0, 0),
           head_r=0, flame=1.0, gold=False, eye="open", cape=None, prop=None, sparks=False):
    """Builds one mood. Arms and legs mirror the left side unless the right one is given."""
    an = Anim(f"mascot_{name}", 400, 440 + TOP, frames)
    arm_r = arm_r or same(arm_l)
    leg_r = leg_r or same(leg_l)
    root = root if root is not None else {0: (0, 0), frames // 2: (0, 5), frames: (0, 0)}
    cape = cape if cape is not None else {0: -2, frames // 2: 2, frames: -2}
    hot, core = (GOLD, "#FFF1B8") if gold else (NEON, GOLD)

    # ---- in front of the head
    if prop == "drumstick":
        glove(an, "hand_r", arm_r, DRUMSTICK)
    if sparks:
        rays = []
        for i in range(10):
            a = math.radians(-198 + i * 24)
            x, y = math.cos(a), math.sin(a)
            rays += path(f"M{200 + 118 * x:.1f} {150 + 118 * y:.1f}L{200 + 186 * x:.1f} {150 + 186 * y:.1f}")
        half = frames // 2
        an.layer("sparks", [group(rays + [
            trim(start={0: 0, half: 100, half + 1: 0, frames: 100}, end={0: 0, half // 2: 100, half: 100, half + 1: 0, half + half // 2: 100, frames: 100}),
            stroke(GOLD, 9)])], p=(0, TOP))

    # ---- head (moves as one piece)
    blink_at = frames - 14
    eye_s = {0: (100, 100), blink_at: (100, 100), blink_at + 3: (100, 8), blink_at + 6: (100, 100), frames: (100, 100)}
    if eye == "squint":
        eye_s = (100, 55)
    if eye == "sleepy":
        eye_s = {0: (100, 45), frames // 2: (100, 20), frames: (100, 45)}
    iris = GOLD if gold else AMBER
    eyes = [group([
        shape(circle(166, 175, 6, 4) + circle(234, 175, 6, 4), fill("#FFF1B8")),
        shape(path(EYE), fill(iris)),
        shape(path(EYE), fill(iris), p=(400, 0), s=(-100, 100)),
    ], p=(200, 174), a=(200, 174), s=eye_s)]
    an.layer("helm", eyes + [
        shape(path("M200 66V146"), stroke(INK, 5)),
        shape(path("M121 138L200 164L279 138"), stroke(INK, 5)),
        shape(path("M140 128C144 106 156 92 172 84"), stroke("#FFFFFF", 7)),
        shape(path("M250 96L242 108L248 116 M140 206L150 212"), stroke(ASH, 4)),
        shape(path(FACE), fill(INK)),
        shape(path(HELM_SHADE), fill(STEEL_DARK)),
        shape(path(HELM), fill(BONE), stroke(INK, LINE)),
    ], parent="head")
    n = max(2, round(frames / 12))
    step = frames / n
    pattern = [(100, 100), (93, 112), (105, 92), (97, 106)]
    flick = {round(i * step): pattern[i % 4] for i in range(n)}
    flick[frames] = pattern[0]
    core_flick = {t: (v[1], v[0]) for t, v in flick.items()}
    size = {t: (v * 100, v * 100) for t, v in flame.items()} if isinstance(flame, dict) else (flame * 100, flame * 100)
    an.layer("flame", [group([
        group([shape(path(FLAME_CORE), fill(core))], p=(200, 86), a=(200, 86), s=core_flick),
        group([shape(path(FLAME), fill(hot), stroke(INK, LINE))], p=(200, 86), a=(200, 86), s=flick),
    ], p=(200, 68), a=(200, 68), s=size)], parent="head")
    an.layer("head", None, parent="body", p=keyed(head, lambda p: (200 + p[0], 240 + p[1])), a=(200, 240), r=head_r)

    # ---- body
    if prop == "barbell":
        glove(an, "hand_l", arm_l)
        glove(an, "hand_r", arm_r)
        an.layer("barbell", BARBELL, parent="body", p=keyed(arm_l, lambda p: (200, p[1][1])))
    if prop == "shield":
        an.layer("shield", SHIELD, parent="body", p=(200, 306))
    if prop == "medal":
        glove(an, "hand_l", arm_l)
        glove(an, "hand_r", arm_r)
        an.layer("medal", MEDAL, parent="body", p=keyed(arm_l, lambda p: (200, p[1][1] + 34)))
    if prop not in ("barbell", "medal"):
        glove(an, "hand_l", arm_l)
        if prop != "drumstick":
            finger = [shape(path("M12 0H34"), stroke("#2B2021", 13), stroke(INK, 13 + 2 * LINE))] if prop == "finger" else None
            glove(an, "hand_r", arm_r, finger)
    limb_layer(an, "arm_l", SHOULDER, arm_l, 25, SKIN)
    limb_layer(an, "arm_r", mirror(SHOULDER), arm_r, 25, SKIN_DARK)
    an.layer("torso", [
        shape(circle(160, 258, 9), fill(GOLD), stroke(INK, 5)),
        shape(path(SCARF), fill(BLOOD), stroke(INK, LINE)),
        shape(rect(190, 298, 20, 20, 4), fill(GOLD), stroke(INK, 5)),
        shape(path("M154 308H246"), stroke("#3B2017", 14), stroke(INK, 14 + 2 * LINE)),
        shape(path("M172 322V338 M200 322V338 M228 322V338"), stroke(MAROON_DEEP, 5)),
        shape(path(TORSO_SHADE), fill(MAROON_DEEP)),
        shape(path(TORSO), fill(MAROON), stroke(INK, LINE)),
    ], parent="body")
    boot(an, "boot_l", leg_l, -1)
    boot(an, "boot_r", leg_r, 1)
    limb_layer(an, "leg_l", HIP, leg_l, 27, SKIN)
    limb_layer(an, "leg_r", mirror(HIP), leg_r, 27, SKIN_DARK)
    an.layer("cape", [
        shape(path("M176 260L158 352 M224 260L242 352"), stroke(MAROON, 7)),
        shape(path(CAPE), fill(BLOOD), stroke(INK, LINE)),
    ], parent="body", p=(200, 240), a=(200, 240), r=cape)
    an.layer("body", None, p=keyed(root, lambda p: (200 + p[0], 412 + TOP + p[1])), a=(200, 412), r=root_r)
    an.layer("shadow", [shape(circle(200, 416, 108, 14), fill(VOID, 45))], p=(0, TOP))
    an.save(OUT)


def moods():
    mascot("idle", 90, arm_l={0: ARM_DOWN, 45: ((106, 282), (112, 322)), 90: ARM_DOWN}, head_r={0: -1.5, 45: 1.5, 90: -1.5})
    mascot("flex", 60, arm_l={0: ((88, 290), (76, 212)), 30: ((80, 282), (86, 200)), 60: ((88, 290), (76, 212))}, flame=1.15)
    up, down = ((86, 236), (66, 144)), ((84, 244), (72, 158))
    mascot("pr", 48, arm_l={0: down, 8: up, 16: down, 24: up, 32: down, 40: up, 48: down},
           root={0: (0, 0), 12: (0, -16), 24: (0, 0), 36: (0, -16), 48: (0, 0)}, flame=1.12, gold=True, sparks=True)
    low, high = ((104, 296), (112, 336)), ((66, 262), (112, 268))
    mascot("lift", 66, arm_l={0: low, 24: high, 40: high, 66: low}, leg_l=((156, 366), (150, 396)),
           root={0: (0, 10), 24: (0, 0), 40: (0, 0), 66: (0, 10)}, head={0: (0, 4), 24: (0, -4), 40: (0, -4), 66: (0, 4)},
           eye="squint", prop="barbell")
    fwd, back = ((92, 286), (116, 252)), ((106, 288), (92, 330))
    flat, lifted = ((168, 368), (168, 396)), ((146, 356), (172, 366))
    mascot("run", 20, arm_l={0: fwd, 10: back, 20: fwd}, arm_r={0: same(back), 10: same(fwd), 20: same(back)},
           leg_l={0: flat, 10: lifted, 20: flat}, leg_r={0: same(lifted), 10: same(flat), 20: same(lifted)},
           root={0: (0, 0), 5: (0, -16), 10: (0, 0), 15: (0, -16), 20: (0, 0)}, root_r={0: 3, 10: -3, 20: 3},
           flame={0: 1.05, 10: 1.15, 20: 1.05}, cape={0: -8, 10: 8, 20: -8})
    rest_r, bite = ((286, 288), (282, 300)), ((294, 290), (236, 288))
    mascot("eat", 72, arm_r={0: rest_r, 18: bite, 24: bite, 30: ((292, 290), (244, 296)), 36: bite, 44: bite, 60: rest_r, 72: rest_r},
           head={0: (0, 0), 18: (4, 3), 24: (4, 7), 30: (4, 3), 36: (4, 7), 44: (4, 3), 60: (0, 0), 72: (0, 0)}, prop="drumstick")
    sit = ((132, 330), (128, 396 - 34))
    mascot("rest", 90, arm_l=((118, 290), (134, 318)), leg_l=sit, root={0: (0, 34), 45: (0, 37), 90: (0, 34)},
           head={0: (0, 6), 45: (0, 12), 90: (0, 6)}, head_r={0: 3, 45: 5, 90: 3}, flame={0: .7, 45: .6, 90: .7}, eye="sleepy", cape=0)
    tap, tapped = ((232, 368), (234, 396)), ((236, 366), (238, 386))
    mascot("low", 60, arm_l=((106, 290), (146, 312)), leg_r={0: tap, 8: tapped, 16: tap, 24: tapped, 32: tap, 60: tap},
           flame={0: .6, 20: .45, 40: .62, 60: .6}, eye="squint", head_r={0: 0, 30: -3, 60: 0})
    out, back_r = ((286, 288), (326, 300)), ((284, 290), (314, 306))
    mascot("point", 48, arm_r={0: back_r, 12: out, 24: back_r, 36: out, 48: back_r}, prop="finger", head_r={0: 2, 24: 4, 48: 2})
    hold, show = ((108, 290), (168, 268)), ((106, 286), (168, 258))
    mascot("medal", 60, arm_l={0: hold, 30: show, 60: hold}, prop="medal", flame=1.1)
    mascot("guard", 90, arm_l=((104, 286), (138, 306)), prop="shield")


# ============================================================ icons
# 24 x 24 grid drawn at 4x. One color (bone); the app tints them.
# Frame 0 and the last frame look the same, so an icon can rest on either.

def icon(name, parts, frames=24):
    an = Anim(f"icon_{name}", 96, 96, frames, fps=30)
    an.layer("icon", [group(parts, p=(48, 48), a=(12, 12), s=(380, 380))])
    an.save(OUT)


def ln(d, w=2, **tr):
    return shape(path(d), stroke(BONE, w), **tr)


def about(x, y, **tr):
    return dict(p=(x, y), a=(x, y), **tr)


def wiggle(amount, frames=24):
    return {0: 0, frames // 5: -amount, 2 * frames // 5: amount, 3 * frames // 5: -amount * .5, 4 * frames // 5: amount * .3, frames: 0}


POP = {0: (100, 100), 6: (82, 82), 14: (112, 112), 24: (100, 100)}


def icons():
    icon("home", [
        ln("M9 21V15H15V21", **about(9, 18, s={0: (100, 100), 8: (15, 100), 16: (15, 100), 24: (100, 100)})),
        ln("M3 10.5L12 3L21 10.5V20C21 20.5 20.5 21 20 21H4C3.5 21 3 20.5 3 20Z", **about(12, 21, s={0: (100, 100), 6: (106, 90), 14: (96, 108), 24: (100, 100)})),
    ])
    icon("train", [group([ln("M6.5 6V18 M17.5 6V18 M3 9.5V14.5 M21 9.5V14.5 M6.5 12H17.5")],
                         p={0: (12, 12), 9: (12, 8), 16: (12, 13), 24: (12, 12)}, a=(12, 12), r=wiggle(14))])
    icon("lifts", [
        ln("M12 6V10", 1.6, **about(12, 8, o={0: 0, 8: 100, 18: 100, 24: 0}, s={0: (100, 0), 10: (100, 100), 24: (100, 0)})),
        group([ln("M8 21H16 M12 16V21 M7 6H4.5C3.6 8.4 5 10.6 7.5 10.5 M17 6H19.5C20.4 8.4 19 10.6 16.5 10.5"),
               ln("M7 4H17V9C17 11.8 14.8 14 12 14C9.2 14 7 11.8 7 9Z")], **about(12, 21, s=POP, r=wiggle(6))),
    ])
    icon("food", [
        ln("M5 3V10C5 11.1 5.9 12 7 12C8.1 12 9 11.1 9 10V3 M7 12V21", **about(7, 21, r={0: 0, 10: 16, 24: 0})),
        ln("M17 3C15 3 14 5.5 14 8.5C14 11.5 15 13 17 13V21 M17 3V13", **about(17, 21, r={0: 0, 10: -16, 24: 0})),
    ])
    flame = "M12 3C13 7 18 8.5 18 14C18 17.3 15.3 20 12 20C8.7 20 6 17.3 6 14C6 11 8 10 8.5 7.5C10 9 10.5 10 11 11C10.8 8 11.2 5.5 12 3Z"
    icon("flame", [shape(path(flame), fill(BONE), stroke(BONE, 1.6), **about(12, 20, s={0: (100, 100), 6: (90, 114), 12: (108, 90), 18: (95, 107), 24: (100, 100)}))])
    icon("scale", [
        ln("M12 11L13.5 8.5", **about(12, 11, r={0: 0, 7: -75, 13: 45, 18: -12, 24: 0})),
        ln("M8.5 11C8.5 9 10 7.5 12 7.5C14 7.5 15.5 9 15.5 11"),
        ln("M5 4H19C20.1 4 21 4.9 21 6V18C21 19.1 20.1 20 19 20H5C3.9 20 3 19.1 3 18V6C3 4.9 3.9 4 5 4Z"),
    ])
    icon("trash", [
        ln("M4 7H20 M9 7V4H15V7", **about(4, 7, r={0: 0, 9: -24, 15: -24, 24: 0})),
        ln("M6 7L7 20H17L18 7 M10 11V16 M14 11V16"),
    ])
    icon("lock", [
        ln("M8 11V8C8 5.8 9.8 4 12 4C14.2 4 16 5.8 16 8V11", p={0: (0, 0), 8: (0, -2.4), 16: (0, -2.4), 24: (0, 0)}),
        ln("M12 15V17"), ln("M6 11H18C18.6 11 19 11.4 19 12V20C19 20.6 18.6 21 18 21H6C5.4 21 5 20.6 5 20V12C5 11.4 5.4 11 6 11Z"),
    ])
    icon("medal", [
        ln("M12 12.8L10.2 13.8L10.5 11.7L9 10.3L11.1 10L12 8.1L12.9 10L15 10.3L13.5 11.7L13.8 13.8Z", 1.4, **about(12, 11, r={0: 0, 24: 72}, s=POP)),
        shape(circle(12, 11, 6), stroke(BONE, 2)), ln("M9 3L10.5 5.2 M15 3L13.5 5.2 M8.5 16L7 21L12 19L17 21L15.5 16"),
    ])
    # workout types
    icon("run", [group([ln("M3 16V11L7 8L10 12L16 14C19 14.6 21 15.5 21 18H3Z M11 11L13 9.5 M13.5 12.5L15.5 11")],
                       p={0: (3, 18), 7: (4, 14), 14: (5, 18), 24: (3, 18)}, a=(3, 18), r={0: 0, 5: -20, 14: 0, 24: 0})])
    wheel = lambda x: group([ln(f"M{x} 13.6V18.4 M{x - 2.4} 16H{x + 2.4}", 1), shape(circle(x, 16, 3.6), stroke(BONE, 2))], **about(x, 16, r={0: 0, 24: 180}))
    icon("ride", [wheel(5.4), wheel(18.6), ln("M5.4 16L9 8.5H15L18.6 16 M9 8.5L12.3 16H5.4 M14.4 5.5H16.6L15 8.5 M7.6 8.5H10")])
    icon("swim", [
        ln("M2 18C4 16 6 16 8 18C10 20 12 20 14 18C16 16 18 16 20 18", p={0: (0, 0), 8: (2, 0), 16: (-1, 0), 24: (0, 0)}),
        group([ln("M4 13L10 8L15 13"), shape(circle(18, 8.5, 2), stroke(BONE, 2))], p={0: (0, 0), 8: (1.5, -1.5), 16: (0, 1), 24: (0, 0)}),
    ])
    icon("hiit", [shape(path("M13 2L5 13.5H11L10 22L19 9.5H13Z"), stroke(BONE, 2), **about(12, 12, s={0: (100, 100), 4: (80, 80), 9: (120, 120), 13: (95, 95), 24: (100, 100)}, o={0: 100, 4: 35, 9: 100, 13: 50, 17: 100, 24: 100}))])
    icon("mobility", [
        shape(circle(12, 5, 2), stroke(BONE, 2)), ln("M12 9V14 M12 14L6 20 M12 14L18 20"),
        ln("M12 10L5 9", **about(12, 10, r={0: 0, 12: 55, 24: 0})), ln("M12 10L19 9", **about(12, 10, r={0: 0, 12: -55, 24: 0})),
    ])
    icon("other", [shape(circle(x, 12, 1.6), fill(BONE), p={0: (0, 0), 2 + i * 4: (0, 0), 7 + i * 4: (0, -5), 13 + i * 4: (0, 0), 24: (0, 0)}) for i, x in enumerate((5, 12, 19))])

    icon("book", [ln("M12 6C10 4.5 7 4 3 4V18C7 18 10 18.5 12 20C14 18.5 17 18 21 18V4C17 4 14 4.5 12 6Z"),
                  ln("M12 6V20", **about(12, 13, s={0: (100, 100), 8: (100, 60), 16: (100, 108), 24: (100, 100)}))])
    icon("moon", [ln("M20 14.5C18.8 15 17.7 15.2 16.5 15.2C12 15.2 8.8 12 8.8 7.5C8.8 6.3 9 5.2 9.5 4C6 5.2 3.8 8.4 3.8 12.2C3.8 16.8 7.4 20.2 12 20.2C15.8 20.2 19 18 20 14.5Z", **about(12, 12, r=wiggle(16)))])
    icon("flask", [ln("M9 3H15 M10 3V9L5 18C4.3 19.6 5.2 21 7 21H17C18.8 21 19.7 19.6 19 18L14 9V3", **about(12, 21, r=wiggle(9))),
                   ln("M7.5 15H16.5", p={0: (0, 0), 8: (0, -1.4), 16: (0, .8), 24: (0, 0)})])


def splits():
    """One symbol per training split. All original shapes: the bat is just a bat."""
    icon("split_full_body", [group([shape(circle(12, 4.6, 2), stroke(BONE, 2)), ln("M12 9V14.5 M6.5 10H17.5 M12 14.5L8 21 M12 14.5L16 21")], **about(12, 21, s=POP))])
    icon("split_upper_lower", [
        ln("M4 12H20"),
        ln("M12 9V3 M8.5 6.2L12 3L15.5 6.2", p={0: (0, 0), 8: (0, -1.6), 16: (0, .6), 24: (0, 0)}),
        ln("M12 15V21 M8.5 17.8L12 21L15.5 17.8", p={0: (0, 0), 8: (0, 1.6), 16: (0, -.6), 24: (0, 0)}),
    ])
    icon("split_ppl", [
        ln("M4 5H19 M16 2.4L19 5L16 7.6", p={0: (0, 0), 6: (2, 0), 12: (0, 0), 24: (0, 0)}),
        ln("M20 12H5 M8 9.4L5 12L8 14.6", p={0: (0, 0), 6: (0, 0), 12: (-2, 0), 18: (0, 0), 24: (0, 0)}),
        ln("M12 16V21.5 M9 19L12 21.5L15 19", p={0: (0, 0), 12: (0, 0), 18: (0, 1.4), 24: (0, 0)}),
    ])
    bars = ((4, 14), (8, 9), (12, 4), (16, 9), (20, 14))
    icon("split_pplul", [ln(f"M{x} 20V{y}", 2.6, **about(x, 20, s={0: (100, 100), 2 + 2 * i: (100, 100), 7 + 2 * i: (100, 45), 13 + 2 * i: (100, 100), 24: (100, 100)})) for i, (x, y) in enumerate(bars)])
    icon("split_arnold", [ln("M4 18.5C3.6 13.5 5 9.5 7 5.5L10.5 4.5L11.5 7.5L9.2 9C9 11.2 9.4 12.4 10.4 13C13 9.6 19.4 10.4 20.6 15C21 18.8 17 20.5 12 20.5C8 20.5 5 20 4 18.5Z", **about(6, 20, s={0: (100, 100), 7: (94, 94), 14: (106, 110), 24: (100, 100)}))])
    bat = "M12 8L10.6 5.4L9.4 8.2C7 7.4 4.6 7 1.8 8C3.8 9.8 4.5 12 4.4 14.8C6.4 13.6 8 14 9 16.2C10.2 15.6 11.2 16.6 12 19C12.8 16.6 13.8 15.6 15 16.2C16 14 17.6 13.6 19.6 14.8C19.5 12 20.2 9.8 22.2 8C19.4 7 17 7.4 14.6 8.2L13.4 5.4Z"
    icon("split_batman", [shape(path(bat), fill(BONE), stroke(BONE, .8), **about(12, 12, s={0: (100, 100), 5: (70, 108), 10: (104, 96), 15: (74, 106), 24: (100, 100)}))])
    icon("split_bro", [shape(circle(12, 12, 9), stroke(BONE, 2)), shape(circle(12, 12, 4.8), stroke(BONE, 2), **about(12, 12, s=POP)), shape(circle(12, 12, 1.4), fill(BONE))])
    icon("split_army", [ln(f"M4.5 {y}L12 {y - 4.5}L19.5 {y}", 2.6, p={0: (0, 0), 2 + i * 3: (0, 0), 7 + i * 3: (0, -2), 13 + i * 3: (0, 0), 24: (0, 0)}) for i, y in enumerate((9.5, 14.5, 19.5))])
    icon("split_spartan", [
        shape(circle(12, 12, 9.2), stroke(BONE, 2)), ln("M7.6 16.6L12 6.8L16.4 16.6", 2.6, **about(12, 12, s=POP)),
    ])
    icon("split_torso_limbs", [ln("M8.5 4L3 7L5 11.4L7.4 10.4V20H16.6V10.4L19 11.4L21 7L15.5 4C14.4 6.6 9.6 6.6 8.5 4Z", **about(12, 20, s=POP))])
    icon("split_front_back", [
        ln("M12 3V6 M12 10.5V13.5 M12 18V21"),
        shape(path("M8.6 7V17L3 12Z"), fill(BONE), stroke(BONE, 1.4), p={0: (0, 0), 9: (-1.6, 0), 24: (0, 0)}),
        ln("M15.4 7V17L21 12Z", p={0: (0, 0), 9: (1.6, 0), 24: (0, 0)}),
    ])
    icon("split_push_pull", [
        ln("M4 8H20 M16.5 4.6L20 8L16.5 11.4", p={0: (0, 0), 8: (1.8, 0), 24: (0, 0)}),
        ln("M20 16H4 M7.5 12.6L4 16L7.5 19.4", p={0: (0, 0), 8: (-1.8, 0), 24: (0, 0)}),
    ])
    for name, rows in (("421", (4, 2, 1)), ("321", (3, 2, 1))):
        dots = [(12 + (c - (n - 1) / 2) * 5.4, 19 - r * 7) for r, n in enumerate(rows) for c in range(n)]
        icon(f"split_{name}", [shape(circle(x, y, 2), fill(BONE), p={0: (0, 0), 1 + 2 * i: (0, 0), 5 + 2 * i: (0, -2.4), 10 + 2 * i: (0, 0), 24: (0, 0)} if 10 + 2 * i < 24 else {0: (0, 0), 24: (0, 0)}) for i, (x, y) in enumerate(dots)])


# ============================================================ target muscles
# One body, front and back. Each file lights up one muscle group.

BODY = ("M80 10C69 10 62 18 62 30C62 40 66 47 71 51V58L50 64C38 67 32 76 31 88L24 124L17 158C16 166 22 168 26 162L38 128L46 100"
        "L51 132L46 168L48 214L50 262C50 268 45 272 46 276H66C68 272 66 266 67 260L74 214L80 176L86 214L93 260C94 266 92 272 94 276"
        "H114C115 272 110 268 110 262L112 214L114 168L109 132L114 100L122 128L134 162C138 168 144 166 143 158L136 124L129 88"
        "C128 76 122 67 110 64L89 58V51C94 47 98 40 98 30C98 18 91 10 80 10Z")
# left half of each muscle; the right half is its mirror
MUSCLES = {
    "chest": ("front", "M78 72C66 68 56 72 53 82C52 92 60 98 70 97C76 96 78 92 78 88Z"),
    "shoulders": ("front", "M53 66C42 68 36 76 36 88C40 90 46 88 49 84C52 78 54 72 53 66Z"),
    "biceps": ("front", "M36 92C33 100 31 108 31 116C35 119 40 118 42 114C45 106 46 98 46 90Z"),
    "forearms": ("front", "M29 120C26 130 23 142 22 152C25 155 28 154 30 150L39 122C36 124 32 123 29 120Z"),
    "abs": ("front", "M78 102H68C64 108 64 122 66 138C69 146 74 152 78 154Z"),
    "quads": ("front", "M55 146C50 164 50 190 55 208C60 214 68 212 71 206L77 172C74 160 64 150 55 146Z"),
    "traps": ("back", "M78 54L72 60C66 64 60 66 56 68C64 72 72 80 78 96Z"),
    "lats": ("back", "M56 78C54 92 55 108 60 124C66 126 74 118 78 104C74 90 66 80 56 78Z"),
    "lower_back": ("back", "M78 110C74 120 68 128 62 130L63 140C68 142 74 142 78 140Z"),
    "triceps": ("back", "M36 88C32 98 30 108 31 116C35 119 40 118 42 114C46 104 47 94 46 86Z"),
    "glutes": ("back", "M78 146C66 142 54 146 52 158C51 170 58 178 68 177C74 176 78 172 78 166Z"),
    "hamstrings": ("back", "M52 180C50 194 52 206 55 214C60 218 68 216 70 210L76 182C68 186 58 186 52 180Z"),
    "calves": ("back", "M53 222C50 234 52 246 55 254C60 256 64 254 66 250C70 240 71 230 69 220C64 224 58 224 53 222Z"),
}

# parts of a muscle, for isolation work
PARTS = {
    "upper_chest": ("front", "M78 72C66 68 56 72 53 82C60 79 70 80 78 83Z"),
    "lower_chest": ("front", "M52.5 86C53 93 60 98 70 97C76 96 78 92 78 87C70 91 60 91 52.5 86Z"),
    "front_delts": ("front", "M53 66C49 67 46 69 44 72C46 77 47 82 46 87C48 86 49 85 49 84C52 78 54 72 53 66Z"),
    "side_delts": ("front", "M47 67.5C40 70 36 78 36 88C39 89.5 42 89 45 87.5C46 82 45 76 43 72C44 70 45.5 69 47 67.5Z"),
    "rear_delts": ("back", "M54 66C43 68 36 75 36 87C41 87 46 85 50 81C53 77 55 72 54 66Z"),
    "triceps_long": ("back", "M41 88C40 98 39 108 38 117.5C40 117 41.5 116 42 114C46 104 47 94 46 86Z"),
    "obliques": ("front", "M63 101C58 102 53 102 50 101C52 112 54 122 53 133C56 140 61 145 66 147C62 130 60 114 64 103Z"),
    "mid_back": ("back", "M78 72C72 76 68 82 66 90C69 96 73 101 78 104Z"),
    "adductors": ("front", "M66 152C70 158 76 164 79 172L75 202C71 190 66 170 66 152Z"),
    "side_glutes": ("back", "M54 142C50 148 49 156 50 164C54 158 60 151 68 147C63 144 58 142 54 142Z"),
    "shins": ("front", "M55 220C53 232 54 246 57 260H62C64 246 65 232 63 220Z"),
    "soleus": ("back", "M54 244C53 252 55 260 57 266H64C66 260 68 252 68 243C64 249 58 249 54 244Z"),
    "neck": ("front", "M72 51V60C74 63 77 64 79 64V53C77 53 74 52 72 51Z"),
}


def muscles():
    for name, (side, d) in {**MUSCLES, **PARTS}.items():
        an = Anim(f"muscle_{name}", 160, 288, 48)

        def pair(text, *paint):
            return [shape(path(text), *paint), shape(path(text), *paint, p=(160, 0), s=(-100, 100))]

        an.layer("target", pair(d, fill(NEON)), o={0: 25, 24: 100, 48: 25})
        an.layer("target_base", pair(d, fill(BLOOD)))
        rest = []
        for other, (s, od) in MUSCLES.items():
            if s == side and other != name:
                rest += pair(od, fill("#54403F"))
        an.layer("others", rest)
        an.layer("body", [shape(path(BODY), fill(SCAR), stroke(ASH, 2.5))])
        an.save(OUT)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    moods()
    icons()
    splits()
    muscles()
    soldiers(OUT)
    files = sorted(os.listdir(OUT))
    print(len(files), "files,", sum(os.path.getsize(os.path.join(OUT, f)) for f in files) // 1024, "KB")
