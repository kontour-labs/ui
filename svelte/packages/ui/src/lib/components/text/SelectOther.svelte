<!-- The box that "Other" opens, inside the select's own outline. -->
<script lang="ts">
	import { useTheme } from '../../theme/context.svelte.ts';
	import TextField from './TextField.svelte';
	import type { TextFieldMetrics, TextFieldVariant } from './text-field.ts';

	interface Props {
		id: string;
		/** What is written in it, or `null` while it is closed. */
		text: string | null;
		onchange: (text: string) => void;
		label: string | undefined;
		otherLabel: string;
		placeholder: string;
		disabled: boolean;
		variant: TextFieldVariant;
		metrics: Partial<TextFieldMetrics> | undefined;
		name: string | undefined;
		required: boolean;
	}
	let { id, text, onchange, label, otherLabel, placeholder, disabled, variant, metrics, name, required }: Props = $props();

	const theme = useTheme();
	const open = $derived(text !== null);
	// What was in it, for as long as it takes to close.
	let last = $state('');
	$effect.pre(() => {
		if (text !== null) last = text;
	});
</script>

<div class="fold" data-open={open ? '' : undefined}>
	<div class="held">
		<TextField
			{id}
			value={text ?? last}
			onValueChange={(now) => open && onchange(now)}
			variant="filled"
			shape="max(0px, calc(var(--k-shape-field) - var(--k-spacing-xs) * var(--k-corner-scale)))"
			colours={variant === 'filled' ? { container: 'background' } : undefined}
			{metrics}
			{placeholder}
			{disabled}
			name={open ? name : undefined}
			required={open && required}
			enterkeyhint="done"
			aria-label={theme.formats.list([label, otherLabel].filter((each) => each !== undefined), 'unit')}
		/>
	</div>
</div>

<style>
	.fold {
		display: grid;
		grid-template-rows: 0fr;
		visibility: hidden;
		opacity: 0;
		transition:
			visibility calc(var(--k-motion-duration-fast) * var(--k-motion-amount)),
			grid-template-rows calc(var(--k-motion-duration-fast) * var(--k-motion-amount)) var(--k-motion-easing-standard),
			opacity var(--k-motion-tween-fast);
	}
	.fold[data-open] {
		grid-template-rows: 1fr;
		visibility: visible;
		opacity: 1;
	}
	.held {
		min-height: 0;
		overflow: hidden;
		padding-inline: var(--k-spacing-xs);
	}
	.held > :global(.field) {
		margin-block-end: var(--k-spacing-xs);
	}
</style>
