<script lang="ts">
	import { Avatar, AvatarGroup } from '@kontour-labs/ui';
</script>

<!-- Initials from the name, so a missing photo is still a person rather than
	a grey circle. `image` wins when there is one. -->
<Avatar name="Ada Lovelace" size="large" />

<!-- The overflow count is part of the accessible name, not a decoration:
	"+3" read out of context tells a screen-reader user nothing. -->
<AvatarGroup names={['Ada Lovelace', 'Grace Hopper', 'Alan Turing', 'Ken Thompson']} />
