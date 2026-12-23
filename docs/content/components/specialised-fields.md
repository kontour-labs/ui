# `PasswordField` and the rest

*Also on this page: `SecretField`, `NumberField`, `PhoneField`, `EmailField`.*

<!--sample:SpecialisedFieldsBasics-->
```kotlin
val password = rememberTextFieldState()
val adults = rememberTextFieldState()
val phone = rememberTextFieldState()
val email = rememberTextFieldState()

// Each is `TextField` with the keyboard, the autofill hint and the
// transformation already right — the three things that get forgotten one
// at a time.
PasswordField(state = password, label = "Password", newPassword = true)
NumberField(state = adults, label = "Adults", maxLength = 2)
// Stored clean, displayed masked: the caller reads "0412345678". The
// grouping is the app's to name — the field guesses no country.
PhoneField(state = phone, label = "Mobile", format = PhoneFormat.AustralianMobile)
EmailField(state = email, label = "Email")
```

<!--sample:SpecialisedFieldsBasics-->
```svelte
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
```
| | |
|---|---|
| `PasswordField` | Reveal toggle, autofill content type |
| `SecretField` | The same mask and toggle, kept away from autofill |
| `NumberField` | Digits or decimals, rejected at the keystroke |
| `PhoneField` | Live mask, digits stored clean |
| `EmailField` | Email keyboard, autofill, no capitalisation |

Each is a `TextField` with the keyboard, autofill hint and transformation already
right. Set by hand, one of the three is easily forgotten: a field that capitalises the
first letter of an email address, for example.

<!--compose-->
`PasswordField` masks with an `OutputTransformation`: one bullet per character,
replaced one at a time, so every cursor offset still means what it says and a
backspace takes one character. Replacing the whole text in one go would let a hardware
backspace delete everything in it. `KeyboardType.Password` is only a hint to the IME
and hides nothing, so a field relying on it alone is plaintext. The eye is announced
as a checkbox, checked while the password shows, and answers a press as every toggle
does: a crisp tick revealing, a low one hiding.
<!--/compose-->

<!--svelte-->
In Svelte, `PasswordField` is the browser's own password input, so the browser draws
the dots and keeps the text from being copied. Revealed, it is a text input. It is
hidden again as its form is sent, so that the browser doesn't keep the password among
the things to suggest. Its eye is announced as a checkbox, checked while the password
shows, and answers a press as every toggle does: a crisp tick revealing, a low one
hiding.
<!--/svelte-->

<!--compose-->
**The character just typed shows for a moment** before it is masked, as on a phone
keyboard, so a reader can check that they hit the key they meant.
`revealLastTyped = false` turns it off, for a screen that is likely to be watched.
<!--/compose-->

<!--svelte-->
In Svelte, the browser decides whether the character just typed shows for a moment. A
phone's does it, and there is no `revealLastTyped`.
<!--/svelte-->

**The eye shows the current state**: struck through while the password is hidden,
plain while it can be read. With `revealIcon` alone the slash draws itself. Pass an
already-slashed `hideIcon` and the two cross-fade.

<!--svelte-->
In Svelte the eye is there by default, from the theme's icons, and `revealIcon={null}`
takes it away.
<!--/svelte-->

### A key is not a password

**`SecretField` is for an API key, a token or a recovery code.** `PasswordField` tells
the platform's autofill that it holds a password, so a password manager offers the one
it saved. It would also offer to save a key typed into one as the reader's login.
`SecretField` masks and reveals as `PasswordField` does, and tells the platform none
of that:

<!--sample:SecretFieldBasics-->
```kotlin
val apiKey = rememberTextFieldState()

// Masked and revealed as a password is, and not one to the platform: no
// autofill hint, so nothing offers to save it as the reader's login.
SecretField(state = apiKey, label = "API key", revealIcon = Tabler.Outline.Eye)
```

<!--sample:SecretFieldBasics-->
```svelte
<script lang="ts">
	import { SecretField } from '@kontour-labs/ui';

	let apiKey = $state('');
</script>

<!--
	Masked and revealed as a password is, and not one to the browser: nothing
	offers to save it as the reader's login.
-->
<SecretField bind:value={apiKey} label="API key" />
```

