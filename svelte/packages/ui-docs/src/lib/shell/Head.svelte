<!-- What a search engine, a tab and a link that is shared say of a page. -->
<script lang="ts">
	import { base, origin } from '#content/site-address.ts';

	let { title, description, path }: { title?: string; description: string; path: string } = $props();
	const name = 'Kontour UI';
	const whole = $derived(title ? `${title} · ${name}` : name);
	const address = $derived(`${origin}${base}/${path}`);
</script>

<svelte:head>
	<title>{whole}</title>
	<meta name="description" content={description} />
	<link rel="canonical" href={address} />
	<meta property="og:title" content={title ?? name} />
	<meta property="og:description" content={description} />
	<meta property="og:type" content={title ? 'article' : 'website'} />
	<meta property="og:url" content={address} />
	<meta property="og:site_name" content={name} />
	<meta name="twitter:card" content="summary" />
</svelte:head>
