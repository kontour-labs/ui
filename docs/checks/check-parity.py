#!/usr/bin/env python3
"""Fails when the Compose and Svelte libraries are not the same.

    python3 docs/checks/check-parity.py              # the gate
    python3 docs/checks/check-parity.py --summary    # how much of the port is done
    python3 docs/checks/check-parity.py --release    # the gate, and nothing still pending
    python3 docs/checks/check-parity.py --self-test  # does the gate itself still bite?

`docs/building/parity.md` has the rule: nothing is in one library without the
other. This compares the two public APIs, declaration by declaration, then
parameter by parameter, and every difference has to be written down in one of
two places:

  design/parity/mapping.json     The same thing in each framework's idiom:
                                 `onClick` is `onclick`, a slot is a snippet.
  design/parity/exemptions.json  A real difference, with a reason: something
                                 the platform rules out, something one idiom
                                 has no use for, or something not ported yet.

It reads two committed manifests and needs neither Gradle nor node. Each side
has its own check that its manifest is up to date: `:ui:checkParityManifest`,
and `node svelte/scripts/api-manifest.mjs`.

A line in either file that no longer matches anything fails too. Otherwise the
files fill up with things that were true once, and an exemption for a parameter
that was since ported would hide its going missing again.

What it can't see: whether the two *behave* alike. The contract suites and the
screenshots are for that. A default is compared where Compose writes a plain
value; one that is worked out ("half the height") is left to those.
"""
from __future__ import annotations

import copy
import json
import re
import sys
from fnmatch import fnmatchcase
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PARITY = ROOT / "design/parity"
MAPPING = "design/parity/mapping.json"
EXEMPTIONS = "design/parity/exemptions.json"
REGISTRY = "svelte/packages/ui-catalog/src/lib/demos"
KINDS = ("platform", "idiom", "pending")
TYPES = ("class", "interface", "object", "enum")
# CSS's own words, passed on as they are.
AMERICAN = {"AspectRatioBox.contentAlignment"}


# --- Reading ---------------------------------------------------------------

class Param:
    """`name?: type = default`, as both manifests write it."""

    def __init__(self, text: str):
        match = re.match(r"^'?([^':?]+)'?(\?)?(?:: (.*))?$", text, re.S)
        name, _, default = text.partition(" = ")
        if re.fullmatch(r"\w+", name):
            self.name, self.optional, self.type, self.default = name, bool(default), "", default or None
            return
        if not match:
            raise SystemExit(f"check-parity: can't read `{text}` in a manifest")
        self.name = match.group(1)
        self.type, equals, default = match.group(3).partition(" = ")
        self.default = default if equals else None
        self.optional = bool(match.group(2) or equals)


class Declaration:
    def __init__(self, name: str):
        self.name = name
        self.kind = ""
        self.folder = ""
        self.module = ""
        self.params: dict[str, list[Param]] = {}
        self.properties: dict[str, Param] = {}
        self.entries: list[str] = []
        self.extends: list[str] = []

    def member(self, name: str) -> list[Param] | None:
        if name in self.params:
            return self.params[name]
        return [self.properties[name]] if name in self.properties else None

    @property
    def names(self) -> list[str]:
        return list(dict.fromkeys([*self.params, *self.properties]))


def read(manifest: dict) -> dict[str, Declaration]:
    """Every declaration by name, with a function's overloads read as one."""
    found: dict[str, Declaration] = {}
    for module, declarations in manifest["modules"].items():
        for key, raw in declarations.items():
            name = key.split("#")[0]
            declaration = found.setdefault(name, Declaration(name))
            # `Icon` the component beside `Icon` a function: the first is the one.
            if not declaration.kind or raw["kind"] in ("composable", "component"):
                declaration.kind = raw["kind"]
            declaration.folder, declaration.module = raw.get("in", ""), module
            for text in raw.get("params", []):
                param = Param(text)
                declaration.params.setdefault(param.name, []).append(param)
            for text in raw.get("properties", []):
                param = Param(text)
                declaration.properties[param.name] = param
            declaration.entries += raw.get("entries", [])
            declaration.extends += raw.get("extends", [])
    # `KontourThemeProps extends ThemeTokens`: the theme takes those props too.
    for declaration in found.values():
        for base in declaration.extends:
            if base in found:
                for name, param in found[base].properties.items():
                    declaration.params.setdefault(name, [param])
    return found


