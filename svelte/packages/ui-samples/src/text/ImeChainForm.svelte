<script lang="ts">
	import { ImeChain, TextField } from '@kontour-labs/ui';
	import { plan } from './stand-ins.ts'; // not shown

	let from = $state('');
	let to = $state('');
	let note = $state('');

	const chain = new ImeChain(['from', 'to', 'note'], { onSubmit: () => plan() });
</script>

<TextField bind:value={from} label="From" {...chain.get('from')} />
<TextField bind:value={to} label="To" {...chain.get('to')} />
<TextField bind:value={note} label="Note" {...chain.get('note')} />
