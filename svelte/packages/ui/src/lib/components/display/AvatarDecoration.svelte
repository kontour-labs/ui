<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { AvatarCorner } from './avatar.ts';

	export interface AvatarDecorationProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** What sits on the avatar's corner. */
		children: Snippet;
		/** Which corner of the avatar it is nearest. */
		at: AvatarCorner;
		/** What it means, which a screen reader says after the name. What it looks like is not said. */
		'aria-label'?: string;
	}
</script>

<script lang="ts">
	import { useTheme } from '../../theme/context.svelte.ts';
	import { useAvatar } from './avatar.ts';

	useAvatar();
	const theme = useTheme();

	let { children, at, 'aria-label': label, class: className, ...rest }: AvatarDecorationProps = $props();
</script>

<!--
@component
Anything of your own on the rim of an `Avatar`, centred on it.

```svelte
<AvatarDecoration at="topStart" aria-label="Host"><Crown /></AvatarDecoration>
```
-->
<span {...rest} class={['decoration', className]} data-at={at}>
	<span class="drawn" aria-hidden="true">{@render children()}</span>
	<!-- A sentence of its own, so that it is not run into what is said before and after it. -->
	{#if label}<span class="said">{theme.strings.sentences([label, '']).trimEnd()}</span>{/if}
</span>

<style>
	/* A point on the rim, at 45 degrees: 0.7071 of the radius from the middle each way. */
	.decoration {
		position: absolute;
		inset-block-start: 14.6447%;
		inset-inline-start: 14.6447%;
		display: grid;
		place-content: center;
		width: 0;
		height: 0;
	}
	.decoration:is([data-at='topEnd'], [data-at='bottomEnd']) {
		inset-inline-start: 85.3553%;
	}
	.decoration:is([data-at='bottomStart'], [data-at='bottomEnd']) {
		inset-block-start: 85.3553%;
	}
	.drawn {
		display: grid;
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