def native(declaration: Declaration, targets: list[str]) -> bool:
    """Whether these are attributes its element has anyway, and it doesn't take them away."""
    omitted = {name for base in declaration.extends if base.startswith("Omit<") for name in re.findall(r"'([^']+)'", base)}
    return any("Attributes" in base for base in declaration.extends) and not omitted & set(targets)


def lower_first(name: str) -> str:
    if name.isupper():  # `DayOfWeek.MONDAY`, as kotlinx.datetime writes its entries.
        return name.lower()
    return name[:1].lower() + name[1:]


class Unknown:
    """A default that is worked out rather than written, so there is nothing to compare."""


UNKNOWN = Unknown()


def compose_value(text: str, compose: dict[str, Declaration]):
    """What a Kotlin default *is*, in terms both languages have, or UNKNOWN."""
    text = text.strip()
    if text in ("true", "false"):
        return text == "true"
    if text == "null" or text.endswith((".Unspecified", ".MAX_VALUE", ".Infinity")):
        return None
    if text == "Dp.Hairline":
        return 0.0
    if text in ("Color.White", "Color.Black"):
        return "#ffffff" if text == "Color.White" else "#000000"
    if colour := re.fullmatch(r"Color\(0xFF([\dA-Fa-f]{6})\)", text):
        return f"#{colour.group(1).lower()}"
    # Before a number, whose dots these also look like.
    span = re.fullmatch(r"(-?[\d_.]+?)f?\.\.(-?[\d_.]+?)f?", text)
    if span:
        return "[{:g}, {:g}]".format(*(float(end.replace("_", "")) for end in span.groups()))
    number = re.fullmatch(r"(-?[\d_.]+?)[fL]?(?:\.(dp|sp|milliseconds|seconds))?", text)
    if number:
        return float(number.group(1).replace("_", "")) * (1000 if number.group(2) == "seconds" else 1)
    string = re.fullmatch(r'"([^"$\\]*)"', text)
    if string:
        return string.group(1)
    theme = re.fullmatch(r"Theme\.\w+\.([\w.]+)", text)
    if theme:
        # Read from the theme on both sides, where Svelte may do it in CSS and
        # state no default at all. Compared only where it states one.
        return ("theme", theme.group(1))
    entry = re.fullmatch(r"([A-Z]\w*)\.([A-Z]\w*)", text)
    if entry:
        owner = compose.get(entry.group(1))
        if owner and owner.kind == "object":
            constant = owner.properties.get(entry.group(2))
            return compose_value(constant.default, compose) if constant and constant.default else UNKNOWN
        # A class's own ready-made value, such as `SystemIcons.Default`, is
        # whatever it holds, except where it plainly says there is none.
        if owner and owner.kind == "class" and entry.group(2) != "None":
            return UNKNOWN
        return lower_first(entry.group(2))
    return UNKNOWN


def svelte_value(text: str | None):
    if text is None or text in ("undefined", "null"):
        return None
    if text in ("true", "false"):
        return text == "true"
    if re.fullmatch(r"-?[\d_.]+", text):
        return float(text.replace("_", ""))
    span = re.fullmatch(r"\[(-?[\d_.]+), (-?[\d_.]+)\]", text)
    if span:
        return "[{:g}, {:g}]".format(*(float(end.replace("_", "")) for end in span.groups()))
    string = re.fullmatch(r"'([^'\\]*)'", text)
    if string:
        return string.group(1)
    words = re.fullmatch(r"(?:\w+\.)?(?:strings|icons)\.(\w+)", text)
    return ("theme", words.group(1)) if words else UNKNOWN


def same_default(ours, theirs, inverted: bool) -> bool:
    if ours is UNKNOWN or theirs is UNKNOWN:
        return True
    if inverted and isinstance(ours, bool):
        ours = not ours
    if isinstance(ours, tuple):
        return theirs is None or theirs == ours or theirs == ours[1]
    if isinstance(theirs, tuple):
        return False
    # Leaving a prop out is how Svelte says "no" and "nothing".
    if ours in (None, False) and theirs in (None, False):
        return True
    return type(ours) is type(theirs) and ours == theirs


def shown(value) -> str:
    if isinstance(value, tuple):
        return f"the theme's `{value[1]}`"
    if isinstance(value, float):
        return f"`{value:g}`"
    return {None: "nothing", True: "`true`", False: "`false`"}.get(value, f"`{value}`")


# --- The rules -------------------------------------------------------------

def as_list(value) -> list[str]:
    return [] if value is None else [value] if isinstance(value, str) else list(value)


