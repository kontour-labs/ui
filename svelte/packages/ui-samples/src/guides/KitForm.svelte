<script lang="ts">
	import { Button, TextField } from '@kontour-labs/ui';
	import { FormSubmission } from '@kontour-labs/ui-kit';

	const login = new FormSubmission();
</script>

<form method="POST" {@attach login.enhance}>
	<TextField label="Email" name="email" value={login.value('email')} errorMessage={login.error('email')} />
	<Button type="submit" loading={login.submitting}>Sign in</Button>
</form>
