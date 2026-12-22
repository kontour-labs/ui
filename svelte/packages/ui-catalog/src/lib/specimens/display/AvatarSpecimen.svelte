<script lang="ts">
	import { Avatar, AvatarCount, AvatarGroup, AvatarStatus } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<div style="display: flex; flex-wrap: wrap; gap: 12px; {style ?? ''}" {...rest}>
	<Avatar name="Ada Lovelace" />
	<Avatar name="Ada Lovelace">
		{#snippet decorations()}
			<AvatarStatus colour="success.solid" aria-label="Online" />
			<AvatarCount value={3} />
		{/snippet}
	</Avatar>
	<Avatar />
	<AvatarGroup names={['Ada Lovelace', 'Grace Hopper', 'Alan Turing', 'Ken Thompson']} />
</div>
