<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { BorderStroke, Length } from '../../theme/css.ts';
	import type { AvatarSize } from './avatar.ts';

	export interface AvatarProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** Who it is. Their initials are drawn where there is no picture, on a colour that is always theirs. */
		name?: string;
		/** Their picture: its address, or a snippet with an image of your own in it. */
		image?: string | Snippet;
		/** What stands in where there is neither a name nor a picture. */
		fallbackIcon?: IconSource;
		/** One of the five, or a diameter of your own. */
		size?: AvatarSize | Length;
		/** What a screen reader calls it. The `name` where it is left out, and nothing in a row or a button that says the name itself. */
		'aria-label'?: string;
		/** A ring just inside its edge. */
		border?: BorderStroke;
		/** What sits on its rim: an `<AvatarStatus>`, an `<AvatarCount>`, an `<AvatarIcon>` or an `<AvatarDecoration>`. */
		decorations?: Snippet;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { isNamedByContent } from '../../a11y/named-by-content.ts';
	import Icon from '../../foundation/Icon.svelte';
	import { redacted } from '../../foundation/redaction.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, lengthValue, styles } from '../../theme/css.ts';
	import { avatarGround, diameterValue, initials, provideAvatar } from './avatar.ts';

	const id = $props.id();
	const theme = useTheme();
	const inside = isNamedByContent();

	let {
		name,
		image,
		fallbackIcon,
		size = 'medium',
		border,
		decorations,
		'aria-label': label,
		class: className,
		style,
		...rest
	}: AvatarProps = $props();

	const diameter = $derived(diameterValue(size));
	provideAvatar({
		get diameter() {
			return diameter;
		},
	});

	// In something named by what is in it, the name would be read twice.
	const quiet = $derived(inside() && label === undefined);
	const called = $derived(quiet ? undefined : (label ?? name));
	const picture = $derived(!quiet && (called !== undefined || decorations !== undefined));

	/** The address of a picture that didn't come, which leaves the initials. */
	let missing = $state<string>();
	const shown = $derived(image !== undefined && image !== missing);
	const ground = $derived(name !== undefined && !shown ? avatarGround(name) : undefined);

	/** One that failed before the page's JavaScript arrived says so no more. */
	const checked: Attachment<HTMLImageElement> = (img) => {
		if (img.complete && img.naturalWidth === 0) missing = img.getAttribute('src') ?? undefined;
	};
</script>

<!--
@component
Somebody, as their picture or their initials.

```svelte
<Avatar name="Ada Lovelace" image={ada.photo} />

<Avatar name="Ada Lovelace" size="large">
	{#snippet decorations()}
		<AvatarStatus colour="success.solid" aria-label="Online" />
		<AvatarCount value={3} />
	{/snippet}
</Avatar>
```
-->
<span
	aria-hidden={picture || (quiet && decorations) ? undefined : 'true'}
	role={picture ? 'img' : undefined}
	aria-labelledby={picture ? `${id}-said` : undefined}
	{...rest}
	class={['avatar', className]}
	data-empty={name === undefined && !shown && !border ? '' : undefined}
	style={styles({ '--_diameter': diameter }, style)}
>
	<span
		class="disc k-type-label-medium"
		aria-hidden="true"
		style={styles({
			'background-color': ground && colourValue(ground),
			color: ground && (ground === 'primary' ? 'var(--k-colour-on-primary)' : colourValue(`${ground.slice(0, -'.solid'.length)}.onSolid`)),
			'--_line-width': border && (lengthValue(border.width) ?? 'var(--k-sizing-border-width)'),
			'--_line': border && colourValue(border.colour),
		})}
		{...redacted()}
	>
		{#if shown && typeof image === 'string'}
			<img src={image} alt="" onerror={() => (missing = image)} {@attach checked} />
		{:else if shown && typeof image === 'function'}
			{@render image()}
		{:else if name !== undefined}
			{initials(name, theme.formats, theme.strings.unknownInitials)}
		{:else if fallbackIcon}
			<Icon icon={fallbackIcon} size="calc({diameter} / 2)" />
		{/if}
	</span>
	<!-- All that is said of it, in one place and in order. The name ends as a sentence does where something follows it. -->
	{#if picture || decorations}
		<span class="all" id="{id}-said">
			{#if called !== undefined}<span class="said">{decorations ? theme.strings.sentences([called, '']).trimEnd() : called}</span>{/if}
			{@render decorations?.()}
		</span>
	{/if}
</span>

<style>
	.avatar {
		position: relative;
		display: inline-block;
		flex: none;
		width: var(--_diameter);
		height: var(--_diameter);
		vertical-align: middle;
	}
	.disc {
		--_line-width: 0px;
		--_line: transparent;
		position: relative;
		display: flex;
		align-items: center;
		justify-content: center;
		width: 100%;
		height: 100%;
		overflow: hidden;
		border-radius: var(--k-shape-pill);
		background-color: var(--k-colour-surface-sunken);
		color: var(--k-colour-content-muted);
		/*
		 * From the circle and not from the reader's text size, because the circle
		 * doesn't grow with that either. A line rather than a share of it: a small
		 * one needs letters that are larger for it to be read.
		 */
		font-size: calc(var(--_diameter) * 0.3125 + 2.5px);
		line-height: 1;
		white-space: nowrap;
		user-select: none;
		-webkit-user-select: none;
	}
	.disc > :global(:is(img, picture)) {
		display: block;
		width: 100%;
		height: 100%;
		object-fit: cover;
	}
	/* With nobody in it, it is a well on the page, and high contrast gives it an edge. */
	.avatar[data-empty] > .disc {
		--_line-width: var(--k-sizing-border-width);
		--_line: color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
	}
	.disc::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--_line-width) solid var(--_line);
		border-radius: inherit;
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
