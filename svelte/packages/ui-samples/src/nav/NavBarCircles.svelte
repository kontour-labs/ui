<script lang="ts">
	import { NavBar, NavItem } from '@kontour-labs/ui';
	import { IconBasket, IconCar, IconUser } from '@tabler/icons-svelte-runes';
</script>

<!-- Circles rather than cells: each destination as wide as it needs, spread
     across a phone and gathered in the middle of anything wider, and the
     marker a circle behind the glyph. -->
<NavBar itemWidth="natural" marker="glyph">
	<NavItem label="Drive" icon={IconCar} href="/drive" />
	<NavItem label="Shop" icon={IconBasket} href="/shop" />
	<NavItem label="You" icon={IconUser} href="/you" />
</NavBar>
