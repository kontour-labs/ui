<script lang="ts" module>
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { TextFieldProps } from './TextField.svelte';

	/** Not exported: what PasswordField and SecretField are made of. */
	export interface MaskedFieldProps extends TextFieldProps {
		revealIcon: IconSource | null;
		hideIcon: IconSource | null;
		revealLabel: string;
		hideLabel: string;
		/** Hidden by CSS rather than by being a password, so that nothing takes it for one. */
		secret?: boolean;
	}
</script>

<script lang="ts">
	import { hapticPress } from '@kontour-labs/haptics';
	import { onMount, tick } from 'svelte';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import FieldButton from './FieldButton.svelte';
	import TextField from './TextField.svelte';

	const uid = $props.id();
	const feedback = useFeedback();

	let {
		value = $bindable(''),
		revealIcon,
		hideIcon,
		revealLabel,
		hideLabel,
		secret = false,
		disabled = false,
		id = uid,
		style,
		oncopy,
		oncut,
		...rest
	}: MaskedFieldProps = $props();

	let revealed = $state(false);
	const input = () => document.getElementById(id ?? uid) as HTMLInputElement | null;

	async function toggle() {
		feedback.toggle(!revealed);
		const { selectionStart: start, selectionEnd: end } = input()!;
		revealed = !revealed;
		// A change of `type` may move the caret.
		await tick();
		input()?.setSelectionRange(start, end);
	}

	// Sent as plain text, a browser may keep it among the things to suggest.
	onMount(() => {
		const hide = ({ target }: Event) => {
			if (secret || target !== input()?.form) return;
			revealed = false;
			// Now, because the browser reads the form as soon as this returns.
			const it = input();
			if (it) it.type = 'password';
		};
		document.addEventListener('submit', hide);
		return () => document.removeEventListener('submit', hide);
	});

	/** What a browser does for a password: what can't be read can't be copied. */
	const withheld = (event: ClipboardEvent) => {
		if (secret && !revealed) event.preventDefault();
	};
</script>

<TextField
	autocapitalize="none"
	autocorrect="off"
	spellcheck={false}
	{...rest}
	{id}
	bind:value
	{disabled}
	type={secret || revealed ? 'text' : 'password'}
	trailing={revealIcon ? eye : undefined}
	style={`${secret && !revealed ? '--_conceal:disc;' : ''}${style ?? ''}` || undefined}
	oncopy={(event) => {
		withheld(event);
		oncopy?.(event);
	}}
	oncut={(event) => {
		withheld(event);
		oncut?.(event);
	}}
/>

{#snippet eye()}
	{#if revealIcon}
		<FieldButton
			class="k-field-eye"
			icon={hideIcon && !revealed ? hideIcon : revealIcon}
			struck={!hideIcon && !revealed}
			role="checkbox"
			aria-checked={revealed}
			aria-label={revealed ? hideLabel : revealLabel}
			{disabled}
			keepsFocus
			onclick={toggle}
			{@attach hapticPress}
		/>
	{/if}
{/snippet}

<style>
	/* It needs JavaScript, and is no use without. */
	@media (scripting: none) {
		:global(.k-field-eye) {
			visibility: hidden;
		}
	}
</style>
