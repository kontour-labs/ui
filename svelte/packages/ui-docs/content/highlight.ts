/**
 * Code, coloured with the theme's four colours. At build time, so that what a
 * reader downloads is the coloured code and not a program for colouring it.
 *
 * It is decoration: the code reads the same in one colour, so a language that
 * isn't here is left alone, and a rare thing coloured wrongly costs nothing.
 */
export const escapeHtml = (text: string) => text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

type Rule = [kind: 'keyword' | 'literal' | 'comment' | 'inserted' | 'deleted' | 'nested', pattern: string];

const words = (list: string) => `\\b(?:${list.trim().split(/\s+/).join('|')})\\b`;
const strings = `"(?:\\\\.|[^"\\\\\\n])*"|'(?:\\\\.|[^'\\\\\\n])*'`;
const comments = '\\/\\/[^\\n]*|\\/\\*[\\s\\S]*?\\*\\/';

const kotlin: Rule[] = [
	['comment', comments],
	['literal', `"""[\\s\\S]*?"""|${strings}|\\b\\d[\\d_]*(?:\\.\\d+)?[fLu]?\\b`],
	['keyword', `${words('as break by class companion const constructor continue data do else enum false for fun if import in inline interface internal is lateinit null object open operator out override package private protected public return sealed super suspend this throw true try typealias val var vararg when while')}|@\\w+`],
];
const script: Rule[] = [
	['comment', comments],
	['literal', `\`(?:\\\\.|[^\`\\\\])*\`|${strings}|\\b\\d[\\d_]*(?:\\.\\d+)?\\b`],
	['keyword', `${words('as async await break case catch class const continue default do else export extends false finally for from function if import in instanceof interface let new null of return satisfies static super switch this throw true try type typeof undefined var void while')}|\\$(?:state|derived|effect|props|bindable|inspect|host)\\b`],
];
const css: Rule[] = [
	['comment', '\\/\\*[\\s\\S]*?\\*\\/'],
	['literal', `${strings}|#[\\da-fA-F]{3,8}\\b|\\b\\d*\\.?\\d+(?:px|rem|em|%|ms|s|deg|vw|vh|cqw|fr)?\\b`],
	['keyword', '@[\\w-]+|--[\\w-]+|[\\w-]+(?=\\s*:\\s)'],
];
const shell: Rule[] = [
	['comment', '(?<=^|\\s)#[^\\n]*'],
	['literal', strings],
	['keyword', '(?<=^|\\n)\\s*[\\w./-]+'],
];
const toml: Rule[] = [
	['comment', '#[^\\n]*'],
	['literal', `${strings}|${words('true false')}`],
	['keyword', '\\[[^\\]\\n]*\\]|[\\w-]+(?=\\s*=)'],
];
const diff: Rule[] = [
	['deleted', '(?<=^|\\n)-[^\\n]*'],
	['inserted', '(?<=^|\\n)\\+[^\\n]*'],
];

function paint(code: string, rules: Rule[], nested: (text: string) => string = escapeHtml): string {
	const all = new RegExp(rules.map(([, pattern]) => `(${pattern})`).join('|'), 'g');
	let [html, at] = ['', 0];
	for (const match of code.matchAll(all)) {
		const index = match.slice(1).findIndex((group) => group !== undefined);
		const kind = rules[index]![0];
		html += nested(code.slice(at, match.index));
		html += `<span class="${kind}">${escapeHtml(match[0])}</span>`;
		at = match.index + match[0].length;
	}
	return html + nested(code.slice(at));
}

/** Markup: names of elements and attributes, quoted values, and script wherever there are braces. */
function markup(code: string): string {
	const part = /(<!--[\s\S]*?-->)|(<(script|style)\b[^>]*>)([\s\S]*?)(<\/\3>)|(<\/?[\w.:-]+)|(\/?>)|(\{(?:[^{}]|\{(?:[^{}]|\{[^{}]*\})*\})*\})|([\w:@-]+)(?==["{])|("[^"]*")/g;
	let [html, at] = ['', 0];
	const span = (kind: string, text: string) => `<span class="${kind}">${escapeHtml(text)}</span>`;
	for (const match of code.matchAll(part)) {
		const [whole, comment, open, element, inside, close, tag, end, braces, attribute, value] = match;
		html += escapeHtml(code.slice(at, match.index));
		if (comment) html += span('comment', comment);
		else if (open) html += markup(open) + paint(inside ?? '', element === 'style' ? css : script) + span('keyword', close ?? '');
		else if (tag || end) html += span('keyword', tag ?? end ?? '');
		else if (braces) {
			const block = /^\{([#/:@]\w*(?:\s+if)?)/.exec(braces);
			html += block ? `{${span('keyword', block[1]!)}${paint(braces.slice(block[0].length), script)}` : paint(braces, script);
		} else if (attribute) html += escapeHtml(attribute);
		else if (value) html += span('literal', value);
		at = match.index + whole.length;
	}
	return html + escapeHtml(code.slice(at));
}

const languages: Record<string, (code: string) => string> = {
	kotlin: (code) => paint(code, kotlin),
	svelte: markup,
	html: markup,
	ts: (code) => paint(code, script),
	js: (code) => paint(code, script),
	css: (code) => paint(code, css),
	sh: (code) => paint(code, shell),
	toml: (code) => paint(code, toml),
	diff: (code) => paint(code, diff),
};

export const highlight = (code: string, language: string): string => (languages[language] ?? escapeHtml)(code);
