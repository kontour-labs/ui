import type { Component } from 'svelte';
import type { Knob, KnobValues } from './knobs.ts';

/** A component's page in the catalog: one of it, and the knobs that change it. */
export interface Demo {
	name: string;
	slug: string;
	/** The folder it is in, which is the library's. */
	area: string;
	knobs: readonly Knob[];
	component: Component<{ values: KnobValues }>;
}

interface DemoModule {
	default: Component<{ values: KnobValues }>;
	knobs: readonly Knob[];
}

const modules = import.meta.glob<DemoModule>('./demos/*/*Demo.svelte', { eager: true });

/**
 * Every component the library has, from the names of the files in `demos/`:
 * `demos/action/ButtonDemo.svelte` is `Button`. The parity check reads the same
 * names, and fails for a component that isn't here. A demo that shows several
 * says which others with `export const also = ['VerticalDivider']`.
 */
export const registry: Demo[] = Object.entries(modules)
	.map(([path, module]) => {
		const [, area = '', name = ''] = /demos\/(\w+)\/(\w+)Demo\.svelte$/.exec(path) ?? [];
		const slug = name.replace(/(?<=[a-z])(?=[A-Z])/g, '-').toLowerCase();
		return { name, slug, area, knobs: module.knobs, component: module.default };
	})
	.sort((a, b) => a.name.localeCompare(b.name));
