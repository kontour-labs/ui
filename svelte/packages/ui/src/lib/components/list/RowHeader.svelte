<!--
The row that opens a `DisclosureListItem` or an `ExpandingListItem`: a `<summary>`
that looks as a `ListItem` does. It has no ground of its own, and `rows-that-open.css`
gives it one or the card round it.
-->
<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';
	import type { IconSource } from '../../icons/icon-data.ts';

	/** What the two rows that open have in common. The other attributes go on the row that is pressed. */
	export interface RowHeaderProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** What the row is. It is also the row's name. */
		label: Slot;
		/** A second line, under the label. */
		supporting?: Slot;
		/** A small line over the label. */
		overline?: Slot;
		/** What comes first: usually an `<Icon>`. */
		leading?: Slot;
		/** It doesn't open or close. */
		disabled?: boolean;
		/** What turns over as it opens, or `null` for nothing, which is only for a row whose words say that it opens. */
		chevron?: IconSource | null;
	}
</script>

<script lang="ts">
	import { hapticPress } from '@kontour-labs/haptics';
	import Icon from '../../foundation/Icon.svelte';
	import { press } from '../../interaction/press.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import ListItem from './ListItem.svelte';
	import './rows-that-open.css';

	const theme = useTheme();
	const feedback = useFeedback();

	let { label, supporting, overline, leading, disabled = false, chevron = theme.icons.chevronDown, class: className, onclick, ...rest }: RowHeaderProps = $props();

	const click: typeof onclick = (event) => {
		if (disabled) {
			event.preventDefault();
			return;
		}
		feedback.tap();
		onclick?.(event);
	};
</script>

{#snippet turning()}{#if chevron}<Icon icon={chevron} class="k-row-chevron" />{/if}{/snippet}
<summary
	{...rest}
	class={['k-row-header', 'k-press', 'k-focus-ring', className]}
	aria-disabled={disabled || undefined}
	tabindex={disabled ? -1 : undefined}
	onclick={click}
	{@attach press}
	{@attach hapticPress}
>
	<ListItem
		{label}
		{supporting}
		{overline}
		{leading}
		trailing={chevron ? turning : undefined}
		{disabled}
		minHeight="max(var(--k-list-item-{supporting || overline ? 'two-line-' : ''}min-height), var(--k-sizing-min-touch-target))"
		shape={0}
		style="--_ground: transparent; --_line: transparent"
	/>
</summary>
