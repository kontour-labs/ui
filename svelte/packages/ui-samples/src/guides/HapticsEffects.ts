import { HapticPattern, scaled, WebHaptics } from '@kontour-labs/haptics';

const haptics = new WebHaptics();

haptics.play({ kind: 'selection', fine: true });
haptics.play({ kind: 'impact', style: 'soft', strength: 0.6 });
haptics.play({ kind: 'notification', type: 'success' });

// The same effect at a share of its strength.
haptics.play(scaled({ kind: 'lowTick', strength: 0.6 }, 0.5));

// Primitives on a timeline, in milliseconds.
haptics.play(
	new HapticPattern([
		{ at: 0, kind: 'tick', strength: 0.5 },
		{ after: 60, kind: 'click', strength: 0.9 },
	]),
);

// Continuous, steered while it plays, and stopped.
const rumble = haptics.startRumble({ intensity: 0.15 });
rumble.update(0.45, 0.2);
rumble.stop();
