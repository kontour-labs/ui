<script lang="ts">
	import { KontourTheme, type Strings } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children, locale }: { children: Snippet; locale: string } = $props();

	const german: Partial<Strings> = {
		peopleCount: (n) => n.select({ one: `${n.formatted} Person`, other: `${n.formatted} Personen` }),
		pageOfCount: (page, count) => `Seite ${page.formatted} von ${count.formatted}`,
	};
</script>

<KontourTheme {locale} strings={locale.startsWith('de') ? german : undefined}>{@render children()}</KontourTheme>
