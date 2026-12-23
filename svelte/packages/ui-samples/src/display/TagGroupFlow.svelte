<script lang="ts">
	import { TagGroup, TagGroupItem } from '@kontour-labs/ui';
</script>

<!-- Each part an arrow into the next: where something is in its process. -->
<TagGroup join="flow">
	<TagGroupItem>Draft</TagGroupItem>
	<TagGroupItem tone="info">Review</TagGroupItem>
	<TagGroupItem tone="success">Published</TagGroupItem>
</TagGroup>
