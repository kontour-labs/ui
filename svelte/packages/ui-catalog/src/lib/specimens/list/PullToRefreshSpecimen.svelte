<script lang="ts">
	import { ListGroup, ListItem, PullToRefresh } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<PullToRefresh refreshing onRefresh={() => onactivate?.()} {disabled} {...rest}>
	<ListGroup>
		<ListItem label="Perth Underground" />
		<ListItem label="Elizabeth Quay" />
		<ListItem label="McIver" />
	</ListGroup>
</PullToRefresh>
