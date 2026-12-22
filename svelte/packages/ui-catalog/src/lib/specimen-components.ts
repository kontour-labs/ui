import type { Component } from 'svelte';
import type { SpecimenProps } from './specimens.ts';

const modules = import.meta.glob<{ default: Component<SpecimenProps & Record<string, unknown>> }>('./specimens/*.svelte', {
	eager: true,
});

export function specimenComponent(draw: string): Component<SpecimenProps & Record<string, unknown>> {
	const module = modules[`./specimens/${draw}Specimen.svelte`];
	if (!module) throw new Error(`There is no specimens/${draw}Specimen.svelte`);
	return module.default;
}
