import { documentation } from '#lib/documentation.server.ts';

export const prerender = true;

export const GET = () => Response.json(documentation.search());