class Rule:
    """One entry of the mapping, and whether anything has matched it."""

    def __init__(self, raw: dict, where: str):
        self.compose = as_list(raw.get("compose"))
        self.svelte = as_list(raw.get("svelte"))
        self.native = raw.get("native", False)
        self.inverted = raw.get("inverted", False)
        self.any_of = raw.get("anyOf", False)
        self.members = raw.get("members", False)
        self.type = raw.get("type")
        self.where = where
        self.why = raw.get("why", "")
        self.matched: set[str] = set()

    def match(self, name: str, kotlin_type: str | None = None) -> bool:
        for pattern in self.compose:
            if fnmatchcase(name, pattern) and (self.type is None or (kotlin_type and re.search(self.type, kotlin_type))):
                self.matched.add(pattern)
                return True
        return False

    def target(self, name: str) -> list[str]:
        """The Svelte name, where `*` stands for whatever the pattern's did."""
        pattern = next((p for p in self.compose if fnmatchcase(name, p)), "")
        if "*" in pattern:
            before, _, after = pattern.partition("*")
            star = name[len(before):len(name) - len(after) if after else None]
            return [t.replace("*", star) for t in self.svelte]
        return self.svelte


class Exemption:
    def __init__(self, side: str, name: str, kind: str, of: str | None, reason: str):
        self.side, self.name, self.kind, self.of, self.reason = side, name, kind, of, reason
        self.used = False


def exemptions(raw: dict, problems: list[str]) -> dict[tuple[str, str, str | None], Exemption]:
    found: dict[tuple[str, str, str | None], Exemption] = {}

    def add(exemption: Exemption):
        key = (exemption.side, exemption.name, exemption.of)
        if key in found:
            problems.append(f"{EXEMPTIONS}: `{exemption.name}` is listed twice")
        found[key] = exemption

    for phase, group in raw.get("pending", {}).items():
        for name in group["names"]:
            add(Exemption("compose", name, "pending", None, f"phase {phase}"))
    for entry in raw.get("exemptions", []):
        names = as_list(entry.get("name"))
        if entry.get("side") not in ("compose", "svelte"):
            problems.append(f"{EXEMPTIONS}: {names}: `side` has to be `compose` or `svelte`, the side the thing is on")
        if entry.get("kind") not in KINDS:
            problems.append(f"{EXEMPTIONS}: {names}: `kind` has to be one of {', '.join(KINDS)}")
        if len(entry.get("reason", "").split()) < 3:
            problems.append(f"{EXEMPTIONS}: {names}: the reason has to convince someone who wasn't there")
        for name in names:
            add(Exemption(entry.get("side", ""), name, entry.get("kind", ""), entry.get("of"), entry.get("reason", "")))
    return found


# --- The comparison --------------------------------------------------------

