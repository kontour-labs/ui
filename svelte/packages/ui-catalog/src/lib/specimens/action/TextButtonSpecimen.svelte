<script lang="ts">
	import { TextButton } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<TextButton {disabled} onclick={onactivate} {...rest}>Forgot your password?</TextButton>
