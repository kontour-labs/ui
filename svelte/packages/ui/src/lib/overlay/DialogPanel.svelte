<!--
A dialog's panel, in the middle of what the window has left. It goes in an
`Overlay`: `Dialog` is that and this.
-->
<script lang="ts">
	import { scrollbar } from '../components/list/scrollbar.ts';
	import type { Attachment } from 'svelte/attachments';
	import Surface from '../foundation/Surface.svelte';
	import { styles } from '../theme/css.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { layerInsets, panelShadow } from './dialog-parts.svelte.ts';
	import type { DialogProps } from './Dialog.svelte';
	import { fadesEdges, fadingEdges } from '../components/list/fading-edges.ts';
	import { enclosingShown } from './overlay-host-state.svelte.ts';
	import { overlayAppearance } from './overlay-maths.ts';
	import OverlayTitle from './OverlayTitle.svelte';

	let {
		children,
		title,
		actions,
		style,
		...rest
	}: Omit<DialogProps, 'visible' | 'onDismissRequest' | 'dismissible' | 'dismissLabel'> = $props();

	const theme = useTheme();
	const id = $props.id();
	const enclosing = enclosingShown();
	// It settles into place from a little larger: it comes from in front of the screen, and doesn't grow out of it.
	const looks = $derived(overlayAppearance(enclosing?.()?.progress ?? 1, 1.06, theme.reduceMotion));

	let insets = $state.raw({ top: 0, right: 0, bottom: 0, left: 0 });
	let body = $state.raw<HTMLElement>();

	/** Whether the body has to be reached by the keyboard to be scrolled by it, having nothing in it that could be. */
	let bodyIsStop = $state(false);
	const controls = 'a[href], button, input, select, textarea, summary, [tabindex], [contenteditable]';
	const bodyScrolls = (scrolls: boolean) => (bodyIsStop = scrolls && !body?.querySelector(controls));

	/** Whether the buttons are a line each. */
	let stacked = $state(false);
	/** Whether they take over half the room, and scroll with the rest rather than leaving it none. */
	let rowScrolls = $state(false);

	const arranges: Attachment<HTMLElement> = (row) => {
		// Asked for and not bound: what is inside is attached before what it is in.
		const frame = row.closest('.frame')!;
		const read = () => {
			const own = [...row.querySelectorAll<HTMLElement>(':scope > [data-k-dialog-action]')];
			const has = (action: string) => own.some((each) => each.dataset.kDialogAction === action);
			const apart = has('neutral') && has('cancel') && has('confirm');
			const inRow = row.children.length - (apart ? 1 : 0);
			const { columnGap, paddingLeft, paddingRight } = getComputedStyle(row);
			const share = (row.clientWidth - parseFloat(paddingLeft) - parseFloat(paddingRight) - parseFloat(columnGap) * (inRow - 1)) / inRow;
			// A label may take two lines, and a word may not be broken: "Cance / l".
			row.dataset.measuring = '';
			const cramped = own.some((each) => !(apart && each.dataset.kDialogAction === 'cancel') && each.offsetWidth > share + 0.5);
			delete row.dataset.measuring;
			stacked = cramped;
			const { paddingTop, paddingBottom } = getComputedStyle(frame);
			rowScrolls = row.offsetHeight * 2 > frame.clientHeight - parseFloat(paddingTop) - parseFloat(paddingBottom);
		};
		const resized = new ResizeObserver(read);
		resized.observe(row);
		resized.observe(frame);
		// Another button, or other words on one.
		const changed = new MutationObserver(read);
		changed.observe(row, { childList: true, characterData: true, subtree: true });
		return () => {
			resized.disconnect();
			changed.disconnect();
		};
	};
</script>

<div
	class="frame"
	style:opacity={looks.opacity}
	style:scale={looks.scale === 1 ? undefined : looks.scale}
	style:--_top="{insets.top}px"
	style:--_right="{insets.right}px"
	style:--_bottom="{insets.bottom}px"
	style:--_left="{insets.left}px"
	{@attach layerInsets((next) => (insets = next))}
