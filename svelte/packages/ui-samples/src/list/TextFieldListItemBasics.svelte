<script lang="ts">
	import { ListGroup, TextFieldListItem } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';

	let name = $state('Perth Underground');
	let note = $state('');
</script>

<!-- A favourite's details, as rows of a group rather than boxes on a page: the
	label at the start and the value at the end, or with no label the field from
	the start, its placeholder saying what goes there. -->
<ListGroup>
	<TextFieldListItem label="Name" bind:value={name} leadingIcon={IconStar} />
	<TextFieldListItem placeholder="Add a note" bind:value={note} supporting="Only you see this" />
</ListGroup>
