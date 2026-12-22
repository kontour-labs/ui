<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const also = ['PseudoLocalised'];

	export const knobs = [
		choice('Pseudo-locale', ['off', 'accented', 'bidi', 'tall']),
		choice('Locale', ['the page’s', 'en-US', 'de-DE', 'ja-JP', 'ar-EG', 'hi-IN', 'th-TH']),
		choice('Hour cycle', ['h11', 'h12', 'h23', 'h24'], 'h23'),
		choice('Date order', ['dayMonthYear', 'monthDayYear', 'yearMonthDay']),
	];
</script>

<script lang="ts">
	import { KontourTheme, localeFormats, PseudoLocalised, useTheme, type DateOrder, type HourCycle, type PseudoLocale } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import FormatsSample from './FormatsSample.svelte';

	let { values }: { values: KnobValues } = $props();

	const theme = useTheme();
	const locale = $derived(values['Locale'] === 'the page’s' ? undefined : (values['Locale'] as string));
	const formats = $derived(
		(locale ? localeFormats(locale) : theme.formats).withConventions({
			hourCycle: values['Hour cycle'] as HourCycle,
			dateOrder: values['Date order'] as DateOrder,
		}),
	);
</script>

<KontourTheme {locale} {formats}>
	{#if values['Pseudo-locale'] === 'off'}
		<FormatsSample />
	{:else}
		<PseudoLocalised mode={values['Pseudo-locale'] as PseudoLocale}><FormatsSample /></PseudoLocalised>
	{/if}
</KontourTheme>
