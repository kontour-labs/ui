<script lang="ts">
	import { Avatar, Select, Text } from '@kontour-labs/ui';
	import { household } from './stand-ins.ts'; // not shown

	let rider: (typeof household)[number] | undefined = $state.raw(household[0]);
</script>

<!--
	A face, a name and a home stop in the menu; the face and the name in the
	field, so it stands as tall as the fields beside it. The name is still
	what a screen reader says for either, whatever the snippet draws.
-->
<Select
	bind:value={rider}
	options={household}
	label="Booked for"
	optionLabel={(person) => person.name}
>
	{#snippet valueContent(person)}
		<Avatar name={person.name} size="xSmall" />
		{person.name}
	{/snippet}
	{#snippet optionContent(person)}
		<Avatar name={person.name} size="small" />
		<span class="words">
			<Text as="span">{person.name}</Text>
			<Text as="span" textStyle="bodySmall" colour="contentMuted">{person.home}</Text>
		</span>
	{/snippet}
</Select>

<style>
	.words {
		display: grid;
	}
</style>
