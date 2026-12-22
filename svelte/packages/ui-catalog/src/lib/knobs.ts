/** Something about a demo that the reader can change. */
export type Knob =
	| { kind: 'choice'; label: string; options: readonly string[]; initial: string }
	| { kind: 'flag'; label: string; initial: boolean };

export type KnobValues = Record<string, string | boolean>;

export const choice = (label: string, options: readonly string[], initial = options[0] ?? ''): Knob => ({
	kind: 'choice',
	label,
	options,
	initial,
});

export const flag = (label: string, initial = false): Knob => ({ kind: 'flag', label, initial });

export const initialValues = (knobs: readonly Knob[]): KnobValues =>
	Object.fromEntries(knobs.map((knob) => [knob.label, knob.initial]));
