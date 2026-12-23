<script lang="ts">
	import { InputTransformation, TextField, cardMask } from '@kontour-labs/ui';

	let card = $state('');
</script>

<!-- `card` is "1234567890123456". The field shows "1234 5678 9012 3456". -->
<TextField
	bind:value={card}
	label="Card number"
	inputmode="numeric"
	autocomplete="cc-number"
	inputTransformation={[InputTransformation.digitsOnly(), InputTransformation.limit(16)]}
	outputTransformation={cardMask()}
/>
