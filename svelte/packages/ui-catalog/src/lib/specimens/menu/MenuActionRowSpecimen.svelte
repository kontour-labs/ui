<script lang="ts">
	import { MenuAction, MenuActionRow } from '@kontour-labs/ui';
	import { IconCopy, IconShare } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, disabled, style, ...rest }: SpecimenProps = $props();
</script>

<MenuActionRow {...rest} style="max-width: 260px; {style ?? ''}">
	<MenuAction label="Copy" icon={IconCopy} {disabled} onclick={onactivate} />
	<MenuAction label="Share" icon={IconShare} {disabled} onclick={onactivate} />
</MenuActionRow>
