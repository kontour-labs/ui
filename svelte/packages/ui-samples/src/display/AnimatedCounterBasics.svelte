<script lang="ts">
	import { AnimatedCounter } from '@kontour-labs/ui';
	import { minutesAway } from './stand-ins.ts'; // not shown
</script>

<AnimatedCounter value={minutesAway} format={(it) => `${it} min`} />
