<script lang="ts">
	import { Text, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
</script>

<Text>{theme.formats.date({ year: 2026, month: 6, day: 5 }, 'medium')}</Text>
<Text>{theme.formats.integer(12345)}</Text>
<Text>{theme.formats.relativeTime(-5, 'minute')}</Text>
