import { describe, expect, it } from 'vitest';
import { OverlayQueue } from './overlay-queue.svelte.ts';

const always = () => true;

describe('a queue', () => {
	it('shows the highest whose condition holds, one at a time', () => {
		const queue = new OverlayQueue(() => 0, () => false);
		queue.request({ id: 'news', priority: 10 }, always);
		queue.request({ id: 'update', priority: 100 }, () => false);
		queue.request({ id: 'welcome', priority: 90 }, always);
		expect(queue.current?.id).toBe('welcome');
		queue.dismiss('welcome');
		expect(queue.current?.id).toBe('news');
		queue.dismiss('news');
		expect(queue.current).toBeUndefined();
	});

	it('waits for what must come first to be dismissed, and not only shown', () => {
		const queue = new OverlayQueue(() => 5, () => false);
		queue.request({ id: 'review', priority: 10, prerequisites: ['welcome'], minSessions: 5 }, always);
		expect(queue.current).toBeUndefined();
		queue.dismiss('welcome');
		expect(queue.current?.id).toBe('review');
	});

	it('waits for enough visits, and for the stack to be clear', () => {
		let [visits, busy] = [4, false];
		const queue = new OverlayQueue(() => visits, () => busy);
		queue.request({ id: 'review', priority: 1, minSessions: 5 }, always);
		expect(queue.current).toBeUndefined();
		visits = 5;
		busy = true;
		expect(queue.current).toBeUndefined();
		busy = false;
		expect(queue.current?.id).toBe('review');
	});

	it('keeps what it is showing, which is what makes the stack busy, and shows nothing else', () => {
		let busy = false;
		const queue = new OverlayQueue(() => 0, () => busy);
		queue.request({ id: 'welcome', priority: 1 }, always);
		expect(queue.current?.id).toBe('welcome');
		busy = true;
		queue.request({ id: 'update', priority: 2 }, always);
		expect(queue.current?.id).toBe('welcome');
		queue.dismiss('welcome');
		expect(queue.current).toBeUndefined();
		busy = false;
		expect(queue.current?.id).toBe('update');
	});

	it('brings back only what is repeatable, or has been reset', () => {
		const queue = new OverlayQueue(() => 0, () => false);
		queue.request({ id: 'offline', priority: 1, repeatable: true }, always);
		queue.dismiss('offline');
		expect(queue.current?.id).toBe('offline');
		queue.withdraw('offline');
		queue.request({ id: 'welcome', priority: 1 }, always);
		queue.dismiss('welcome');
		expect(queue.current).toBeUndefined();
		queue.reset('welcome');
		expect(queue.current?.id).toBe('welcome');
	});
});
