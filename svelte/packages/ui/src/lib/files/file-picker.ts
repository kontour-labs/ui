import { getContext, setContext } from 'svelte';
import { FileTypes, PickedFile } from './picked-file.ts';

/** Something that shows a picker and hands back what was chosen: the browser's own, or an app's or a test's. */
export interface FileChooser {
	/** Shows it, and calls `onResult` once with what was chosen, which is nothing where it was closed. */
	choose(types: FileTypes, multiple: boolean, onResult: (files: PickedFile[]) => void): void;
}

const key = Symbol('kontour-file-chooser');

/**
 * Has every `FilePicker` and `FileField` inside the component that calls it use
 * another chooser: one that offers an app's own files first, or a test's.
 *
 * @param chooser The chooser to use. A function, so that it can change.
 */
export function provideFileChooser(chooser: () => FileChooser): void {
	setContext(key, chooser);
}

/** The chooser an app has provided, if it has. Call it while a component is being set up. */
export function providedFileChooser(): (() => FileChooser) | undefined {
	return getContext(key);
}

/** The browser's own picker, for a chooser of your own to go round. */
export const platformFileChooser: FileChooser = {
	choose(types, multiple, onResult) {
		const input = document.createElement('input');
		input.type = 'file';
		input.multiple = multiple;
		input.accept = types.patterns.join();
		input.hidden = true;
		const settle = () => {
			input.remove();
			onResult([...(input.files ?? [])].map((it) => new PickedFile(it)));
		};
		input.addEventListener('change', settle);
		input.addEventListener('cancel', settle);
		// Safari forgets one that isn't in the page before the reader has chosen.
		document.body.append(input);
		input.click();
	},
};

/**
 * Opens a picker from a button of your own. A `FileField` has one already. Make
 * it while the component is being set up.
 *
 * ```svelte
 * // const picker = new FilePicker((files) => attach(files));
 * <Button onclick={() => picker.launch(FileTypes.of('image/*'), true)}>Add photos</Button>
 * ```
 */
export class FilePicker {
	readonly #chooser = providedFileChooser();
	readonly #onResult: (files: PickedFile[]) => void;

	/**
	 * @param onResult Called with what was chosen, or with an empty list if nothing was.
	 */
	constructor(onResult: (files: PickedFile[]) => void) {
		this.#onResult = onResult;
	}

	/**
	 * Shows the picker. Call it straight from a press, with nothing awaited first:
	 * a browser opens one only while a press is being handled.
	 *
	 * @param types Which files to offer. Any other that comes back is left out.
	 * @param multiple Whether several can be chosen.
	 */
	launch(types: FileTypes = FileTypes.any, multiple = false): void {
		const chooser = this.#chooser?.() ?? platformFileChooser;
		chooser.choose(types, multiple, (files) => this.#onResult(files.filter((it) => types.accepts(it))));
	}
}
