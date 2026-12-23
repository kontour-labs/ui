<!-- A pane of the tabs demo: its strip, and under it the open document's page, joined to its tab. -->
<script lang="ts" module>
	import type { IconSource } from '@kontour-labs/ui';

	export interface OpenDocument {
		id: string;
		title: string;
		icon: IconSource;
	}
</script>

<script lang="ts">
	import { DocumentTabs, DragType, Icon, MenuDivider, MenuItem, Surface, Text, type DropEvent } from '@kontour-labs/ui';
	import { IconPlus } from '@tabler/icons-svelte-runes';

	interface Props {
		label: string;
		page: string;
		documents: readonly OpenDocument[];
		type: DragType<OpenDocument>;
		closes: boolean;
		adds: boolean;
		middleClick: boolean;
		split: boolean;
		make: (title: string, icon: IconSource) => OpenDocument;
		onDrop: (drop: DropEvent<OpenDocument>) => void;
	}
	let { label, page, documents = $bindable(), type, closes, adds, middleClick, split, make, onDrop }: Props = $props();

	let open = $state.raw<OpenDocument | undefined>(documents[0]);
	/** Last first, for "Reopen closed tab". */
	let closed = $state.raw<OpenDocument[]>([]);
	// A tab carried away to the other pane takes its page with it: the first opens.
	const shown = $derived(open && documents.includes(open) ? open : documents[0]);

	function close(...closing: OpenDocument[]) {
		const was = shown;
		const at = documents.findIndex((it) => it === was);
		documents = documents.filter((it) => !closing.includes(it));
		closed = [...closing.toReversed(), ...closed];
		if (was && closing.includes(was)) open = documents[at] ?? documents.at(-1);
	}
	function add(made: OpenDocument, at = documents.length) {
		documents = documents.toSpliced(at, 0, made);
		open = made;
	}
	function reopen() {
		const [last, ...others] = closed;
		if (!last) return;
		closed = others;
		add(last);
	}
	const untitled = () => add(make('Untitled', IconPlus));
</script>

<div class="pane">
	<DocumentTabs
		aria-label={label}
		items={documents}
		key={(it) => it.id}
		itemLabel={(it) => it.title}
		bind:value={() => shown, (it) => (open = it)}
		{type}
		movesBetweenStrips={split}
		{onDrop}
		onClose={closes ? (it) => close(it) : undefined}
		onAdd={adds ? untitled : undefined}
		closeOnMiddleClick={middleClick}
		panelId={() => page}
	>
		{#snippet leading(document)}<Icon icon={document.icon} />{/snippet}
		{#snippet tabMenu(document)}
			{const at = $derived(documents.indexOf(document))}
			<MenuItem label="Duplicate" onclick={() => add(make(document.title, document.icon), at + 1)} />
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
			<MenuItem label="New tab" onclick={untitled} />
			<MenuItem label="Reopen closed tab" disabled={closed.length === 0} onclick={reopen} />
		{/snippet}
	</DocumentTabs>
	<Surface containerColour="surface" class="page" id={page} role="tabpanel" aria-label={shown?.title ?? 'Nothing open'} tabindex={0}>
		<Text textStyle="titleMedium">{shown?.title ?? 'Nothing open'}</Text>
	</Surface>
</div>

<style>
	.pane {
		flex: 1;
		min-width: 0;
	}
	.pane :global(.page) {
		box-sizing: border-box;
		width: 100%;
		height: 160px;
		padding: var(--k-spacing-md);
	}
</style>
