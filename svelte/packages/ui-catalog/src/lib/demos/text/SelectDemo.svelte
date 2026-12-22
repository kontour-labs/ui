<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['SelectState'];
	export const knobs = [
		choice('Variant', ['outlined', 'filled', 'plain']),
		flag('Offer Other'),
		flag('Option content'),
		flag('Long'),
		flag('Error'),
		flag('Required'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { Avatar, Button, Select, SelectState, Text, type TextFieldVariant } from '@kontour-labs/ui';
	import { IconCalendar, IconClock, IconFlag } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const few = [
		{ name: 'Leave now', icon: IconClock },
		{ name: 'Depart at', icon: IconCalendar },
		{ name: 'Arrive by', icon: IconFlag },
		{ name: 'Last service', icon: IconClock, off: true },
	];
	type Departure = { name: string; icon: typeof IconClock; off?: boolean };
	const many: Departure[] = Array.from({ length: 60 }, (_, index) => ({ name: `Platform ${index + 1}`, icon: IconFlag }));

	const options: Departure[] = $derived(values['Long'] ? many : few);
	let picked = $state.raw<Departure | undefined>(few[0]);
	const shown = $derived(picked && options.includes(picked) ? picked : values['Long'] ? many[40] : undefined);
	let other = $state<string | null>(null);
	const list = new SelectState();
	let sent = $state('');
</script>

{#snippet drawn(option: Departure)}<Avatar name={option.name} size="xSmall" /><Text as="span">{option.name}</Text>{/snippet}

<form
	class="demo"
	aria-label="Trip"
	onsubmit={(event) => {
		event.preventDefault();
		sent = new URLSearchParams(new FormData(event.currentTarget) as unknown as Record<string, string>).toString();
	}}
>
	<Select
		{options}
		bind:value={() => shown, (now) => (picked = now)}
		bind:otherText={() => (values['Offer Other'] ? other : undefined), (now) => (other = now ?? null)}
		state={list}
		name="when"
		label="When"
		optionLabel={(option) => option.name}
		optionIcon={(option) => option.icon}
		optionDisabled={(option) => option.off === true}
		optionContent={values['Option content'] ? drawn : undefined}
		variant={values['Variant'] as TextFieldVariant}
		supporting="Times are local"
		errorMessage={values['Error'] ? 'Choose a time' : undefined}
		required={values['Required'] === true}
		disabled={values['Disabled'] === true}
	/>
	<div class="row">
		<Button type="submit" size="small" variant="secondary">Send</Button>
		<Button type="reset" size="small" variant="ghost">Reset</Button>
		<Button size="small" variant="ghost" onclick={() => list.expand()}>Open the list</Button>
	</div>
	<Text textStyle="bodySmall" role="status">{sent}</Text>
</form>

<style>
	.demo {
		display: grid;
		gap: var(--k-spacing-sm);
		width: min(100%, 360px);
	}
	.row {
		display: flex;
		flex-wrap: wrap;
		gap: var(--k-spacing-xs);
	}
</style>
