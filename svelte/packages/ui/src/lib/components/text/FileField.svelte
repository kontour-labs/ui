<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { TextFieldColours, TextFieldMetrics } from './text-field.ts';
	import { FileTypes, PickedFile } from '../../files/picked-file.ts';

	/** `class` and `style` go on the whole field, and everything else that isn't named here on its `<input type="file">`. */
	export interface FileFieldProps
		extends Omit<
			HTMLInputAttributes,
			'children' | 'value' | 'files' | 'type' | 'accept' | 'multiple' | 'size' | 'disabled' | 'readonly' | 'placeholder'
		> {
		/** What has been chosen. Bind it, or give it and listen to `onFilesChange`. */
		files?: readonly PickedFile[];
		/** Called with the new list whenever the reader adds a file or takes one away. */
		onFilesChange?: (files: readonly PickedFile[]) => void;
		/** No file can be added or taken away, and a form leaves it out. */
		disabled?: boolean;
		/** What the field is for, over it. A string, because it is also the field's name. */
		label?: string;
		/** What it says while it is empty. "Choose a file", where it is left out. */
		placeholder?: string;
		/** Help, under the field. */
		supporting?: string;
		/** What is wrong, in place of `supporting`. Giving one is what makes the field an error. */
		errorMessage?: string;
		/** A glyph before the text. */
		leadingIcon?: IconSource;
		/** The glyph of the button that opens the file chooser. */
		attachIcon?: IconSource;
		/** The glyph of the button that takes a file away. */
		removeIcon?: IconSource;
		/** What it takes, whether chosen or dropped. */
		types?: FileTypes;
		/** Whether it takes several. Each pick then adds to what is there. */
		multiple?: boolean;
		/** Writes a file's size. "2.4 MB", in the reader's own words, where it is left out. */
		sizeLabel?: (bytes: number) => string;
		/** Whether files can be dropped on it as well. */
		acceptsDrops?: boolean;
		/** The field's colours. Any left out is the variant's. */
		colours?: Partial<TextFieldColours>;
		/** The field's measurements. Any left out is the theme's. */
		metrics?: Partial<TextFieldMetrics>;
	}
</script>

<script lang="ts">
	import { onMount, tick } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { DropTargetState, dropTarget } from '../../dragdrop/drop-target.svelte.ts';
	import { ExternalDrops } from '../../dragdrop/external-drops.ts';
	import { providedFileChooser } from '../../files/file-picker.ts';
	import Icon from '../../foundation/Icon.svelte';
	import { press } from '../../interaction/press.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import FieldButton from './FieldButton.svelte';
	import FieldScaffold from './FieldScaffold.svelte';
	import { fileSizeLabel } from './file-size.ts';

	const uid = $props.id();
	const theme = useTheme();
	const provided = providedFileChooser();

	let {
		files = $bindable([]),
		onFilesChange,
		disabled = false,
		label,
		placeholder,
		supporting,
		errorMessage,
		leadingIcon,
		attachIcon = theme.icons.attach,
		removeIcon = theme.icons.close,
		types = FileTypes.any,
		multiple = false,
		sizeLabel = (bytes) => fileSizeLabel(bytes, theme.strings, theme.formats),
		acceptsDrops = true,
		colours,
		metrics,
		id = uid,
		class: className,
		style,
		onclick,
		onchange,
		'aria-describedby': describedBy,
		...rest
	}: FileFieldProps = $props();

	const words = $derived(placeholder ?? (multiple ? theme.strings.chooseFiles : theme.strings.chooseFile));
	const single = $derived(!multiple && files.length === 1 ? files[0] : undefined);
	/** Files the input can't be given, which it would otherwise say it doesn't have. */
	const apart = $derived(files.some((it) => !it.file));

	const drops = new DropTargetState('', { external: () => ExternalDrops.files(take, { types }) });

	let picker = $state<HTMLInputElement>();
	let chips = $state<HTMLElement>();

	function change(next: readonly PickedFile[]) {
		files = next;
		onFilesChange?.(next);
	}

	/** A pick and a drop are taken the same way, and one of nothing changes nothing. */
	function take(picked: readonly PickedFile[]) {
		const taken = picked.filter((it) => types.accepts(it));
		if (taken.length === 0) return;
		const held = (it: PickedFile) => files.some((other) => other.name === it.name && other.size === it.size);
		change(multiple ? [...files, ...taken.filter((it) => !held(it))] : taken.slice(0, 1));
	}

	/** Leaves the focus on what is now where the button was, and not nowhere. */
	async function remove(file: PickedFile) {
		const at = files.indexOf(file);
		change(files.filter((it) => it !== file));
		await tick();
		const left = chips?.querySelectorAll('button');
		(left?.[Math.min(at, left.length - 1)] ?? picker)?.focus();
	}

	// The input holds what the field does, so that a form sends it and `required`
	// knows of it.
	function hold() {
		if (!picker) return;
		const held = new DataTransfer();
		for (const { file } of files) if (file) held.items.add(file);
		const now = [...(picker.files ?? [])];
		if (now.length !== held.files.length || now.some((it, at) => it !== held.files[at])) picker.files = held.files;
	}

	onMount(() => {
		// Chosen before the page's JavaScript arrived.
		if (picker?.files?.length && files.length === 0) take([...picker.files].map((it) => new PickedFile(it)));
		const reset = ({ target }: Event) => {
			if (target === picker?.form && files.length) change([]);
		};
		document.addEventListener('reset', reset);
		return () => document.removeEventListener('reset', reset);
	});
	$effect(hold);

	/** Fades the row at an edge it goes on past, by as much as there is past it. */
	const fades: Attachment<HTMLElement> = (row) => {
		const measure = () => {
			const over = row.scrollWidth - row.clientWidth;
			const start = Math.abs(row.scrollLeft);
			const length = Number.parseFloat(getComputedStyle(row).scrollPaddingInlineStart) || 1;
			const [left, right] = getComputedStyle(row).direction === 'rtl' ? [over - start, start] : [start, over - start];
			row.style.setProperty('--_left', `${Math.min(1, Math.max(0, left / length))}`);
			row.style.setProperty('--_right', `${Math.min(1, Math.max(0, right / length))}`);
		};
		const resized = new ResizeObserver(measure);
		resized.observe(row);
		for (const chip of row.children) resized.observe(chip);
		const changed = new MutationObserver(() => {
			for (const chip of row.children) resized.observe(chip);
			measure();
		});
		changed.observe(row, { childList: true });
		row.addEventListener('scroll', measure, { passive: true });
		return () => {
			resized.disconnect();
			changed.disconnect();
			row.removeEventListener('scroll', measure);
		};
	};
