<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['AvatarGroup', 'AvatarStatus', 'AvatarCount', 'AvatarIcon', 'AvatarDecoration'];
	export const knobs = [
		choice('Size', ['xSmall', 'small', 'medium', 'large', 'xLarge'], 'medium'),
		choice('Decorations', ['None', 'Status', 'Count', 'Icon', 'All']),
		flag('Border'),
	];
</script>

<script lang="ts">
	import { Avatar, AvatarCount, AvatarDecoration, AvatarGroup, AvatarIcon, AvatarStatus, type AvatarSize } from '@kontour-labs/ui';
	import { IconCheck, IconUser } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const wanted = $derived(values['Decorations'] as string);
	const has = (what: string) => wanted === what || wanted === 'All';
	const all = $derived({
		size: values['Size'] as AvatarSize,
		border: values['Border'] ? { width: 'var(--k-sizing-border-width-strong)', colour: 'accent.solid' } : undefined,
		decorations: wanted === 'None' ? undefined : rim,
	});
	const picture = `data:image/svg+xml,${encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 8 8"><path fill="#7dd3fc" d="M0 0h8v8H0z"/><path fill="#166534" d="M0 8l3-4 2 2 1-1 2 3z"/></svg>')}`;
</script>

{#snippet rim()}
	{#if has('Status')}<AvatarStatus colour="success.solid" aria-label="Online" />{/if}
	{#if has('Count')}<AvatarCount value={12} />{/if}
	{#if has('Icon')}<AvatarIcon icon={IconCheck} aria-label="Verified" at="bottomStart" />{/if}
	{#if wanted === 'All'}<AvatarDecoration at="topStart" aria-label="Host">★</AvatarDecoration>{/if}
{/snippet}

<div style="display: flex; flex-wrap: wrap; align-items: center; gap: var(--k-spacing-md)">
	<Avatar name="Aaron" {...all} />
	<Avatar name="Jamie Lee" {...all} />
	<Avatar name="Rottnest" image={picture} {...all} />
	<Avatar fallbackIcon={IconUser} {...all} />
	<AvatarGroup names={['Aaron', 'Sunny', 'Jamie', 'Kit', 'Robin', 'Sam']} size={all.size} />
</div>
