<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Close buttons', true), flag('Add button', true), flag('Middle click closes', true)];
</script>

<script lang="ts">
	import { DocumentTabs, Icon, MenuDivider, MenuItem, Surface, Text, type IconSource } from '@kontour-labs/ui';
	import { IconAlertTriangle, IconClock, IconMap, IconPlus, IconTicket } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	interface OpenDocument {
		id: string;
		title: string;
		icon: IconSource;
	}

	let { values }: { values: KnobValues } = $props();
	const closes = $derived(values['Close buttons'] === true);

	let next = 4;
	const first: OpenDocument[] = [
		{ id: '0', title: 'Timetable', icon: IconClock },
		{ id: '1', title: 'Fares', icon: IconTicket },
		{ id: '2', title: 'Route map', icon: IconMap },
		{ id: '3', title: 'Service alerts', icon: IconAlertTriangle },
	];
	let documents = $state.raw(first);
	let open = $state.raw<OpenDocument | undefined>(first[0]);
	/** Last first, for "Reopen closed tab". */
	let closed = $state.raw<OpenDocument[]>([]);

	function close(...closing: OpenDocument[]) {
		const at = documents.findIndex((it) => it === open);
		documents = documents.filter((it) => !closing.includes(it));
		closed = [...closing.toReversed(), ...closed];
		if (open && closing.includes(open)) open = documents[at] ?? documents.at(-1);
	}
	function add(title: string, icon: IconSource, at = documents.length) {
		const made = { id: String(next++), title, icon };
		documents = documents.toSpliced(at, 0, made);
		open = made;
	}
	function reopen() {
		const [last, ...others] = closed;
		if (!last) return;
		closed = others;
		documents = [...documents, last];
		open = last;
	}
</script>

<div class="demo">
	<DocumentTabs
		aria-label="Open documents"
		items={documents}
		key={(it) => it.id}
		itemLabel={(it) => it.title}
		bind:value={open}
		onDrop={({ payload, index }) => (documents = documents.filter((it) => it !== payload).toSpliced(index, 0, payload))}
		onClose={closes ? (it) => close(it) : undefined}
		onAdd={values['Add button'] === true ? () => add('Untitled', IconPlus) : undefined}
		closeOnMiddleClick={values['Middle click closes'] === true}
		panelId={() => 'document'}
	>
		{#snippet leading(document)}<Icon icon={document.icon} />{/snippet}
		{#snippet tabMenu(document)}
			{const at = $derived(documents.indexOf(document))}
			<MenuItem label="Duplicate" onclick={() => add(document.title, document.icon, at + 1)} />
			<MenuDivider />
			<MenuItem
				label="Close others"
				disabled={!closes || documents.length < 2}
				onclick={() => {
					close(...documents.filter((it) => it !== document));
					open = document;
				}}
			/>
			<MenuItem label="Close to the right" disabled={!closes || at >= documents.length - 1} onclick={() => close(...documents.slice(at + 1))} />
		{/snippet}
		{#snippet addMenu()}
			<MenuItem label="New tab" onclick={() => add('Untitled', IconPlus)} />
			<MenuItem label="Reopen closed tab" disabled={closed.length === 0} onclick={reopen} />
		{/snippet}
	</DocumentTabs>
	<Surface containerColour="surface" class="page" id="document" role="tabpanel" aria-label={open?.title ?? 'Nothing open'} tabindex={0}>
		<Text textStyle="titleMedium">{open?.title ?? 'Nothing open'}</Text>
	</Surface>
</div>

<style>
	.demo {
		width: 100%;
	}
	.demo :global(.page) {
		box-sizing: border-box;
		width: 100%;
		height: 160px;
		padding: var(--k-spacing-md);
	}
</style>
