<script lang="ts">
	import { RelativeTimeText } from '@kontour-labs/ui';
</script>

<!--
	A duration from now, not an instant: it reads the clock from there on, so it
	stays right however long the page was hidden.
-->
<RelativeTimeText until={4 * 60_000} />
