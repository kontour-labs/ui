import type { Component } from 'svelte';
import type { SpecimenProps } from './specimen.ts';

const modules = import.meta.glob<{ default: Component<SpecimenProps & Record<string, unknown>> }>('./specimens/*/*.svelte', {
	eager: true,
});

const byName = new Map(Object.entries(modules).map(([path, module]) => [path.split('/').at(-1), module]));

export function specimenComponent(draw: string): Component<SpecimenProps & Record<string, unknown>> {
	const module = byName.get(`${draw}Specimen.svelte`);
	if (!module) throw new Error(`There is no specimens/*/${draw}Specimen.svelte`);
	return module.default;
}
