#!/usr/bin/env node
// The Svelte library's public API, written the way the parity check reads it.
//
//     node svelte/scripts/api-manifest.mjs            # is the file up to date?
//     node svelte/scripts/api-manifest.mjs --write    # write it
//
// The documentation site reads the same through `reference`, with what the
// comments say of each prop, which the manifest has no use for.
//
// `design/parity/svelte.json` is the other half of `compose.json`, which
// `:ui:updateParityManifest` writes: a committed file that a change to the API
// has to change with it, so that `docs/checks/check-parity.py` can compare the
// two libraries without node or Gradle.
//
// It reads the source with Svelte's own parser, which understands TypeScript,
// and not with the TypeScript compiler. TypeScript 7 has a new API and a
// checker in Go behind it; what is asked here is only what a file *says* (the
// props an interface lists, a default in a destructuring, the strings in a
// union), and a parser answers that without tying the gate to either. The price
// is that it goes by how the library writes things, and refuses what it can't
// follow rather than leaving it out:
//
//   - `src/lib/index.ts` exports everything public.
//   - `X.svelte` declares `interface XProps` in `<script module>`. Only the
//     props it lists itself count; the HTML attributes it extends are the
//     browser's.
//   - A choice is a union of strings, `'primary' | 'secondary'`.
//   - A function's or constructor's settings, where it takes an object of them,
//     are a parameter called `options`, and each is listed as a parameter.
//   - A parameter is described by a `@param name …` line in the comment over its
//     function, method or constructor, or over any overload of it. A public one
//     without fails both a plain run and `--write`, since an editor has nothing to
//     show for it. `options` needs none, its members having comments of their own,
//     and nor do the parameters of a function that is an interface's property.
//   - What a class has because it `implements` an interface of the library's is
//     listed there and not again, as an override isn't in Compose's manifest.

import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { parse } from 'svelte/compiler';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '../..');
const manifest = join(root, 'design/parity/svelte.json');
const packages = ['ui', 'ui-charts', 'haptics', 'ui-kit'];

const oneLine = (text) => text.replace(/\/\*[\s\S]*?\*\/|\/\/[^\n]*/g, ' ').replace(/\s+/g, ' ').trim();

class ManifestError extends Error {}

/** One source file: its declarations by name, its exports, and for a component its props. */
class Module {
	constructor(path, library) {
		this.path = path;
		this.library = library;
		const source = readFileSync(path, 'utf8');
		this.isComponent = path.endsWith('.svelte');
		// The parser takes a component, so a plain file is wrapped as one.
		this.source = this.isComponent ? source : `<script module lang="ts">\n${source}\n</script>`;
		const ast = parse(this.source, { modern: true, filename: path });
		this.moduleBody = ast.module?.content.body ?? [];
		this.instanceBody = ast.instance?.content.body ?? [];
		/** name → the declaration's node */
		this.declared = new Map();
		this.overloads = new Map();
		/** exported name → { local } or { from, name } */
		this.exports = new Map();
		/** `export * from` */
		this.stars = [];
		/** imported name → { from, name } */
		this.imports = new Map();
		for (const node of [...this.moduleBody, ...this.instanceBody]) this.read(node);
	}

	at(node) {
		const line = this.source.slice(0, node.start).split('\n').length - (this.isComponent ? 0 : 1);
		return `${relative(root, this.path)}:${line}`;
	}

	text(node) {
		return oneLine(this.source.slice(node.start, node.end));
	}

	/** What the comment over [node] is over: the `const`, for a name one declares. */
	statement(node) {
		if (node.type !== 'VariableDeclarator') return node;
		return this.moduleBody.find((each) => each.start <= node.start && each.end >= node.end) ?? node;
	}

	/** The whole of the comment written over [node], without its stars. */
	written(node) {
		const before = this.source.slice(0, node.start).match(/\/\*\*((?:(?!\*\/)[\s\S])*)\*\/\s*(?:export\s+(?:default\s+)?)?(?:readonly\s+)?$/);
		return before?.[1].replace(/^\s*\*? ?/gm, '').trim();
	}

	/** What the `@param` lines of the comment over [node] say, by the parameter's name. */
	described(node) {
		const said = new Map();
		for (const tag of (this.written(node) ?? '').split(/^(?=@\w)/m)) {
			const [, name, text] = /^@param\s+(\w+)\s+([\s\S]+)$/.exec(tag) ?? [];
			if (name) said.set(name, text.replace(/\s+/g, ' ').trim());
		}
		return said;
	}

