<!--
A menu beside an anchor: what `DropdownMenu`, a submenu, a select and a context
menu all are, and what each of them says that an app can't.
-->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import { useTheme } from '../theme/context.svelte.ts';
	import Anchored from './Anchored.svelte';
	import type { OverlayAlignment, OverlaySide, Rect } from './anchoring.ts';
	import MenuPanel from './MenuPanel.svelte';
	import Overlay from './Overlay.svelte';
	import type { ScrimStyle } from './overlay-entry.ts';

	interface Props extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		children: Snippet;
		visible: boolean;
		anchor: () => Rect | undefined;
		ondismiss: () => void;
		side?: OverlaySide;
		alignment?: OverlayAlignment;
		matchAnchorWidth?: boolean;
		scrim?: ScrimStyle;
		/** Whether a press on the anchor goes to the anchor: a combobox's field, which is typed in while its list is open. */
		anchorTakesPresses?: boolean;
		options?: boolean;
		focus?: 'enter' | 'leave';
		typeInto?: (text: string) => void;
		/** What a row does to every menu it is in, where that isn't `ondismiss`: a submenu's. */
		ondismissall?: () => void;
		onback?: () => void;
		opener?: () => HTMLElement | undefined;
	}
	let {
		children,
		visible,
		anchor,
		ondismiss,
		side = 'bottom',
		alignment = 'start',
		matchAnchorWidth = false,
		scrim = 'transparent',
		anchorTakesPresses = false,
		ondismissall = ondismiss,
		...rest
	}: Props = $props();

	const theme = useTheme();
	let panel = $state.raw<MenuPanel>();
	let fieldWidth = $state<number>();
	/** The panel that has been told it has its size, which each opening has a new one of. */
	let told: MenuPanel | undefined;

	/** Puts the focus on a row: what a select holds, or the first. */
	export function enter(): void {
		panel?.enter();
	}

	// Asked for on every frame the menu is there, which is how its width follows the field's.
	const where = () => {
		const at = anchor();
		if (matchAnchorWidth && at) fieldWidth = at.right - at.left;
		return at;
	};
	const passThrough = () => {
		const at = anchor();
		return at && new DOMRect(at.left, at.top, at.right - at.left, at.bottom - at.top);
	};
</script>

<Overlay
	{visible}
	layer="menu"
	{scrim}
	dismissLabel={theme.strings.closeMenu}
	onDismiss={ondismiss}
	passThrough={anchorTakesPresses ? passThrough : undefined}
>
	<!-- A row is about 40px, so 208 is five of them: fewer than that, and the other side is better if it has more. -->
	<Anchored
		anchor={where}
		{side}
		{alignment}
		gap={4}
		minWidth={matchAnchorWidth ? fieldWidth : undefined}
		minimumPanel={208}
		fromScale={0.9}
		onLayout={() => {
			if (told !== panel) panel?.opened();
			told = panel;
		}}
	>
		<MenuPanel bind:this={panel} {...rest} fieldWidth={matchAnchorWidth ? fieldWidth : undefined} ondismiss={ondismissall}>
			{@render children()}
		</MenuPanel>
	</Anchored>
</Overlay>
