import { getContext, setContext } from 'svelte';
import './group-corners.css';

const key = Symbol('kontour-group');

/** Says to the rows drawn here that they are in a list that counts them. */
export const provideGroup = (): void => {
	setContext(key, true);
};

/**
 * Whether a row is in such a list, for its `data-position`: one that is given no
 * `position` has `grouped`, and takes its corners from where it is.
 */
export const inGroup = (): boolean => getContext<boolean | undefined>(key) === true;
