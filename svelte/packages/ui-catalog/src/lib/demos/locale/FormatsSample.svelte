<!-- One of everything the formats write, and a phrase from the strings round a count. -->
<script lang="ts">
	import { bidiIsolated, Text, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
	const date = { year: 2026, month: 6, day: 9 };
	const time = { hour: 14, minute: 5 };

	const rows = $derived.by(() => {
		const { formats, strings } = theme;
		return [
			['Number', formats.integer(1234567)],
			['Percentage', formats.percent(0.425, 1)],
			['Money', formats.currency(1234.5, 'EUR')],
			['Date', formats.date(date, 'full')],
			['Time', formats.time(time)],
			['Both', formats.dateTime(date, time)],
			['From now', formats.relativeTime(-5, 'minute')],
			['List', formats.list(['Perth', 'Fremantle', 'Joondalup'])],
			['Phrase', strings.pageOfCount(formats.quantity(2), formats.quantity(1000))],
			['Isolated', bidiIsolated(`+${formats.integer(3)}`)],
		] as const;
	});
</script>

<dl>
	{#each rows as [name, value] (name)}
		<dt><Text textStyle="labelSmall" colour="contentMuted" lang="en" dir="auto">{name}</Text></dt>
		<dd><Text>{value}</Text></dd>
	{/each}
</dl>

<style>
	dl {
		display: grid;
		grid-template-columns: auto 1fr;
		align-items: baseline;
		gap: 12px 24px;
		margin: 0;
	}
	dd {
		margin: 0;
	}
</style>
