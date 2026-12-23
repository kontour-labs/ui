import type { Component } from 'svelte';
import type { Knob, KnobValues } from '../../../../ui-catalog/src/lib/knobs.ts';

interface DemoModule {
	default: Component<{ values: KnobValues }>;
	knobs: readonly Knob[];
}

export interface Demo {
	name: string;
	knobs: readonly Knob[];
	component: Component<{ values: KnobValues }>;
}

/** The catalog's, each of them a file of its own to a reader who opens its page. */
const modules = import.meta.glob<DemoModule>('../../../../ui-catalog/src/lib/demos/*/*Demo.svelte');
const byName = new Map(Object.entries(modules).map(([path, load]) => [/(\w+)Demo\.svelte$/.exec(path)![1]!, load]));

export const loadDemos = (names: readonly string[]): Promise<Demo[]> =>
	Promise.all(
		names.map(async (name) => {
			const { default: component, knobs } = await byName.get(name)!();
			return { name, knobs, component };
		}),
	);
