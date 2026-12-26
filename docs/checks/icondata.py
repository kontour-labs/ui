#!/usr/bin/env python3
"""Tabler's own data, for `design-tokens.py`: the paths of the icons the library uses.

`kontour-labs/tabler` generates the Compose library's icons from an `@tabler/icons`
release. The Svelte library's few are written from the same one, the version in
`compose/gradle/libs.versions.toml`, from npm and checked against the hash pinned below.

A path is `<fill><stroke>;<alpha>;<evenOdd>;<d>`, the encoding of `kontour-labs/tabler`'s
own fixture, with the same defaults.
"""

import base64
import hashlib
import pathlib
import re
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parents[2]
CATALOGUE = ROOT / "compose/gradle/libs.versions.toml"

# The npm release's `dist.integrity`, as `kontour-labs/tabler` pins it in its
# `gradle.properties`. A version without one here fails, by name: bumping the
# icons is a deliberate act, and so is trusting a new tarball.
#   curl -s https://registry.npmjs.org/@tabler/icons/<version> | jq -r .dist.integrity
INTEGRITY = {
    "3.57.0": "sha512-hopwQR9//iYIT/f6eyoDuXRkE2T9HuaX7EnAWytzEXlzCDll4OC676pPLiUsnNwg0WuLO1YHPvkUlDZ3wwE3Ow==",
    "3.54.0": "sha512-Qak+rt5Q89k2fa5yQOE8IulUDoUJneuzEHMJ3NOQf5mvSnmlCY5xARiCi60ba4Doxqv+KbYOhzWtCauehEitBA==",
    "3.52.0": "sha512-dldKlJNfO/gZnGLcIY0X2EFFKIMGwL/rEvTqglvBgAPFiwj9pZOCN5V3Sf0Gyjq6foX4VQmLdOmsS4w5FdWKAw==",
    "3.51.0": "sha512-0pinvPZz7YeX+OSfxuEAbnEPWbocVXW5iU8h5lh41pYG8sZuQfpWECC980lxOT0clGIcNGn8xsBr+zKaRGdA/g==",
    "3.50.0": "sha512-HflLxyrH1cqC7s7jzQGSjpsTAVIoaf7+/yHjbdM59rJQBMjliibp+LYhDPFxOMcwa1M8DNpOk6ENzQiWn9a1Dg==",
    "3.49.0": "sha512-l+GnSkFETx0U26icxv1VUFnxxiTqXfCcVRiRAnyMwibupM2S2L/hSaZ9gmSgz01rkrsH/93NvLsxykqdanc6lw==",
    "3.48.0": "sha512-lQk06gVHNVBnJp0UOgtth54mcZBJM7rdYKsAxKOProj1bbSAx+/xiuOWfHlyvgdL3M+Y+I0HINrjHa3ygp8eXQ==",
}

STYLES = {
    # (fills, strokes) by default, as each style's SVG root says.
    "outline": (False, True),
    "filled": (True, False),
}


def tabler_version() -> str:
    """The `@tabler/icons` release the pinned icons are drawn from.

    The catalogue pins `io.kontour:tabler-icons-*`, whose version is Tabler's —
    `3.49.0` — or Tabler's with a fourth part, `3.49.0.1`, for a re-release of
    the same icons by `kontour-labs/tabler`. npm knows only the first three.
    """
    match = re.search(r'^tabler-icons\s*=\s*"([^"]+)"', CATALOGUE.read_text(), re.M)
    if not match:
        raise SystemExit(f"no `tabler-icons` version in {CATALOGUE}")
    return npm_version(match.group(1))


def npm_version(version: str) -> str:
    """`3.49.0.1` → `3.49.0`: the Tabler release a `tabler-icons` version is of."""
    return ".".join(version.split(".")[:3])


def tarball_bytes(version: str, tarball: pathlib.Path | None) -> bytes:
    pinned = INTEGRITY.get(version)
    if pinned is None:
        raise SystemExit(
            f"no integrity pinned for @tabler/icons {version}: add it to INTEGRITY in {pathlib.Path(__file__).name}\n"
            f"  curl -s https://registry.npmjs.org/@tabler/icons/{version} | jq -r .dist.integrity"
        )
    if tarball is None:
        cache = ROOT / f"build/tabler/icons-{version}.tgz"
        if not cache.is_file():
            url = f"https://registry.npmjs.org/@tabler/icons/-/icons-{version}.tgz"
            print(f"  fetching {url}")
            cache.parent.mkdir(parents=True, exist_ok=True)
            with urllib.request.urlopen(url, timeout=120) as response:
                cache.write_bytes(response.read())
        tarball = cache
    data = tarball.read_bytes()
    algorithm, expected = pinned.split("-", 1)
    actual = base64.b64encode(hashlib.new(algorithm, data).digest()).decode()
    if actual != expected:
        raise SystemExit(f"{tarball} is not @tabler/icons {version}: its {algorithm} is {actual}, not {expected}")
    return data


def property_name(name: str) -> str:
    """`a-b-2` → `AB2`, as `kontour-labs/tabler` names the property."""
    prop = "".join(part[:1].upper() + part[1:] for part in name.split("-"))
    if not re.fullmatch(r"[A-Z][A-Za-z0-9]*", prop):
        raise SystemExit(f"Tabler icon `{name}` does not make a Kotlin identifier (got `{prop}`)")
    return prop


def paint(name: str, style: str, key: str, value: str) -> bool:
    if value == "currentColor":
        return True
    if value == "none":
        return False
    raise SystemExit(f"Tabler icon `{name}` ({style}): {key}=\"{value}\"")


def paths_of(name: str, nodes: list, style: str) -> list[str]:
    """One icon's paths, encoded, with the style's defaults applied as
    `kontour-labs/tabler`'s `Icons.fromNodes` applies them."""
    fills, strokes = STYLES[style]
    out = []
    for element, attributes in nodes:
        if element != "path":
            raise SystemExit(f"Tabler icon `{name}` ({style}): a `<{element}>`; only paths are supported")
        d, fill, stroke, alpha, even_odd = None, fills, strokes, "", False
        for key, value in attributes.items():
            text = str(value)
            if key == "d":
                d = text
            elif key == "fill":
                fill = paint(name, style, key, text)
            elif key == "stroke":
                stroke = paint(name, style, key, text)
            elif key == "opacity":
                if not 0 <= float(text) <= 1:
                    raise SystemExit(f"Tabler icon `{name}` ({style}): opacity=\"{text}\"")
                alpha = repr(float(text))
            elif key == "fill-rule":
                if text not in ("evenodd", "nonzero"):
                    raise SystemExit(f"Tabler icon `{name}` ({style}): fill-rule=\"{text}\"")
                even_odd = text == "evenodd"
            else:
                raise SystemExit(f"Tabler icon `{name}` ({style}): {key}=\"{text}\" is not understood")
        if not d or not d.strip():
            raise SystemExit(f"Tabler icon `{name}` ({style}): a path with no `d`")
        if "\t" in d or ";" in d or "\n" in d:
            raise SystemExit(f"Tabler icon `{name}` ({style}): a path the encoding cannot carry")
        # Neither filled nor stroked draws nothing.
        if not fill and not stroke:
            continue
        out.append(f"{int(fill)}{int(stroke)};{alpha};{int(even_odd)};{d}")
    if not out:
        raise SystemExit(f"Tabler icon `{name}` ({style}): no visible paths")
    return out
