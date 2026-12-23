<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';
	import { indexNames } from './index-names.ts';

	export const knobs = [choice('Alphabet', Object.keys(indexNames), 'Latin'), flag('Disabled'), flag('Sparse')];
</script>

<script lang="ts">
	import { IndexAlphabet, indexedBy, IndexScroller, ListItem, ListSection, useTheme } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const { latin, cyrillic, greek, hebrew, arabic, kana, hangul } = IndexAlphabet;
	const alphabets: Record<string, IndexAlphabet> = {
		Latin: latin,
		Cyrillic: cyrillic.plus(latin),
		Greek: greek.plus(latin),
		Hebrew: hebrew.plus(latin),
		Arabic: arabic.plus(latin),
		Kana: kana.plus(latin),
		Hangul: hangul.plus(latin),
	};
	const theme = useTheme();
	const script = $derived(values['Alphabet'] as string);
	const alphabet = $derived(alphabets[script]!);
	const names = $derived(indexNames[script]!.filter((_, index) => !values['Sparse'] || index % 2 === 0));
	const indexed = $derived(indexedBy(names, alphabet, theme.formats, (it) => it));
	let list = $state<HTMLElement>();
</script>

<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
<div class="whole">
	<div class="list" bind:this={list} tabindex="0" role="region" aria-label="Stops">
		{#each indexed.groups as group (group.label)}
			<ListSection title={group.label}>
				{#each group.items as name (name)}<ListItem label={name} />{/each}
			</ListSection>
		{/each}
	</div>
	<IndexScroller {list} sections={indexed.sections} {alphabet} disabled={values['Disabled'] === true} />
</div>

<style>
	.whole {
		position: relative;
		width: 100%;
		height: 360px;
	}
	.list {
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		height: 100%;
		/* As wide as the letters, so that no row runs under them. */
		padding-inline-end: 20px;
		overflow-y: auto;
	}
	.list > :global(*) {
		flex: none;
	}
</style>
