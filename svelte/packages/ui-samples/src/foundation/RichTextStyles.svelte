<script lang="ts">
	import { Span, Text } from '@kontour-labs/ui';
</script>

<Text>
	Next train in <Span textStyle="titleLarge">4 min</Span>. Tonight it leaves from
	<mark>platform 3</mark>. Tap on <u>and</u> off.
</Text>

<!-- Nothing holds these two to a contrast. For a colour that means something, use tone. -->
<Text textStyle="headlineSmall">
	Meet <Span gradient={['brand', 'info.solid']}>Kontour</Span>, in <Span colour="info.solid">sky</Span>.
</Text>
