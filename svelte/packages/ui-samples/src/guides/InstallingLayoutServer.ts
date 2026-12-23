// src/routes/+layout.server.ts
import { readAppearance } from '@kontour-labs/ui-kit';
import type { Cookies } from '@sveltejs/kit';

export const load = ({ cookies }: { cookies: Cookies }) => ({ appearance: readAppearance(cookies) });
