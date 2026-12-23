<!-- A coach mark: what it is about, in its tone, over a row of buttons. One for a tour's steps and for one by itself. -->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import { scrollbar } from '../components/list/scrollbar.ts';
	import Icon from '../foundation/Icon.svelte';
	import Surface from '../foundation/Surface.svelte';
	import type { IconSource } from '../icons/icon-data.ts';
	import type { Tone } from '../theme/tone.ts';
	import '../theme/tone.css';

	interface Props {
		title: string;
		message: string;
		icon?: IconSource;
		tone: Tone;
		/** All of it in one sentence, with where it is in the tour, which is read as the focus comes in. */
		said: string;
		children: Snippet;
	}
	let { title, message, icon, tone, said, children }: Props = $props();
</script>

<Surface
	role="dialog"
	aria-label={said}
	data-k-tone={tone}
	shape="container"
	containerColour="var(--k-tone-solid)"
	contentColour="var(--k-tone-on-solid)"
	shadow="overlay"
	style="display: flex; flex-direction: column; box-sizing: border-box; max-width: 320px; overflow: clip; --k-colour-focus-ring: var(--k-tone-on-solid)"
>
	<div class="words" {@attach scrollbar({ cornerInset: 'container', colour: 'var(--k-tone-on-solid)' })}>
		<div class="title k-type-title-small">
			{#if icon}<Icon {icon} />{/if}
			<span>{title}</span>
		</div>
		<div class="message k-type-body-small">{message}</div>
		<div class="actions">{@render children()}</div>
	</div>
</Surface>

<style>
	.words {
		display: flex;
		flex: 0 1 auto;
		flex-direction: column;
		gap: var(--k-spacing-xxs);
		min-height: 0;
		padding: var(--k-spacing-md);
		overflow-y: auto;
		overscroll-behavior: contain;
	}
	.words > * {
		flex: none;
	}
	.title {
		--k-icon-size: var(--k-sizing-icon-medium);
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	.title > span,
	.message {
		min-width: 0;
		overflow-wrap: break-word;
	}
	.actions {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		padding-top: var(--k-spacing-xxs);
	}
</style>
