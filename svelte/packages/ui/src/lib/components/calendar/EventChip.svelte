<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import type { HTMLAttributes } from 'svelte/elements';
	import { fillPattern } from '../../foundation/fill-pattern.ts';
	import '../../interaction/press.css';
	import '../../theme/tone.css';
	import { press } from '../../interaction/press.ts';
	import type { Counted, EventPresentation } from './calendar-event.ts';
	import { drawnOn, useCalendar } from './calendar-scope.svelte.ts';
	import EventContent from './EventContent.svelte';
	import { eventDescription } from './event-words.ts';

	interface Props extends HTMLAttributes<HTMLElement> {
		at: Counted;
		presentation: EventPresentation;
		/** Whether it is cut at either end, by the day, the week or the page: it is square there. */
		cutStart?: boolean;
		cutEnd?: boolean;
		/** The copy an edit carries, which isn't a control. */
		ghost?: boolean;
		/** Laid over another, and ringed in the page's colour so that the two can be told apart. */
		stacked?: boolean;
		/** Whether Tab stops here: on the day the keyboard is on. */
		reachable?: boolean;
		/** The day whose list it is in, for one that is. */
		listedOn?: number;
	}

	let { at, presentation, cutStart = false, cutEnd = false, ghost = false, stacked = false, reachable = true, listedOn, class: className, ...rest }: Props = $props();

	const scope = useCalendar('An event');
	const { given, edit } = scope;

	const event = $derived(at.event);
	const drawn = $derived({ at, presentation, listedOn });
	const carried = $derived(!ghost && edit.live && edit.at?.event.id === event.id);
	const faded = $derived(!ghost && !carried && scope.focus !== undefined && scope.focus !== event.id);
	const movable = $derived(scope.movable(event));
	const edges = $derived(!ghost && presentation !== 'line' && listedOn === undefined && scope.resizable(event));
	const acts = $derived(!given.disabled && (!!given.onEventClick || movable || scope.resizable(event) || scope.deletable(event)));
	const adjusting = $derived(scope.active === event.id);

	const knows: Attachment<HTMLElement> = (element) => {
		drawnOn.set(element, drawn);
	};
</script>

