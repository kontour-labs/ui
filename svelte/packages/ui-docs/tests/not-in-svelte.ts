import { Documentation } from '../content/site.ts';
import { readSources } from '../content/sources.ts';

/**
 * A page of a component that the Svelte library hasn't got, as the site itself works
 * it out, or nothing once it has them all. A page named in a test had to be changed
 * for another each time one was ported.
 */
export const notInSvelte = Object.values(new Documentation(await readSources()).site.pages).find((page) => page.kind === 'component' && !page.inSvelte)?.path;
