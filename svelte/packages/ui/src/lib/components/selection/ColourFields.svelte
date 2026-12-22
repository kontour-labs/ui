<script lang="ts">
	import { colourFromHex, toHex } from '../../foundation/colour-spaces.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import type { ColourFormat } from '../../theme/generated/strings.ts';
	import { channelFields, colourFormats, readChannel } from './colour-picker.ts';
	import SegmentedControl from './SegmentedControl.svelte';
	import SyncedField from './SyncedField.svelte';

	interface Props {
		/** With its alpha. */
		colour: string;
		format: ColourFormat;
		withAlpha: boolean;
		disabled: boolean;
		onchange: (colour: string) => void;
		onformat?: (format: ColourFormat) => void;
	}
	let { colour, format, withAlpha, disabled, onchange, onformat }: Props = $props();

	const theme = useTheme();
	/** Written out in full, so that two ways of writing one colour are the same answer. */
	const readHex = (text: string) => {
		const typed = colourFromHex(text);
		return typed && toHex(typed, true);
	};
	const shortest = (whole: string) => (whole.endsWith('FF') ? whole.slice(0, 7) : whole);
</script>

<div class="fields">
	{#if onformat}
		<SegmentedControl aria-label={theme.strings.colourFormat} options={colourFormats} value={format} onValueChange={onformat} optionLabel={theme.strings.colourFormatName} {disabled} />
	{/if}
	<div class="row">
		<span class="preview k-colour-chequer"><span style:background-color={colour}></span></span>
		{#if format === 'hex'}
			<SyncedField
				canonical={toHex(colour, withAlpha)}
				parse={readHex}
				onparsed={(typed) => onchange(shortest(typed))}
				label={theme.strings.colourFormatName('hex')}
				inputmode="text"
				{disabled}
			/>
		{:else}
			{#each channelFields(colour, format, withAlpha) as field (field.channel)}
				<SyncedField
					canonical={String(field.value)}
					parse={(text) => readChannel(text, field.most)}
					onparsed={(typed) => onchange(field.with(typed))}
					label={theme.strings.colourChannel(field.channel)}
					description={theme.strings.colourChannelName(field.channel)}
					inputmode="numeric"
					{disabled}
				/>
			{/each}
		{/if}
	</div>
</div>

<style>
	.fields {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xs);
	}
	.row {
		display: flex;
		align-items: end;
		gap: var(--k-spacing-xxs);
	}
	.preview {
		flex: none;
		overflow: hidden;
		width: 28px;
		height: 28px;
		/* Level with the middle of the fields, whose labels are over them. */
		margin-block-end: calc((var(--k-sizing-control-height-medium) - 28px) / 2);
		border-radius: var(--k-shape-small);
		/* As round as it can be made, and then Compose draws a circle and not a squircle. */
		corner-shape: var(--k-corner-shape-capsule);
		forced-color-adjust: none;
	}
	.preview > span {
		display: block;
		height: 100%;
	}
</style>
