<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Size', ['bodyLarge', 'titleLarge'])];
</script>

<script lang="ts">
	import { Icon, Span, Text, useTheme, type Tone } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	const size = $derived(values['Size'] as 'bodyLarge' | 'titleLarge');
	const tones: Tone[] = ['neutral', 'info', 'accent', 'success', 'warning', 'danger'];
</script>

<div style="display: grid; gap: 16px; width: min(420px, 100%)">
	<Text as="p" textStyle={size}>The <strong>950</strong> leaves in <Span tone="accent">4 minutes</Span>, <em>not</em> <s>12</s>. Quote <code>NR-204</code>, <mark>before noon</mark>, or see <a href="#stops">the other stops nearby</a>.</Text>
	<Text as="p" textStyle={size}>{#each tones as tone (tone)}<Span {tone}><Icon icon={theme.icons.info} /> {tone}</Span>{' '}{/each}</Text>
	<Text as="p" textStyle={size}>Meet <Span gradient={['accent.solid', 'info.solid']}>Kontour, across its own words</Span> and <Span colour="#c2410c">any colour</Span> in <Span textStyle="titleLarge">4 min</Span></Text>
</div>
