<script lang="ts">
	import { ListItem, SwipeActionsState, SwipeToDismiss } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, revealed = false, ...rest }: SpecimenProps & { revealed?: boolean } = $props();
	// svelte-ignore state_referenced_locally
	const state = new SwipeActionsState({ initialValue: revealed ? 'end' : 'resting' });
</script>

<SwipeToDismiss onDismissRequest={() => onactivate?.()} label="Remove" icon={IconStar} {disabled} {state} {...rest}>
	<ListItem label="Elizabeth Quay Station" supporting="Fremantle Line · Platform 2" />
</SwipeToDismiss>
