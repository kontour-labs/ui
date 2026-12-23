<script lang="ts">
	import { magnifyGesture, transformGesture, type TransformGestureValue } from '@kontour-labs/ui';

	// What `transform-gesture.spec.ts` drives, and nothing anyone is shown: a pinch-only box in one that takes everything.
	let outer = $state<TransformGestureValue[]>([]);
	let inner = $state<TransformGestureValue[]>([]);
	let disabled = $state(false);
	const hear = (list: 'outer' | 'inner') => (value: TransformGestureValue) => {
		if (list === 'outer') outer.push(value);
		else inner.push(value);
	};
</script>

<div class="outer" {@attach transformGesture({ onChanged: hear('outer'), onEnded: hear('outer'), disabled })}>
	<div class="inner" {@attach magnifyGesture({ onChanged: hear('inner'), onEnded: hear('inner'), disabled })}></div>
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
	pre {
		max-width: 400px;
		height: 20px;
		overflow: hidden;
	}
</style>
