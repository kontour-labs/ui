<!--
What a menu draws, whichever kind it is: the panel, its rows in a list that
scrolls, its keys, and the submenus a finger has opened in place over it. It is
the one element an `Anchored` is given.
-->
<script lang="ts">
	import { scrollbar } from '../components/list/scrollbar.ts';
	import { flushSync, onDestroy, tick, untrack, type Snippet } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import type { HTMLAttributes } from 'svelte/elements';
	import Icon from '../foundation/Icon.svelte';
	import { byKeyboard } from '../input/input-kind.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { styles } from '../theme/css.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import { MenuKeys, park, showChosen } from './menu-keys.ts';
	import { MenuLevels, provideMenu, type MenuLevel } from './menu-levels.svelte.ts';
	import MenuDivider from './MenuDivider.svelte';
	import MenuItem from './MenuItem.svelte';
	import { enclosingShown } from './overlay-host-state.svelte.ts';
	import OverlaySurface from './OverlaySurface.svelte';

	interface Props extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		children: Snippet;
		/** Whether the rows are a select's options. */
		options?: boolean;
		/** How wide its field is, for a list that is as wide. */
		fieldWidth?: number;
		/** What to do about the focus as it opens. Left out: the first row for the keyboard, and the panel itself otherwise. */
		focus?: 'enter' | 'leave';
		/** Where typing goes, rather than to a row. */
		typeInto?: (text: string) => void;
		/** Closes it, and every menu it is in. */
		ondismiss: () => void;
		/** Goes back to the row a submenu was opened from. */
		onback?: () => void;
		/** What the menu was opened from, for a submenu to have its menu's. */
		opener?: () => HTMLElement | undefined;
	}
	let {
		children,
		options = false,
		fieldWidth,
		focus,
		typeInto,
		ondismiss,
		onback,
		opener,
		onkeydown,
		class: className,
		style,
		...rest
	}: Props = $props();

	const theme = useTheme();
	const motion = useMotion();
	const enclosing = enclosingShown();
	const levels = new MenuLevels(motion);
	const keys = new MenuKeys(() => ({ fold: theme.formats.foldForSearch, typeInto }));
	const from = () => (opener ? opener() : enclosing?.()?.from);

	provideMenu({
		get options() {
			return options;
		},
		levels,
		dismiss: () => ondismiss(),
		opener: from,
	});

	let root: HTMLElement;
	let surface: HTMLElement;
	let list: HTMLElement;
	/** The menu's own height, under whatever is open over it. */
	let height = $state(0);
	/** Whether the reader has made the words much larger, when a row may have a second line. */
	const large = typeof document !== 'undefined' && parseFloat(getComputedStyle(document.documentElement).fontSize) / 16 > 1.3;

	/** Puts the focus on a row: what a select holds, or the first. */
	export function enter(): void {
		keys.enter(list);
	}

	// Once it is in the stack: an element that is moved lets go of the focus, and
	// of how far it was scrolled. And again for one that turns round on its way out.
	$effect(() => {
		const shown = enclosing?.();
		if (!shown?.element || shown.going) return;
		untrack(() => {
			void tick().then(() => {
				if (shown.going) return;
				if (options) showChosen(list);
				if (focus === 'leave' || root.contains(document.activeElement)) return;
				if (focus === 'enter' || byKeyboard()) enter();
				else park(surface);
			});
		});
	});
	// Into each level as it opens. The row that was pressed is out of reach under it, and
	// the browser lets go of a focus left there: Escape then closed every menu, not one.
	$effect(() => {
		const { top } = levels;
		if (!top) return;
		void tick().then(() => {
			if (levels.top !== top || !top.surface || top.surface.contains(document.activeElement)) return;
			if (byKeyboard()) keys.enter(top.list!);
			else park(top.surface);
		});
	});
	onDestroy(() => {
		keys.stop();
		levels.stop();
	});

	function keydown(event: KeyboardEvent) {
		if (event.defaultPrevented || event.isComposing) return;
		const { top } = levels;
		const rtl = getComputedStyle(root).direction === 'rtl';
		const goesBack = event.key === (rtl ? 'ArrowRight' : 'ArrowLeft') && (top || onback);
		if (goesBack || (event.key === 'Escape' && top)) {
			event.preventDefault();
			if (top) levels.close(top);
			else onback?.();
		} else if (event.key === 'Tab') {
			leave(event);
		} else if (keys.handle(event, top?.list ?? list)) {
			event.preventDefault();
			// Firefox presses a button as Space comes up, whatever was said of its going down.
			if (event.key === ' ') window.addEventListener('keyup', (up) => up.key === ' ' && up.preventDefault(), { capture: true, once: true });
		}
	}

	/** Tab closes a menu, and goes on from what opened it as if the menu had never been there. */
	function leave(event: KeyboardEvent) {
		ondismiss();
		// The page may have been out of reach until now, or what opened it not there.
		flushSync();
		const to = from();
		to?.focus({ preventScroll: true });
		if (!to || document.activeElement !== to) event.preventDefault();
	}

	const held =
		(level?: MenuLevel): Attachment<HTMLElement> =>
		(element) => {
			if (level) level.surface = element;
			else surface = element;
		};

	/** A drag or a wheel that starts on the list is the list's alone, even where all of it is showing and it has nowhere to go. */
	const scrolls =
		(level?: MenuLevel): Attachment<HTMLElement> =>
		(element) => {
			if (level) level.list = element;
			else list = element;
			const rows = element.firstElementChild as HTMLElement;
			const measure = () => {
				if (level) level.natural = rows.offsetHeight;
				else height = element.offsetHeight;
				element.toggleAttribute('data-k-fits', element.scrollHeight <= element.clientHeight);
			};
			const wheel = (event: WheelEvent) => {
				if (!event.ctrlKey && element.scrollHeight <= element.clientHeight) event.preventDefault();
			};
			untrack(measure);
			const watching = new ResizeObserver(measure);
			watching.observe(element);
			watching.observe(rows);
			element.addEventListener('wheel', wheel, { passive: false });
			return () => {
				watching.disconnect();
				element.removeEventListener('wheel', wheel);
			};
		};
	const rooted: Attachment<HTMLElement> = (element) => {
		root = element;
		levels.root = element;
	};

	/** Where a level is and how tall, on its way from its row to all of itself. */
	function place({ options: { top, height: row, room }, natural, progress }: MenuLevel) {
		const full = Math.min(natural ?? row, room);
		// Over its row if it fits there, up inside the menu if it doesn't, and from the top if it is taller than the menu.
		const settled = Math.max(0, Math.min(top, height - full));
		if (motion.reduceMotion) return { top: settled, height: full, opacity: progress };
		// A spring settles a hair past nothing, and one shorter than its row would be drawn over the next.
		const grown = Math.max(0, progress);
		return {
			top: top + (settled - top) * grown,
			height: row + (full - row) * grown,
			// Gone by the time it is its row again, and not before.
			opacity: Math.min(1, grown / 0.3),
		};
	}
	const places = $derived(levels.open.map(place));
	const extent = $derived(Math.max(0, ...places.map((each) => each.top + each.height)));
