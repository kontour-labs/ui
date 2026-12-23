<script lang="ts">
	import { SecretField } from '@kontour-labs/ui';

	let apiKey = $state('');
</script>

<!--
	Masked and revealed as a password is, and not one to the browser: nothing
	offers to save it as the reader's login.
-->
<SecretField bind:value={apiKey} label="API key" />
