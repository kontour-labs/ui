<script lang="ts">
	import { Icon, Kbd, KbdIcons, Text } from '@kontour-labs/ui';
</script>

<!-- The icon rather than the "⌘" character, which lands wherever its font
	draws it. An icon lands in the middle of the cap. -->
<Kbd><Icon icon={KbdIcons.Command} /></Kbd>
<Kbd>K</Kbd>
<Text textStyle="bodySmall">opens the command palette</Text>
