<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';

	export interface LoadingOverlayProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** Whether it is over the page. Only the app takes it away: a press or Escape doesn't. */
		visible: boolean;
		/** What is happening: "Planning your trip". "Loading" tells nobody anything. It is read aloud at once. */
		label: string;
		/** Whether it is drawn as well as said. */
		showLabel?: boolean;
	}
</script>

<script lang="ts">
	import Spinner from '../components/display/Spinner.svelte';
	import Surface from '../foundation/Surface.svelte';
	import Text from '../foundation/Text.svelte';
	import { styles } from '../theme/css.ts';
	import { panelShadow } from './dialog-parts.svelte.ts';
	import Overlay from './Overlay.svelte';

	let { visible, label, showLabel = true, style, ...rest }: LoadingOverlayProps = $props();
	const id = $props.id();
</script>

<!--
@component
Blocks the whole screen while something the reader started finishes, and can't be
dismissed.

```svelte
<LoadingOverlay visible={planning} label="Planning your trip" />
```

For what mustn't be interrupted, such as a payment. Where the shape of what is
coming is known use `Skeleton`, for one part of a page `Spinner`, and for a button
that was pressed its own `loading`.
-->
<Overlay {visible} layer="critical" dismissible={false}>
	<div class="frame">
		<!-- It has the focus as well, so that a reader who can't see the page has gone isn't left on it. -->
		<Surface
			role="alert"
			aria-labelledby="{id}-label"
			tabindex={-1}
			{...rest}
			shape="container"
			containerColour="surfaceRaised"
			contentColour="content"
			style={styles(
				{
					'box-shadow': panelShadow,
					display: 'flex',
					'flex-direction': 'column',
					'align-items': 'center',
					gap: 'var(--k-spacing-sm)',
					padding: 'var(--k-spacing-lg)',
					outline: 'none',
					'pointer-events': 'auto',
				},
				style,
			)}
		>
			<Spinner size="var(--k-sizing-icon-large)" />
			<div id="{id}-label" class={showLabel ? undefined : 'said'}>
				<Text as="div" textStyle="bodyMedium" colour="contentMuted">{label}</Text>
			</div>
		</Surface>
	</div>
</Overlay>

<style>
	.frame {
		position: absolute;
		inset: 0;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
	}
</style>
