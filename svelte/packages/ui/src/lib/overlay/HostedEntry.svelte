<!-- What the host does for one entry: brings it in, takes it out, and minds the focus. -->
<script lang="ts">
	import { tick, untrack } from 'svelte';
	import { byKeyboard, focusAgain } from '../input/input-kind.ts';
	import { SpringValue } from '../theme/spring-value.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import OverlayLayer from './OverlayLayer.svelte';
	import { innerHost, type OverlayHostState, type Shown } from './overlay-host-state.svelte.ts';

	let { host, shown }: { host: OverlayHostState; shown: Shown } = $props();
	const inner = $derived(innerHost(host));
	const motion = useMotion();

	/** The layer, in whatever themes were round it. */
	let mounted: HTMLElement | undefined;

	// Into the stack, before anything has been painted, and before what is in it has
	// measured itself: where it is written may be a sheet, and what is fixed in one of
	// those is as large as the sheet and not the window.
	const place = (element: HTMLElement | undefined) => {
		const { stack } = inner;
		// One the host draws is there already. One written inside another overlay is in that one, and not beside it.
		if (!element || !stack || mounted || element.parentElement === stack) return;
		mounted = moveInto(stack, element);
	};
	untrack(() => (shown.place = (element) => untrack(() => place(element))));
	// Again once there is a stack, for one that is open as the page starts.
	$effect(() => place(shown.element));

	const themed: MutationObserver[] = [];
	function moveInto(stack: HTMLElement, element: HTMLElement): HTMLElement {
		// Its colours come from the theme it was written in, which the stack may be outside.
		const { direction } = getComputedStyle(element);
		let outermost = element;
		for (let theme = element.closest<HTMLElement>('.k-theme'); theme && !theme.contains(stack); theme = theme.parentElement?.closest<HTMLElement>('.k-theme') ?? null) {
			const [own, copy] = [theme, theme.cloneNode(false) as HTMLElement];
			const same = () => {
				for (const { name } of [...copy.attributes]) if (!own.hasAttribute(name)) copy.removeAttribute(name);
				for (const { name, value } of own.attributes) if (copy.getAttribute(name) !== value) copy.setAttribute(name, value);
			};
			const watching = new MutationObserver(same);
			watching.observe(own, { attributes: true });
			themed.push(watching);
			copy.append(outermost);
			outermost = copy;
		}
		if (direction !== getComputedStyle(stack).direction) element.dir = direction;
		stack.append(outermost);
		return outermost;
	}

	const moving = new SpringValue(0, { onframe: () => (shown.progress = moving.value) });

	const done = () => {
		inner.finish(shown);
		(mounted ?? shown.element)?.remove();
	};

	$effect(() => {
		const leaving = shown.phase === 'leaving';
		untrack(() => {
			if (!leaving) {
				void moving.animateTo(1, motion.spring('snappy'));
				return;
			}
			// One that has moved itself out has nothing left to fade.
			if (shown.entry.managesOwnExit) return done();
			moving.stop();
			if (moving.value !== shown.progress) moving.snapTo(shown.progress);
			// Out faster than in: it is already dealt with, and waiting for it is a delay.
			void moving.animateTo(0, motion.tween('exit')).then((arrived) => arrived && done());
		});
	});
	$effect(() => () => {
		moving.stop();
		for (const each of themed) each.disconnect();
		(mounted ?? shown.element)?.remove();
	});

	// Nothing draws this one any more, so it fades as it was left.
	$effect(() => {
		if (shown.abandoned && shown.element) shown.element.style.opacity = String(shown.progress);
	});
	$effect(() => {
		if (shown.abandoned && shown.element) shown.element.inert = true;
	});

	const stopsForFocus = 'a[href], button:not(:disabled), input:not(:disabled), select:not(:disabled), textarea:not(:disabled), summary, [contenteditable="true"], [tabindex]';

	// A modal takes the focus. What is under it is out of reach, so the browser
	// has let go of it, and a reader who can't see the screen would be nowhere.
	$effect(() => {
		const { element, going } = shown;
		if (!element || going || !shown.traps || !(shown.shuts || shown.entry.takesFocus)) return;
		void tick().then(() => {
			// It may have put the focus somewhere in itself: a search field.
			if (shown.going || element.contains(document.activeElement)) return;
			const asked = element.querySelector<HTMLElement>('[autofocus]');
			if (asked) return asked.focus({ preventScroll: true });
			const content = element.querySelector<HTMLElement>(':scope > .content');
			const first = byKeyboard() && [...(content?.querySelectorAll<HTMLElement>(stopsForFocus) ?? [])].find((each) => each.tabIndex >= 0 && each.checkVisibility());
			(first || content?.querySelector<HTMLElement>('[role="dialog"], [role="alertdialog"], [tabindex="-1"]'))?.focus({ preventScroll: true });
		});
	});
	$effect(() => {
		if (!shown.going) return;
		if (!shown.heldFocus) return;
		shown.heldFocus = false;
		const from = inner.origin(shown);
		// Once the page can be reached again, and not if what closed it has put the focus somewhere itself.
		void tick().then(() => {
			const { activeElement } = document;
			if (!activeElement || activeElement === document.body || shown.element?.contains(activeElement)) focusAgain(from);
		});
	});
</script>

{#if shown.entry.content}
	<OverlayLayer {host} {shown} children={shown.entry.content} />
{/if}
