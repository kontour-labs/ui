import { RecordingHaptics, scaled } from '@kontour-labs/haptics';
import { expect, it } from 'vitest';
import {
	allows,
	defaultEffects,
	feedbackFeels,
	type FeedbackDispatcher,
	type FeedbackFeel,
	type FeedbackIntent,
	type HapticsLevel,
} from './feedback.ts';
import { arrivesInStreams, FeedbackContext, FeedbackFloor, minimumInterval } from './use-feedback.ts';

const intents = Object.keys(defaultEffects) as FeedbackIntent[];

/** A theme's feedback on a player that writes down what it was asked, and a clock of the test's own. */
function theme(hapticsLevel?: HapticsLevel, feedback?: FeedbackDispatcher) {
	const player = new RecordingHaptics();
	const clock = { now: 0 };
	const context = new FeedbackContext({ hapticsLevel, feedback, haptics: player }, undefined, new FeedbackFloor(() => clock.now));
	const played = () => player.records.flatMap((it) => (it.kind === 'played' ? [it.effect] : []));
	return { context, player, clock, played };
}

// Compose's `FeedbackEffectsTest` and `FeedbackFeelTest` write their tables out
// too, so that changing a row is something somebody does on purpose, twice.
it('plays the effect written down for each intent', () => {
	expect(defaultEffects).toEqual({
		selection: { kind: 'selection' },
		tap: { kind: 'impact', style: 'light' },
		tick: { kind: 'selection', fine: true },
		scrub: { kind: 'lowTick', strength: 0.6 },
		snap: { kind: 'selection' },
		toggleOn: { kind: 'toggle', on: true },
		toggleOff: { kind: 'toggle', on: false },
		confirm: { kind: 'notification', type: 'success' },
		reject: { kind: 'notification', type: 'error' },
		warn: { kind: 'notification', type: 'warning' },
		longPress: { kind: 'longPress' },
		dragThreshold: { kind: 'threshold', activate: true },
		dragThresholdBack: { kind: 'threshold', activate: false },
		limit: { kind: 'thud', strength: 0.6 },
		bump: { kind: 'impact', style: 'soft', strength: 0.7 },
		hold: { kind: 'selection', fine: true, strength: 0.4 },
		gestureEnd: { kind: 'impact', style: 'soft', strength: 0.6 },
		keyPress: { kind: 'keyPress' },
	});
});

it('gives each intent a weight', () => {
	const withFeel = (feel: FeedbackFeel) => intents.filter((it) => feedbackFeels[it] === feel).sort();
	expect(withFeel('light')).toEqual(['bump', 'dragThresholdBack', 'gestureEnd', 'hold', 'keyPress', 'scrub', 'tick', 'toggleOff']);
	expect(withFeel('medium')).toEqual(['dragThreshold', 'limit', 'selection', 'snap', 'tap', 'toggleOn']);
	expect(withFeel('heavy')).toEqual(['longPress']);
	expect(withFeel('success')).toEqual(['confirm']);
	expect(withFeel('danger')).toEqual(['reject', 'warn']);
});

it('lets more through at each level, and only outcomes when it is reduced', () => {
	const allowed = (level: HapticsLevel) => intents.filter((it) => allows(level, it)).sort();
	expect(allowed('off')).toEqual([]);
	expect(allowed('reduced')).toEqual(['confirm', 'dragThreshold', 'dragThresholdBack', 'limit', 'longPress', 'reject', 'warn']);
	expect(allowed('standard')).toEqual(intents.filter((it) => it !== 'keyPress').sort());
	expect(allowed('full')).toEqual([...intents].sort());
});

it('plays an intent’s effect, at a share of its strength where it is given one', () => {
	const { context, clock, played } = theme();
	context.perform('snap');
	for (const scale of [0.5, 1, 7]) {
		clock.now += 100;
		context.perform('scrub', scale);
	}
	const grain = defaultEffects.scrub;
	expect(played()).toEqual([defaultEffects.snap, scaled(grain, 0.5), grain, grain]);
});

