<script lang="ts">
	import { page } from '$app/state';
	import { magnifyGesture, transformGesture, type TransformGestureValue } from '@kontour-labs/ui';

	// What `transform-gesture.spec.ts` drives, and nothing anyone is shown: a pinch-only box in one that takes everything.
	let outer = $state<TransformGestureValue[]>([]);
	let inner = $state<TransformGestureValue[]>([]);
	let disabled = $state(false);
	// `?scroll` has a scroll move them too, and a list in the inner one.
	const scrollPans = $derived(page.url.searchParams.has('scroll'));
	const hear = (list: 'outer' | 'inner') => (value: TransformGestureValue) => {
		if (list === 'outer') outer.push(value);
		else inner.push(value);
	};
</script>

<div class="outer" {@attach transformGesture({ onChanged: hear('outer'), onEnded: hear('outer'), disabled, scrollPans })}>
	<div class="inner" {@attach magnifyGesture({ onChanged: hear('inner'), onEnded: hear('inner'), disabled })}>
		{#if scrollPans}<div class="list"><div style="height: 150px"></div></div>{/if}
	</div>
</div>
<button onclick={() => (disabled = true)}>Disable</button>
<pre data-outer>{JSON.stringify(outer)}</pre>
<pre data-inner>{JSON.stringify(inner)}</pre>
<div style="height: 2000px"></div>

<style>
	.outer {
		display: grid;
		place-items: center;
		width: 400px;
		height: 400px;
		background: lightgrey;
	}
	.inner {
		width: 200px;
		height: 200px;
		background: grey;
	}
	.list {
		width: 80px;
		height: 80px;
		overflow-y: auto;
	}
	pre {
		max-width: 400px;
		height: 20px;
		overflow: hidden;
	}
</style>
