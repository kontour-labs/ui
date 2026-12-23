<script lang="ts">
	import { DateRangePicker, type LocalDate } from '@kontour-labs/ui';

	let start = $state<LocalDate | null>(null);
	let end = $state<LocalDate | null>(null);
</script>

<!-- `end` is null after the first press and there after the second, so a half-picked range can be shown. -->
<DateRangePicker bind:start bind:end today={{ year: 2026, month: 6, day: 12 }} />
