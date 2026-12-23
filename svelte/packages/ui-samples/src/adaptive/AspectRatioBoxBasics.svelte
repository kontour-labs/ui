<script lang="ts">
	import { AspectRatioBox } from '@kontour-labs/ui';
	import { story } from './stand-ins.ts'; // not shown
</script>

<!-- The space is reserved before the photo arrives, so nothing below it moves
	when it does, which is the whole point. -->
<AspectRatioBox
	ratio={16 / 9}
	style="border-radius: var(--k-shape-medium); background: var(--k-colour-surface-sunken)"
>
	<img src={story.coverUrl} alt={story.coverDescription} style="width: 100%" />
</AspectRatioBox>
