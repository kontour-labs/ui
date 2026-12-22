import { describe, expect, it } from 'vitest';
import { ContentError, plain, readBlocks, slug } from './markdown.ts';

const read = (markdown: string, inSvelte?: (code: string) => string | undefined) =>
	readBlocks(markdown, { path: 'a/page', link: (target) => `to:${target}`, ...(inSvelte && { inSvelte }) });

describe('headings', () => {
	// What the pages' links to each other are written against: GitHub's.
	it.each([
		['What CI runs, and what it does not', 'what-ci-runs-and-what-it-does-not'],
		['`Theme.shapes` is a scale', 'themeshapes-is-a-scale'],
		['Slots, and the `+` that keeps them short', 'slots-and-the--that-keeps-them-short'],
		['0.5.19 to 0.6.0', '0519-to-060'],
		['A [link](button.md) in one', 'a-link-in-one'],
	])('%s', (heading, id) => expect(slug(heading)).toBe(id));

	it('have an id each when there are two the same', () => {
		const ids = read('# Page\n\n## Same\n\n## Same').map((block) => block.kind === 'heading' && block.id);
		expect(ids).toEqual(['same', 'same-1']);
	});
});

describe('what is about one library', () => {
	it('is a fence in its language, and what is between its comments', () => {
		const blocks = read('Both.\n\n```kotlin\nval a = 1\n```\n\n```svelte\n<p>\n```\n\n<!--svelte-->\nIn Svelte.\n<!--/svelte-->\n\n<!--compose-->\n## Compose\n<!--/compose-->\n\nBoth.');
		expect(blocks.map(({ kind, library }) => [kind, library])).toEqual([
			['prose', undefined],
			['code', 'compose'],
			['code', 'svelte'],
			['prose', 'svelte'],
			['heading', 'compose'],
			['prose', undefined],
		]);
	});

	it('is told what a choice is called there', () => {
		const inSvelte = (code: string) => (code === 'Primary' ? 'primary' : undefined);
		const [both, theirs] = read('`Primary` it is.\n\n<!--compose-->\n`Primary`\n<!--/compose-->', inSvelte);
		expect(both).toMatchObject({ html: '<p><code class="in-compose">Primary</code><code class="in-svelte">primary</code> it is.</p>' });
		expect(theirs).toMatchObject({ html: '<p><code>Primary</code></p>' });
	});
});

describe('a mistake in a page', () => {
	// Each of these would otherwise be drawn as something else, or as nothing.
	it.each([
		['a part never closed', '<!--svelte-->\nIn Svelte.'],
		['a part closed that was not open', '<!--/svelte-->'],
		['one part in another', '<!--svelte-->\n<!--compose-->\nx\n<!--/compose-->\n<!--/svelte-->'],
		['a comment nothing knows', '<!--sveltte-->'],
		['a sample with no fence', '<!--sample:Button-->\n\nWords.'],
		['HTML', '<div>hello</div>'],
		['a picture', '![a](b.png)'],
	])('%s', (_, markdown) => expect(() => read(markdown)).toThrow(ContentError));

	it('names the page', () => expect(() => read('<!--x-->')).toThrow('docs/content/a/page.md'));
});

it('writes a link where the site has it, and escapes code', () => {
	const [block] = read('[Button](button.md) takes `<b>`.');
	expect(block).toMatchObject({ html: '<p><a href="to:button.md">Button</a> takes <code>&lt;b&gt;</code>.</p>' });
	expect(plain('**A** [b](c) `d`')).toBe('A b d');
});