</script>

<!--
@component
Somewhere to put a file, or several: pressed for the browser's picker, or dropped
on. In a form it sends what it holds under its `name`, as any file input does.

```svelte
<FileField bind:files name="photos" label="Photos" types={FileTypes.of('image/*')} multiple />
```
-->
<FieldScaffold
	control={id ?? uid}
	messageId="{uid}-message"
	{label}
	{supporting}
	{errorMessage}
	{disabled}
	lit={drops.isOver}
	{leadingIcon}
	{trailing}
	{colours}
	{metrics}
	class={className}
	{style}
	{@attach dropTarget(drops, { disabled: disabled || !acceptsDrops })}
>
	<input
		aria-label={label ? undefined : words}
		{...rest}
		bind:this={picker}
		type="file"
		{id}
		{disabled}
		{multiple}
		accept={types.patterns.join() || undefined}
		class="picker k-field-picker"
		aria-invalid={errorMessage ? true : undefined}
		aria-describedby={[describedBy, apart && `${uid}-held`, (errorMessage ?? supporting) && `${uid}-message`].filter(Boolean).join(' ') ||
			undefined}
		onclick={(event) => {
			onclick?.(event);
			const chooser = provided?.();
			if (!chooser || event.defaultPrevented) return;
			event.preventDefault();
			chooser.choose(types, multiple, take);
		}}
		onchange={(event) => {
			take([...(event.currentTarget.files ?? [])].map((it) => new PickedFile(it)));
			hold();
			onchange?.(event);
		}}
		ondragover={(event) => {
			// Or the browser would put the file in the input itself.
			if (!acceptsDrops) event.preventDefault();
		}}
		ondrop={(event) => {
			if (!acceptsDrops) event.preventDefault();
		}}
	/>
	<span class="wash"></span>
	{#if apart}<span id="{uid}-held" hidden>{theme.formats.list(files.map((it) => it.name))}</span>{/if}
	{#if files.length === 0}
		<span class="words k-type-body-medium" aria-hidden="true">
			{#if drops.isOver}{multiple ? theme.strings.dropFilesHere : theme.strings.dropFileHere}{:else}{words}{/if}
		</span>
	{:else}
		<!-- A press between the buttons is one on the field, which the input under this has the keys for. -->
		<!-- svelte-ignore a11y_click_events_have_key_events, a11y_no_static_element_interactions -->
		<div
			class="chips"
			bind:this={chips}
			onclick={(event) => {
				if (!(event.target as Element).closest('button')) picker?.click();
			}}
			{@attach fades}
		>
			{#each files as file (file)}
				<span class="chip k-type-label-medium">
					<span class="name">{file.name}</span>
					{#if file.size !== null}<span class="size">{sizeLabel(file.size)}</span>{/if}
					{#if !single}
						<button
							type="button"
							class="remove k-press k-focus-ring"
							aria-label={theme.strings.removeFile(file.name)}
							{disabled}
							onclick={() => remove(file)}
							{@attach press}
						>
							<Icon icon={removeIcon} size="var(--k-sizing-icon-small)" />
						</button>
					{/if}
				</span>
			{/each}
		</div>
	{/if}
</FieldScaffold>

{#snippet trailing()}
	<span class={['end', { clears: single }]}>
		{#if single}
			<FieldButton icon={removeIcon} aria-label={theme.strings.removeFile(single.name)} {disabled} onclick={() => remove(single)} />
		{:else}
			<Icon icon={attachIcon} />
		{/if}
	</span>
{/snippet}

<style>
	/*
	 * The input itself, over the whole of the field and not to be seen, so that a
	 * press anywhere in it is one on the browser's own control.
	 */
	.picker {
		position: absolute;
		inset: 0;
		box-sizing: border-box;
		width: 100%;
		height: 100%;
		margin: 0;
		opacity: 0;
		cursor: pointer;
	}
	.picker::file-selector-button {
		cursor: inherit;
	}
	.picker:disabled {
		cursor: default;
	}

	.wash {
		position: absolute;
		inset: 0;
		border-radius: inherit;
		pointer-events: none;
		transition: background-color var(--k-motion-tween-fast);
	}
	@media (hover: hover) {
		:global(.frame:hover) > .picker:enabled ~ .wash {
			background-color: var(--k-colour-overlay-hover);
		}
	}
	:global(.frame) > .picker:enabled:active ~ .wash {
		background-color: var(--k-colour-overlay-pressed);
	}

	.words {
		flex: 1;
		min-width: 0;
		overflow: hidden;
		/* Room for what a cut line would lose of its letters. */
		padding-block: 4px;
		color: var(--_hint);
		white-space: nowrap;
		pointer-events: none;
		text-box: var(--k-text-box, trim-both text);
	}

	/*
	 * One row, however many: the field stays a field's height. A chip is taller
	 * than a line of text, and has the rest out of the field's own padding.
	 */
	.chips {
		--_chip: 34px;
		position: relative;
		flex: 1;
		display: flex;
		gap: var(--k-spacing-xs);
		min-width: 0;
		margin-block: min(0px, calc((var(--_min-height) - 2 * var(--_vertical-padding) - var(--_chip)) / 2));
		scroll-padding-inline: var(--k-spacing-md);
		overflow: auto hidden;
		overscroll-behavior-inline: contain;
		scrollbar-width: none;
		cursor: pointer;
		--_fade: calc(1 - var(--k-high-contrast));
		mask-image: linear-gradient(
			to right,
			rgb(0 0 0 / calc(1 - var(--_left, 0) * var(--_fade))),
			#000 var(--k-spacing-md),
			#000 calc(100% - var(--k-spacing-md)),
			rgb(0 0 0 / calc(1 - var(--_right, 0) * var(--_fade)))
		);
	}
	.chips::-webkit-scrollbar {
		display: none;
	}
	.picker:disabled ~ .chips {
		cursor: default;
	}

	.chip {
		flex: none;
		display: flex;
		align-items: center;
		gap: 6px;
		box-sizing: border-box;
		min-height: var(--_chip);
		padding-inline: var(--k-spacing-sm);
		border: var(--k-sizing-border-width) solid
			color-mix(in srgb, var(--k-colour-outline-strong) calc(var(--k-high-contrast) * 100%), transparent);
		border-radius: var(--k-shape-control);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: var(--k-colour-surface-sunken);
		background-clip: border-box;
		white-space: nowrap;
	}
	.name,
	.size {
		text-box: var(--k-text-box, trim-both text);
	}
	.size {
		color: var(--_icon-now);
	}

	.remove {
		--_press-scale: var(--k-press-scale-small);
		--_reach: max(28px, var(--k-sizing-min-touch-target));
		display: grid;
		place-items: center;
		width: 24px;
		height: 24px;
		margin-inline: calc(var(--_reach) - 28px) calc(4px - var(--k-spacing-sm));
		padding: 0;
		border: 0;
		border-radius: var(--k-shape-control);
		background: none;
		color: inherit;
	}
	/* A finger's width of it, and as much height as the chip has. */
	.remove::before {
		content: '';
		position: absolute;
		inset-block: calc((24px - var(--_chip)) / 2);
		inset-inline: calc(28px - var(--_reach)) -4px;
	}

	/* The clear button is laid out round the same centre as the glyph it replaces, and is larger. */
	.end {
		flex: none;
		display: grid;
		place-items: center;
		place-content: center;
		width: var(--k-sizing-icon-medium);
		height: var(--k-sizing-icon-medium);
		color: var(--_icon-now);
		pointer-events: none;
	}
	.end.clears {
		position: relative;
		color: inherit;
		pointer-events: auto;
	}

	/* With nothing to draw the chosen files, the browser may. */
	@media (scripting: none) {
		.picker {
			padding: var(--_vertical-padding) var(--_padding);
			opacity: 1;
		}
		.words {
			visibility: hidden;
		}
	}
</style>
