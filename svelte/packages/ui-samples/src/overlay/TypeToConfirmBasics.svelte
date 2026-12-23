<script lang="ts">
	import { Button, Dialog, DialogCancel, DialogConfirm, Text, TextField } from '@kontour-labs/ui';
	import { account, deleteAccount } from './stand-ins.ts'; // not shown

	let open = $state(false);
	let typed = $state('');
</script>

<Button variant="destructive" onclick={() => (open = true)}>Delete account</Button>

<!-- A question with more than an answer is a `Dialog` with `actions`: the
     same row an alert draws, under whatever the question needs. -->
<Dialog bind:visible={open} title="Delete this account?">
	<Text colour="contentMuted">Every journey and favourite goes with it. Type {account.email} to confirm.</Text>
	<TextField bind:value={typed} label="Email" type="email" />
	{#snippet actions()}
		<DialogCancel />
		<DialogConfirm
			destructive
			disabled={typed.trim() !== account.email}
			onclick={() => {
				deleteAccount();
				open = false;
			}}>Delete account</DialogConfirm
		>
	{/snippet}
</Dialog>
