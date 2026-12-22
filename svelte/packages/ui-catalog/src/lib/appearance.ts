import type { Appearance } from '@kontour-labs/ui-kit';
import { createContext } from 'svelte';

/** The reader's choice of dark, for the page that offers it. */
export const [useAppearance, provideAppearance] = createContext<Appearance>();
