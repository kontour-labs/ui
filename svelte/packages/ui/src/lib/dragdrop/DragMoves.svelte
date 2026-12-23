<!--
	What a drag does, as buttons, for a screen reader that has neither a pointer nor
	the arrow keys. They can't be seen, and the Tab key doesn't stop at them.
-->
<script lang="ts">
	import { tick } from 'svelte';
	import type { Strings } from '../theme/generated/strings.ts';
	import { dropAt, type DragHost, type Spec, type Target } from './drag-host.svelte.ts';

	interface Props {
		host: DragHost | undefined;
		strings: () => Strings;
		spec: () => Spec;
		disabled: () => boolean;
	}
	let { host, strings, spec, disabled }: Props = $props();

	const moves = $derived.by(() => {
		if (disabled()) return [];
		const [what, words] = [spec(), strings()];
		const { from, index } = what;
		const all: { label: string; to: Target; index?: number }[] = [];
		if (from?.places && index !== undefined) {
			const { vertical, rtl, size } = from.places;
			const [back, forward] =
				vertical ? [words.moveUp, words.moveDown]
				: rtl ? [words.moveRight, words.moveLeft]
				: [words.moveLeft, words.moveRight];
			if (index > 0) all.push({ label: back, to: from, index: index - 1 });
			if (index < size - 1) all.push({ label: forward, to: from, index: index + 1 });
		}
		for (const target of host?.elsewhere(what) ?? []) all.push({ label: words.moveTo(target.label), to: target });
		return all;
	});

	async function move({ to, index }: (typeof moves)[number]) {
		const what = spec();
		const moved = host ? host.dropAt(what, to, index) : dropAt(what, to, index);
		if (!moved || !to.places) return;
		await tick();
		to.places.focus(what.payload);
	}
</script>

{#if moves.length}
	<span>
		{#each moves as each}
			<button type="button" tabindex="-1" aria-label="{each.label}, {spec().label}" onclick={(event) => (event.stopPropagation(), move(each))}>{each.label}</button>
		{/each}
	</span>
{/if}

<style>
	span {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
