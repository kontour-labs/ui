<script lang="ts" module>
	import type { HTMLButtonAttributes } from 'svelte/elements';

	/** What a `DateField`, a `TimeField` and a `DateTimeField` take, but for their value. */
	export interface PickerFieldBaseProps extends Omit<HTMLButtonAttributes, 'children' | 'value' | 'type' | 'disabled' | 'name'> {
		/** Nothing opens from it, and a form leaves it out. */
		disabled?: boolean;
		/** Over the field, and what a screen reader calls it. One without a label needs an `aria-label`. */
		label?: string;
		/** A line under the field: what the value is for, or what it has to be. */
		supporting?: string;
		/** What is wrong with it, in place of `supporting`. */
		errorMessage?: string;
		/** The name a form sends the value under. */
		name?: string;
	}

	/** Not exported from the library: the field itself. */
	export interface PickerFieldProps extends PickerFieldBaseProps {
		/** What is chosen, in words. `undefined` for nothing yet, when the `placeholder` is shown. */
		text: string | undefined;
		placeholder?: string;
		/**
		 * Shorter ways of writing `text`, longest first, for when it doesn't fit: the
		 * first that does is drawn. A screen reader hears `text` whole either way.
		 */
		shorter?: readonly string[];
		/** What a form is sent, a value for each. */
		sends?: readonly string[];
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { styles } from '../../theme/css.ts';
	import FieldScaffold from '../text/FieldScaffold.svelte';

	const uid = $props.id();

	let {
		text,
		placeholder = '',
		shorter = [],
		sends = [],
		disabled = false,
		label,
		supporting,
		errorMessage,
		name,
		form,
		id = uid,
		class: className,
		style,
		'aria-describedby': describedBy,
		'aria-label': ariaLabel,
		...rest
	}: PickerFieldProps = $props();

	const shown = $derived(text ?? placeholder);
	const ways = $derived(text === undefined || shorter.length === 0 ? [] : [text, ...shorter]);
	/** Which way of writing it fits. The longest until it has been measured, cut short if it must be. */
	let fits = $state(0);
	const drawn = $derived(ways[Math.min(fits, ways.length - 1)] ?? shown);

	const measured: Attachment<HTMLElement> = (box) => {
		const measure = () => {
			const at = [...box.children].findIndex((way) => (way as HTMLElement).offsetWidth <= box.clientWidth);
			fits = at < 0 ? box.children.length - 1 : at;
		};
		// The words' own widths too, which a font that arrives late changes.
		const observer = new ResizeObserver(measure);
		observer.observe(box);
		for (const way of box.children) observer.observe(way);
		return () => observer.disconnect();
	};

	const described = $derived([describedBy, (errorMessage ?? supporting) && `${uid}-message`].filter(Boolean).join(' ') || undefined);
</script>

<!--
A chosen value shown as a field that opens its picker. `DateField`, `TimeField` and
`DateTimeField` are this in their own words.
-->
<FieldScaffold
	control={id ?? uid}
	messageId="{uid}-message"
	{label}
	{supporting}
	{errorMessage}
	{disabled}
	variant="filled"
	metrics={{ minHeight: 0 }}
	class={className}
	style={styles(
		{
			// Quieter than a field that is typed in: the edge alone says that something is wrong.
			'--_edge-width': 'var(--k-sizing-border-width)',
			'--_border-disabled': 'var(--_border)',
			'--_label-now': disabled ? undefined : 'var(--_label)',
		},
		style,
	)}
>
	<!-- Its name is the label and then the value, or a screen reader would hear the one without the other. -->
	{#if label || ariaLabel}<span id="{uid}-name" hidden>{ariaLabel ?? label}</span>{/if}
	<button
		{...rest}
		id={id ?? uid}
		type="button"
		class="trigger k-type-body-large"
		{disabled}
		aria-haspopup={rest['aria-haspopup'] ?? 'dialog'}
		aria-labelledby={rest['aria-labelledby'] ?? (label || ariaLabel ? `${uid}-name ${uid}-value` : `${uid}-value`)}
		aria-describedby={described}
	>
		<span class="said" id="{uid}-value">{shown}</span>
		<span class={['words', { empty: text === undefined, line: ways.length }]} aria-hidden="true">{drawn}</span>
		{#if ways.length}
			{#key ways.join('\n')}
				<span class="ways" aria-hidden="true" {@attach measured}>
					{#each ways as way, index (index)}<span>{way}</span>{/each}
				</span>
			{/key}
		{/if}
	</button>
	{#if name}
		{#each sends as value (value)}<input type="hidden" {name} {value} {form} {disabled} />{/each}
	{/if}
</FieldScaffold>

<style>
	.trigger {
		flex: 1;
		align-self: stretch;
		display: flex;
		align-items: center;
		min-width: 0;
		margin: 0;
		padding: var(--_vertical-padding) 0;
		border: 0;
		border-radius: inherit;
		corner-shape: inherit;
		outline: 0;
		background: none;
		color: inherit;
		text-align: start;
		cursor: pointer;
		touch-action: manipulation;
		-webkit-tap-highlight-color: transparent;
	}
	/* The whole field is the button. */
	.trigger::after {
		content: '';
		position: absolute;
		inset: 0;
		border-radius: inherit;
		corner-shape: inherit;
		transition: background-color var(--k-motion-tween-fast);
	}
	.trigger:focus-visible::after {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	.trigger:disabled {
		cursor: default;
	}
	@media (hover: hover) {
		.trigger:enabled:hover::after {
			background-color: var(--k-colour-overlay-hover);
		}
	}
	.trigger:enabled:active::after {
		background-color: var(--k-colour-overlay-pressed);
	}

	.words {
		flex: 1;
		min-width: 0;
		overflow-wrap: break-word;
		text-box: var(--k-text-box, trim-both text);
	}
	.line {
		overflow: hidden;
		/* It fits itself to the field, and isn't to hold a grid open at its longest. */
		contain: inline-size;
		padding-block: 4px;
		margin-block: -4px;
		text-overflow: ellipsis;
		white-space: nowrap;
	}
	.empty {
		color: var(--_hint);
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
	/* As wide as the words may be, and only there to be measured against. */
	.ways {
		position: absolute;
		inset-inline: var(--_padding);
		height: 0;
		overflow: hidden;
		visibility: hidden;
		white-space: nowrap;
	}
	.ways > span {
		position: absolute;
	}
</style>
