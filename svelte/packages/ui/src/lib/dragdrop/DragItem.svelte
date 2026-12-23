<!-- One of a `DragItems`: its place in the list, and what is lifted out of it. -->
<script lang="ts" generics="T">
	import { untrack, type Snippet } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { useFeedback } from '../interaction/use-feedback.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { radiusValue } from '../theme/css.ts';
	import { Carried } from './carried.ts';
	import { warnNoHost, type DragHost, type DragType, type Handle, type Spec } from './drag-host.svelte.ts';
	import { takesHold } from './drag-source.svelte.ts';
	import type { DragItemScope } from './DragItems.svelte';
	import DragMoves from './DragMoves.svelte';
	import { placeOf, shapeOf, type ListTarget } from './drop-list.svelte.ts';
	import type { DragStart } from './pick-up.ts';

	interface Props {
		target: ListTarget<T>;
		host: DragHost | undefined;
		item: T;
		index: number;
		id: string | number;
		start: DragStart;
		last: boolean;
		/** Whether it is being carried. */
		held: boolean;
		/** Whether it is being carried somewhere that isn't its own place, which has closed. */
		away: boolean;
		/** Where the line goes that says something from outside the page would land beside it. */
		line: 'before' | 'after' | undefined;
		children: Snippet<[item: T, index: number, drag: DragItemScope]>;
	}
	let { target, host, item, index, id, start, last, held, away, line, children }: Props = $props();

	const theme = useTheme();
	const feedback = useFeedback();
	let slot: HTMLElement;
	let carrier: HTMLElement;
	let grip: HTMLElement | undefined;

	const disabled = () => !(target.options.canDrag?.(item) ?? true);
	const spec = (): Spec => ({
		type: target.options.type as unknown as DragType<never>,
		payload: item,
		label: target.options.itemLabel(item),
		from: target,
		index,
	});
	const longPressed = () => feedback.perform('longPress');

	const handle: Handle = {
		get element() {
			return carrier;
		},
		spec,
		lift: (grab, size) => new Carried(carrier, size, grab, radiusValue(shapeOf(target))!),
		settle() {},
		home: () => (slot.isConnected ? placeOf(slot) : undefined),
	};

	const drag: DragItemScope = {
		get isDragging() {
			return host?.session?.handle === handle;
		},
		dragHandle: (element) => {
			if (!host) return;
			grip = element;
			// Something that isn't a control has to be made one, for a keyboard to find it.
			const given = element.matches('button, a[href], [tabindex]') ? {} : { role: 'button', tabindex: '0', 'aria-label': `${theme.strings.pickUp}, ${untrack(() => target.options.itemLabel(item))}` };
			const added = Object.entries(given).filter(([name]) => !element.hasAttribute(name));
			for (const [name, value] of added) element.setAttribute(name, value);
			element.removeAttribute('aria-hidden');
			$effect(() => {
				element.toggleAttribute('data-k-grip', !disabled());
			});
			const stop = takesHold(element, { host, handle, disabled, start: () => 'immediate', grip: true, longPressed });
			return () => {
				stop();
				for (const [name] of added) element.removeAttribute(name);
				element.removeAttribute('data-k-grip');
				if (grip === element) grip = undefined;
			};
		},
	};

	const holds: Attachment<HTMLElement> = (element) => {
		const { elements } = target;
		const key = id;
		const own = {
			slot: element,
			focus: () => grip ?? [...carrier.querySelectorAll<HTMLElement>('a[href], button:not(:disabled), input:not(:disabled), [tabindex]')].find((each) => each.tabIndex >= 0),
		};
		elements.set(key, own);
		if (!host) {
			warnNoHost();
			return () => elements.delete(key);
		}
		untrack(() => host.begin());
		const stop = takesHold(element, { host, handle, disabled, start: () => start, longPressed });
		return () => {
			host.abandon(handle);
			stop();
			// One drawn again under the same key is there already.
			if (elements.get(key) === own) elements.delete(key);
		};
	};
	const size = $derived(held && !away ? host?.session?.size : undefined);
	const inset = $derived(line === undefined ? 0 : line === 'before' ? target.halfGap(index) : 0);
</script>

<div
	bind:this={slot}
	class="slot"
	data-away={away ? '' : undefined}
	data-line={line}
	data-across={target.vertical ? undefined : ''}
	style:width={size && `${size.width}px`}
	style:height={size && `${size.height}px`}
	style:--k-joined-start={index === 0 ? 0 : 1}
	style:--k-joined-end={last ? 0 : 1}
	style:--_inset="{inset}px"
	{@attach holds}
>
	<div bind:this={carrier} class="carrier">
		{@render children(item, index, drag)}
	</div>
	<DragMoves {host} strings={() => theme.strings} {spec} {disabled} />
</div>

<style>
	.slot {
		position: relative;
		flex: none;
		box-sizing: border-box;
	}
	/* Its place has closed up. It is still where it was in the page, for what is in it to be. */
	.slot[data-away] {
		position: absolute;
		width: 0 !important;
		height: 0 !important;
	}

	/* Where something from outside the page would go. */
	.slot[data-line]::before {
		content: '';
		position: absolute;
		z-index: 1;
		inset-inline: 0;
		inset-block-start: calc(var(--_inset) * -1 - 1px);
		height: 2px;
		background: var(--k-colour-accent-solid);
		pointer-events: none;
	}
	.slot[data-line='after']::before {
		inset-block: auto -1px;
	}
	.slot[data-line][data-across]::before {
		inset-block: 0;
		inset-inline: calc(var(--_inset) * -1 - 1px) auto;
		width: 2px;
		height: auto;
	}
	.slot[data-line='after'][data-across]::before {
		inset-inline: auto -1px;
	}
</style>