class Comparison:
    def __init__(self, compose: dict, svelte: dict, mapping: dict, exempt: dict, demos: set[str]):
        self.problems: list[str] = []
        self.compose = read(compose)
        self.svelte = read(svelte)
        self.exempt = exemptions(exempt, self.problems)
        self.declaration_rules = [Rule(r, "declarations") for r in mapping.get("declarations", [])]
        self.parameter_rules = [Rule(r, "parameters") for r in mapping.get("parameters", [])]
        self.own_rules = {
            name: [Rule(r, f"components.{name}") for r in rules]
            for name, rules in mapping.get("components", {}).items()
        }
        self.demos = demos
        # What of the Svelte side something in Compose answers to: `Button`,
        # `Button.variant`.
        self.answered: set[str] = set()
        self.ported: set[str] = set()
        self.pending: set[str] = set()

    # Exemptions. `take` is asked only once a thing has been found to differ, so
    # one that is never asked for is one that is no longer needed.
    def take(self, side: str, name: str, of: str | None = None) -> bool:
        exemption = self.exempt.get((side, name, of))
        if exemption:
            exemption.used = True
        return exemption is not None

    def owner(self, name: str) -> str | None:
        """The type `X.y` is a member of; None for `Modifier.pressable`, whose receiver isn't ours."""
        parent = name.rpartition(".")[0]
        while parent:
            if parent in self.compose and self.compose[parent].kind in TYPES:
                return parent
            parent = parent.rpartition(".")[0]
        return None

    def rule_for(self, name: str) -> Rule | None:
        return next((rule for rule in self.declaration_rules if rule.match(name)), None)

    def run(self) -> list[str]:
        for name in self.compose:
            if self.owner(name) is None:
                self.declaration(name)
        self.svelte_only()
        self.demonstrated()
        self.spelling()
        self.stale()
        return self.problems

    def spelling(self) -> None:
        """The API's English is British. A choice in a string is part of it: `alignment="centre"`.

        Only here, because Compose's names are checked with its signatures, and a
        name of its own that Svelte spells differently is a difference already.
        """
        for name, it in self.svelte.items():
            for param in [*(p for each in it.params.values() for p in each), *it.properties.values(), *map(Param, it.entries)]:
                if f"{name}.{param.name}" in AMERICAN:
                    continue
                words = [param.name, *re.findall(r"['\"`]([\w-]+)['\"`]", f"{param.type} {param.default or ''}")]
                if wrong := next((w for w in words if re.search(r"[Cc]enter|[Cc]olor|[Gg]ray", w)), None):
                    self.problems.append(f"{name}.{param.name} says `{wrong}`. The API is in British English: `centre`, `colour`, `grey`.")

    def declaration(self, name: str) -> None:
        ours = self.compose[name]
        rule = self.rule_for(name)
        if rule and not rule.svelte:
            if rule.members and not self.waiting(name):
                self.members_of(name, None)
            return
        targets = rule.target(name) if rule else [name]
        found = [t for t in targets if self.exists(t)]
        if len(found) < (1 if rule and rule.any_of else len(targets)):
            # `rememberSheetState` is `SheetState`, and waits for as long as it does.
            waits = [self.exempt.get(("compose", t, None)) for t in targets if t != name and t not in found]
            if waits and all(w and w.kind == "pending" for w in waits):
                self.pending.add(name)
                return
            missing = next(t for t in targets if t not in found)
            exemption = self.exempt.get(("compose", name, None))
            if self.take("compose", name):
                if exemption.kind == "pending":
                    self.pending.add(name)
                return
            instead = "" if missing == name else f" (it would be `{missing}`)"
            self.problems.append(
                f"{name} is in Compose and not in Svelte{instead}. Add it there. If it can't be the same, "
                f"say so in {MAPPING} or {EXEMPTIONS}."
            )
            return
        self.ported.add(name)
        for target in found:
            self.answered.add(target)
            if target in self.svelte:
                self.pair(ours, self.svelte[target])
        self.members_of(name, found[0])

    def waiting(self, name: str) -> bool:
        """Whether a builder's scope is pending, which it is only until its component arrives."""
        exemption = self.exempt.get(("compose", name, None))
        members = any(self.owner(m) == name for m in self.compose)
        if not exemption or not members or name.removesuffix("Scope") in self.svelte:
            return False
        self.pending.add(name)
        return self.take("compose", name)

    def exists(self, target: str) -> bool:
        """A Svelte declaration, or `ListItem.label`, a prop or member of one."""
        if target in self.svelte:
            return True
        parent, _, member = target.rpartition(".")
        return parent in self.svelte and self.svelte[parent].member(member) is not None

    def members_of(self, name: str, target: str | None) -> None:
        """The functions of a type, each of which has to be somewhere."""
        for member in [m for m in self.compose if self.owner(m) == name]:
            rule = self.rule_for(member)
            if rule and not rule.svelte:
                continue
            # A member of a type that has no counterpart of its own is only ever
            # where a rule says: a builder's `item { }` is some component's prop.
            wanted = rule.target(member) if rule else [f"{target}{member[len(name):]}"] if target else []
            if wanted and all(self.exists(w) for w in wanted):
                self.answered.update(wanted)
                for w in wanted:
                    if w in self.svelte and self.compose[member].kind == self.svelte[w].kind == "function":
                        self.pair(self.compose[member], self.svelte[w])
                continue
            if self.take("compose", member):
                continue
            missing = next((w for w in wanted if not self.exists(w)), None)
            self.problems.append(
                f"{member} is in Compose and "
                + (f"`{missing}` is not in Svelte. Add it there, " if missing else "nothing says what it is in Svelte. ")
                + f"or say in {MAPPING}'s `declarations` what it is instead."
            )

    def parameter_rule(self, ours: Declaration, param: Param) -> Rule | None:
        for rule in [*self.own_rules.get(ours.name, []), *self.parameter_rules]:
            if rule.match(param.name, param.type):
                return rule
        return None

    def pair(self, ours: Declaration, theirs: Declaration) -> None:
        if ours.kind == "enum" or theirs.kind == "enum":
            self.entries(ours, theirs)
            return
        overloads = dict(ours.params)
        for name, param in ours.properties.items():
            overloads.setdefault(name, [param])
        if ours.kind == "value" or theirs.kind in ("value", "type"):
            return
        for name, params in overloads.items():
            rule = self.parameter_rule(ours, params[0])
            targets = rule.svelte if rule else [name]
            if rule and not targets:
                continue
            found = [t for t in targets if theirs.member(t) is not None]
            by_element = bool(rule and rule.native and native(theirs, [t for t in targets if t not in found]))
            enough = found if rule and rule.any_of else len(found) == len(targets)
            self.answered.update(f"{theirs.name}.{t}" for t in found)
            if not enough and not by_element:
                if not self.take("compose", f"{ours.name}.{name}"):
                    missing = next(t for t in targets if t not in found)
                    self.problems.append(
                        f"{ours.name}.{name} is in Compose, and Svelte's {theirs.name} has no `{missing}`. Add it, "
                        f"or say why not in {EXEMPTIONS} (`{ours.name}.{name}`) or {MAPPING}'s `components`."
                    )
                continue
            if found:
                self.default(ours, name, params, theirs, theirs.member(found[0])[0], bool(rule and rule.inverted))

    def default(self, ours: Declaration, name: str, params: list[Param], theirs: Declaration, prop: Param, inverted: bool) -> None:
        # An interface is only a shape. Whoever makes one of it gives the defaults.
        if theirs.kind not in ("component", "function", "class"):
            return
        if all(p.default is None for p in params):
            return
        label = f"{ours.name}.{name}"
        if not prop.optional and all(p.optional for p in params):
            if not self.take("compose", label, "default"):
                self.problems.append(
                    f"{label} can be left out in Compose, and Svelte's {theirs.name} requires `{prop.name}`. "
                    f"Give it a default, or exempt it in {EXEMPTIONS} with `\"of\": \"default\"`."
                )
            return
        values = [compose_value(p.default, self.compose) for p in params if p.default is not None]
        value = svelte_value(prop.default)
        if any(same_default(v, value, inverted) for v in values):
            return
        if not self.take("compose", label, "default"):
            wanted = not values[0] if inverted and isinstance(values[0], bool) else values[0]
            self.problems.append(
                f"{label} defaults to {shown(wanted)} in Compose, and `{prop.name}` to {shown(value)} in Svelte's "
                f"{theirs.name}. Make them agree, or exempt it in {EXEMPTIONS} with `\"of\": \"default\"`."
            )

    def entries(self, ours: Declaration, theirs: Declaration) -> None:
        if theirs.kind != "enum":
            self.problems.append(f"{ours.name} is an enum in Compose, and Svelte's {theirs.name} isn't a union of strings.")
            return
        here = {lower_first(entry): entry for entry in ours.entries}
        for entry, original in here.items():
            if entry not in theirs.entries and not self.take("compose", f"{ours.name}.{original}"):
                self.problems.append(
                    f"{ours.name}.{original} is in Compose, and Svelte's {theirs.name} has no `'{entry}'`. "
                    f"Add it, or say why not in {EXEMPTIONS}."
                )
        for entry in theirs.entries:
            if entry not in here and not self.take("svelte", f"{theirs.name}.{entry}"):
                self.problems.append(
                    f"{theirs.name}.{entry} is in Svelte, and Compose's {ours.name} has no "
                    f"`{entry[:1].upper() + entry[1:]}`. Add it, or say why not in {EXEMPTIONS}."
                )

    def svelte_only(self) -> None:
        for name, theirs in self.svelte.items():
            parent = name.rpartition(".")[0]
            if parent in self.svelte:
                # A method: only if its class has anything to answer to.
                known = name in self.answered or parent not in self.answered
            else:
                known = name in self.answered
            if not known and not self.take("svelte", name):
                self.problems.append(
                    f"{name} is in Svelte and not in Compose. Add it there. If it can't be the same, "
                    f"say so in {MAPPING} or {EXEMPTIONS}."
                )
            if name not in self.answered or theirs.kind == "enum":
                continue
            for member in theirs.names:
                full = f"{name}.{member}"
                if theirs.kind in ("value", "type") or full in self.answered or self.take("svelte", full):
                    continue
                self.problems.append(
                    f"{full} is in Svelte and not in Compose. Add it there, or say why not in {EXEMPTIONS} "
                    f"with `\"side\": \"svelte\"`."
                )

    def demonstrated(self) -> None:
        for name, theirs in self.svelte.items():
            if theirs.kind == "component" and name not in self.demos and not self.take("svelte", name, "demo"):
                self.problems.append(f"{name} has no demo. Add one to {REGISTRY}.")
        for demo in sorted(self.demos):
            # `PressableDemo` shows `pressable`: a function has a page too, where there is something to see.
            if demo not in self.svelte and lower_first(demo) not in self.svelte:
                self.problems.append(f"{REGISTRY} has a demo of `{demo}`, which the Svelte library doesn't export.")

    def stale(self) -> None:
        for exemption in self.exempt.values():
            if exemption.used:
                continue
            what = f"{exemption.name}'s {exemption.of}" if exemption.of else exemption.name
            pending = exemption.kind == "pending" and {exemption.name, exemption.name.removesuffix("Scope")} & {*self.ported, *self.svelte}
            self.problems.append(
                f"{EXEMPTIONS} lists {what}, which "
                + ("is in Svelte now. Delete it from there." if pending else "matches no difference. Delete it, or correct its name.")
            )
        # A rule about Compose has to be about something Compose has, ported yet
        # or not, so that the mapping can be settled ahead of the porting.
        for rule in [*self.declaration_rules, *self.parameter_rules, *(r for rules in self.own_rules.values() for r in rules)]:
            if len(rule.why.split()) < 2:
                self.problems.append(f"{MAPPING}: {rule.where}: {rule.compose} needs a `why`.")
        for rule in self.declaration_rules:
            for pattern in rule.compose:
                if pattern not in rule.matched and not any(fnmatchcase(n, pattern) for n in self.compose):
                    self.problems.append(f"{MAPPING}: declarations: nothing in Compose is called `{pattern}`.")
        everything = {p for d in self.compose.values() for p in d.names}
        for rule in self.parameter_rules:
            for pattern in rule.compose:
                if not any(fnmatchcase(p, pattern) for p in everything):
                    self.problems.append(f"{MAPPING}: parameters: nothing in Compose takes a `{pattern}`.")
        for name, rules in self.own_rules.items():
            if name not in self.compose:
                self.problems.append(f"{MAPPING}: components: there is no `{name}` in Compose.")
                continue
            for rule in rules:
                for pattern in rule.compose:
                    if not any(fnmatchcase(p, pattern) for p in self.compose[name].names):
                        self.problems.append(f"{MAPPING}: components.{name}: it takes no `{pattern}`.")


