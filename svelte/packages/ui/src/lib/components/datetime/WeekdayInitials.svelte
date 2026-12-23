<!-- The first letters of the weekdays, over a calendar's columns. Two of them are the same, so a screen reader has the names. -->
<script lang="ts">
	import type { LocaleFormats } from '../../locale/locale-formats.ts';

	let { formats, disabled }: { formats: LocaleFormats; disabled: boolean } = $props();
</script>

<div class="initials k-type-label-small" role="row" data-off={disabled ? '' : undefined}>
	{#each formats.conventions.weekdays() as day (day)}
		<span role="columnheader"><span class="said">{formats.weekdayName(day)}</span><span aria-hidden="true">{formats.weekdayName(day, 'narrow')}</span></span>
	{/each}
</div>

<style>
	.initials {
		display: flex;
		color: var(--k-colour-content-muted);
		/* Lighter than the numbers under it, as well as smaller. */
		font-weight: 400;
	}
	.initials[data-off] {
		color: var(--k-colour-content-disabled);
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
	.initials > span {
		position: relative;
		flex: 1 1 0;
		min-width: 0;
		padding-block: var(--k-spacing-xxs);
		text-align: center;
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}
</style>
