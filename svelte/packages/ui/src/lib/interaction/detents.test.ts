import { expect, it } from 'vitest';
import {
	DetentTicker,
	DragTexture,
	EndStopLatch,
	endStopRelease,
	grainSpacing,
	grainStrength,
	HoldFeedback,
	stickyPick,
	stickyStep,
	stickyStretch,
} from './detents.ts';
import type { FeedbackIntent } from './feedback.ts';
import { FeedbackContext, FeedbackFloor, minimumGrainInterval } from './use-feedback.ts';

function recorder() {
	const intents: FeedbackIntent[] = [];
	const scales: (number | undefined)[] = [];
	const clock = { now: 0 };
	const now = () => clock.now;
	const perform = (intent: FeedbackIntent, scale?: number) => {
		intents.push(intent);
		scales.push(scale);
	};
	const feedback = new FeedbackContext({ feedback: { perform } }, undefined, new FeedbackFloor(now));
	return { feedback, intents, scales, clock, now };
}

it('ticks for every detent a deliberate drag crosses, and not for where it starts', () => {
	const { feedback, intents, clock } = recorder();
	const ticker = new DetentTicker({ feedback });
	ticker.at(4);
	expect(intents).toEqual([]);
	for (let step = 5; step < 14; step++) {
		clock.now += 160;
		ticker.at(step);
		ticker.at(step);
	}
	expect(intents).toHaveLength(9);
});

it('thins a fling, and a dropped crossing doesn’t leave the next one owed', () => {
	const { feedback, intents, clock } = recorder();
	const ticker = new DetentTicker({ feedback });
	ticker.at(0);
	// A row every 8ms for 480ms. The first plays, there being nothing before it.
	for (let row = 1; row <= 60; row++) {
		clock.now += 8;
		ticker.at(row);
	}
	expect(intents).toHaveLength(6);
});

it('starts each gesture afresh, but not the time since the last tick', () => {
	const { feedback, intents, clock } = recorder();
	const ticker = new DetentTicker({ feedback });
	ticker.at(0);
	ticker.at(1);
	ticker.reset();
	clock.now += 10;
	ticker.at(0);
	clock.now += 10;
	ticker.at(1);
	expect(intents).toHaveLength(1);
});

it('says a way back in its own words, and a detent the same both ways', () => {
	const { feedback, intents, clock } = recorder();
	const latch = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack', feedback });
	for (const side of [0, 1, 0, 1]) latch.at(side);
	expect(intents).toEqual(['dragThreshold', 'dragThresholdBack', 'dragThreshold']);
	intents.length = 0;
	const ticker = new DetentTicker({ feedback });
	for (const step of [3, 2, 3]) {
		clock.now += 200;
		ticker.at(step);
	}
	expect(intents).toEqual(['tick', 'tick']);
});

it('ends a hold before it starts another, and ends one once', () => {
	const said: string[] = [];
	const sustain = () => ({ update: (progress: number) => said.push(`${progress}`), stop: () => said.push('stop') });
	const hold = new HoldFeedback({ feedback: new FeedbackContext({ feedback: { perform() {}, sustain } }) });
	hold.update(0.2);
	hold.start();
	hold.update(7);
	hold.start();
	hold.stop();
	hold.stop();
	expect(said).toEqual(['1', 'stop', 'stop']);
});

it('keeps to a stretch until the drag is well past its edge', () => {
	expect([1.9, 2.05, 2.2].map((at) => stickyStretch(at, 1, 4, 0.1))).toEqual([1, 1, 2]);
	expect([0.95, 0.85].map((at) => stickyStretch(at, 1, 4, 0.1))).toEqual([1, 0]);
	expect([stickyStretch(9, -1, 4, 0.1), stickyStretch(-3, -1, 4, 0.1), stickyStretch(1, 0, 0, 0.1)]).toEqual([3, 0, 0]);
	// Halfway between the steps of ten.
	expect([0.24, 0.26].map((at) => stickyStep(at, -1, 10, 0.2))).toEqual([2, 3]);
	expect([0.24, 0.26, 0.28].map((at) => stickyStep(at, 2, 10, 0.2))).toEqual([2, 2, 3]);
	const letter = (at: number) => (at < 10 ? 0 : 3);
	expect([stickyPick(0, 12, 4, letter), stickyPick(0, 15, 4, letter), stickyPick(-1, 12, 4, letter)]).toEqual([0, 3, 3]);
});

function drag(speed: number) {
	const { feedback, intents, scales, clock, now } = recorder();
	const texture = new DragTexture(feedback, now);
	texture.at(0);
	for (let at = 0; at < 1; ) {
		clock.now += 8;
		at = Math.min(1, at + (speed * 8) / 1000);
		texture.at(at);
	}
	expect(new Set(intents)).toEqual(new Set(['scrub']));
	return scales as number[];
}

it('makes a slow drag faint grains, one every spacing', () => {
	const grains = drag(0.1);
	const spacings = 1 / grainSpacing;
	expect(grains.length).toBeGreaterThanOrEqual(spacings - 1);
	expect(grains.length).toBeLessThanOrEqual(spacings);
	expect(Math.max(...grains)).toBeLessThan(0.35);
});

it('makes a fast one firm, and as close as the limit allows', () => {
	const grains = drag(2);
	const most = 500 / minimumGrainInterval;
	expect(grains.length).toBeGreaterThanOrEqual(most - 2);
	expect(grains.length).toBeLessThanOrEqual(most);
	expect(Math.min(...grains.slice(2))).toBeGreaterThan(0.8);
	expect([grainStrength(0), grainStrength(2), grainStrength(20)]).toEqual([0.25, 1, 1]);
});

it('says nothing for a finger resting on a slider', () => {
	const { feedback, intents, clock, now } = recorder();
	const texture = new DragTexture(feedback, now);
	for (let i = 0; i < 100; i++) {
		clock.now += 8;
		texture.at(0.5 + (i % 2 ? 0.002 : -0.002));
	}
	expect(intents).toEqual([]);
});

it('meets a stop once, until the drag has properly left it', () => {
	const { feedback, intents } = recorder();
	const stop = new EndStopLatch('limit', feedback);
	stop.arm();
	for (const at of [0.5, 0.99, 1]) stop.at(at);
	expect(intents).toEqual([]);
	for (const at of [1.002, 0.998, 1.004, 1, 0.985, 1.001]) stop.at(at);
	stop.reached(1);
	expect(intents).toEqual(['limit']);
	stop.at(1 - endStopRelease - 0.01);
	stop.at(1.01);
	stop.at(-0.01);
	expect(intents).toEqual(['limit', 'limit', 'limit']);
});

it('says two thumbs met once, until they part, and not if they began together', () => {
	const { feedback, intents } = recorder();
	const bump = new EndStopLatch('bump', feedback);
	bump.arm();
	for (const clearance of [0.2, 0.05, 0, -0.001, 0.01, 0]) bump.touching(clearance);
	expect(intents).toEqual(['bump']);
	bump.arm(1);
	bump.touching(0);
	expect(intents).toEqual(['bump']);
	bump.touching(0.3);
	bump.touching(0);
	expect(intents).toEqual(['bump', 'bump']);
});
