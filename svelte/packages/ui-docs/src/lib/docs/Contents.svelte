<!-- The headings of the page, beside it where there is room, with the one being read marked. -->
<script lang="ts">
	import type { Library } from '#content/types.ts';

	let { headings }: { headings: { id: string; text: string; level: number; library?: Library }[] } = $props();
	let reading = $state<string>();

	$effect(() => {
		const found = headings.map(({ id }) => document.getElementById(id)).filter((each) => each !== null);
		const look = () => {
			// The last heading above a line a little way down, of the ones that are shown.
			const line = innerHeight * 0.3;
			const above = found.filter((each) => each.offsetParent && each.getBoundingClientRect().top < line);
			reading = above.at(-1)?.id ?? found.find((each) => each.offsetParent)?.id;
		};
		look();
		addEventListener('scroll', look, { passive: true });
		return () => removeEventListener('scroll', look);
	});
</script>

<nav aria-label="On this page">
	<p>On this page</p>
	<ul>
		{#each headings as { id, text, level, library } (id)}
			<li data-for={library} class={level > 3 ? 'deeper' : undefined}><a href="#{id}" aria-current={reading === id ? 'location' : undefined}>{text}</a></li>
		{/each}
	</ul>
</nav>

<style>
	nav {
		font-size: var(--k-type-body-small-size);
		line-height: 1.4;
	}
	p {
		margin: 0 0 var(--k-spacing-xs);
		font-weight: 600;
	}
	ul {
		margin: 0;
		padding: 0;
		list-style: none;
	}
	a {
		display: block;
		padding: 5px var(--k-spacing-sm);
		border-radius: var(--k-shape-small);
		color: var(--k-colour-content-muted);
		text-decoration: none;
	}
	a:hover {
		color: var(--k-colour-content);
	}
	[aria-current] {
		background: var(--k-colour-surface-sunken);
		color: var(--k-colour-content);
		font-weight: 600;
	}
	.deeper {
		padding-inline-start: var(--k-spacing-sm);
	}
</style>
