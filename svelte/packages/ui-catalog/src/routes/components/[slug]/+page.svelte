<script lang="ts">
	import { Select, Switch, Text } from '@kontour-labs/ui';
	import { initialValues } from '#lib/knobs.ts';

	let { data } = $props();
	const demo = $derived(data.demo);
	// A copy for each demo, for the knobs to change.
	const values = $derived.by(() => {
		const own = $state(initialValues(demo.knobs));
		return own;
	});
</script>

<svelte:head><title>{demo.name} · Kontour UI for Svelte</title></svelte:head>

<main>
	<Text as="h1" textStyle="headlineMedium">{demo.name}</Text>
	<section class="stage" aria-label="Demo">
		<demo.component {values} />
	</section>
	<form aria-label="Knobs">
		{#each demo.knobs as knob (knob.label)}
			{#if knob.kind === 'flag'}
				<label>
					{knob.label}
					<Switch bind:checked={() => values[knob.label] === true, (on) => (values[knob.label] = on)} />
				</label>
			{:else}
				<Select
					label={knob.label}
					options={knob.options}
					bind:value={() => String(values[knob.label]), (option) => (values[knob.label] = option)}
					style="width: 180px"
				/>
			{/if}
		{/each}
	</form>
</main>

<style>
	main {
		display: grid;
		gap: var(--k-spacing-lg);
		max-width: 720px;
		margin: 0 auto;
		padding: var(--k-spacing-xl) var(--k-spacing-md);
	}
	.stage {
		position: relative;
		display: grid;
		place-items: center;
		min-height: 240px;
		padding: var(--k-spacing-lg);
		border: 1px solid var(--k-colour-outline-subtle);
		border-radius: var(--k-shape-large);
	}
	form {
		display: flex;
		flex-wrap: wrap;
		align-items: end;
		gap: var(--k-spacing-sm) var(--k-spacing-lg);
	}
	label {
		display: inline-flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		min-height: 52px;
	}
</style>