<!--compose-->
It also shows the character just typed, exactly as `PasswordField` does.

- **No autofill.** It has no content type, and is marked as holding nothing to fill
  (`ContentDataType.None`), so Android's autofill neither offers to fill it nor, from
  the field, to save it.
- **Not a password field to the keyboard.** `KeyboardType.Password` makes iOS treat a
  field as secure entry and Android hint it as a password, and Compose adds
  `ContentType.Password` for it besides. `SecretField` asks instead for an ASCII
  keyboard with no autocorrect and no capitalisation.
- **In the mono face**, so a revealed key reads character by character.

What each platform still does, as far as Compose 1.12's sources show:

| | `PasswordField` | `SecretField` |
|---|---|---|
| Android | Autofill hint `password`, password input type | No hint, not autofillable; the keyboard is shown the masked text |
| iOS | Secure entry, content type password | Ordinary entry: the keyboard may learn from it and suggest it |
| Web | Neither sets `type="password"`: Compose's hidden input is always text, so a browser's own "save password" does not come from either | The same |
| Desktop | No autofill | No autofill |

On iOS you have to choose. The keyboard leaves a secure field alone, but the system
treats it as a password. No field on iOS both keeps a key from being learned and keeps
it from being saved.
<!--/compose-->

<!--svelte-->
- **No autofill.** In Svelte it is a text input with `autocomplete="off"`, marked for
  1Password, Bitwarden and LastPass to leave alone.
- **Hidden by its style.** The dots are drawn by CSS and not by a password input. Hidden,
  it can't be copied or cut, as a password can't.
- **No help from the keyboard.** It asks for no autocorrect, no capitals and no spelling
  check. A phone's keyboard may still learn from it.
- **In the mono face**, so a revealed key reads character by character.
<!--/svelte-->

**`NumberField` clears when its rules narrow under it.** If you turn `allowDecimal` or
`allowNegative` off, or lower its longest length, while the field holds something the
new rules would not let in, it empties. The filters judge the whole text an edit would
leave, so with `-1.5` under digits-only they would reject every edit, backspace
included, and the reader could not get out of it. `allowNegative` works without
`allowDecimal` too.

---

## Accessibility

<!--compose-->
The password, phone and email fields set the platform **autofill content type**, which
matters most here and is easy to forget. A `NumberField` sets none, because nothing about
a number says what it is for. `PasswordField` sets `ContentType.Password`, or `NewPassword`
with `newPassword = true`, so the platform offers to generate and save a password and
not to fill an existing one.
<!--/compose-->

<!--svelte-->
In Svelte, each sets `autocomplete`, which matters most here and is easy to forget.
`PasswordField` says `current-password`, or `new-password` with `newPassword`, so the
browser offers to generate and save a password and not to fill an existing one.
`EmailField` says `email` and `PhoneField` `tel-national`. A `NumberField` says `off`,
because nothing about a number says what it is for: give it your own.
<!--/svelte-->

<!--compose-->
`PasswordField` masks with an `OutputTransformation`, one bullet per character, so
every cursor offset still means what it says.
<!--/compose-->

`NumberField` and `PhoneField` reject characters at the keystroke through an
`InputTransformation`, so the field never flickers through an invalid value and no
error has to be announced.

<!--compose-->
All five take an `imeChain`, and a chain overrides their defaults. `PasswordField`
defaults to Done, which is wrong halfway down a form.
<!--/compose-->

At high contrast each field answers as [`TextField`](text-field.md) does: the border
is thicker, and a `Filled` field, which has none at the standard tier, gains an edge
in the scheme's `outline`. `PasswordField`'s eye, when it has one, is a ghost button
and gains an edge in its glyph's colour, as every ghost does at this tier.

Reduced motion changes little here, because little moves. The frame's colour and
weight, and the helper line opening beneath it, are short fades and tweens at every
setting. `PasswordField`'s eye draws its slash at `fast` instead of `default`, and
does not shrink when pressed.