{#snippet inside()}
	<span class="ground" style={presentation === 'line' ? undefined : fillPattern(event.pattern ?? 'solid', 'color-mix(in srgb, currentColor 22%, transparent)')}>
		<!-- `aria-hidden`, because the event is named by all of it, in words. -->
		<span class="content" aria-hidden="true">
			{#if given.eventContent}{@render given.eventContent(event, presentation)}{:else}<EventContent {event} {presentation} />{/if}
		</span>
	</span>
	{#if edges && !cutStart}<span class="edge" data-edge="start" data-on={adjusting ? '' : undefined}></span>{/if}
	{#if edges && !cutEnd}<span class="edge" data-edge="end" data-on={adjusting ? '' : undefined}></span>{/if}
{/snippet}

{#if ghost}
	<span {...rest} class={['event', presentation, className]} aria-hidden="true" data-k-tone={event.tone ?? 'accent'} data-ghost data-cut-start={cutStart ? '' : undefined} data-cut-end={cutEnd ? '' : undefined}>
		{@render inside()}
	</span>
{:else}
	<!-- Something that can be done with it makes it a button, and without that it is only read. -->
	<svelte:element
		this={acts ? 'button' : 'div'}
		{...rest}
		class={['event', presentation, acts && 'k-press k-focus-ring', className]}
		type={acts ? 'button' : undefined}
		role={acts ? undefined : 'img'}
		aria-label={eventDescription(event, given.formats, given.strings)}
		aria-pressed={carried && !edit.pointer && !scope.menu ? 'true' : undefined}
		tabindex={acts ? (reachable || carried ? 0 : -1) : undefined}
		data-k-tone={event.tone ?? 'accent'}
		data-event={event.id}
		data-carried={carried ? '' : undefined}
		data-faded={faded ? '' : undefined}
		data-stacked={stacked ? '' : undefined}
		data-movable={movable ? '' : undefined}
		data-cut-start={cutStart ? '' : undefined}
		data-cut-end={cutEnd ? '' : undefined}
		{@attach knows}
		{@attach acts ? press : undefined}
	>
		{@render inside()}
	</svelte:element>
{/if}

<style>
	.event {
		box-sizing: border-box;
		display: block;
		margin: 0;
		border: 0;
		padding: 0;
		background: none;
		text-align: start;
		-webkit-touch-callout: none;
		user-select: none;
		-webkit-user-select: none;
	}
	.event:not(button) {
		cursor: default;
	}
	.event[data-ghost] {
		pointer-events: none;
	}
	.block {
		--_press-scale: 1;
		--_corner: var(--k-shape-extra-small);
		corner-shape: var(--k-corner-shape);
		color: var(--k-tone-on-container);
	}
	.bar,
	.line {
		--_press-scale: 1;
		--_corner: var(--k-shape-pill);
		corner-shape: var(--k-corner-shape-capsule);
	}
	.event {
		border-radius: var(--_corner);
	}
	.bar {
		color: var(--k-tone-on-solid);
	}
	.line {
		color: var(--k-colour-content);
	}
	/* Round where the event ends, and square where only the day, the week or the page does. */
	.block[data-cut-start] {
		border-start-start-radius: 0;
		border-start-end-radius: 0;
	}
	.block[data-cut-end] {
		border-end-start-radius: 0;
		border-end-end-radius: 0;
	}
	.bar[data-cut-start] {
		border-start-start-radius: 0;
		border-end-start-radius: 0;
	}
	.bar[data-cut-end] {
		border-start-end-radius: 0;
		border-end-end-radius: 0;
	}

	.ground {
		position: absolute;
		inset: 0;
		display: block;
		box-sizing: border-box;
		overflow: clip;
		border-radius: inherit;
		corner-shape: inherit;
		transition: opacity var(--k-motion-tween-default);
	}
	.content {
		position: absolute;
		inset: 0;
		/* A bar's title keeps its place on screen as the pages it runs over go by. */
		translate: calc(var(--_run, 0) * 100% * var(--k-direction, 1));
		display: block;
		container-type: size;
	}
	.block > .ground {
		background-color: var(--k-tone-container);
	}
	.block > .ground::after,
	.bar > .ground::after,
	[data-ghost] > .ground::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--k-sizing-border-width) solid var(--k-tone-border);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}
	.bar > .ground {
		background-color: var(--k-tone-solid);
	}
	/* A solid bar needs an edge only at high contrast. */
	.bar > .ground::after {
		opacity: var(--k-high-contrast, 0);
	}
	[data-ghost] > .ground::after {
		border: var(--k-sizing-border-width-strong) solid var(--k-tone-solid);
		opacity: 1;
	}
	.line[data-ghost] > .ground {
		background-color: var(--k-tone-container);
	}
	[data-stacked] > .ground {
		overflow: visible;
		box-shadow: 0 0 0 var(--k-sizing-border-width-strong) var(--k-colour-surface);
	}

	/* What an edit carries is still where it was, faded, and so is all else in the hours while one is held. */
	[data-carried] > .ground {
		opacity: 0.4;
	}
	[data-faded] > .ground {
		opacity: 0.35;
	}
	/* Put down, it takes its copy's place at once. */
	.event:not([data-carried], [data-faded]) > .ground {
		transition: opacity var(--k-motion-tween-default);
	}

	@media (hover: hover) {
		[data-movable] {
			cursor: grab;
		}
	}

	.edge {
		position: absolute;
		display: none;
		z-index: 1;
	}
	.block > .edge {
		inset-inline: 0;
		height: min(10px, 34%);
		cursor: ns-resize;
	}
	.block > [data-edge='start'] {
		top: 0;
	}
	.block > [data-edge='end'] {
		bottom: 0;
	}
	.bar > .edge {
		inset-block: 0;
		width: min(10px, 34%);
		cursor: ew-resize;
	}
	.bar > [data-edge='start'] {
		inset-inline-start: 0;
	}
	.bar > [data-edge='end'] {
		inset-inline-end: 0;
	}
	/* A mouse has the edges always, by its cursor. */
	@media (hover: hover) and (pointer: fine) {
		.edge {
			display: block;
		}
	}
	/* And a finger once it has asked to adjust them, with something to see. */
	.edge[data-on] {
		display: block;
		touch-action: none;
	}
	.edge[data-on]::after {
		content: '';
		position: absolute;
		box-sizing: border-box;
		border: 1px solid var(--k-colour-surface);
		border-radius: 3px;
		background: var(--k-tone-solid);
	}
	.block > .edge[data-on]::after {
		inset-inline-start: calc(50% - 13px);
		width: 26px;
		height: 6px;
	}
	.block > [data-edge='start'][data-on]::after {
		top: -3px;
	}
	.block > [data-edge='end'][data-on]::after {
		bottom: -3px;
	}
	.bar > .edge[data-on]::after {
		top: calc(50% - 7px);
		width: 6px;
		height: 14px;
	}
	.bar > [data-edge='start'][data-on]::after {
		inset-inline-start: -3px;
	}
	.bar > [data-edge='end'][data-on]::after {
		inset-inline-end: -3px;
	}
</style>
