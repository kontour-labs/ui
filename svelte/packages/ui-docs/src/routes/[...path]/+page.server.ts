import { error } from '@sveltejs/kit';
import type { PageServerLoadEvent } from './$types';
import { documentation } from '#lib/documentation.server.ts';

export const entries = () => Object.keys(documentation.site.pages).map((path) => ({ path }));

export function load({ params }: PageServerLoadEvent) {
	if (!(params.path in documentation.site.pages)) error(404, 'There is no page here');
	return { page: documentation.page(params.path) };
}
