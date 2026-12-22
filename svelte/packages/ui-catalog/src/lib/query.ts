import { building } from '$app/env';

/**
 * What an address asks for after its `?`: nothing, while a page is being written
 * to a file, as the documentation site's are, since a file has one address.
 */
export const queryOf = (url: { searchParams: { toString(): string } }): URLSearchParams =>
	new URLSearchParams(building ? '' : url.searchParams.toString());
