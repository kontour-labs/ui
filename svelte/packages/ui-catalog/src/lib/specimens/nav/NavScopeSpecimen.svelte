<script lang="ts">
	import { NavGroup, NavItem, NavRail } from '@kontour-labs/ui';
	import { IconRoute } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<NavRail {...rest} expanded expandedWidth={240} revealSelected={false} style="{style}; height: 128px">
	<NavGroup label="Lines" key="lines" icon={IconRoute} {disabled} bind:expanded={() => false, () => {}} onExpandedChange={onactivate}>
		<NavItem label="Joondalup" key="joondalup" selected={false} />
	</NavGroup>
</NavRail>
