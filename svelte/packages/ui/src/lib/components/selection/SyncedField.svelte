<script lang="ts" generics="T">
	import { untrack } from 'svelte';
	import TextField from '../text/TextField.svelte';

	interface Props {
		/** How the value is written when it is somebody else who writes it. */
		canonical: string;
		/** `undefined` for what isn't a value yet. */
		parse: (text: string) => T | undefined;
		onparsed: (value: T) => void;
		label: string;
		/** Its whole name, where `label` is one letter of it. */
		description?: string;
		inputmode: 'text' | 'numeric';
		disabled: boolean;
	}
	let { canonical, parse, onparsed, label, description, inputmode, disabled }: Props = $props();

	let text = $state(untrack(() => canonical));
	// What is typed is left alone while it means what the picker has: `#1e88e5`
	// isn't put into capitals under the reader's hands, nor `07` made `7`.
	$effect.pre(() => {
		const said = canonical;
		untrack(() => {
			if (parse(text) !== parse(said)) text = said;
		});
	});
</script>

<TextField
	bind:value={text}
	onValueChange={(typed) => {
		const value = parse(typed);
		if (value !== undefined) onparsed(value);
	}}
	{label}
	aria-label={description}
	{inputmode}
	{disabled}
	autocomplete="off"
	spellcheck={false}
	variant="filled"
	metrics={{ minHeight: 'var(--k-sizing-control-height-medium)', verticalPadding: 'var(--k-spacing-xxs)', gap: 'var(--k-spacing-xxs)' }}
/>
