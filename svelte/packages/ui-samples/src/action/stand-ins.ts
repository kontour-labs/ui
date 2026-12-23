import type { Component } from 'svelte';

/** What the actions' examples lean on that an app has of its own. Imported with `// not shown`. */
export const dismiss = () => {};
export const forgot = () => {};
export const explain = () => {};
export const add = () => {};
export const start = () => {};
export const nearby = () => {};
export const openLayers = () => {};
export const saveAndClose = () => {};
export const saveCopy = () => {};
export const zoomIn = () => {};
export const zoomOut = () => {};
export const recentre = () => {};
export const openStop = (name: string) => void name;
export const pin = (name: string) => void name;
export const stop = { name: 'Perth Underground', routes: 4 };

/** One carriage of a train, on a diagram of the whole. */
export interface Unit {
	name: string;
}
export const unit: Unit = { name: 'Carriage 3' };
export const show = (unit: Unit) => void unit;
export const TrainUnit: Component<{ unit: Unit }> = () => ({});
