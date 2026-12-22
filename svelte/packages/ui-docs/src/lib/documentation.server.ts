import written from 'virtual:kontour-docs/sources';
import { Documentation, type Sources } from '#content/site.ts';

/** Every page there is. Only while the site is built, so none of it is in what a reader downloads. */
export const documentation = new Documentation(JSON.parse(written) as Sources);
