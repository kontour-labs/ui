<script lang="ts">
	import { BranchTimeline, TimelineRow } from '@kontour-labs/ui';
	import { commits, openCommit } from './stand-ins.ts'; // not shown
</script>

<!--
	Only which commit comes from which: the lanes are laid out from that. The
	merge's second parent opens a lane of its own, which closes back into the
	commit it forked from.
-->
<BranchTimeline items={commits} key={(commit) => commit.sha} parents={(commit) => commit.parents}>
	{#snippet children(commit)}
		<!-- Each commit is a row, as a TimelineList's stop is. -->
		<TimelineRow label={commit.message} supporting="{commit.author} · {commit.sha}" onclick={() => openCommit(commit)} />
	{/snippet}
</BranchTimeline>
