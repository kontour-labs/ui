<script lang="ts">
	import { TimePicker, type LocalTime } from '@kontour-labs/ui';

	let departAt = $state.raw<LocalTime>({ hour: 8, minute: 15 });
</script>

<!-- Five-minute steps, because a timetable has no use for 08:17. -->
<TimePicker bind:value={departAt} minuteStep={5} />
