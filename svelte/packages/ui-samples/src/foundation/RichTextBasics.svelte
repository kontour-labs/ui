<script lang="ts">
	import { MarkdownText, Span, Text } from '@kontour-labs/ui';

	// A string that already carries its emphasis: a translated one, most of all,
	// where another language puts the bold word somewhere else.
	const notice =
		'Services on the **Midland** line are *suspended* until 6pm. ' +
		'[Timetables](https://transperth.wa.gov.au)';
</script>

<!-- HTML's own elements, each drawn as the theme has it. -->
<Text>
	The <strong>950</strong> is running <Span tone="warning">12 minutes late</Span>. Scan at the
	<code>SmartRider</code> reader as usual. <a href="/replacement-buses">Replacement buses</a>
</Text>

<Text><MarkdownText source={notice} /></Text>
