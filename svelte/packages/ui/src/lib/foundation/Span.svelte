<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '../theme/css.ts';
	import type { TypeStyleName } from '../theme/generated/tokens.ts';
	import type { Tone } from '../theme/tone.ts';

	export interface SpanProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** The words it styles, inside a `Text`. */
		children?: Snippet;
		/** The colour words of a tone are written in, which can be read on the page and on the tone's own ground. */
		tone?: Tone;
		/** Any other colour. Nothing makes sure it can be read, so for one that means something take a `tone`. */
		colour?: Colour;
		/** Two colours or more, run across these words from left to right. Nothing makes sure those can be read either. */
		gradient?: readonly Colour[];
		/** One of the theme's type styles. A much larger one wants a line, or a `Text`, of its own. */
		textStyle?: TypeStyleName;
	}
</script>

<script lang="ts">
	import { colourValue, styles, typeClass } from '../theme/css.ts';
	import '../theme/tone.ts';
	import '../theme/tone.css';

	let { children, tone, colour, gradient, textStyle, class: className, style, ...rest }: SpanProps = $props();
</script>

<!--
@component
Some of the words of a `Text`, in a colour or a style of their own.

```svelte
<Text>The <strong>950</strong> leaves in <Span tone="accent">4 minutes</Span>.</Text>
```

For the rest a `Text` knows HTML's own: `strong`, `em`, `s`, `u`, `mark`, `code`
and `a` inside one are drawn as the theme has them, and an `Icon` is the size of
the words.
-->
<span
	{...rest}
	class={['span', typeClass(textStyle), className]}
	data-k-tone={tone}
	style={styles(
		{
			color: colourValue(colour) ?? (tone && 'var(--k-tone-ink)'),
			'--_gradient': gradient && `linear-gradient(to right, ${gradient.map(colourValue).join(', ')})`,
		},
		style,
	)}>{@render children?.()}</span
>

<style>
	/* A line's height is the paragraph's business, and not a word's. */
	:where(.span) {
		line-height: inherit;
	}

	.span[style*='--_gradient'] {
		background: var(--_gradient);
		background-clip: text;
		-webkit-text-fill-color: transparent;
	}
</style>