def summary(comparison: Comparison) -> str:
    components = {n for n, d in comparison.compose.items() if d.kind == "composable" and n[:1].isupper() and "." not in n}
    done = components & comparison.ported
    left = components & comparison.pending
    lines = [
        f"Components: {len(done)} of {len(done) + len(left)} ported.",
        f"Everything public: {len(comparison.ported)} ported, {len(comparison.pending)} pending.",
    ]
    counts: dict[str, int] = {}
    for exemption in comparison.exempt.values():
        if exemption.kind != "pending":
            counts[exemption.kind] = counts.get(exemption.kind, 0) + 1
    partly = sorted(e.name for e in comparison.exempt.values() if e.kind == "pending" and e.name not in comparison.pending)
    lines.append("Exempt for good: " + (", ".join(f"{n} {k}" for k, n in sorted(counts.items())) or "none") + ".")
    if partly:
        lines.append("Pending in part: " + ", ".join(partly) + ".")
    return "\n".join(lines)


# --- Does it bite? ---------------------------------------------------------

def self_test() -> int:
    compose = {"modules": {"ui": {
        "Button": {"kind": "composable", "params": [
            "onClick: () -> Unit", "modifier: Modifier = Modifier", "enabled: Boolean = true",
            "size: ButtonSize = ButtonSize.Medium", "angle: Float = ButtonDefaults.Angle",
            "loadingLabel: String = Theme.strings.loading", "content: @Composable () -> Unit"]},
        "ButtonDefaults": {"kind": "object", "properties": ["Angle: Float = 40f"]},
        "ButtonSize": {"kind": "enum", "entries": ["Small", "Medium", "XLarge"]},
        "RowScope": {"kind": "class"},
        "RowScope.leading": {"kind": "function", "params": ["content: () -> Unit"]},
        "Row": {"kind": "composable", "params": ["content: RowScope.() -> Unit"]},
        "Card": {"kind": "composable", "params": ["elevated: Boolean = false"]},
        "Modifier.pressable": {"kind": "composable", "params": ["onClick: () -> Unit"]},
    }}}
    svelte = {"modules": {"ui": {
        "Button": {"kind": "component", "params": [
            "children?: Snippet", "disabled?: boolean = false", "size?: ButtonSize = 'medium'", "angle?: number = 40",
            "loadingLabel?: string"], "extends": ["HTMLButtonAttributes"]},
        "ButtonSize": {"kind": "enum", "entries": ["small", "medium", "xLarge"]},
        "Row": {"kind": "component", "params": ["children?: Snippet", "leading?: Snippet"]},
        "pressable": {"kind": "function", "params": ["onclick: () => void"]},
        "useTheme": {"kind": "function", "params": []},
    }}}
    mapping = {
        "declarations": [
            {"compose": "Modifier.*", "svelte": "*", "why": "an attachment instead"},
            {"compose": "*Defaults", "svelte": None, "why": "written in CSS"},
            {"compose": "RowScope.leading", "svelte": "Row.leading", "why": "a snippet instead"},
            {"compose": "*Scope", "svelte": None, "members": True, "why": "has no builders"},
        ],
        "parameters": [
            {"compose": "onClick", "svelte": "onclick", "native": True, "why": "a DOM event"},
            {"compose": "modifier", "svelte": ["class", "style"], "native": True, "why": "HTML's own"},
            {"compose": "enabled", "svelte": "disabled", "inverted": True, "why": "HTML's word"},
            {"compose": "content", "svelte": "children", "why": "Svelte's word"},
        ],
        "components": {},
    }
    exempt = {
        "pending": {"2": {"names": ["Card"]}},
        "exemptions": [{"side": "svelte", "name": "useTheme", "kind": "idiom", "reason": "Compose has an object for it"}],
    }
    demos = {"Button", "Row"}

    def run(change=None) -> list[str]:
        parts = [copy.deepcopy(p) for p in (compose, svelte, mapping, exempt, demos)]
        if change:
            change(*parts)
        return Comparison(*parts).run()

    ui = lambda side: side["modules"]["ui"]  # noqa: E731
    cases = {
        "a component only Compose has": (lambda c, s, m, e, d: ui(c).update(Tag={"kind": "composable"}), "Tag is in Compose and not in Svelte"),
        "a component only Svelte has": (lambda c, s, m, e, d: (ui(s).update(Tag={"kind": "component"}), d.add("Tag")), "Tag is in Svelte and not in Compose"),
        "a parameter only Compose has": (lambda c, s, m, e, d: ui(c)["Button"]["params"].append("dense: Boolean = false"), "Button.dense is in Compose"),
        "a parameter only Svelte has": (lambda c, s, m, e, d: ui(s)["Button"]["params"].append("dense?: boolean"), "Button.dense is in Svelte"),
        "a mapped parameter gone": (lambda c, s, m, e, d: ui(s)["Button"]["params"].remove("disabled?: boolean = false"), "no `disabled`"),
        "an attribute the component refuses": (lambda c, s, m, e, d: ui(s)["Button"].update(extends=["Omit<HTMLButtonAttributes, 'onclick'>"]), "no `onclick`"),
        "a pending builder whose component has arrived": (lambda c, s, m, e, d: (m["declarations"].pop(2), e["pending"]["2"]["names"].append("RowScope")), "RowScope, which is in Svelte now"),
        "a colour written differently": (lambda c, s, m, e, d: (ui(c)["Button"]["params"].append("ink: Color = Color(0xFF121212)"), ui(s)["Button"]["params"].append("ink?: string = '#131313'")), "Button.ink defaults to `#121212`"),
        "an event on something that isn't an element": (lambda c, s, m, e, d: ui(s)["Button"].pop("extends"), "no `onclick`"),
        "an entry only Compose has": (lambda c, s, m, e, d: ui(c)["ButtonSize"]["entries"].append("Huge"), "ButtonSize.Huge is in Compose"),
        "an entry only Svelte has": (lambda c, s, m, e, d: ui(s)["ButtonSize"]["entries"].append("huge"), "ButtonSize.huge is in Svelte"),
        "a different choice by default": (lambda c, s, m, e, d: ui(s)["Button"]["params"].__setitem__(2, "size?: ButtonSize = 'small'"), "Button.size defaults to `medium`"),
        "a default left out": (lambda c, s, m, e, d: ui(s)["Button"]["params"].__setitem__(2, "size?: ButtonSize"), "`size` to nothing"),
        "a different number, through a constant": (lambda c, s, m, e, d: ui(s)["Button"]["params"].__setitem__(3, "angle?: number = 45"), "Button.angle defaults to `40`"),
        "an inverted default the wrong way round": (lambda c, s, m, e, d: ui(s)["Button"]["params"].__setitem__(1, "disabled?: boolean = true"), "Button.enabled defaults to `false`"),
        "a word written into a default": (lambda c, s, m, e, d: ui(s)["Button"]["params"].__setitem__(4, "loadingLabel?: string = 'Busy'"), "Button.loadingLabel defaults to the theme's"),
        "an option made compulsory": (lambda c, s, m, e, d: ui(s)["Button"]["params"].__setitem__(2, "size: ButtonSize"), "requires `size`"),
        "a builder's function nobody mapped": (lambda c, s, m, e, d: ui(c).update({"RowScope.trailing": {"kind": "function"}}), "RowScope.trailing is in Compose and nothing says"),
        "a mapped member gone": (lambda c, s, m, e, d: ui(s)["Row"]["params"].remove("leading?: Snippet"), "`Row.leading` is not in Svelte"),
        "a pending thing that has arrived": (lambda c, s, m, e, d: (ui(s).update(Card={"kind": "component", "params": ["elevated?: boolean"]}), d.add("Card")), "Card, which is in Svelte now"),
        "an exemption for nothing": (lambda c, s, m, e, d: e["exemptions"].append({"side": "svelte", "name": "Button.gone", "kind": "idiom", "reason": "it was here once"}), "Button.gone, which matches no difference"),
        "an exemption with no reason": (lambda c, s, m, e, d: e["exemptions"][0].update(reason="because"), "has to convince"),
        "an exemption of no known kind": (lambda c, s, m, e, d: e["exemptions"][0].update(kind="later"), "`kind` has to be"),
        "a name listed twice": (lambda c, s, m, e, d: e["pending"]["2"]["names"].append("Card"), "listed twice"),
        "a mapping of nothing": (lambda c, s, m, e, d: m["parameters"].append({"compose": "onTap", "svelte": "ontap", "why": "a DOM event"}), "takes a `onTap`"),
        "a component's mapping of nothing": (lambda c, s, m, e, d: m["components"].update(Button=[{"compose": "tone", "svelte": None, "why": "not needed here"}]), "it takes no `tone`"),
        "an American spelling": (lambda c, s, m, e, d: ui(s)["Button"]["params"].append("align?: 'start' | 'center'"), "says `center`"),
        "a component without a demo": (lambda c, s, m, e, d: d.discard("Row"), "Row has no demo"),
        "a demo of nothing": (lambda c, s, m, e, d: d.add("Knob"), "demo of `Knob`"),
    }
    failures = [f"a clean pair fails: {p}" for p in run()]
    for name, (change, expected) in cases.items():
        found = run(change)
        if not any(expected in p for p in found):
            failures.append(f"{name}: wanted a problem saying “{expected}”, got {found or 'none'}")
    if failures:
        print("check-parity --self-test:\n  " + "\n  ".join(failures), file=sys.stderr)
        return 1
    print(f"check-parity: {len(cases)} kinds of difference, and each is caught.")
    return 0


