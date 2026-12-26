# @kontour-labs/haptics

Haptic effects, patterns and rumbles for the web, in TypeScript. It uses the Vibration API in Chrome on
Android. Safari on an iPhone has none, and there every effect is one light tick, played by a hidden switch under the
finger. Firefox plays nothing.

```sh
npm install @kontour-labs/haptics
```

If you use `@kontour-labs/ui`, you already have it. Its controls are felt in both, and so is what you play from one
of its buttons. Give an element of your own `hapticPress` for a press to be felt in Safari, or `hapticSurface` for a drag:

```svelte
<script>
	import { WebHaptics, hapticPress } from '@kontour-labs/haptics';
	const haptics = new WebHaptics();
</script>

<button onclick={() => haptics.play({ kind: 'click' })} {@attach hapticPress}>Stamp</button>
```

[Haptics](https://docs.kontour.io/ui/haptics?library=svelte) lists the effects.

## Licence

Apache License 2.0.
