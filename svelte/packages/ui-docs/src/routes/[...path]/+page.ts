import type { PageLoadEvent } from './$types';
import { loadDemos } from '#lib/docs/demos.ts';

// Here and not in the page, so that a demo is in the HTML and not a gap that fills.
export const load = async ({ data }: PageLoadEvent) => ({ ...data, demos: await loadDemos(data.page.demos) });
