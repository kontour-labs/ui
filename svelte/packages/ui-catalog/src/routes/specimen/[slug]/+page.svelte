<script lang="ts">
	import { specimenComponent } from '#lib/specimen-components.ts';

	let { data } = $props();
	const Subject = $derived(specimenComponent(data.specimen.draw));
	let activations = $state(0);
</script>

<!--
	One component and nothing else, with the room round it that Compose's own
	component pictures have.
-->
<main dir={data.dir} data-activations={activations}>
	<Subject
		{...data.specimen.props}
		disabled={data.disabled}
		onactivate={() => activations++}
		class="subject"
		style="--subject: 1"
	/>
</main>

<style>
	main {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		padding: 12px;
	}
</style>
