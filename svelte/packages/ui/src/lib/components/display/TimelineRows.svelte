<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import type { HTMLOlAttributes } from 'svelte/elements';
	import type { Length } from '../../theme/css.ts';
	import type { journeyWay } from './timeline-places.svelte.ts';

	export interface TimelineRowsProps extends Omit<HTMLOlAttributes, 'children'> {
		children: Snippet;
		grouped?: boolean;
		/** How many lanes its rail has room for. */
		lanes?: number;
		laneWidth: Length;
		nodeSize: Length;
		gutterWidth: Length;
		way: ReturnType<typeof journeyWay>;
		watched?: Attachment<HTMLElement>;
	}
</script>

<script lang="ts">
	import { provideGroup } from '../../foundation/group-context.ts';
	import { lengthValue, styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { movesRows } from '../list/moves-rows.ts';
	import { provideLeadingColumn } from './leading-column.svelte.ts';
	import { inStep } from './rail-motion.ts';

	let { children, grouped = false, lanes = 1, laneWidth, nodeSize, gutterWidth, way, watched, class: className, style, ...rest }: TimelineRowsProps = $props();

	provideGroup();
	const leads = provideLeadingColumn();
	const motion = useMotion();
</script>

<div
	class={['rows', className]}
	data-k-turning={way.turning}
	style={styles(
		{
			'--_node-size': lengthValue(nodeSize),
			'--_gutter': lengthValue(gutterWidth),
			'--_lane': lengthValue(laneWidth),
			'--_lanes': lanes,
			'--_leading': `${leads.widest}px`,
			'--_between': grouped ? 'var(--k-list-item-spacing)' : '0px',
			...way.styles,
		},
		style,
	)}
	{@attach inStep}
>
	<!-- svelte-ignore a11y_no_redundant_roles (Safari takes a list with no markers for no list) -->
	<ol role="list" {...rest} class="k-group" {@attach watched} {@attach movesRows(motion)}>
		{@render children()}
	</ol>
</div>

<style>
	.rows {
		/* Rows that have gone are drawn under the others as they go. */
		position: relative;
		isolation: isolate;
		width: 100%;
	}
	ol {
		display: flex;
		flex-direction: column;
		gap: var(--_between);
		margin: 0;
		padding: 0;
		list-style: none;
	}
</style>
