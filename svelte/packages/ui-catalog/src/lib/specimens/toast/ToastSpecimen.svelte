<script lang="ts">
	import { OverlayHost, ToastHost, ToastHostState } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, disabled: _, ...rest }: SpecimenProps = $props();

	const toasts = new ToastHostState();
	toasts.show('Trip saved to favourites.', { actionLabel: 'Undo', onAction: () => onactivate?.(), duration: 60_000 });
</script>

<!-- A host of its own, so that it is drawn in here. What is fixed inside is fixed to it. -->
<div {...rest} style="width: 100%; height: 5.5rem; transform: translateZ(0); {rest.style ?? ''}">
	<OverlayHost><ToastHost state={toasts} /></OverlayHost>
</div>
