import { getContext, setContext } from 'svelte';
import type { PageIndicatorState } from '../components/display/PageIndicator.svelte';

/** The pictures behind a hero bar, as its dots need them. */
export interface HeroPages extends PageIndicatorState {
	goTo(page: number): void;
}

/** What a hero bar provides round its picture, for a `HeroImages` in it to say that it is there. */
export class HeroImageHost {
	pages = $state.raw<HeroPages>();
}

const key = Symbol('kontour-hero-images');
export const provideHeroImages = (host: HeroImageHost): void => void setContext(key, host);
export const enclosingHeroImages = (): HeroImageHost | undefined => getContext<HeroImageHost | undefined>(key);
