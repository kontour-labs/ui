<!--
Parts that say nothing of their own shape or colours, each by itself and then in something
that was told its own. `data-part` is what a part is, and `data-in` what it is in.
-->
<script lang="ts">
	import { ActivityCalendar, Card, ChatBubble, Chip, CircularProgress, DisclosureListItem, ExpandingListItem, Gauge, LinearProgress, ListGroup, ListItem, scrollbar, SelectionRow, StepProgress, Table, Tag, TagGroup, TagGroupItem, Text } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	const rows = [{ route: '950' }, { route: 'T1' }];
</script>

<svelte:head><title>Nested · kui for Svelte</title></svelte:head>

{#snippet part(name: string, inside: string, content: Snippet)}<div data-part={name} data-in={inside}>{@render content()}</div>{/snippet}

{#snippet tag()}<Tag>950</Tag>{/snippet}
{#snippet group()}<TagGroup><TagGroupItem>T1</TagGroupItem><TagGroupItem>Fremantle</TagGroupItem></TagGroup>{/snippet}
{#snippet chip()}<Chip onclick={() => {}}>Buses</Chip>{/snippet}
{#snippet table()}<Table aria-label="Routes" items={rows} columns={[{ title: 'Route', text: (it) => it.route }]} />{/snippet}
{#snippet days()}<ActivityCalendar aria-label="Trips" activity={{ '2026-06-05': 4 }} end={{ year: 2026, month: 6, day: 5 }} weeks={4} />{/snippet}
{#snippet scroller()}<div class="scroller" role="region" aria-label="Stops" tabindex="-1" {@attach scrollbar({ alwaysVisible: true })}><Text>One<br />Two<br />Three<br />Four<br />Five<br />Six</Text></div>{/snippet}
{#snippet line()}<LinearProgress progress={0.5} aria-label="Loaded" />{/snippet}
{#snippet ring()}<CircularProgress progress={0.5} aria-label="Loaded" />{/snippet}
{#snippet steps()}<StepProgress current={1} total={3} />{/snippet}
{#snippet list()}<ListGroup><ListItem label="One" /><ListItem label="Two" /></ListGroup>{/snippet}
{#snippet opens()}<ExpandingListItem label="Lines" expanded><ListItem label="One" /><ListItem label="Two" /></ExpandingListItem>{/snippet}

<main>
	{@render part('tag', 'nothing', tag)}
	{@render part('group', 'nothing', group)}
	{@render part('chip', 'nothing', chip)}
	{@render part('table', 'nothing', table)}
	{@render part('days', 'nothing', days)}
	{@render part('scroller', 'nothing', scroller)}
	{@render part('line', 'nothing', line)}
	{@render part('ring', 'nothing', ring)}
	{@render part('steps', 'nothing', steps)}
	{@render part('list', 'nothing', list)}
	{@render part('opens', 'nothing', opens)}

	<Card variant="outlined" shape="large" border={{ width: 2, colour: '#c0392b' }}>
		{#each [['tag', tag], ['group', group], ['chip', chip]] as const as [name, content] (name)}{@render part(name, 'a card', content)}{/each}
	</Card>
	<ListItem label="Selected" selected>
		{#snippet trailing()}{@render part('tag', 'a row', tag)}{@render part('group', 'a row', group)}{@render part('chip', 'a row', chip)}{/snippet}
	</ListItem>
	<SelectionRow label="Chosen" selected onclick={() => {}}>
		{#snippet trailing()}{@render part('tag', 'a selection row', tag)}{/snippet}
	</SelectionRow>
	<DisclosureListItem label="Opens" expanded>
		{#snippet supporting()}{@render part('tag', 'a header', tag)}{@render part('chip', 'a header', chip)}{/snippet}
		{@render part('tag', 'a row that opens', tag)}{@render part('chip', 'a row that opens', chip)}
	</DisclosureListItem>
	<ChatBubble side="outgoing" shape="large" containerColour="#1b4f72" contentColour="#ffffff">
		{#each [['tag', tag], ['group', group], ['table', table], ['days', days], ['scroller', scroller]] as const as [name, content] (name)}{@render part(name, 'a bubble', content)}{/each}
	</ChatBubble>
	<ChatBubble side="incoming" shape="pill">{#each [['tag', tag], ['days', days], ['scroller', scroller]] as const as [name, content] (name)}{@render part(name, 'a round bubble', content)}{/each}</ChatBubble>
	<Gauge value={0.4} size={260} aria-label="Load" colours={{ track: '#c0392b' }}>
		{#each [['line', line], ['ring', ring], ['steps', steps]] as const as [name, content] (name)}{@render part(name, 'a gauge', content)}{/each}
	</Gauge>
	<ListGroup spacing={24}>{@render part('list', 'a group', list)}{@render part('opens', 'a group', opens)}</ListGroup>
	<ExpandingListItem label="Spaced" expanded spacing={24}>{@render part('list', 'an expanding row', list)}{@render part('opens', 'an expanding row', opens)}</ExpandingListItem>
</main>

<style>
	main {
		display: grid;
		gap: 16px;
		max-width: 480px;
		padding: 16px;
	}
	.scroller {
		height: 60px;
		overflow: auto;
	}
</style>
