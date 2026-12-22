<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface BadgedBoxProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** What it is on: an icon, an avatar, a button. */
		children: Snippet;
		/** Usually a `<Badge>`. */
		badge: Snippet;
	}
</script>

<script lang="ts">
	let { children, badge, class: className, ...rest }: BadgedBoxProps = $props();
</script>

<!--
@component
Something with a badge on its corner, half over the edge. It takes the room of
what is in it and no more, so a button with a badge lines up with one without.

```svelte
<BadgedBox>
	{#snippet badge()}<Badge count={3} />{/snippet}
	<Icon icon={IconBell} />
</BadgedBox>
```
-->
<span {...rest} class={['box', className]}>
	{@render children()}
	<span class="corner">{@render badge()}</span>
</span>

<style>
	.box {
		position: relative;
		display: inline-grid;
		place-items: center;
		vertical-align: middle;
	}
	/* A point on the corner with the badge centred on it, whichever way the page reads. A press goes to what is under it. */
	.corner {
		position: absolute;
		inset-block-start: 0;
		inset-inline-end: 0;
		display: grid;
		place-content: center;
		width: 0;
		height: 0;
		pointer-events: none;
	}
</style>
