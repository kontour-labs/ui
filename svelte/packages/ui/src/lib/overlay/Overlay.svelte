<!--
How the library's own overlays put themselves in the stack: written where they
are used, so that they keep that place's context, and moved to the host to be
drawn. Nothing on the server, where there is no window to be over.
-->
<script lang="ts">
	import { onDestroy, untrack, type Snippet } from 'svelte';
	import OverlayLayer from './OverlayLayer.svelte';
	import { innerHost, useOverlayHost, type OwnEntry } from './overlay-host-state.svelte.ts';

	interface Props extends Omit<OwnEntry, 'key' | 'content'> {
		/** Whether it is showing. False sends it away, with its animation. */
		visible: boolean;
		/** One object for as long as the component lives. */
		key?: object;
		children: Snippet;
	}
	const props: Props = $props();

	const host = useOverlayHost();
	const inner = innerHost(host);
	const key = untrack(() => props.key) ?? {};

	// Read where it is used, so that what changes while it is open is heard.
	const entry: OwnEntry = {
		key,
		get layer() {
			return props.layer;
		},
		get scrim() {
			return props.scrim;
		},
		get backdrop() {
			return props.backdrop;
		},
		get dismissOnOutside() {
			return props.dismissOnOutside;
		},
		get dismissOnScroll() {
			return props.dismissOnScroll;
		},
		get dismissOnBack() {
			return props.dismissOnBack;
		},
		get trapFocus() {
			return props.trapFocus;
		},
		get dismissLabel() {
			return props.dismissLabel;
		},
		get managesOwnExit() {
			return props.managesOwnExit;
		},
		get visibility() {
			return props.visibility;
		},
		get onDismiss() {
			return props.onDismiss;
		},
		get dismissible() {
			return props.dismissible;
		},
		get takesFocus() {
			return props.takesFocus;
		},
		get modal() {
			return props.modal;
		},
		get passThrough() {
			return props.passThrough;
		},
	};

	const shown = $derived(inner.find(key));
	$effect(() => {
		const { visible } = props;
		untrack(() => (visible ? inner.show(entry) : host.hide(key)));
	});
	onDestroy(() => inner.abandon(key));
</script>

{#if shown}
	<!-- What Svelte takes away with the component. The layer in it is the host's to take away. -->
	<div class="home">
		<OverlayLayer {host} {shown} children={props.children} />
	</div>
{/if}

<style>
	.home {
		display: contents;
	}
</style>