</script>

{#snippet drawn(rows: Snippet, over: MenuLevel | undefined, level?: MenuLevel)}
	{const covered = $derived(over !== undefined && !over.closing)}
	{const back = $derived(over ? Math.max(0, over.progress) : 0)}
	<div class="drawn" style:scale={back && !motion.reduceMotion ? 1 - 0.03 * back : undefined}>
		<OverlaySurface
			tabindex={-1}
			role={options && !level ? 'listbox' : 'menu'}
			aria-label={level && typeof level.options.label === 'string' ? level.options.label : undefined}
			{...level ? {} : rest}
			inert={covered || level?.closing}
			class={['k-menu', !level && className]}
			style={styles({ 'max-width': fieldWidth && !level ? `max(320px, ${fieldWidth}px)` : undefined, 'min-width': fieldWidth ? '0' : undefined }, level ? undefined : style)}
			{@attach held(level)}
		>
			<div class="list" {@attach scrolls(level)} {@attach scrollbar({ cornerInset: 'container' })}>
				<div class="rows">{@render rows()}</div>
			</div>
		</OverlaySurface>
		{#if over}
			<!-- What is under a level is dimmed, and a press on it goes back to it. -->
			<div class="cover" role="presentation" data-covers={covered ? '' : undefined} style:--_dim={0.7 * back} onclick={() => levels.close(over)}></div>
		{/if}
	</div>
{/snippet}

<!-- The keys come up to here from whichever row has the focus. -->
<div class="menu" role="presentation" data-large={large ? '' : undefined} style:min-height={extent > height ? `${extent}px` : undefined} onkeydown={(event) => (onkeydown?.(event as never), keydown(event))} {@attach rooted}>
	{@render drawn(children, levels.open[0])}
	{#each levels.open as level, index (level)}
		<div class="level" style:top="{places[index]!.top}px" style:height="{places[index]!.height}px" style:opacity={places[index]!.opacity}>
			{#snippet rows()}
				<!-- Its own row, still where it was, is the way back. -->
				<MenuItem label={level.options.label} leading={level.options.leading} closeOnClick={false} aria-expanded="true" onclick={() => levels.close(level)}>
					{#snippet trailing()}
						<span class="chevron" style:--_turn={Math.min(1, Math.max(0, level.progress))}><Icon icon={theme.icons.chevronRight} /></span>
					{/snippet}
				</MenuItem>
				<MenuDivider />
				{@render level.options.children()}
			{/snippet}
			{@render drawn(rows, levels.open[index + 1], level)}
		</div>
	{/each}
</div>

<style>
	.menu {
		position: relative;
		display: flex;
		flex-direction: column;
	}
	.drawn {
		position: relative;
		display: flex;
		flex-direction: column;
		min-height: 0;
	}
	.drawn > :global(.k-menu) {
		display: flex;
		flex-direction: column;
		min-width: 180px;
		max-width: 320px;
		min-height: 0;
		max-height: 400px;
		outline: none;
	}
	.level {
		position: absolute;
		inset-inline: 0;
	}
	.level > .drawn {
		height: 100%;
	}
	.level > .drawn > :global(.k-menu) {
		flex: 1;
		min-width: 0;
		max-width: none;
		max-height: none;
	}

	.list {
		flex: 0 1 auto;
		min-height: 0;
		overflow: hidden auto;
		border-radius: inherit;
		corner-shape: inherit;
		overscroll-behavior: contain;
	}
	.list:global([data-k-fits]),
	.list:global([data-k-fits]) > .rows {
		touch-action: none;
	}
	.rows {
		display: flex;
		flex-direction: column;
		padding: var(--k-spacing-xxs);
	}
	.rows > :global(*) {
		flex: none;
	}

	.cover {
		position: absolute;
		inset: 0;
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		background: var(--k-colour-scrim);
		opacity: var(--_dim);
		pointer-events: none;
		-webkit-tap-highlight-color: transparent;
	}
	.cover[data-covers] {
		pointer-events: auto;
	}

	/* From along the row to down, whichever way the row runs. */
	.chevron {
		display: flex;
		transform: rotate(calc(90deg * var(--_turn) * var(--k-direction, 1))) scaleX(var(--k-direction, 1));
	}
</style>
