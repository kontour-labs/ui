<script lang="ts">
	import { FileField, FileTypes, type PickedFile } from '@kontour-labs/ui';

	let photos: readonly PickedFile[] = $state.raw([]);
</script>

<!-- Several add up, a chip each; a file already there is not added twice. -->
<FileField bind:files={photos} label="Photos" types={FileTypes.of('image/*')} multiple />
