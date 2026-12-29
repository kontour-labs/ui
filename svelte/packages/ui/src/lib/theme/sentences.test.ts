import { expect, test } from 'vitest';
import fixture from '../../../../../../design/fixtures/sentences.json' with { type: 'json' };
import { englishStrings } from './generated/strings.ts';
import { joinSentences } from './sentences.ts';

test.each(fixture.cases)('$said', ({ parts, separator, said }) => {
	expect(joinSentences(parts, separator)).toBe(said);
	if (separator === '. ') expect(englishStrings.sentences(parts)).toBe(said);
});
