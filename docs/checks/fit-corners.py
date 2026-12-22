#!/usr/bin/env python3
"""Fits CSS's `corner-shape` to the corner `SquircleShape` draws.

    python3 docs/checks/fit-corners.py          # fails if design/'s fit is not as good as it says
    python3 docs/checks/fit-corners.py --fit    # searches for the best one

The Compose library draws a corner as an arc between two Béziers that ease into
the edges. CSS has no such curve, but where a browser has `corner-shape` it has
the superellipse, and one with a larger radius and a slightly squarer curve comes
very close. The radius's multiple and the superellipse's parameter are in
`design/tokens/shapes.json`, and this is where they come from.

The gap is measured along rays from the inside of the corner, as a share of the
radius, and the fit is the pair with the smallest largest gap.
"""
from __future__ import annotations

import bisect
import json
import math
import sys
from pathlib import Path

SHAPES = Path(__file__).resolve().parents[2] / "design/tokens/shapes.json"
Points = list[tuple[float, float]]


def compose_corner(radius: float, across: float, down: float, smoothing: float, steps: int = 200) -> Points:
    """The corner at (0, 0), as `SquircleShape` builds it: [across] and [down] are the edge each side may use."""
    radius = min(radius, across, down)

    def side(budget: float):
        s = min(smoothing, max(0.0, min(1.0, budget / radius - 1)))
        half = math.radians(45 * s)
        start = min((1 + s) * radius, budget)
        end, drop = radius * (1 - math.sin(half)), radius * (1 - math.cos(half))
        b = max((start - end - radius * math.tan(half / 2) * math.cos(half)) / 3, 0)
        controls = [(start, 0.0), (start - 2 * b, 0.0), (start - 3 * b, 0.0), (end, drop)]
        curve = []
        for i in range(steps + 1):
            t = i / steps
            weights = ((1 - t) ** 3, 3 * (1 - t) ** 2 * t, 3 * (1 - t) * t * t, t ** 3)
            curve.append(tuple(sum(w * p[axis] for w, p in zip(weights, controls)) for axis in (0, 1)))
        return curve, half

    top, from_top = side(across)
    left, from_left = side(down)
    turn = math.pi / 2 - from_left - from_top
    arc = [(radius - radius * math.sin(a), radius - radius * math.cos(a))
           for a in (from_top + turn * i / steps for i in range(steps + 1))]
    return top + arc + [(y, x) for x, y in reversed(left)]


def css_corner(radius: float, superellipse: float, steps: int = 600) -> Points:
    """CSS's `superellipse(k)`, whose exponent is 2^k: 1 is an ellipse."""
    power = 2 / 2 ** superellipse
    return [(radius * (1 - math.cos(a) ** power), radius * (1 - math.sin(a) ** power))
            for a in (i / steps * math.pi / 2 for i in range(steps + 1))]


def gap(one: Points, other: Points, centre: float) -> float:
    """The most two corners differ by, seen from ([centre], [centre])."""
    def polar(points: Points):
        # The straight edges, from where the corner ends to level with the centre.
        x, y = max(p[0] for p in points), max(p[1] for p in points)
        edges = [(x + (centre - x) * i / 80, 0.0) for i in range(81)] + [(0.0, y + (centre - y) * i / 80) for i in range(81)]
        return sorted((math.atan2(centre - b, centre - a), math.hypot(centre - a, centre - b)) for a, b in points + edges)

    def at(ray: float, curve) -> float:
        i = min(max(bisect.bisect(curve, (ray, 0.0)), 1), len(curve) - 1)
        (a0, r0), (a1, r1) = curve[i - 1], curve[i]
        return r0 if a1 == a0 else r0 + (r1 - r0) * (ray - a0) / (a1 - a0)

    a, b = polar(one), polar(other)
    return max(abs(at(math.pi / 2 * i / 300, a) - at(math.pi / 2 * i / 300, b)) for i in range(301))


def in_box(radius: float, width: float, height: float, scale: float, superellipse: float, smoothing: float) -> float:
    """The gap in px on a real box, where either curve may run out of edge."""
    half = min(width, height) / 2
    css = radius * scale
    css *= min(1, width / (2 * css), height / (2 * css))
    return gap(compose_corner(min(radius, half), width / 2, height / 2, smoothing), css_corner(css, superellipse), half)


def main() -> int:
    shapes = json.loads(SHAPES.read_text())
    smoothing, web = shapes["smoothing"], shapes["web"]
    target = compose_corner(1, 9, 9, smoothing)

    def error(scale: float, superellipse: float) -> float:
        return gap(target, css_corner(scale, superellipse), 2)

    if "--fit" in sys.argv:
        best = min((error(m / 100, k / 100), m, k) for m in range(100, 160, 2) for k in range(100, 160, 2))
        best = min((error(best[1] / 100 + i / 1000, best[2] / 100 + j / 1000), best[1] / 100 + i / 1000, best[2] / 100 + j / 1000)
                   for i in range(-20, 21, 2) for j in range(-20, 21, 5))
        print(f"scale {best[1]:.3f}, superellipse {best[2]:.3f}: {best[0]:.4f} of the radius; round is {error(1, 1):.4f}")
        return 0

    fitted, plain = error(web["scale"], web["superellipse"]), error(1, 1)
    if abs(fitted - web["error"]) > 0.0002 or abs(plain - web["roundError"]) > 0.0002:
        print(f"fit-corners: design/tokens/shapes.json says {web['error']} and {web['roundError']}, and they measure "
              f"{fitted:.4f} and {plain:.4f}. Run it with --fit.", file=sys.stderr)
        return 1
    print(f"fit-corners: superellipse({web['superellipse']}) at {web['scale']} times the radius is within {fitted:.2%} "
          f"of the Compose corner, and a round one within {plain:.2%}.")
    for name, radius, width, height in [
        ("extraSmall", 10, 200, 40), ("container on a 48px row", 22, 300, 48), ("container on a 64px row", 22, 300, 64),
        ("panel", 28, 300, 200), ("sheet", 34, 400, 300), ("mark", 6, 20, 20), ("control, 36px", 18, 100, 36), ("control, 44px", 18, 120, 44),
        ("a 44px circle", 22, 44, 44),
    ]:
        print(f"  {name:24} fitted {in_box(radius, width, height, web['scale'], web['superellipse'], smoothing):.2f}px"
              f"   round {in_box(radius, width, height, 1, 1, smoothing):.2f}px")
    return 0


if __name__ == "__main__":
    sys.exit(main())
