import { expect, it } from 'vitest';
import mapping from '../../../../design/parity/mapping.json' with { type: 'json' };
import { svelteNames, type Mapping } from './names.ts';

const names = (compose: string) => svelteNames(compose, mapping as Mapping);

it('is the same name where nothing says otherwise', () => expect(names('Button')).toEqual(['Button']));
it('takes a rule with a star in it', () => {
	const rules: Mapping = { declarations: [{ compose: 'remember*State', svelte: '*State' }, { compose: 'Gone', svelte: null }] };
	expect(svelteNames('rememberSheetState', rules)).toEqual(['sheetState']);
	expect(svelteNames('Gone', rules)).toEqual([]);
});
