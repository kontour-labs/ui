import { stops } from '#lib/stops.ts';

export const load = ({ url }: { url: URL }) => {
	const sort = url.searchParams.get('sort');
	return { title: 'Stops', stops: sort === 'name' ? stops.toSorted((a, b) => a.name.localeCompare(b.name)) : stops };
};
