<script lang="ts">
	import { Switch, Text } from '@kontour-labs/ui';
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
	<!-- A choice is the browser's own until `Select` is ported in phase 3. -->
	<form aria-label="Knobs">
		{#each demo.knobs as knob (knob.label)}
			<label>
				{knob.label}
				{#if knob.kind === 'flag'}
					<Switch bind:checked={() => values[knob.label] === true, (on) => (values[knob.label] = on)} />
				{:else}
					<select value={values[knob.label]} onchange={(e) => (values[knob.label] = e.currentTarget.value)}>
						{#each knob.options as option (option)}<option>{option}</option>{/each}
					</select>
				{/if}
			</label>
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
		gap: var(--k-spacing-sm) var(--k-spacing-lg);
	}
	label {
		display: inline-flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
</style>
