<script lang="ts">
	import AnchoredDropdownMenu from '../../overlay/AnchoredDropdownMenu.svelte';
	import { useCalendar, type EditMenu } from './calendar-scope.svelte.ts';
	import MenuRows from './MenuRows.svelte';

	const scope = useCalendar('The menus');
	/** Kept as it goes, since it fades out from where it was. */
	let last = $state.raw<EditMenu>();
	$effect.pre(() => {
		if (scope.menu) last = scope.menu;
	});
</script>

<AnchoredDropdownMenu
	visible={scope.menu !== undefined}
	anchor={last?.anchor}
	onDismissRequest={() => scope.closeMenu()}
	aria-label={last?.at?.event.title ?? scope.given.strings.newEvent}
>
	{#if last}{#key last}<MenuRows {scope} menu={last} />{/key}{/if}
</AnchoredDropdownMenu>
