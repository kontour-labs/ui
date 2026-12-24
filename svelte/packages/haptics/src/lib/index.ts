// The whole of what an app may import. The parity check reads this file to know
// what exists.

export { noHaptics, type HapticCapability, type Haptics, type Rumble, type RumbleOptions } from './haptics.ts';
export { scaled, type HapticEffect, type HapticPrimitive, type ImpactStyle, type NotificationType } from './effect.ts';
export { HapticPattern, type HapticPatternStep } from './pattern.ts';
export { WebHaptics } from './web.ts';
export { hapticPress, hapticSurface } from './switch.ts';
export { HapticsTrace, TracingHaptics } from './trace.ts';
export { RecordingHaptics, type HapticRecord } from './recording.ts';
