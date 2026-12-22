import { error } from '@sveltejs/kit';
import { registry } from '#lib/registry.ts';
import type { PageLoad } from './$types';

export const load: PageLoad = ({ params }) => {
	const demo = registry.find((it) => it.slug === params.slug);
	if (!demo) error(404, 'No such component');
	return { demo };
};
