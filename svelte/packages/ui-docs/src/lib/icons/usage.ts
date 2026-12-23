import type { Library } from '#content/types.ts';
import type { IconStyle } from './icon-index.ts';

/** Each part of a name with a capital, so `a-b-2` is `AB2` and `auth-2fa` is `Auth2fa`. */
const pascal = (name: string) => name.replace(/(?:^|-)(.)/g, (_, first: string) => first.toUpperCase());

/** The Kotlin property, by the rule `kontour-labs/tabler` names them with. */
export const kotlinName = pascal;

/** What `@tabler/icons-svelte-runes` exports it as. */
export const svelteName = (name: string, style: IconStyle) => `Icon${pascal(name)}${style === 'filled' ? 'Filled' : ''}`;

/** A line to copy, and what it is called for the button that copies it. */
export interface UsageLine {
	readonly what: string;
	readonly code: string;
}

/** What to write to use an icon: the use of it, and the import that needs. */
export function usage(library: Library, name: string, style: IconStyle): UsageLine[] {
	if (library === 'svelte') {
		const icon = svelteName(name, style);
		return [
			{ what: `${style} icon`, code: `<Icon icon={${icon}} />` },
			{ what: `${style} import`, code: `import { ${icon} } from '@tabler/icons-svelte-runes';` },
		];
	}
	const property = kotlinName(name);
	return [
		{ what: `${style} property`, code: `Tabler.${style === 'filled' ? 'Filled' : 'Outline'}.${property}` },
		{ what: `${style} import`, code: `import io.kontour.icons.tabler.${style}.${property}` },
	];
}
