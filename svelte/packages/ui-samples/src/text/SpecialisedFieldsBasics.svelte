<script lang="ts">
	import { EmailField, NumberField, PasswordField, PhoneField, PhoneFormat } from '@kontour-labs/ui';

	let password = $state('');
	let adults = $state('');
	let phone = $state('');
	let email = $state('');
</script>

<!--
	Each is `TextField` with the keyboard, the autofill hint and the
	transformation already right: the three things that get forgotten one
	at a time.
-->
<PasswordField bind:value={password} name="password" label="Password" newPassword />
<NumberField bind:value={adults} name="adults" label="Adults" maxlength={2} />
<!--
	Stored clean, displayed masked: `phone` is "0412345678". The grouping is
	the app's to name, because the field guesses no country.
-->
<PhoneField bind:value={phone} name="phone" label="Mobile" format={PhoneFormat.australianMobile} />
<EmailField bind:value={email} name="email" label="Email" />
