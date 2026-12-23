<script lang="ts">
	import { SegmentedControl } from '@kontour-labs/ui';
	import { IconMoon, IconSun, IconSunMoon } from '@tabler/icons-svelte-runes';

	const appearances = [
		{ label: 'Auto', icon: IconSunMoon },
		{ label: 'Light', icon: IconSun },
		{ label: 'Dark', icon: IconMoon },
	];
	let appearance = $state.raw(appearances[0]);
</script>

<!--
	A glyph before each option's words. The words stay: the icon is never the
	only name an option has.
-->
<SegmentedControl
	aria-label="Appearance"
	options={appearances}
	bind:value={appearance}
	optionLabel={(it) => it.label}
	optionIcon={(it) => it.icon}
/>
