import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { noHaptics } from './haptics.ts';
import { HapticPattern } from './pattern.ts';
import { WebHaptics } from './web.ts';

let played: unknown[] = [];

beforeEach(() => {
	played = [];
	vi.useFakeTimers({ toFake: ['performance'] });
	vi.stubGlobal('navigator', { vibrate: (pattern: unknown) => played.push(pattern) > 0 });
});
afterEach(() => {
	vi.useRealTimers();
	vi.unstubAllGlobals();
});

it('is silent, and says so, where there is no Vibration API', () => {
	for (const navigator of [undefined, {}]) {
		vi.stubGlobal('navigator', navigator);
		const haptics = new WebHaptics();
		haptics.play({ kind: 'click' });
		haptics.play(new HapticPattern([{ at: 0, kind: 'click' }]));
		expect(haptics.startRumble().isActive).toBe(false);
		haptics.cancel();
		expect(haptics.capability).toMatchObject({ richness: 'none', rumble: 'none' });
	}
	expect(noHaptics.startRumble().isActive).toBe(false);
});

it('plays an effect or a pattern as one array, and nothing for a silent one', () => {
	const haptics = new WebHaptics();
	haptics.play({ kind: 'tick' });
	haptics.play({ kind: 'tick', strength: 0 });
	haptics.play(new HapticPattern([{ at: 0, kind: 'tick' }, { at: 80, kind: 'click' }]));
	haptics.play(new HapticPattern([]));
	expect(played).toEqual([[20], [20, 60, 26]]);
	expect(haptics.capability).toMatchObject({ richness: 'basic', honoursStrength: false, rumble: 'pulsed' });
});

it('says nothing of a browser that refuses', () => {
	vi.stubGlobal('navigator', { vibrate: () => { throw new Error('no'); } });
	expect(() => new WebHaptics().play({ kind: 'tick' })).not.toThrow();
});

it('changes a rumble a few times a second, and stops it once', () => {
	const rumble = new WebHaptics().startRumble({ intensity: 0 });
	rumble.update(0.5, 0);
	expect(played).toHaveLength(1);
	vi.advanceTimersByTime(100);
	rumble.update(1, 0);
	expect(played).toHaveLength(2);
	expect((played[1] as number[])[0]).toBeGreaterThan((played[0] as number[])[0]!);
	rumble.stop();
	rumble.stop();
	rumble.update(1, 0);
	expect(played.slice(2)).toEqual([0]);
	expect(rumble.isActive).toBe(false);
});

it('leaves a rumble ended once its lease has run out', () => {
	const rumble = new WebHaptics().startRumble({ timeout: 500 });
	vi.advanceTimersByTime(500);
	expect(rumble.isActive).toBe(false);
	// Neither a late word nor a late stop touches what somebody else may be playing.
	rumble.update(1, 1);
	rumble.stop();
	expect(played).toHaveLength(1);
});

it('cancels everything', () => {
	const haptics = new WebHaptics();
	const rumble = haptics.startRumble();
	haptics.cancel();
	expect(rumble.isActive).toBe(false);
	expect(played.at(-1)).toBe(0);
});
