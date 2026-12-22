<script lang="ts">
	import { Button, Text, TextField } from '@kontour-labs/ui';
	import { FormSubmission } from '@kontour-labs/ui-kit';

	let { form } = $props();
	const details = new FormSubmission({ reset: false });
</script>

<!-- `novalidate`, so that what is wrong comes from the action. -->
<form method="POST" novalidate {@attach details.enhance}>
	<TextField label="Name" name="name" value={details.value('name')} errorMessage={details.error('name')} />
	<TextField label="Email" name="email" type="email" value={details.value('email')} errorMessage={details.error('email')} />
	<Button type="submit" loading={details.submitting}>Save</Button>
	<Text role="status">{form && 'saved' in form ? `Saved ${form.saved}` : ''}</Text>
</form>

<style>
	form {
		display: grid;
		justify-items: start;
		gap: var(--k-spacing-md);
		max-width: 360px;
	}
</style>
