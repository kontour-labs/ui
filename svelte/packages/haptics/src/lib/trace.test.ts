import { expect, it } from 'vitest';
import type { Haptics } from './haptics.ts';
import { HapticPattern } from './pattern.ts';
import { RecordingHaptics } from './recording.ts';
import { HapticsTrace, TracingHaptics } from './trace.ts';

it('counts each play by its kind and passes it on untouched', () => {
	const recording = new RecordingHaptics();
	const traced = new TracingHaptics(recording);
	const pattern = new HapticPattern([{ at: 0, kind: 'click' }]);
	traced.play({ kind: 'tick' });
	traced.play({ kind: 'tick', strength: 0.5 });
	traced.play({ kind: 'thud' });
	traced.play(pattern);
	traced.startRumble({ intensity: 2, sharpness: -1 }).stop();
	traced.cancel();
	expect(Object.fromEntries(traced.trace.counters)).toEqual({
		'play tick': 2, 'play thud': 1, 'play pattern': 1, 'rumble start': 1, cancel: 1,
	});
	expect(recording.records).toEqual([
		{ kind: 'played', effect: { kind: 'tick' } },
		{ kind: 'played', effect: { kind: 'tick', strength: 0.5 } },
		{ kind: 'played', effect: { kind: 'thud' } },
		{ kind: 'patternPlayed', pattern },
		{ kind: 'rumbleStarted', id: 0, intensity: 1, sharpness: 0 },
		{ kind: 'rumbleStopped', id: 0 },
		{ kind: 'cancelled' },
	]);
});

it('records a rumble’s changes only while it is going', () => {
	const recording = new RecordingHaptics();
	const rumble = recording.startRumble();
	rumble.update(0.4, 0.2);
	rumble.stop();
	rumble.stop();
	rumble.update(0.9, 0.9);
	expect(recording.records.map((it) => it.kind)).toEqual(['rumbleStarted', 'rumbleUpdated', 'rumbleStopped']);
	recording.clear();
	expect(recording.records).toEqual([]);
});

it('counts two players into one trace, and shows the one underneath', () => {
	const shared = new HapticsTrace();
	new TracingHaptics(new RecordingHaptics(), shared).play({ kind: 'click' });
	const outer = new TracingHaptics(new TracingHaptics(new RecordingHaptics(), shared));
	outer.play({ kind: 'click' });
	expect(shared.counters.get('play click')).toBe(2);
	expect(outer.platformTrace).toBe(shared);
	expect(new TracingHaptics(new RecordingHaptics() as Haptics).platformTrace).toBeUndefined();
});

it('keeps the last lines of its log, and counts them by step', () => {
	const trace = new HapticsTrace();
	for (let i = 0; i < HapticsTrace.logLength + 5; i++) trace.note(`line ${i}`, 'noted');
	expect(trace.log).toHaveLength(HapticsTrace.logLength);
	expect(trace.log[0]).toBe('line 5');
	expect(trace.counters.get('noted')).toBe(HapticsTrace.logLength + 5);
});

it('describes the counters and then the log', () => {
	const trace = new HapticsTrace();
	trace.count('impact heavy');
	expect(trace.describe()).toBe('impact heavy: 1\n');
	trace.note('engine reset', 'engine reset');
	expect(trace.describe()).toBe('impact heavy: 1\nengine reset: 1\n---\nengine reset\n');
	trace.clear();
	expect(trace.describe()).toBe('');
});
