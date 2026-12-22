import { error } from '@sveltejs/kit';
import { stops } from '#lib/stops.ts';

export const load = ({ params }: { params: { id: string } }) => {
	const at = stops.findIndex((stop) => stop.id === params.id);
	const stop = stops[at];
	if (!stop) error(404, 'There is no such stop');
	return { title: stop.name, stop, next: stops[at + 1] };
};
