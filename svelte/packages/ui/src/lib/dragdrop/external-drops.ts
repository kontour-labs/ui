import { FileTypes, PickedFile } from '../files/picked-file.ts';

/** What a drag from outside the page carries, as far as a browser tells before it is let go. */
export interface ExternalDragInfo {
	/** Whether there are files in it. */
	hasFiles: boolean;
	/** Whether there is text in it, or a link. */
	hasText: boolean;
	/** The files' types, where the browser gives them. */
	mimeTypes: readonly string[];
}

/** What a drag from outside the page put down. */
export class DroppedData {
	readonly files: readonly PickedFile[];
	readonly #text: string | undefined;

	/**
	 * @param files The files that were dropped. Empty where there were none.
	 * @param text The text that was dropped. Left out where there was none.
	 */
	constructor(files: readonly PickedFile[], text?: string) {
		this.files = files;
		this.#text = text;
	}

	/** Whether there is text to read. */
	get hasText(): boolean {
		return this.#text !== undefined;
	}

	/** The text that was dropped: a link, a selection. `null` where there was none. */
	async readText(): Promise<string | null> {
		return this.#text ?? null;
	}
}

/**
 * What a target takes from outside the page: files from the desktop, or text from
 * another window.
 *
 * ```ts
 * const timetables = new DropTargetState('Timetables', {
 * 	external: ExternalDrops.files((files) => add(files), { types: FileTypes.of('.pdf') }),
 * });
 * ```
 */
export class ExternalDrops {
	/** Whether to take a drag, from what can be told before it is let go. */
	readonly accepts: (info: ExternalDragInfo) => boolean;
	/** Called once, when it is let go. `index` is where in a list, and `null` for a target that isn't one. */
	readonly onDrop: (data: DroppedData, index: number | null) => void;

	/**
	 * @param onDrop Called once, when it is let go: what was dropped, and where in a list, or `null` for a target that isn't one.
	 */
	constructor(
		onDrop: (data: DroppedData, index: number | null) => void,
		options: { /** Whether it takes this drag, going by the kinds of thing in it. Everything where it is left out. */ accepts?: (info: ExternalDragInfo) => boolean } = {},
	) {
		this.onDrop = onDrop;
		this.accepts = options.accepts ?? (() => true);
	}

	/**
	 * Takes files of `types` and nothing else. They are checked again when they
	 * land, and only those that match reach `onDrop`, which is never given none.
	 *
	 * @param onDrop Called once, when they are let go: the files, and where in a list, or `null` for a target that isn't one.
	 */
	static files(
		onDrop: (files: PickedFile[], index: number | null) => void,
		options: { /** Which files to take. Any, where it is left out. */ types?: FileTypes } = {},
	): ExternalDrops {
		const { types = FileTypes.any } = options;
		return new ExternalDrops(
			(data, index) => {
				const taken = data.files.filter((it) => types.accepts(it));
				if (taken.length) onDrop(taken, index);
			},
			{ accepts: (info) => info.hasFiles && mightTake(types, info) },
		);
	}
}

/** Where a type isn't given, or an extension can't be checked without a name, there is no telling until it lands. */
function mightTake(types: FileTypes, { mimeTypes }: ExternalDragInfo): boolean {
	const { patterns } = types;
	if (patterns.length === 0 || mimeTypes.length === 0 || patterns.some((it) => it.startsWith('.'))) return true;
	return mimeTypes.some((it) => types.accepts('', it));
}

/** What a drag carries, or `null` where that is nothing a target could take. */
export function dragInfo(transfer: DataTransfer | null): ExternalDragInfo | null {
	const types = transfer?.types ?? [];
	const hasFiles = types.includes('Files');
	const hasText = types.includes('text/plain') || types.includes('text/uri-list');
	if (!transfer || (!hasFiles && !hasText)) return null;
	const files = [...transfer.items].filter((it) => it.kind === 'file' && it.type);
	return { hasFiles, hasText, mimeTypes: files.map((it) => it.type) };
}

export function droppedData(transfer: DataTransfer): DroppedData {
	const text = transfer.getData('text/plain') || transfer.getData('text/uri-list');
	return new DroppedData([...transfer.files].map((it) => new PickedFile(it)), text || undefined);
}
