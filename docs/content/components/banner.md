# `Banner` / `AnimatedBanner`

An inline message, in four severities. `AnimatedBanner` is the same thing but
animates its own appearance and dismissal, for a banner whose presence is driven by
state.

<!--sample:BannerBasics-->
```kotlin
var showing by remember { mutableStateOf(true) }

if (showing) {
    Banner(tone = Tone.Warning, onDismissRequest = { showing = false }) {
        title { +"Track work this weekend" }
        message { +"Buses replace trains between Perth and Bayswater until Monday." }
        action {
            Button(onClick = { plan() }, variant = ButtonVariant.Ghost, size = ButtonSize.Small) {
                +"Plan around it"
            }
        }
    }
}
```

<!--sample:BannerBasics-->
```svelte
<script lang="ts">
	import { Banner, Button } from '@kontour-labs/ui';

	let showing = $state(true);
</script>

{#if showing}
	<Banner tone="warning" title="Track work this weekend" onDismissRequest={() => (showing = false)}>
		Buses replace trains between Perth and Bayswater until Monday.
		{#snippet action()}
			<Button onclick={plan} variant="ghost" size="small">Plan around it</Button>
		{/snippet}
	</Banner>
{/if}
```

The leading icon and the dismiss are both centred against the banner, not against
its first line, because they are about the whole message.

**`Banner` vs `Toast`.** A banner is about the screen you are on. A toast is about
something you just did. A banner that appears in response to a tap is easy to miss,
because the user is looking at their finger.

`Danger` banners announce assertively and everything else politely. Interrupting for
a routine notice trains people to ignore the interruption.

---

## Accessibility

A banner is a **live region**, assertive for `Danger` and polite otherwise. It
announces itself when it appears, because it is about the state of the screen the
user is on and they need to know before they act on it.

A [`Toast`](toast.md) is about something just done, and a [`Callout`](callout.md) is
prose and announces nothing.

<!--svelte-->
In Svelte, use `AnimatedBanner` for a banner that comes and goes. Its live region
is in the page before the message is, and a screen reader is surer to hear words
that arrive in a region it already knows.
<!--/svelte-->

The dismiss button carries `dismissLabel`. If a banner has an action, keep that
action available elsewhere too, so that dismissing the banner by accident does not
take it away.

At high contrast the tone's ground, border and text come from the enhanced
scheme, and the border is drawn at the tier's thicker line. The dismiss button is
a ghost [`IconButton`](icon-button.md), so it gains a ring in the banner's text
colour.

A `Banner` does not move. `AnimatedBanner` fades in and opens its height to make
room. Under reduced motion it takes its full height at once and fades in, without
pushing the page down gradually. The dismiss button keeps its press wash and loses
its shrink.
