import { Marked, type Tokens } from 'marked';
import { escapeHtml, highlight } from './highlight.ts';
import type { Block, Library } from './types.ts';

/**
 * GitHub's id for a heading, which is what the pages' own links are written
 * against, and what `docs/checks/check-links.py` checks them by.
 */
export const slug = (heading: string) =>
	heading
		.replace(/`([^`]*)`/g, '$1')
		.replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
		.replace(/[*~]/g, '')
		.trim()
		.toLowerCase()
		.replace(/[^\p{L}\p{N}_\s-]/gu, '')
		.replace(/\s/g, '-');

/** Markdown as the words in it. */
export const plain = (markdown: string) =>
	markdown
		.replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
		.replace(/`([^`]*)`/g, '$1')
		.replace(/\*\*([^*]+)\*\*/g, '$1')
		.replace(/(?<!\w)[*_]([^*_]+)[*_](?!\w)/g, '$1')
		.replace(/\s+/g, ' ')
		.trim();

export class ContentError extends Error {}

export interface MarkdownOptions {
	/** The page, for what is said of a mistake in it. */
	path: string;
	/** Where a link of the page's goes on the site. */
	link: (target: string) => string;
	/** What a piece of code in the prose is in Svelte, where it is different there. */
	inSvelte?: (code: string) => string | undefined;
}

const note = /^<!--\s*(\/?)([\w-]+)(?::([\w-]+))?\s*-->\s*$/;

/**
 * A page's Markdown, as blocks.
 *
 * It is the Markdown GitHub shows, and three comments that it doesn't:
 * `<!--sample:Name-->` over a fence says which compiled sample it is, and what is
 * between `<!--compose-->` and `<!--/compose-->`, or the same for `svelte`, is
 * about that library alone. A `kotlin` fence and a `svelte` one are too, without
 * saying so.
 */
export function readBlocks(markdown: string, { path, link, inSvelte }: MarkdownOptions): Block[] {
	const fail = (what: string): never => {
		throw new ContentError(`docs/content/${path}.md: ${what}`);
	};
	let library: Library | undefined;
	const marked = new Marked({
		gfm: true,
		renderer: {
			link({ href, title, tokens }) {
				const to = link(href);
				const outside = /^https?:/.test(to);
				return `<a href="${escapeHtml(to)}"${title ? ` title="${escapeHtml(title)}"` : ''}${outside ? ' rel="external"' : ''}>${this.parser.parseInline(tokens)}</a>`;
			},
			codespan({ text }) {
				const theirs = library ? undefined : inSvelte?.(text);
				const code = `<code${theirs ? ' class="in-compose"' : ''}>${escapeHtml(text)}</code>`;
				return theirs ? `${code}<code class="in-svelte">${escapeHtml(theirs)}</code>` : code;
			},
			image: ({ href }) => fail(`an image, ${href}, which the site has nowhere to serve from`),
			html: ({ text }) => (note.test(text.trim()) ? '' : fail(`HTML the site doesn't draw: ${text.trim()}`)),
			// A corner of a table with nothing in it isn't the name of a column.
			tablecell({ header, tokens }) {
				const inside = this.parser.parseInline(tokens);
				return header && inside ? `<th scope="col">${inside}</th>` : `<td>${inside}</td>`;
			},
			// One in a list, which stays in it. The rest are blocks of their own.
			code: ({ text, lang }) => `<pre class="code" tabindex="0"><code>${highlight(text, lang ?? '')}</code></pre>`,
		},
	});
	const html = (tokens: Tokens.Generic[]) => marked.parser(tokens as Parameters<typeof marked.parser>[0]).trim();
	const blocks: Block[] = [];
	const ids = new Map<string, number>();
	let sample: string | undefined;

	for (const token of marked.lexer(markdown) as Tokens.Generic[]) {
		if (token.type === 'space') continue;
		if (token.type === 'html') {
			for (const line of token.raw.trim().split('\n')) {
				const said = note.exec(line.trim());
				if (!said) fail(`HTML the site doesn't draw: ${line.trim()}`);
				const [, closing, name, value] = said!;
				if (name === 'sample' && value) sample = value;
				else if (name === 'compose' || name === 'svelte') {
					if (closing ? library !== name : library !== undefined) fail(`\`${line.trim()}\` where ${library ? `\`${library}\` is open` : 'nothing is open'}`);
					library = closing ? undefined : name;
				} else if (name !== 'counts') fail(`a comment the site doesn't know: ${line.trim()}`);
			}
			continue;
		}
		const about = library && { library };
		if (sample && token.type !== 'code') fail(`<!--sample:${sample}--> isn't over a fence`);
		switch (token.type) {
			case 'heading': {
				if (token['depth'] === 1) break;
				const base = slug(token['text']);
				const seen = ids.get(base) ?? 0;
				ids.set(base, seen + 1);
				const inline = marked.parser([{ ...token, type: 'paragraph' }] as never).trim().replace(/^<p>|<\/p>$/g, '');
				blocks.push({ kind: 'heading', level: token['depth'], id: seen ? `${base}-${seen}` : base, html: inline, text: plain(token['text']), ...about });
				break;
			}
			case 'code': {
				const language = (token['lang'] as string | undefined) ?? '';
				const own: Library | undefined = library ?? (language === 'kotlin' ? 'compose' : language === 'svelte' ? 'svelte' : undefined);
				blocks.push({ kind: 'code', language, html: highlight(token['text'], language), ...(sample && { sample }), ...(own && { library: own }) });
				sample = undefined;
				break;
			}
			case 'table':
				blocks.push({ kind: 'table', html: html([token]), ...about });
				break;
			case 'blockquote':
				blocks.push({ kind: 'quote', html: html(token.tokens as Tokens.Generic[]), ...about });
				break;
			default: {
				const last = blocks.at(-1);
				const text = html([token]);
				// Together, so that a page is a few pieces and not hundreds.
				if (last?.kind === 'prose' && last.library === library) last.html += text;
				else blocks.push({ kind: 'prose', html: text, ...about });
			}
		}
	}
	if (library) fail(`<!--${library}--> is never closed`);
	return blocks;
}
