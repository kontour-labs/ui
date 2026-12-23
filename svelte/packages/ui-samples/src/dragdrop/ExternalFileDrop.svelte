<script lang="ts">
	import { DragItems, dropList, DropListState, ExternalDrops, FileTypes, ListItem, type PickedFile } from '@kontour-labs/ui';
	import { attachmentType } from './stand-ins.ts'; // not shown

	let attachments = $state.raw<PickedFile[]>([]);

	// Its own rows move within it; files from outside the page land in it too.
	const list = new DropListState({
		type: attachmentType,
		items: () => attachments,
		key: (file) => file.name,
		label: 'Attachments',
		itemLabel: (file) => file.name,
		onDrop: ({ payload, index, fromIndex }) => (attachments = attachments.toSpliced(fromIndex!, 1).toSpliced(index, 0, payload)),
		external: ExternalDrops.files(
			// Where it was let go, or the end.
			(files, index) => (attachments = attachments.toSpliced(index ?? attachments.length, 0, ...files)),
			{ types: FileTypes.of('image/*', '.pdf') },
		),
	});
</script>

<div style="min-height: 160px" {@attach dropList(list)}>
	<DragItems state={list}>
		{#snippet children(file)}<ListItem label={file.name} />{/snippet}
	</DragItems>
</div>
