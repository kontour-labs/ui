<script lang="ts">
	import { Icon } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
</script>

<!-- Beside a label that already says the same thing, so a screen reader passes over it. -->
<Icon icon={IconStar} />

<!-- One that carries the meaning on its own describes itself. -->
<Icon icon={IconStar} aria-label="Favourite" size="var(--k-sizing-icon-large)" />
