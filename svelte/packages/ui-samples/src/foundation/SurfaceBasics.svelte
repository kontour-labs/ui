<script lang="ts">
	import { Icon, Surface, Text } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
</script>

<!-- No colour on either child: the surface says what is read on its own ground. -->
<Surface containerColour="primary" shape="medium" shadow="low" style="padding: var(--k-spacing-md)">
	<Text>Perth Underground</Text>
	<Icon icon={IconStar} />
</Surface>
