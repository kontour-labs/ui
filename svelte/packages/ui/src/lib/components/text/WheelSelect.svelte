<script lang="ts" module>
	import type { ChoiceFieldProps } from './select.ts';

	export interface WheelSelectProps<T> extends ChoiceFieldProps<T> {
		/** What is chosen, and the row the wheel opens on. One of `options`: anything else is the first of them. `bind:value` keeps yours in step. */
		value?: T;
		/** Hears every row the wheel passes, which is what the field shows. What should happen once is `onValueChangeFinished`'s. */
		onValueChange?: (value: T) => void;
		/** How many rows the open wheel shows. An odd number, so that one is over the field. */
		visibleItems?: number;
		/** Whether the wheel goes round, with no end to reach. */
		infinite?: boolean;
		/**
		 * Whether a drag up or down on the closed field turns the wheel at once. The page
		 * can't be scrolled by a finger that starts on the field, which in a long form
		 * may be the wrong exchange: without it only a press opens it.
		 */
		dragToPick?: boolean;
		/** The wheel has come to rest after the reader turned it: the place for a save or a request. Your own change doesn't call it. */
		onValueChangeFinished?: () => void;
	}
</script>

<script lang="ts" generics="T">
	import { flushSync, onMount, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import type { Rect } from '../../overlay/anchoring.ts';
	import Overlay from '../../overlay/Overlay.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { wrapped } from '../datetime/wheel.ts';
	import WheelDrum from '../datetime/WheelDrum.svelte';
	import { Velocity } from '../selection/velocity.ts';
	import SelectFrame from './SelectFrame.svelte';
	import { optionsEarly } from './select.ts';
	import { SelectState } from './select-state.svelte.ts';
	import WheelPanel from './WheelPanel.svelte';

	const uid = $props.id();
	const theme = useTheme();

	let {
		options,
		value = $bindable(),
		onValueChange,
		disabled = false,
		label,
		optionLabel = String,
		optionValue = optionLabel,
		supporting,
		errorMessage,
		leadingIcon,
		visibleItems = 5,
		infinite = false,
		dragToPick = true,
		variant = 'outlined',
		colours,
		metrics,
		state: held = new SelectState(),
		onValueChangeFinished,
		name,
		id = uid,
		onclick,
		onkeydown,
		...rest
	}: WheelSelectProps<T> = $props();

	$effect.pre(() => {
		if (visibleItems % 2 !== 1) throw new Error(`visibleItems has to be odd, so that a row can be over the field, and not ${visibleItems}.`);
	});

	const usable = $derived(!disabled && options.length > 0);
	const index = $derived(Math.max(0, options.indexOf(value as T)));

	const first = untrack(() => value);
	const early = untrack(() => optionsEarly(id ?? uid));
	if (early?.length) untrack(() => (value = options[early[0]!]));
	onMount(() => {
		if (early?.length) onValueChange?.(options[early[0]!]!);
	});

	function choose(at: number) {
		const option = options[at];
		if (option === undefined || option === value) return;
		value = option;
		onValueChange?.(option);
	}

	/** Opened by a drag, so that it closes by itself once it has been left alone. A press opens it to stay. */
	let passing = $state(false);
	/** A finger is on the field's drag, or on the open wheel. */
	let touched = $state(false);
	let turning = $state(false);
	/** Long enough to read what it stopped at, or to reach in for another flick. */
	const foldAfter = 350;

	const close = () => held.collapse();
	$effect(() => {
		if (!held.expanded) passing = false;
	});
	$effect(() => {
		if (!passing || !held.expanded || touched || turning) return;
		const folding = setTimeout(close, foldAfter);
		return () => clearTimeout(folding);
	});

	let drum = $state<{ grab(): void; pull(by: number): void; letGo(velocity: number): void }>();
	const slop = { mouse: 3, touch: 8 };
	/** The click that a drag ends in is no press. */
	let dragged = false;

	const drags: Attachment<HTMLElement> = (field) => {
		let drag: { id: number; x: number; y: number; velocity: Velocity | undefined } | undefined;
		$effect(() => {
			// A finger going up or down is the wheel's, from the first of it. Sideways is still the page's.
			field.style.touchAction = usable && dragToPick ? 'pan-x' : '';
		});
		const down = (event: PointerEvent) => {
			dragged = false;
			if (!usable || !dragToPick || !event.isPrimary || event.button !== 0) return;
			drag = { id: event.pointerId, x: event.clientX, y: event.clientY, velocity: undefined };
		};
		const move = (event: PointerEvent) => {
			if (event.pointerId !== drag?.id) return;
			const by = event.clientY - drag.y;
			if (!drag.velocity) {
				const across = Math.abs(event.clientX - drag.x);
				if (Math.max(Math.abs(by), across) < (event.pointerType === 'mouse' ? slop.mouse : slop.touch)) return;
				if (across >= Math.abs(by)) {
					drag = undefined;
					return;
				}
				drag.velocity = new Velocity();
				field.setPointerCapture(event.pointerId);
				dragged = touched = true;
				if (!held.expanded) {
					passing = true;
					held.expand();
				}
				// The wheel is there by the time it is turned.
				flushSync();
				drum?.grab();
			}
			drag.y = event.clientY;
			drag.velocity.add(event.clientY, event.timeStamp);
			drum?.pull(by);
		};
		const up = (event: PointerEvent) => {
			if (event.pointerId !== drag?.id) return;
			const { velocity } = drag;
			drag = undefined;
			if (!velocity) return;
			drum?.letGo(event.type === 'pointerup' ? velocity.at(event.timeStamp) : 0);
			touched = false;
		};
		field.addEventListener('pointerdown', down);
		field.addEventListener('pointermove', move);
		field.addEventListener('pointerup', up);
		field.addEventListener('pointercancel', up);
		return () => {
			field.removeEventListener('pointerdown', down);
			field.removeEventListener('pointermove', move);
			field.removeEventListener('pointerup', up);
			field.removeEventListener('pointercancel', up);
		};
	};

	/** Watched, and not handled: a finger on the wheel keeps it open. */
	const watched: Attachment<HTMLElement> = (panel) => {
		const on = (event: Event) => {
			if (event instanceof PointerEvent && event.pointerType !== 'mouse') return;
			touched = true;
		};
		const off = (event: Event) => {
			if (event instanceof PointerEvent ? event.pointerType === 'mouse' : !(event as TouchEvent).touches.length) touched = false;
		};
		panel.addEventListener('touchstart', on, { passive: true });
		panel.addEventListener('touchend', off);
		panel.addEventListener('touchcancel', off);
		panel.addEventListener('pointerdown', on);
		window.addEventListener('pointerup', off);
		window.addEventListener('pointercancel', off);
		return () => {
			panel.removeEventListener('touchstart', on);
			panel.removeEventListener('touchend', off);
			panel.removeEventListener('touchcancel', off);
			panel.removeEventListener('pointerdown', on);
			window.removeEventListener('pointerup', off);
			window.removeEventListener('pointercancel', off);
		};
	};

	function press(event: MouseEvent & { currentTarget: EventTarget & HTMLButtonElement }) {
		if (dragged || !usable) {
			dragged = false;
			event.preventDefault();
			return;
		}
		onclick?.(event);
	}
	/** The keys turn the value from the field, whether or not it is open, and the wheel follows. */
	function keydown(event: KeyboardEvent & { currentTarget: EventTarget & HTMLButtonElement }) {
		onkeydown?.(event);
		if (event.defaultPrevented || !usable || event.ctrlKey || event.metaKey || event.altKey) return;
		const last = options.length - 1;
		const step = (by: number) => (infinite ? wrapped(index + by, options.length) : Math.min(last, Math.max(0, index + by)));
		const keys: Record<string, () => number> = {
			ArrowDown: () => step(1),
			ArrowUp: () => step(-1),
			PageDown: () => step(visibleItems),
			PageUp: () => step(-visibleItems),
			Home: () => 0,
			End: () => last,
		};
		const target = keys[event.key]?.();
		if (target === undefined) return;
		event.preventDefault();
		if (target === index) return;
		choose(target);
		onValueChangeFinished?.();
	}
	/** The focus has gone on to something else, which the wheel would be over. */
	function left(event: FocusEvent) {
		if (event.relatedTarget) close();
	}

	const called = $derived(label ?? (rest['aria-label'] as string | undefined));
</script>

<!--
@component
One of a list, on a wheel that opens out of the field.

```svelte
<WheelSelect label="Passengers" options={[1, 2, 3, 4, 5, 6]} bind:value={passengers} />
```

A press opens it to stay, and a drag up or down on the field turns it at once and
lets it close again. For a run in order, such as a count, a size or a duration,
where the usual change is a step or two. A list of names is a `Select`.
-->
{#snippet panel(list: string, field: () => Rect | undefined)}
	<Overlay
		visible={held.expanded && usable}
		layer="menu"
		scrim="transparent"
		trapFocus={false}
		dismissLabel={theme.strings.closeMenu}
		onDismiss={close}
	>
		<WheelPanel id={list} role="dialog" aria-label={called} {field} reach={(visibleItems - 1) / 2} {@attach watched}>
			<!-- Rows enough to open to either side. The panel shows what fits. -->
			<WheelDrum
				bind:this={drum}
				items={options}
				selectedIndex={index}
				onSelectedIndexChange={choose}
				itemLabel={optionLabel}
				{disabled}
				aria-label={called}
				visibleItems={visibleItems * 2 - 1}
				{infinite}
				onSettled={onValueChangeFinished}
				onMoving={(moving) => (turning = moving)}
				takesFocus={false}
				onChosenPress={close}
			/>
		</WheelPanel>
	</Overlay>
{/snippet}

<SelectFrame
	onblur={left}
	{...rest}
	{uid}
	{id}
	state={held}
	valueLabel={options.length ? optionLabel(options[index]!) : ''}
	valueContent={undefined}
	placeholder=""
	{disabled}
	{label}
	{supporting}
	{errorMessage}
	{leadingIcon}
	chevron={theme.icons.chevronUpDown}
	{variant}
	{colours}
	{metrics}
	{name}
	required={false}
	native={options.map((option, at) => ({ label: optionLabel(option), value: optionValue(option), disabled: false, chosen: at === index }))}
	onnative={([at]) => at !== undefined && choose(at)}
	onreset={() => choose(options.indexOf(first as T))}
	onclick={press}
	onkeydown={keydown}
	data-k-own-drag={usable && dragToPick ? '' : undefined}
	{panel}
	{@attach drags}
/>
