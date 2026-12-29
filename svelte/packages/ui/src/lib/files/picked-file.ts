/** What a `PickedFile` is made of, for one that doesn't come from the browser. */
export interface PickedFileParts {
	name: string;
	/** In bytes, or `null` where it isn't known. */
	size: number | null;
	mimeType: string | null;
	read: () => Promise<Uint8Array>;
}

/**
 * A file the reader chose, from a picker or by dropping it. Its contents are read
 * when they are asked for, so a video isn't in memory until something needs it.
 *
 * Make one of a browser's `File`, or of its parts: for a test, or a file from
 * somewhere no picker reaches.
 */
export class PickedFile {
	/** With its extension: `timetable.pdf`. */
	readonly name: string;
	readonly size: number | null;
	/** `application/pdf`, or `null` where neither the browser nor the name says. */
	readonly mimeType: string | null;
	/** The browser's own, to put in a `FormData` or a `fetch`. A file made of parts has none. */
	readonly file: File | undefined;
	readonly #read: () => Promise<Uint8Array>;

	/**
	 * @param source The browser's own file, or the parts of one from somewhere else.
	 */
	constructor(source: File | PickedFileParts) {
		this.name = source.name;
		this.size = source.size;
		if ('read' in source) {
			this.mimeType = source.mimeType;
			this.#read = source.read;
		} else {
			this.mimeType = source.type || typeFromName(source.name);
			this.file = source;
			this.#read = async () => new Uint8Array(await source.arrayBuffer());
		}
	}

	readBytes(): Promise<Uint8Array> {
		return this.#read();
	}

	/** The whole file as UTF-8 text. */
	async readText(): Promise<string> {
		return new TextDecoder().decode(await this.readBytes());
	}
}

/**
 * Which files a picker offers and a drop takes: media types, `image/png` or
 * `image/*` for any image, and extensions, `.pdf`. A file that matches one of
 * them will do.
 *
 * ```ts
 * FileTypes.of('image/png', 'image/jpeg', '.pdf');
 * ```
 *
 * The picker is asked to show only these, and what comes back is checked again,
 * because a reader can tell a browser's picker to show the rest.
 */
export class FileTypes {
	/** Any file at all. */
	static readonly any = new FileTypes([]);

	/**
	 * An extension may leave its dot out. A type is anything with a slash in it.
	 *
	 * @param mimeOrExtension Media types, such as `image/png`, and extensions, such as `.pdf`.
	 */
	static of(...mimeOrExtension: string[]): FileTypes {
		const patterns = mimeOrExtension.map((it) => it.trim().toLowerCase()).filter(Boolean);
		return new FileTypes(patterns.map((it) => (it.includes('/') || it.startsWith('.') ? it : `.${it}`)));
	}

	/** As an `<input type="file">` takes them in its `accept`. */
	readonly patterns: readonly string[];

	private constructor(patterns: readonly string[]) {
		this.patterns = patterns;
	}

	/**
	 * Whether a file of this name and type is one of these.
	 *
	 * @param name The file's name, whose extension says what it is where `mimeType` doesn't.
	 * @param mimeType The file's media type, or `null` where that isn't known.
	 */
	accepts(name: string, mimeType?: string | null): boolean;
	/**
	 * @param file The file to check.
	 */
	accepts(file: PickedFile): boolean;
	accepts(file: string | PickedFile, mimeType?: string | null): boolean {
		if (typeof file !== 'string') return this.accepts(file.name, file.mimeType);
		if (this.patterns.length === 0) return true;
		const name = file.toLowerCase();
		const type = (mimeType ?? typeFromName(name))?.toLowerCase();
		return this.patterns.some((pattern) => {
			if (pattern.startsWith('.')) return name.endsWith(pattern);
			return pattern.endsWith('/*') ? type?.startsWith(pattern.slice(0, -1)) : type === pattern;
		});
	}
}

const types: Record<string, string> = {
	png: 'image/png',
	jpg: 'image/jpeg',
	jpeg: 'image/jpeg',
	gif: 'image/gif',
	webp: 'image/webp',
	heic: 'image/heic',
	svg: 'image/svg+xml',
	pdf: 'application/pdf',
	txt: 'text/plain',
	csv: 'text/csv',
	json: 'application/json',
	zip: 'application/zip',
	mp4: 'video/mp4',
	mov: 'video/quicktime',
	mp3: 'audio/mpeg',
};

/** The type a browser didn't give, for the few a filter is likely to name. */
function typeFromName(name: string): string | null {
	const extension = /\.([^.]*)$/.exec(name)?.[1]?.toLowerCase() ?? '';
	return Object.hasOwn(types, extension) ? types[extension]! : null;
}
