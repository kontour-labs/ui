<script lang="ts">
	import { Avatar, AvatarCount, AvatarIcon, AvatarStatus } from '@kontour-labs/ui';
	import { IconCheck } from '@tabler/icons-svelte-runes';
</script>

<Avatar name="Ada Lovelace">
	{#snippet decorations()}
		<AvatarStatus colour="success.solid" aria-label="Online" />
		<AvatarCount value={3} at="topEnd" />
		<AvatarIcon icon={IconCheck} aria-label="Verified" at="bottomStart" />
	{/snippet}
</Avatar>
