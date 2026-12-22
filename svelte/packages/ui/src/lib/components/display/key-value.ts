import { getContext, setContext } from 'svelte';

const key = Symbol('kontour-key-value');

/** What a list tells its rows: whether it is a compact one. */
export function provideKeyValueList(list: { readonly compact: boolean }): void {
	setContext(key, list);
}

export function useKeyValueList(): { readonly compact: boolean } {
	const list = getContext<{ readonly compact: boolean } | undefined>(key);
	if (!list) throw new Error('A KeyValueItem goes in a KeyValueList, which keeps its values in one column.');
	return list;
}
