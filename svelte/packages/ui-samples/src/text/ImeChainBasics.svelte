<script lang="ts">
	import { ImeChain, TextField } from '@kontour-labs/ui';
	import { plan } from './stand-ins.ts'; // not shown

	let from = $state('');
	let to = $state('');
	// Declared in order, once. The first field's action key says Next and moves
	// focus; the last one says Done and runs `onSubmit`.
	const chain = new ImeChain(['from', 'to'], { onSubmit: () => plan() });
</script>

<TextField bind:value={from} label="From" {...chain.get('from')} />
<TextField bind:value={to} label="To" {...chain.get('to')} />