	/** The first sentence of the comment written over [node], as plain words. */
	comment(node) {
		const text = this.written(node)?.split(/^@param\s/m)[0].trim().split(/\n\s*\n/)[0]?.replace(/\s+/g, ' ');
		if (!text) return undefined;
		return (/^.*?[.!?](?=\s+[A-Z*`[]|$)/.exec(text)?.[0] ?? text).replace(/\*\*([^*]+)\*\*/g, '$1');
	}

	/** `: Type` without its colon. */
	annotation(node) {
		return node?.typeAnnotation ? this.text(node.typeAnnotation).replace(/^:\s*/, '') : 'unknown';
	}

	read(node) {
		const declare = (declaration, exported) => {
			const names =
				declaration.type === 'VariableDeclaration'
					? declaration.declarations.filter((d) => d.id.type === 'Identifier').map((d) => [d.id.name, d])
					: declaration.id
						? [[declaration.id.name, declaration]]
						: [];
			for (const [name, value] of names) {
				// Overloads of a function share a name, and the last is the one with a
				// body, whose parameters are nobody's business but its own.
				if (value.type === 'TSDeclareFunction') this.overloads.set(name, [...(this.overloads.get(name) ?? []), value]);
				this.declared.set(name, value);
				if (exported) this.exports.set(name, { local: name });
			}
		};
		switch (node.type) {
			case 'ImportDeclaration':
				for (const s of node.specifiers) {
					const name = s.type === 'ImportDefaultSpecifier' ? 'default' : (s.imported?.name ?? '*');
					this.imports.set(s.local.name, { from: node.source.value, name });
				}
				break;
			case 'ExportNamedDeclaration':
				if (node.declaration) declare(node.declaration, true);
				for (const s of node.specifiers ?? []) {
					this.exports.set(
						s.exported.name ?? s.exported.value,
						node.source ? { from: node.source.value, name: s.local.name ?? s.local.value } : { local: s.local.name }
					);
				}
				break;
			case 'ExportAllDeclaration':
				if (node.exported) this.exports.set(node.exported.name, { local: node.exported.name });
				else this.stars.push(node.source.value);
				break;
			default:
				declare(node, false);
		}
	}

	open(specifier) {
		if (!specifier.startsWith('.')) return null;
		const base = join(dirname(this.path), specifier);
		const found = [base, base.replace(/\.js$/, '.ts'), `${base}.ts`, join(base, 'index.ts')].find(
			(path) => /\.(ts|svelte)$/.test(path) && existsSync(path)
		);
		if (!found) throw new ManifestError(`${relative(root, this.path)}: can't find ${specifier}`);
		return this.library.module(found);
	}

	/** Every name exported, resolved to the module and declaration it comes from. */
	*resolved() {
		for (const [name, target] of this.exports) {
			const found = this.follow(target);
			if (found) yield [name, ...found];
		}
		for (const star of this.stars) {
			const other = this.open(star);
			if (other) yield* other.resolved();
		}
	}

	follow(target) {
		if (target.from) {
			const other = this.open(target.from);
			return other ? other.lookUp(target.name) : null;
		}
		const imported = this.imports.get(target.local);
		return imported ? this.follow(imported) : [this, this.declared.get(target.local)];
	}

	lookUp(name) {
		if (name === 'default' && this.isComponent) return [this, null];
		if (this.exports.has(name)) return this.follow(this.exports.get(name));
		for (const star of this.stars) {
			const found = this.open(star)?.lookUp(name);
			if (found) return found;
		}
		return this.declared.has(name) ? [this, this.declared.get(name)] : null;
	}

	/** The type called [name] here, wherever it was written. */
	type(name) {
		const found = this.follow({ local: name });
		return found?.[1] ? found : null;
	}
}

class Library {
	constructor() {
		this.modules = new Map();
	}
	module(path) {
		if (!this.modules.has(path)) this.modules.set(path, new Module(path, this));
		return this.modules.get(path);
	}
}

const named = (key) => (key.type === 'Literal' ? String(key.value) : key.name);

/**
 * The library's own interface that another extends, or that a parameter is. One with parameters counts
 * where it is given the same ones, `SelectProps<T> extends SelectFieldProps<T>`,
 * since its members then read the same in both.
 */
function ownParent(module, { expression, typeParameters, typeArguments }) {
	const own = expression?.name && module.type(expression.name);
	if (!own) return undefined;
	const given = ((typeArguments ?? typeParameters)?.params ?? []).map((each) => module.text(each));
	const taken = (own[1].typeParameters?.params ?? []).map((each) => each.name?.name ?? each.name);
	return given.join() === taken.slice(0, given.length).join() ? own : undefined;
}

/** The members an object type lists itself, and the names of the types it takes others from. */
function members(module, node, extended = []) {
	switch (node?.type) {
		case 'TSInterfaceDeclaration': {
			for (const parent of node.extends ?? []) {
				const own = ownParent(module, parent);
				// An interface of the library's own is the library's: its members count.
				if (own) extended.push(...members(own[0], own[1]).inherited);
				else extended.push(module.text(parent));
			}
			const inherited = (node.extends ?? []).flatMap((parent) => {
				const own = ownParent(module, parent);
				return own ? members(own[0], own[1]).props : [];
			});
			return { props: [...inherited, ...literal(module, node.body.body)], inherited: extended };
		}
		case 'TSTypeAliasDeclaration':
			return members(module, node.typeAnnotation, extended);
		case 'TSTypeLiteral':
			return { props: literal(module, node.members), inherited: extended };
		case 'TSParenthesizedType':
			return members(module, node.typeAnnotation, extended);
		case 'TSIntersectionType': {
			const parts = node.types.map((type) => members(module, type));
			return { props: parts.flatMap((p) => p.props), inherited: parts.flatMap((p) => p.inherited) };
		}
		case 'TSUnionType': {
			// `icon` or `children`: both are props, and neither has to be given unless every form asks for it.
			const parts = node.types.map((type) => members(module, type));
			const props = new Map();
			for (const prop of parts.flatMap((p) => p.props)) {
				const same = parts.flatMap((p) => p.props.filter((other) => other.name === prop.name));
				const given = same.filter((other) => other.type !== 'undefined');
				if (given.length) props.set(prop.name, { ...given[0], optional: given.length < parts.length || given.some((other) => other.optional) });
			}
			return { props: [...props.values()], inherited: [...new Set(parts.flatMap((p) => p.inherited))] };
		}
		case 'TSTypeReference': {
			const own = node.typeName?.type === 'Identifier' && ownParent(module, { ...node, expression: node.typeName });
			if (own) return members(own[0], own[1]);
			return { props: [], inherited: [module.text(node)] };
		}
		default:
			throw new ManifestError(`${module.path}: can't read the members of a ${node?.type}`);
	}
}

function literal(module, nodes) {
	return nodes
		.filter((m) => m.type === 'TSPropertySignature' || m.type === 'TSMethodSignature')
		.map((m) => ({
			name: named(m.key),
			optional: !!m.optional,
			type: m.type === 'TSMethodSignature' ? '() => …' : module.annotation(m.typeAnnotation),
			doc: module.comment(m)
		}));
}

/** The strings of `'a' | 'b'`, following names and `(typeof all)[number]`; null for any other type. */
function choices(module, node) {
	switch (node?.type) {
		case 'TSTypeAliasDeclaration':
		case 'TSParenthesizedType':
			return choices(module, node.typeAnnotation);
		case 'TSLiteralType':
			return typeof node.literal?.value === 'string' ? [node.literal.value] : null;
		case 'TSUnionType': {
			const parts = node.types.map((type) => choices(module, type));
			return parts.every(Boolean) ? parts.flat() : null;
		}
		case 'TSTypeReference': {
			const own = node.typeName?.type === 'Identifier' && module.type(node.typeName.name);
			return own ? choices(own[0], own[1]) : null;
		}
		case 'TSIndexedAccessType': {
			let object = node.objectType;
			while (object?.type === 'TSParenthesizedType') object = object.typeAnnotation;
			const own = object?.type === 'TSTypeQuery' && module.type(object.exprName.name);
			let list = own && own[1].init;
			while (list && list.type !== 'ArrayExpression') list = list.expression;
			return list ? list.elements.map((e) => e.value) : null;
		}
		default:
			return null;
	}
}

/** Given for [docs] where only the class itself can call it, and nobody has to be told. */
const nobody = new Map();

/** `file: function(param)` for each public parameter that nothing describes. */
const undescribed = new Set();

/**
 * The parameters of the function [name], and what [docs] has to say of each.
 * [docs] is by the parameter's name, from the comments over the function.
 */
function parameters(module, params, name, docs) {
	return params.flatMap((param) => {
		let node = param.type === 'TSParameterProperty' ? param.parameter : param;
		let fallback = null;
		if (node.type === 'AssignmentPattern') [node, fallback] = [node.left, module.text(node.right)];
		const own = node.type === 'RestElement' ? node.argument.name : node.name;
		const type = node.typeAnnotation?.typeAnnotation;
		// Destructured in the brackets, or taken whole and called `options`: either
		// way its members are the settings a caller writes.
		if (type && (own === 'options' || node.type === 'ObjectPattern')) {
			const defaults = node.type === 'ObjectPattern' ? destructured(module, node) : new Map();
			return members(module, type).props.map((p) => written(p, defaults.get(p.name)));
		}
		const doc = docs.get(own);
		// One taken apart in its brackets, `({ event, resolve }) =>`, has no name to describe, and its type is another library's.
		if (!doc && own && docs !== nobody) undescribed.add(`${relative(root, module.path)}: ${name}(${own})`);
		// `light = '#ffffff'` needs no annotation: TypeScript takes the type from the default.
		const inferred = !node.typeAnnotation && param.right?.type === 'Literal' && typeof param.right.value;
		return [written({ name: own, doc, optional: !!node.optional || fallback !== null, type: inferred || module.annotation(node.typeAnnotation) }, fallback)];
	});
}

/** What each written prop is, by how it was written. Only `reference` reads it. */
const details = new Map();

/** The same for each method of a class, by the method's name, since two may take a parameter written alike. */
const methodDetails = new Map();

const written = (prop, fallback) => {
	const text = asWritten(prop, fallback);
	details.set(text, { name: prop.name, optional: !!prop.optional, type: prop.type, default: fallback ?? null, doc: prop.doc ?? details.get(text)?.doc ?? null });
	return text;
};

const rowsOf = (params) => params?.map((param) => details.get(param)).filter(Boolean);

const asWritten = (prop, fallback) =>
	`${/^\w+$/.test(prop.name) ? prop.name : `'${prop.name}'`}${prop.optional ? '?' : ''}: ${prop.type}` +
	(fallback == null ? '' : ` = ${fallback}`);

/** The defaults of `{ a = 1, b: c = $bindable(2) }`, by the name outside. */
function destructured(module, pattern) {
	const defaults = new Map();
	for (const property of pattern.properties) {
		if (property.type === 'RestElement' || property.value.type !== 'AssignmentPattern') continue;
		let value = property.value.right;
		if (value.type === 'CallExpression' && value.callee.name === '$bindable') value = value.arguments[0];
		if (value) defaults.set(named(property.key), module.text(value));
	}
	return defaults;
}

function component(module, name) {
	const file = relative(root, module.path);
	// Exported under another name, its props are still called after its file.
	const wanted = `${module.path.split('/').pop().replace('.svelte', '')}Props`;
	const node = module.declared.get(wanted);
	if (!node) throw new ManifestError(`${file}: no \`${wanted}\` in <script module>, so ${name}'s props can't be read`);
	const { props, inherited } = members(module, node);
	const call = module.instanceBody
		.filter((n) => n.type === 'VariableDeclaration')
		.flatMap((n) => n.declarations)
		.find((d) => d.init?.type === 'CallExpression' && d.init.callee.name === '$props');
	const defaults = call?.id.type === 'ObjectPattern' ? destructured(module, call.id) : new Map();
	return {
		kind: 'component',
		params: props.map((p) => written(p, defaults.get(p.name))),
		...(inherited.length ? { extends: inherited } : {})
	};
}

function klass(module, node, name) {
	const constructor = node.body.body.find((m) => m.type === 'MethodDefinition' && m.kind === 'constructor');
	const promised = new Set(
		(node.implements ?? []).flatMap((parent) => {
			const own = parent.expression?.name && module.type(parent.expression.name);
			return own ? members(...own).props.map((p) => p.name) : [];
		})
	);
	// A constant's value is part of the API, and held to Compose's.
	const constant = (m) => {
		let value = m.static ? m.value : null;
		if (value?.type === 'Identifier') value = module.follow({ local: value.name })?.[1]?.init;
		return value?.type === 'Literal' ? ` = ${value.raw}` : '';
	};
	const hidden = (m) => ['private', 'protected'].includes(m.accessibility);
	const visible = node.body.body.filter(
		(m) =>
			m.key &&
			!promised.has(named(m.key)) &&
			m.key.type !== 'PrivateIdentifier' &&
			!hidden(m) &&
			m.kind !== 'constructor' &&
			m.kind !== 'set'
	);
	const functions = visible.filter((m) => m.type === 'MethodDefinition' && m.kind === 'method');
	const methods = functions.map((m) => {
		details.clear();
		// Overloads are methods of one name, and what is said over one of them counts for all.
		const forms = functions.filter((other) => named(other.key) === named(m.key) && !!other.static === !!m.static);
		const docs = new Map(forms.flatMap((it) => [...module.described(it)]));
		const params = parameters(module, m.value.params, `${name}.${named(m.key)}`, docs);
		methodDetails.set(named(m.key), rowsOf(params));
		return [named(m.key), params];
	});
	details.clear();
	return {
		kind: 'class',
		params: constructor ? parameters(module, constructor.value.params, name, hidden(constructor) ? nobody : module.described(constructor)) : [],
		properties: visible
			.filter((m) => m.type === 'PropertyDefinition' || m.kind === 'get')
			.map((m) => `${named(m.key)}: ${module.annotation(m.typeAnnotation ?? m.value?.returnType)}${constant(m)}`),
		methods
	};
}

function describe(module, node, name) {
	if (node === null) return component(module, name);
	switch (node?.type) {
		case 'FunctionDeclaration':
		case 'TSDeclareFunction': {
			const forms = module.overloads.get(name) ?? [node];
			const docs = new Map(forms.flatMap((it) => [...module.described(it)]));
			const params = forms.flatMap((it) => parameters(module, it.params, name, docs));
			// A parameter that two of them take is written once, as Compose's manifest does.
			const nameOf = (param) => param.split(/[?:]/)[0];
			return { kind: 'function', params: params.filter((it, at) => params.findIndex((other) => nameOf(other) === nameOf(it)) === at) };
		}
		case 'ClassDeclaration':
			return klass(module, node, name);
		case 'TSInterfaceDeclaration': {
			const { props, inherited } = members(module, node);
			return { kind: 'interface', properties: props.map((p) => written(p)), ...(inherited.length ? { extends: inherited } : {}) };
		}
		case 'TSTypeAliasDeclaration': {
			const entries = choices(module, node);
			if (entries) return { kind: 'enum', entries };
			if (node.typeAnnotation.type === 'TSTypeLiteral') {
				return { kind: 'interface', properties: members(module, node).props.map((p) => written(p)) };
			}
			return { kind: 'type', properties: [`${name}: ${module.text(node.typeAnnotation)}`] };
		}
		case 'VariableDeclarator': {
			let init = node.init;
			while (init && ['TSAsExpression', 'TSSatisfiesExpression'].includes(init.type)) init = init.expression;
			if (init && ['ArrowFunctionExpression', 'FunctionExpression'].includes(init.type)) {
				return { kind: 'function', params: parameters(module, init.params, name, module.described(module.statement(node))) };
			}
			// One with a type written on it is that type's, whose members are listed there.
			if (init?.type === 'ObjectExpression' && !node.id.typeAnnotation) {
				return {
					kind: 'object',
					properties: init.properties
						.filter((p) => p.type === 'Property')
						.map((p) => {
							const value = module.text(p.value);
							return named(p.key) + (/^(-?[\d_.]+|'[^']*'|true|false)$/.test(value) ? ` = ${value}` : '');
						})
				};
			}
			return { kind: 'value' };
		}
		default:
			throw new ManifestError(`${relative(root, module.path)}: can't read what \`${name}\` is (${node?.type})`);
	}
}

function render() {
	const library = new Library();
	const quote = (text) => JSON.stringify(text);
	const list = (key, items) =>
		items === undefined
			? ''
			: items.length === 0
				? `, ${quote(key)}: []`
				: `, ${quote(key)}: [\n${items.map((item) => `        ${quote(item)}`).join(',\n')}\n      ]`;
	const row = (name, entry) =>
		`      ${quote(name)}: { "kind": ${quote(entry.kind)}, "in": ${quote(entry.in)}` +
		list('params', entry.params) +
		(entry.properties?.length ? list('properties', entry.properties) : '') +
		(entry.entries ? `, "entries": [${entry.entries.map(quote).join(', ')}]` : '') +
		(entry.extends ? `, "extends": [${entry.extends.map(quote).join(', ')}]` : '') +
		' }';

	const modules = packages
		.map((name) => [name, join(root, 'svelte/packages', name, 'src/lib')])
		.filter(([, lib]) => existsSync(join(lib, 'index.ts')))
		.map(([name, lib]) => {
			const rows = new Map();
			for (const [exported, module, node] of library.module(join(lib, 'index.ts')).resolved()) {
				const entry = describe(module, node, exported);
				entry.in = relative(lib, dirname(module.path));
				rows.set(exported, entry);
				for (const [method, params] of entry.methods ?? []) {
					rows.set(`${exported}.${method}`, { kind: 'function', in: entry.in, params });
				}
			}
			// A component's own props type is the component.
			for (const key of [...rows.keys()]) {
				if (key.endsWith('Props') && rows.get(key.slice(0, -5))?.kind === 'component') rows.delete(key);
			}
			const sorted = [...rows].sort(([a], [b]) => (a < b ? -1 : a > b ? 1 : 0));
			return `    ${quote(name)}: {\n${sorted.map(([key, entry]) => row(key, entry)).join(',\n')}\n    }`;
		});
	return `{\n  "generated": "node svelte/scripts/api-manifest.mjs --write",\n  "modules": {\n${modules.join(',\n')}\n  }\n}\n`;
}

/**
 * Every public name of the packages, for the site's tables:
 * `{ Button: { kind, package, about, params: [{ name, type, default, doc }], entries } }`.
 * A class has the names of its `methods`, and in `methodParams` what each of them takes.
 */
function reference() {
	const library = new Library();
	const found = {};
	for (const name of packages) {
		const lib = join(root, 'svelte/packages', name, 'src/lib');
		if (!existsSync(join(lib, 'index.ts'))) continue;
		for (const [exported, module, node] of library.module(join(lib, 'index.ts')).resolved()) {
			details.clear();
			methodDetails.clear();
			const entry = describe(module, node, exported);
			const about = node && module.comment(module.statement(node));
			found[exported] = {
				kind: entry.kind,
				package: name,
				about: about ?? null,
				params: rowsOf(entry.params ?? (entry.kind === 'interface' ? entry.properties : [])) ?? [],
				entries: entry.entries ?? null,
				methods: (entry.methods ?? []).map(([method]) => method),
				methodParams: Object.fromEntries(methodDetails)
			};
		}
	}
	return found;
}

export { Library, describe, reference, render };

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
	try {
		const expected = render();
		if (undescribed.size) {
			console.error('These parameters of public functions have no description for an editor to show:');
			for (const each of [...undescribed].sort()) console.error(`  ${each}`);
			console.error('\nWrite a `@param name …` line for each, in the comment over the function.');
			process.exit(1);
		}
		if (process.argv.includes('--write')) {
			mkdirSync(dirname(manifest), { recursive: true });
			writeFileSync(manifest, expected);
			console.log(`api-manifest: wrote ${relative(root, manifest)}`);
		} else {
			const actual = existsSync(manifest) ? readFileSync(manifest, 'utf8') : '';
			if (actual !== expected) {
				const before = new Set(actual.split('\n'));
				const after = new Set(expected.split('\n'));
				console.error("design/parity/svelte.json does not match the Svelte library's public API.");
				for (const line of [...after].filter((l) => !before.has(l)).slice(0, 10)) console.error(`  + ${line.trim()}`);
				for (const line of [...before].filter((l) => !after.has(l)).slice(0, 10)) console.error(`  - ${line.trim()}`);
				console.error(
					'\nRun `node svelte/scripts/api-manifest.mjs --write` and read the diff: whatever changed here\n' +
						'has to change in the Compose library too. See docs/building/parity.md.'
				);
				process.exit(1);
			}
			console.log('api-manifest: design/parity/svelte.json is up to date.');
		}
	} catch (error) {
		if (!(error instanceof ManifestError)) throw error;
		console.error(`api-manifest: ${error.message}`);
		process.exit(1);
	}
}
