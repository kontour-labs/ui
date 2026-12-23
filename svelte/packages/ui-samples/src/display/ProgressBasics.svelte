<script lang="ts">
	import { CircularProgress, CircularStepProgress, LinearProgress, StepProgress } from '@kontour-labs/ui';
</script>

<!-- Determinate where the total is known. -->
<LinearProgress progress={0.4} aria-label="Downloading timetables" />

<!-- `null` is indeterminate, for work whose length nobody can predict, which
	is honest rather than a bar that sits at 90% for a minute. -->
<LinearProgress progress={null} aria-label="Finding routes" />

<CircularProgress progress={0.4} aria-label="Downloading timetables" />

<!-- For a wizard, where the count is the story. -->
<StepProgress current={2} total={4} aria-label="Step 2 of 4" />

<!-- The same steps round a ring, for a space too small for a row. -->
<CircularStepProgress current={2} total={4} aria-label="Step 2 of 4" />

<!-- No gap: one continuous bar, filled to the end of the step. -->
<StepProgress current={2} total={4} gap={0} aria-label="Step 2 of 4" />

<!-- A step that knows how far through itself it is: the third of four
	photos, 40% uploaded. -->
<StepProgress current={3} total={4} stepProgress={0.4} aria-label="Uploading photo 3 of 4" />

<!-- A short step before a long one: checking the file, then copying it. -->
<StepProgress current={2} total={2} weights={[1, 4]} working aria-label="Copying" />