it('says on and off with their own effects', () => {
	const { context, clock, played } = theme();
	context.toggle(true);
	clock.now += 100;
	context.toggle(false);
	expect(played()).toEqual([defaultEffects.toggleOn, defaultEffects.toggleOff]);
});

it('drops progress at the reduced level and keeps the outcomes', () => {
	const { context, player } = theme('reduced');
	context.tap();
	context.perform('snap');
	context.perform('warn');
	context.sustain('hold').stop();
	expect(player.records).toEqual([{ kind: 'played', effect: defaultEffects.warn }]);
});

it('makes a hold a rumble that builds, stays faint, and stops', () => {
	const { context, player } = theme();
	const hold = context.sustain('hold');
	for (const progress of [0.5, 1, 7]) hold.update(progress);
	hold.stop();
	hold.stop();
	expect(player.records.map((it) => it.kind)).toEqual(['rumbleStarted', 'rumbleUpdated', 'rumbleUpdated', 'rumbleUpdated', 'rumbleStopped']);
	const strengths = player.records.flatMap((it) => ('intensity' in it ? [it.intensity] : []));
	expect(strengths.map((it) => it.toFixed(2))).toEqual(['0.15', '0.30', '0.45', '0.45']);
});

it('hands a dispatcher of the app’s own every intent, whatever the level', () => {
	const heard: FeedbackIntent[] = [];
	const { context, player } = theme('off', { perform: (intent) => void heard.push(intent) });
	context.perform('keyPress');
	// It can't sustain, so it hears the hold begin.
	context.sustain('hold').update(0.5);
	expect(heard).toEqual(['keyPress', 'hold']);
	expect(player.records).toEqual([]);
});

it('changes only what an inner theme is given, and shares the limit', () => {
	const { context: outer, player } = theme();
	const inner = new FeedbackContext({ hapticsLevel: 'reduced' }, outer);
	expect([inner.level, inner.haptics]).toEqual(['reduced', player]);
	inner.tap();
	expect(player.records).toEqual([]);
	inner.perform('limit');
	expect(outer.perform('tick')).toBe(false);
	expect(player.records).toHaveLength(1);

	const heard: FeedbackIntent[] = [];
	const own = new FeedbackContext({ feedback: { perform: (intent) => void heard.push(intent) } }, outer);
	new FeedbackContext({ hapticsLevel: 'off' }, own).perform('confirm');
	expect(heard).toEqual(['confirm']);
});

it('is quiet and harmless on the server', () => {
	const context = new FeedbackContext();
	context.tap();
	context.sustain('hold').stop();
	expect(context.level).toBe('standard');
	expect(context.haptics.capability.richness).toBe('none');
});

it('thins what comes in streams, and never an outcome', () => {
	expect(intents.filter(arrivesInStreams).sort()).toEqual(['scrub', 'tap', 'tick', 'toggleOff', 'toggleOn']);
	const clock = { now: 0 };
	const floor = new FeedbackFloor(() => clock.now);
	expect(floor.claim('tick')).toBe(true);
	clock.now += 10;
	for (const intent of ['tick', 'tap', 'toggleOn', 'toggleOff', 'scrub'] as const) expect(floor.claim(intent), intent).toBe(false);
	for (const intent of ['snap', 'dragThreshold', 'dragThresholdBack', 'limit', 'bump'] as const) expect(floor.claim(intent), intent).toBe(true);
	// The stream waits behind an outcome, or it would cut its knock short.
	clock.now += minimumInterval - 1;
	expect(floor.claim('tick')).toBe(false);
	clock.now += 1;
	expect(floor.claim('tick')).toBe(true);
});

it('lets a texture’s grains come sooner than a tick, and has a tick wait for them', () => {
	const clock = { now: 0 };
	const floor = new FeedbackFloor(() => clock.now);
	const after = (ms: number, intent: FeedbackIntent) => {
		clock.now += ms;
		return floor.claim(intent);
	};
	expect([after(0, 'scrub'), after(30, 'scrub'), after(25, 'scrub'), after(55, 'tick')]).toEqual([true, false, true, false]);
});
