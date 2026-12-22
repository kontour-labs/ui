<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Hears its links')];
</script>

<script lang="ts">
	import { MarkdownText, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const notice = 'Services on the **Midland** line are *delayed*. Quote `NR-204`, and see [the timetable](https://www.transperth.wa.gov.au). ~~Platform 2~~ 2 * 3 * 4';
	let heard = $state('');
</script>

<Text as="p"><MarkdownText source={notice} onLinkClick={values['Hears its links'] ? (url) => (heard = url) : undefined} /></Text>
<output><Text>{heard}</Text></output>
