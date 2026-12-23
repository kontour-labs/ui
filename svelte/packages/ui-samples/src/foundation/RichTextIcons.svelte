<script lang="ts">
	import { Icon, Span, Text } from '@kontour-labs/ui';
	import { IconAlertTriangle, IconClock } from '@tabler/icons-svelte-runes';
</script>

<!-- The words already explain this one, so a screen reader skips it. -->
<Text><Icon icon={IconClock} /> Every 15 minutes until 7pm</Text>

<!-- This one says something they don't, and is read in its place in the sentence. -->
<Text>
	Route 950
	<Span tone="warning"><Icon icon={IconAlertTriangle} aria-label="disrupted" /> 12 minutes late</Span>
</Text>
