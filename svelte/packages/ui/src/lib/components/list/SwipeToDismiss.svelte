<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Colour, Shape } from '../../theme/css.ts';
	import type { SwipeActionsState } from './swipe-actions-state.svelte.ts';

	export interface SwipeToDismissProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The row. */
		children: Snippet;
		/** What dismissing it does. Take the row out of the list here. */
		onDismissRequest: () => void;
		/** What that is called, on the button and to a screen reader. */
		label: string;
		/** The glyph that shows behind the row as it moves aside. */
		icon: IconSource;
		/** The button's ground. */
		containerColour?: Colour;
		/** Whether the row stays put, and offers to be dismissed by nobody. */
		disabled?: boolean;
		/** Where the row is, for one that is opened or closed by something other than a finger. */
		state?: SwipeActionsState;
		/** The row's corners. In a `ListGroup` they are the group's. */
		shape?: Shape;
		/** The button's corners, which in a group are still a lone row's. */
		actionShape?: Shape;
		/** Whether a full swipe draws a tick before the row is dismissed. */
		fullSwipeConfirmation?: boolean;
	}
</script>

<script lang="ts">
	import SwipeActions from './SwipeActions.svelte';

	let { onDismissRequest, label, icon, containerColour = 'danger.solid', fullSwipeConfirmation = true, ...rest }: SwipeToDismissProps = $props();
</script>

<!--
@component
A row that is swiped away: a `SwipeActions` with the one action, at its trailing
edge.

```svelte
<SwipeToDismiss label="Remove" icon={IconTrash} onDismissRequest={() => remove(stop)}>
	<ListItem label={stop.name} />
</SwipeToDismiss>
```

It is quick to do by accident, so offer to undo it, in a toast.
-->
<SwipeActions {...rest} {fullSwipeConfirmation} end={[{ label, icon, containerColour, onAction: onDismissRequest }]} />