def main() -> int:
    arguments = set(sys.argv[1:])
    if unknown := arguments - {"--summary", "--release", "--self-test"}:
        print(f"check-parity: no such option: {' '.join(sorted(unknown))}", file=sys.stderr)
        return 2
    if "--self-test" in arguments:
        return self_test()
    files = {name: json.loads((PARITY / f"{name}.json").read_text()) for name in ("compose", "svelte", "mapping", "exemptions")}
    demos = set()
    for demo in sorted((ROOT / REGISTRY).glob("*/*Demo.svelte")):
        demos.add(demo.name.removesuffix("Demo.svelte"))
        also = re.search(r"export const also = \[([^\]]*)\]", demo.read_text())
        demos.update(re.findall(r"['\"](\w+)['\"]", also.group(1)) if also else ())
    comparison = Comparison(*files.values(), demos)
    problems = comparison.run()
    if "--release" in arguments:
        waiting = sorted(e.name for e in comparison.exempt.values() if e.kind == "pending")
        if waiting:
            problems.append(
                f"{len(waiting)} things are still pending, and a release needs none: "
                + ", ".join(waiting[:8]) + (", …" if len(waiting) > 8 else "")
            )
    if "--summary" in arguments:
        print(summary(comparison))
    if problems:
        print(f"check-parity: {len(problems)} difference(s) between the two libraries that nothing accounts for:", file=sys.stderr)
        for problem in problems:
            print(f"  - {problem}", file=sys.stderr)
        print("\ndocs/building/parity.md has the rule, and what counts as an exception.", file=sys.stderr)
        return 1
    if "--summary" not in arguments:
        print(f"check-parity: the two libraries agree ({len(comparison.ported)} declarations; {len(comparison.pending)} pending).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
