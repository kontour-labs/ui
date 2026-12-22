#!/usr/bin/env python3
"""Writes the library's English as an Android `strings.xml`, for a translator.

    python3 docs/checks/export-strings.py > values/kontour_strings.xml
    python3 docs/checks/export-strings.py --check

Every field of `Strings`, and of the charts' `ChartStrings`, becomes a
resource named `kontour_<field>`: a plain word as a `<string>`, a phrase with
a number in it as `<plurals>` so a translation can give every form its
language has. Placeholders are `%1$s`, `%2$s`, in the order the field's own
parameters list them, which is the order `Strings.from` and `ChartStrings.from`
fill them in. Translate the file, drop it in an app's `values-de/`, and the two
`from`s with the Android lookup `localisation.md` gives read it back.

The charts' words are in the same file, under the same prefix, because an app
gives both `from`s the same lookup. They were left out, so a translator was
never sent them and a chart said its own words in English in every language.
`--check` fails if the two ever ask for the same key.

The English is read from `design/strings/`, which both libraries take theirs
from, with a phrase's places named there and numbered here. `design-tokens.py`
writes the plain words into the Kotlin, and `DesignStringsTest` holds each
phrase's lambda to the same file. `--check` fails if a field has been added to
either class without its English, or the file names a field that is gone.
"""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path
from xml.sax.saxutils import escape

STRINGS = Path("compose/ui/src/commonMain/kotlin/io/kontour/ui/theme/Strings.kt")
CHART_STRINGS = Path("compose/ui-charts/src/commonMain/kotlin/io/kontour/ui/charts/ChartStrings.kt")
PREFIX = "kontour_"

# Each class of words, the file its Kotlin is in, and the one its English is in.
SOURCES = [
    ("Strings", STRINGS, Path("design/strings/ui.json")),
    ("ChartStrings", CHART_STRINGS, Path("design/strings/charts.json")),
]


def numbered(template: str, names: list[str]) -> str:
    """`Page {page} of {count}` as `Page %1$s of %2$s`: a translation fills its places by number."""
    return re.sub(r"\{(\w+)\}", lambda match: f"%{names.index(match.group(1)) + 1}$s", template)


def phrase_keys(field: str, phrase: dict) -> dict[str, str | dict[str, str]]:
    """What a phrase is exported as: a plain template or a dict of plural forms, by key.

    Nearly always one, under the field's own name. The rest are the keys `from`
    asks for besides: a list's separator, a name for each entry of an enum, and
    a phrase that says something else in one case.
    """
    if "separator" in phrase:
        return {phrase["key"]: phrase["separator"]}
    if "names" in phrase:
        return {f"{field}_{entry}": name for entry, name in phrase["names"].items()}
    names = [param.split(":")[0] for param in phrase["params"]]
    keys = {}
    for key, form in [(field, phrase), *((variant["key"], variant) for variant in phrase.get("variants", []))]:
        filled = form.get("fills", names)
        other = numbered(form["other"], filled)
        if "quantity" in form:
            # Both forms, though English often needs one: the translation may not.
            keys[key] = {"one": numbered(form.get("one", form["other"]), filled), "other": other}
        else:
            keys[key] = other
    return keys


def fields(source: Path, name: str) -> list[str]:
    """Every field of the data class [name] in [source]."""
    text = source.read_text()
    body = text[text.index(f"data class {name}("):text.index("companion object")]
    return re.findall(r"^    val (\w+): .+? =", body, re.M)


def android_escape(value: str) -> str:
    """Android's own escaping on top of XML's: apostrophes, quotes, and a leading @ or ?."""
    value = escape(value).replace("'", "\\'").replace('"', '\\"')
    if value[:1] in ("@", "?"):
        value = "\\" + value
    return value


def resources(name: str, source: Path, english: Path) -> tuple[list[str], list[str], list[str]]:
    """The resource lines for the data class [name], the keys they are under, and what is wrong with them."""
    strings = json.loads(english.read_text())
    words, phrases = strings["words"], strings["phrases"]
    declared = fields(source, name)
    problems = [f"{name}.{field}: no English for it in {english}" for field in declared if field not in words and field not in phrases]
    problems += [f"`{field}` is in {english} and is no field of {name}" for field in [*words, *phrases] if field not in declared]
    lines = []
    keys = []
    for field, word in words.items():
        lines.append(f'    <string name="{PREFIX}{field}">{android_escape(word)}</string>')
        keys.append(field)
    for field, phrase in phrases.items():
        for key, value in phrase_keys(field, phrase).items():
            keys.append(key)
            if isinstance(value, dict):
                lines.append(f'    <plurals name="{PREFIX}{key}">')
                for quantity, form in value.items():
                    lines.append(f'        <item quantity="{quantity}">{android_escape(form)}</item>')
                lines.append("    </plurals>")
            else:
                lines.append(f'    <string name="{PREFIX}{key}">{android_escape(value)}</string>')
    return lines, keys, problems


def build() -> tuple[str, list[str]]:
    (library, library_keys, problems), (charts, chart_keys, chart_problems) = (resources(*source) for source in SOURCES)
    problems += chart_problems
    # One lookup answers both, so one key cannot mean two things.
    for key in sorted(set(library_keys) & set(chart_keys)):
        problems.append(f"`{key}` is asked for by both Strings and ChartStrings")
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<!-- Generated by docs/checks/export-strings.py. -->", "<resources>"]
    lines += library
    lines.append("    <!-- The charts' own words: ChartStrings, from io.kontour:ui-charts. -->")
    lines += charts
    lines.append("</resources>")
    return "\n".join(lines) + "\n", problems


def main() -> int:
    xml, problems = build()
    if problems:
        print("export-strings: " + "; ".join(problems), file=sys.stderr)
        return 1
    if "--check" in sys.argv:
        print(f"export-strings: every field of Strings and ChartStrings has its English "
              f"({xml.count('<string ')} strings, {xml.count('<plurals ')} plurals).")
        return 0
    sys.stdout.write(xml)
    return 0


if __name__ == "__main__":
    sys.exit(main())
