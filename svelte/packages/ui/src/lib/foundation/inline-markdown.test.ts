import { expect, test } from 'vitest';
import fixture from '../../../../../../design/fixtures/inline-markdown.json' with { type: 'json' };
import { parseInlineMarkdown, type InlineSpan } from './inline-markdown.ts';

/** As the fixture writes a piece. */
const written = (span: InlineSpan): unknown => {
	if (span.kind === 'plain') return span.text;
	if (span.kind === 'code') return { code: span.text };
	const children = span.children.map(written);
	return span.kind === 'link' ? { link: span.url, label: children } : { [span.kind]: children };
};

test.each(fixture.cases)('$source', ({ source, pieces }) => {
	expect(parseInlineMarkdown(source).map(written)).toEqual(pieces);
});
