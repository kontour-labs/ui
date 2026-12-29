<script lang="ts">
	import { Icon } from '@kontour-labs/ui';
	import { insetsOf, placedX, placedY, type ChartFrame } from './frame.ts';
	import type { ChartColours } from './looks.ts';
	import { pointSize, type Scene } from './draw.ts';
	import Shapes from './Shapes.svelte';
	import Tiles from './Tiles.svelte';

	let { scene, frame, colours, uid }: { scene: Scene; frame: ChartFrame; colours: ChartColours; uid: string } = $props();

	const insets = $derived(insetsOf(frame));
	const box = $derived(`${frame.plot.left} ${frame.plot.top} ${frame.plot.right - frame.plot.left} ${frame.plot.bottom - frame.plot.top}`);
	const patterns = $derived(scene.marks.flatMap((it) => it.pattern ?? []));
	const inked = $derived(scene.behind.flatMap(({ pattern, ink }) => (pattern && ink ? [{ pattern, ink }] : [])));
	/** A symbol on the plot's edge is whole. */
	const room = pointSize;
</script>

<!--
	The drawing. The plot is SVG, and every word on it is HTML, placed from the plot's
	edges: so that a chart that a server drew at a size it guessed is stretched to the
	one it has, and its words are not.
-->
{#snippet layer(name: 'under' | 'over')}
	<svg
		class={name}
		viewBox={box}
		preserveAspectRatio="none"
		style:left="{insets.left}px"
		style:top="{insets.top}px"
		style:width="calc(100% - {insets.left + insets.right}px)"
		style:height="calc(100% - {insets.top + insets.bottom}px)"
	>
		{#if name === 'under'}
			<Tiles {patterns} ink={colours.patternInk} {inked} {uid} />
			<defs>
				<clipPath id="{uid}-plot">
					<rect x={frame.plot.left - room} y={frame.plot.top - room} width={frame.plot.right - frame.plot.left + room * 2} height={frame.plot.bottom - frame.plot.top + room * 2} />
				</clipPath>
				{#if scene.inside}
					{const { left, top, right, bottom } = $derived(scene.inside)}
					{const inside = $derived(`M${left} ${top}H${right}V${bottom}H${left}Z`)}
					<clipPath id="{uid}-inside"><path d={inside} /></clipPath>
					<clipPath id="{uid}-outside"><path d="M-9 -9H{frame.width + 9}V{frame.height + 9}H-9Z{inside}" clip-rule="evenodd" /></clipPath>
				{/if}
			</defs>
			<Shapes shapes={scene.behind} {uid} />
			<g clip-path="url(#{uid}-plot)"><Shapes shapes={scene.marks} {uid} /></g>
		{:else}
			<Shapes shapes={scene.over} {uid} />
		{/if}
	</svg>
{/snippet}

<div class="scene" aria-hidden="true">
	{@render layer('under')}
	{#each scene.written as { words, x, y, alignX, alignY, style, of, opacity, on, backed }, index (index)}
		<span
			class={[`words ${of} ${style === 'title' ? 'k-type-label-medium' : 'k-type-label-small'}`, { cell: on !== undefined, backed }]}
			style:left={placedX(frame, x)}
			style:top={placedY(frame, y)}
			style:translate="{-alignX * 100}% {-alignY * 100}%"
			style:max-width={words.cut ? `${words.width}px` : undefined}
			style:opacity
			style:--_on={on}
			style:color={on === undefined ? colours.label : undefined}
			style:--_ground={backed ? colours.ground : undefined}>{words.text}</span
		>
	{/each}
	{#each scene.pins as { words, icon, colour, left, top, width, height, stem }, index (index)}
		<!-- Apart from the rest of its line, which is stretched with the plot. -->
		<svg style:left={placedX(frame, stem.at)} style:top="{top + height}px" width="1" height={stem.height}><path d="M0 0V{stem.height}" style:stroke={colour} stroke-width={stem.width} stroke-dasharray={stem.dash} /></svg>
		<span
			class="pin k-type-label-small"
			style:left={left + width / 2 <= frame.plot.left ? `${left}px` : `calc(${placedX(frame, left + width / 2)} - ${width / 2}px)`}
			style:top="{top}px"
			style:width="{width}px"
			style:height="{height}px"
			style:background-color={colours.ground}
			style:border-color={colour}
			style:color={words ? colours.label : colour}
		>
			{#if icon}<Icon {icon} size={height - frame.gap / 2} />{:else}<span class="in-pin">{words?.text}</span>{/if}
		</span>
	{/each}
	{#if scene.over.length}{@render layer('over')}{/if}
</div>

<style>
	.scene {
		position: absolute;
		inset: 0;
		pointer-events: none;
		user-select: none;
		-webkit-user-select: none;
	}
	svg {
		position: absolute;
		overflow: visible;
	}
	.words {
		position: absolute;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
	}
	/* On the ground, to be read over whatever it couldn't miss. */
	.backed::before {
		content: '';
		position: absolute;
		z-index: -1;
		inset: 0 calc(var(--k-spacing-xs) / -4);
		border-radius: var(--k-shape-extra-small);
		background-color: var(--_ground);
		opacity: 0.85;
	}
	.backed {
		isolation: isolate;
		overflow: visible;
	}
	/* White or near enough black, whichever reads on it, as the library's contrast rule has it. */
	.cell {
		--_light: clamp(0.006, (0.1926 - 0.2126 * r - 0.7152 * g - 0.0722 * b) * 10000, 1);
		color: color(from var(--_on) srgb-linear var(--_light) var(--_light) var(--_light));
	}
	.pin {
		position: absolute;
		box-sizing: border-box;
		display: flex;
		align-items: center;
		justify-content: center;
		border: var(--k-sizing-divider-thickness) solid;
		border-radius: var(--k-shape-capsule);
		corner-shape: var(--k-corner-shape-capsule);
	}
	.in-pin {
		min-width: 0;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
	}
</style>
