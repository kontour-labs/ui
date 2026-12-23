<script lang="ts">
	import { untrack } from 'svelte';
	import { Card, Select, Switch, Tag, Text } from '@kontour-labs/ui';
	import { initialValues } from '../../../../ui-catalog/src/lib/knobs.ts';
	import type { Demo } from './demos.ts';

	/** `titled` where a page has several. */
	let { demo, titled }: { demo: Demo; titled: boolean } = $props();
	const values = $state(untrack(() => initialValues(demo.knobs)));
</script>

<section aria-label="{demo.name}, running">
	<Card variant="outlined" contentPadding={0}>
		<div class="head">
			<Tag tone="accent">Live</Tag>
			<Text textStyle="labelMedium" colour="contentMuted" data-for="compose">Drawn by the Svelte library</Text>
			{#if titled}<Text textStyle="labelMedium" colour="contentMuted">{demo.name}</Text>{/if}
		</div>
		<div class="stage"><demo.component {values} /></div>
		{#if demo.knobs.length}
			<div class="knobs" role="group" aria-label="Settings of the demo">
				{#each demo.knobs as knob (knob.label)}
					{#if knob.kind === 'flag'}
						<label>
							{knob.label}
							<Switch bind:checked={() => values[knob.label] === true, (on) => (values[knob.label] = on)} />
						</label>
					{:else}
						<Select label={knob.label} options={knob.options} bind:value={() => String(values[knob.label]), (option) => (values[knob.label] = option)} style="width: 180px" />
					{/if}
				{/each}
			</div>
		{/if}
	</Card>
</section>

<style>
	/* Over the stage, so that what is on it is in its middle. */
	.head {
		position: absolute;
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		padding: var(--k-spacing-sm) var(--k-spacing-md) 0;
	}
	.stage {
		position: relative;
		display: grid;
		/* Not `place-items`, which would let what is in it be wider than it. */
		grid-template-columns: minmax(0, 1fr);
		justify-items: center;
		align-items: center;
		min-height: 160px;
		padding: 52px var(--k-spacing-md);
	}
	.knobs {
		display: flex;
		flex-wrap: wrap;
		align-items: end;
		gap: var(--k-spacing-sm) var(--k-spacing-lg);
		padding: var(--k-spacing-sm) var(--k-spacing-md) var(--k-spacing-md);
		border-top: var(--k-sizing-border-width) solid var(--k-colour-outline-subtle);
	}
	label {
		display: inline-flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		min-height: 52px;
	}
</style>
