import { error } from '@sveltejs/kit';
import { specimens } from '#lib/specimens.ts';
import type { PageLoad } from './$types';

export const load: PageLoad = ({ params, url }) => {
	const specimen = specimens.find((it) => it.slug === params.slug);
	if (!specimen) error(404, 'No such specimen');
	return { specimen, disabled: url.searchParams.has('disabled'), dir: url.searchParams.get('dir') === 'rtl' ? ('rtl' as const) : ('ltr' as const) };
};
