import type { Snippet } from 'svelte';

/** Something a component shows: a string, or a snippet where it is more than words. */
export type Slot = string | Snippet;
