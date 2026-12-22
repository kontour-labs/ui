import type { Component } from 'svelte';
import * as ButtonDemo from './demos/ButtonDemo.svelte';
import * as IconDemo from './demos/IconDemo.svelte';
import * as KontourThemeDemo from './demos/KontourThemeDemo.svelte';
import * as ListItemDemo from './demos/ListItemDemo.svelte';
import * as SpinnerDemo from './demos/SpinnerDemo.svelte';
import * as SurfaceDemo from './demos/SurfaceDemo.svelte';
import * as TextDemo from './demos/TextDemo.svelte';
import * as TextFieldDemo from './demos/TextFieldDemo.svelte';
import type { Knob, KnobValues } from './knobs.ts';

/** A component's page in the catalog: one of it, and the knobs that change it. */
export interface Demo {
	name: string;
	slug: string;
	knobs: readonly Knob[];
	component: Component<{ values: KnobValues }>;
}

interface DemoModule {
	default: Component<{ values: KnobValues }>;
	knobs: readonly Knob[];
}

function demo(name: string, slug: string, module: DemoModule): Demo {
	return { name, slug, knobs: module.knobs, component: module.default };
}

/**
 * Every component the library has. The parity check reads the names, and fails
 * for a component that isn't here.
 */
export const registry: Demo[] = [
	demo('Button', 'button', ButtonDemo),
	demo('Icon', 'icon', IconDemo),
	demo('KontourTheme', 'kontour-theme', KontourThemeDemo),
	demo('ListItem', 'list-item', ListItemDemo),
	demo('Spinner', 'spinner', SpinnerDemo),
	demo('Surface', 'surface', SurfaceDemo),
	demo('Text', 'text', TextDemo),
	demo('TextField', 'text-field', TextFieldDemo),
];
