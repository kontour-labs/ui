<script lang="ts" module>
	export interface MarkdownTextProps {
		/** The string, with its emphasis in it: `'Services on the **Midland** line are delayed.'` */
		source: string;
		/** Hears the address of a link that is followed, instead of the browser going there. */
		onLinkClick?: (url: string) => void;
	}
</script>

<script lang="ts">
	import { parseInlineMarkdown, type InlineSpan } from './inline-markdown.ts';

	let { source, onLinkClick }: MarkdownTextProps = $props();
	const elements = { bold: 'strong', italic: 'em', strikethrough: 's' } as const;
	const spans = $derived(parseInlineMarkdown(source));

	function follow(event: MouseEvent, url: string) {
		// One that is meant for a new tab is still the browser's.
		if (!onLinkClick || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
		event.preventDefault();
		onLinkClick(url);
	}
</script>

<!--
@component
A string with inline Markdown in it, among the words of a `Text`.

```svelte
<Text><MarkdownText source={strings.delayNotice} /></Text>
```

For a string an app already has, and above all a translated one: another language
puts the bold word somewhere else, and a sentence put together from pieces can't
follow. It reads `**bold**`, `*italic*`, `~~struck~~`, `` `code` `` and
`[links](https://…)`. A heading or a list is layout, so a `#` at the start of a
line is left as it was written, and so is anything that doesn't close.

It writes elements and never HTML from the string, and only links to `http`,
`https`, `mailto` and `tel`, so a string from anywhere is safe.
-->
{#snippet draw(spans: InlineSpan[])}{#each spans as span, at (at)}{#if span.kind === 'plain'}{span.text}{:else if span.kind === 'code'}<code>{span.text}</code
			>{:else if span.kind === 'link'}<a href={span.url} onclick={(event) => follow(event, span.url)}>{@render draw(span.children)}</a
			>{:else}<svelte:element this={elements[span.kind]}>{@render draw(span.children)}</svelte:element>{/if}{/each}{/snippet}{@render draw(spans)}
