<script lang="ts">
	import { Icon, KeyValueItem, KeyValueList } from '@kontour-labs/ui';
	import { IconCheck } from '@tabler/icons-svelte-runes';
</script>

<KeyValueList>
	<KeyValueItem label="Operator" value="Transperth" />
	<KeyValueItem label="Platform" value="2" />
	<KeyValueItem label="Fare" value="$3.20" />
	<!-- An icon has no words in it, so the row says what to announce instead. -->
	<KeyValueItem label="Accessible" announcement="yes"><Icon icon={IconCheck} /></KeyValueItem>
</KeyValueList>
