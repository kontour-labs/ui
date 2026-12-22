<script lang="ts">
	import { page } from '$app/state';
	import { Text } from '@kontour-labs/ui';
</script>

<Text as="h1" textStyle="headlineMedium">{page.params.page ?? 'home'}</Text>
