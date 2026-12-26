"""
The Rage Lottie library. Draws every animation in the app and writes them to
app/src/main/res/raw as Lottie files.

    python3 tools/lottie/build.py


To add an icon, add one under "icons". Then run the command again and rebuild the app.
"""
import math
import os

from rage_lottie import *

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../app/src/main/res/raw")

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
    icon("progress", [
        ln(f"M{x} 20V{y}", 2.4, **about(x, 20, s={0: (100, 100), 2 + 2 * i: (100, 100), 7 + 2 * i: (100, 40), 14 + 2 * i: (100, 106), 24: (100, 100)}))
        for i, (x, y) in enumerate(((5, 14), (10, 9), (15, 12), (20, 4)))
    ])
    icon("tools", [
        ln(f"M{x} {y}H{x + 7}V{y + 7}H{x}Z", 2, **about(x + 3.5, y + 3.5, s={0: (100, 100), 1 + 2 * i: (100, 100), 5 + 2 * i: (70, 70), 11 + 2 * i: (108, 108), 24: (100, 100)}))
        for i, (x, y) in enumerate(((3.5, 3.5), (13.5, 3.5), (13.5, 13.5), (3.5, 13.5)))
    ])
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
    icon("split_home", [
        ln("M3 11L12 3.5L21 11 M5.5 9.5V20.5H18.5V9.5"),
        ln("M9 12.5V17.5 M15 12.5V17.5 M9 15H15", p={0: (12, 15), 9: (12, 13.4), 16: (12, 15.6), 24: (12, 15)}, a=(12, 15), r=wiggle(10)),
    ])
    # someone on a pull-up bar, with one dot per level
    for level in (1, 2, 3):
        icon(f"split_calis_{level}", [
            ln("M3 3.5H21"),
            group([shape(circle(12, 8, 1.9), stroke(BONE, 2)), ln("M7.5 3.5L9.5 10.5H14.5L16.5 3.5 M12 10.5V14 M12 14L10 18 M12 14L14 18", 1.8)],
                  p={0: (0, 0), 8: (0, -1.6), 16: (0, .5), 24: (0, 0)}),
            *[shape(circle(12 + (i - (level - 1) / 2) * 5, 21.6, 1.3), fill(BONE)) for i in range(level)],
        ])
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


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    icons()
    splits()
    files = sorted(os.listdir(OUT))
    print(len(files), "files,", sum(os.path.getsize(os.path.join(OUT, f)) for f in files) // 1024, "KB")