>
	<!--
		No `aria-modal`. The page is `inert`, which is what it would say, and a menu
		opened from in here is drawn beside the dialog and not in it, where VoiceOver
		would take `aria-modal` to mean that there isn't one.
	-->
	<Surface
		role="dialog"
		aria-labelledby={title === undefined || rest['aria-label'] ? undefined : `${id}-title`}
		tabindex={-1}
		{...rest}
		shape="panel"
		containerColour="surfaceRaised"
		contentColour="content"
		style={styles(
			{
				'box-shadow': panelShadow,
				display: 'flex',
				'flex-direction': 'column',
				// As wide as it may be, with buttons to share it.
				width: actions && '100%',
				'max-width': 'min(400px, 100%)',
				'max-height': '100%',
				// To its corners, which its content scrolls under.
				overflow: 'clip',
				outline: 'none',
				'pointer-events': 'auto',
			},
			style,
		)}
	>
		<div class="whole" data-scrolls={rowScrolls ? '' : undefined} {@attach fadingEdges()} {@attach rowScrolls && scrollbar({ cornerInset: 'panel' })}>
			<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
			<div bind:this={body} class="body" data-over-buttons={actions && !rowScrolls ? '' : undefined} tabindex={bodyIsStop ? 0 : undefined} {@attach fadesEdges({ orientation: 'vertical', fadeLength: 24 }, bodyScrolls)} {@attach !rowScrolls && scrollbar({ contentPadding: { top: 'var(--k-shape-panel)' } })}>
				<div class="content" data-over-buttons={actions ? '' : undefined}>
					{#if title !== undefined}<OverlayTitle id="{id}-title" content={title} textStyle="titleLarge" />{/if}
					{@render children?.()}
				</div>
			</div>
			{#if actions}
				<div class="actions" data-stacked={stacked ? '' : undefined} {@attach arranges}>{@render actions()}</div>
			{/if}
		</div>
	</Surface>
</div>

<style>
	.frame {
		position: absolute;
		inset: 0;
		display: flex;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
		padding: calc(var(--k-spacing-lg) + var(--_top)) calc(var(--k-spacing-lg) + var(--_right)) calc(var(--k-spacing-lg) + var(--_bottom))
			calc(var(--k-spacing-lg) + var(--_left));
	}

	.whole {
		display: flex;
		flex-direction: column;
		min-height: 0;
	}
	.whole[data-scrolls] {
		overflow-y: auto;
		overscroll-behavior: contain;
	}
	.body {
		flex: 0 1 auto;
		min-height: 0;
		overflow-y: auto;
		overscroll-behavior: contain;
	}
	.whole[data-scrolls] > .body {
		flex: none;
		overflow: visible;
	}
	.body:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}
	.content {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-sm);
		padding: var(--k-spacing-lg);
	}
	/*
	 * Half of the room above the buttons, and theirs the other half. A line of text is
	 * trimmed to its letters, and a browser counts what was trimmed off the last one as
	 * something to scroll to where there is no room for it in here.
	 */
	.content[data-over-buttons] {
		padding-bottom: var(--k-spacing-sm);
	}
	.content > :global(*) {
		flex: none;
	}

	/*
	 * Placed by what they are and not by the order they are written in, which is
	 * the order they are read in: the confirm last in the row and the cancel before
	 * it, in equal shares. Anything else goes first.
	 */
	.actions {
		flex: none;
		display: flex;
		flex-wrap: wrap;
		gap: var(--k-spacing-xs);
		padding: var(--k-spacing-sm) var(--k-spacing-lg) var(--k-spacing-lg);
	}
	.actions > :global(*) {
		flex: 1 1 0;
		min-width: 0;
	}
	.actions > :global([data-k-dialog-action='neutral']) {
		order: 1;
	}
	.actions > :global([data-k-dialog-action='cancel']) {
		order: 2;
	}
	.actions > :global([data-k-dialog-action='confirm']) {
		order: 3;
	}
	/* Each is meant once. A second is anything else. */
	.actions > :global([data-k-dialog-action='neutral'] ~ [data-k-dialog-action='neutral']),
	.actions > :global([data-k-dialog-action='cancel'] ~ [data-k-dialog-action='cancel']),
	.actions > :global([data-k-dialog-action='confirm'] ~ [data-k-dialog-action='confirm']) {
		order: 0;
	}
	/* Three answers: the way out isn't one of them, and has a line of its own. */
	.actions:has(> :global([data-k-dialog-action='neutral'])):has(> :global([data-k-dialog-action='confirm'])) > :global([data-k-dialog-action='cancel']) {
		flex-basis: 100%;
		order: 4;
	}

	/* A line each, the answers first, where one has a word too long for its share. */
	.actions[data-stacked] > :global(*) {
		flex-basis: 100%;
		order: 3;
	}
	.actions[data-stacked] > :global([data-k-dialog-action='confirm']) {
		order: 1;
	}
	.actions[data-stacked] > :global([data-k-dialog-action='neutral']) {
		order: 2;
	}
	.actions[data-stacked] > :global([data-k-dialog-action='cancel']) {
		order: 4;
	}

	/* For an instant, to ask how narrow each could be. */
	.actions:global([data-measuring]) > :global(*) {
		flex: none;
		width: min-content;
	}
</style>
