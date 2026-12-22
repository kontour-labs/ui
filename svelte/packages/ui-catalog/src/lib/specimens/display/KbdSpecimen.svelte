<script lang="ts">
	import { Icon, Kbd, KbdIcons } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<Kbd {...rest}><Icon icon={KbdIcons.Command} />K</Kbd>
