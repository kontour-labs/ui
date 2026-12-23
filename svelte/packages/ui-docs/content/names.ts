import type { Library } from './types.ts';

/** `design/parity/mapping.json`, as far as this reads it. */
export interface Mapping {
	declarations: { compose: string | string[]; svelte: string | string[] | null }[];
}

const list = <T>(value: T | T[]): T[] => (Array.isArray(value) ? value : [value]);

/** A pattern of the mapping's: `*` is any run of characters, and `[A-Z]` one of those. */
const pattern = (written: string) =>
	new RegExp(
		`^${written
			.split(/(\*|\[[^\]]*\])/)
			.map((part) => (part === '*' ? '(.*)' : part.startsWith('[') ? part : part.replace(/[.+?^${}()|\\]/g, '\\$&')))
			.join('')}$`,
	);

/**
 * What a Compose name is called in Svelte: none, one or several, by the same
 * mapping that `docs/checks/check-parity.py` holds the two libraries to. The
 * first rule that matches is the one used, and a name with no rule is the same.
 */
export function svelteNames(compose: string, mapping: Mapping): string[] {
	for (const rule of mapping.declarations) {
		for (const written of list(rule.compose)) {
			const match = pattern(written).exec(compose);
			if (!match) continue;
			if (rule.svelte === null) return [];
			return list(rule.svelte).map((target) => {
				let star = 1;
				// `remember*` to `*`: `rememberFilePicker` is `filePicker`.
				const name = target.replace(/\*/g, () => match[star++] ?? match[1] ?? '');
				return written.startsWith('remember') ? name.charAt(0).toLowerCase() + name.slice(1) : name;
			});
		}
	}
	return [compose];
}

/** A name of the address's or of storage's, if it is one of the libraries. */
export const isLibrary = (value: unknown): value is Library => value === 'compose' || value === 'svelte';
