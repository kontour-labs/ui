/** One piece of a string that has been read: words, or a span with more pieces in it. */
export type InlineSpan =
	| { kind: 'plain'; text: string }
	| { kind: 'code'; text: string }
	| { kind: 'bold' | 'italic' | 'strikethrough'; children: InlineSpan[] }
	| { kind: 'link'; url: string; children: InlineSpan[] };

const linkable = new Set(['http', 'https', 'mailto', 'tel']);

/** Whether a link may go there. A string can come from anywhere, and `javascript:` with it. */
export function isLinkableUrl(url: string): boolean {
	const colon = url.indexOf(':');
	return colon > 0 && linkable.has(url.slice(0, colon).toLowerCase());
}

/** What a backslash makes literal: CommonMark's list. */
const escapable = '!"#$%&\'()*+,-./:;<=>?@[\\]^_`{|}~';
const space = /\s/;
const wordly = /[\p{L}\p{Nd}]/u;

/**
 * The inline half of Markdown, as a tree. The Compose library's `InlineMarkdown.kt`
 * is the same reader, and says why it differs from CommonMark where it does; both
 * run `design/fixtures/inline-markdown.json`.
 */
export function parseInlineMarkdown(source: string): InlineSpan[] {
	const escaped = (at: number, to: number) => source[at] === '\\' && at + 1 < to && escapable.includes(source[at + 1]!);

	const runLength = (at: number, to: number) => {
		let end = at;
		while (end < to && source[end] === source[at]) end++;
		return end - at;
	};

	function backtickCloser(from: number, to: number, width: number): number {
		for (let i = from; i < to; ) {
			const run = source[i] === '`' ? runLength(i, to) : 0;
			if (run === width) return i;
			i += run || 1;
		}
		return -1;
	}

	/** Just past the code that starts at `at`, or past its backticks where nothing closes them. */
	function pastCode(at: number, to: number): number {
		const run = runLength(at, to);
		const close = backtickCloser(at + run, to, run);
		return (close < 0 ? at : close) + run;
	}

	const canOpen = (at: number, run: number) => {
		const next = source[at + run];
		if (next === undefined || space.test(next)) return false;
		return source[at] !== '_' || at === 0 || !wordly.test(source[at - 1]!);
	};
	const canClose = (at: number, run: number) => {
		if (at === 0 || space.test(source[at - 1]!)) return false;
		const after = source[at + run];
		return source[at] !== '_' || after === undefined || !wordly.test(after);
	};

	function closer(from: number, to: number, mark: string, width: number): number {
		for (let i = from; i < to; ) {
			if (escaped(i, to)) i += 2;
			else if (source[i] === '`') i = pastCode(i, to);
			else if (source[i] === mark) {
				const run = runLength(i, to);
				// Three close a pair or a single as well, from their end: `*a **b***`.
				if ((run === width || run === 3) && canClose(i, run)) return i + run - width;
				i += run;
			} else i++;
		}
		return -1;
	}

	function emphasis(at: number, to: number, run: number): { literal: number; span: InlineSpan; next: number } | undefined {
		const mark = source[at]!;
		if ((mark === '~' && run !== 2) || !canOpen(at, run)) return undefined;
		// The widest reading first, and the spare marks kept as text.
		for (const width of mark === '~' ? [2] : [3, 2, 1].filter((it) => it <= run)) {
			const close = closer(at + run, to, mark, width);
			if (close < 0) continue;
			const children = read(at + run, close);
			const span: InlineSpan =
				mark === '~'
					? { kind: 'strikethrough', children }
					: width === 3
						? { kind: 'bold', children: [{ kind: 'italic', children }] }
						: { kind: width === 2 ? 'bold' : 'italic', children };
			return { literal: run - width, span, next: close + width };
		}
		return undefined;
	}

	function link(at: number, to: number): { labelEnd: number; url: string; next: number } | undefined {
		let labelEnd = -1;
		for (let i = at, depth = 0; i < to; ) {
			if (escaped(i, to)) i += 2;
			else if (source[i] === '`') i = pastCode(i, to);
			else {
				if (source[i] === '[') depth++;
				if (source[i] === ']' && --depth === 0) {
					labelEnd = i;
					break;
				}
				i++;
			}
		}
		if (labelEnd < 0 || labelEnd + 1 >= to || source[labelEnd + 1] !== '(') return undefined;
		for (let i = labelEnd + 1, depth = 0; i < to; i++) {
			if (source[i] === '(') depth++;
			if (source[i] !== ')' || --depth > 0) continue;
			const url = source.slice(labelEnd + 2, i).trim();
			return url && !space.test(url) ? { labelEnd, url, next: i + 1 } : undefined;
		}
		return undefined;
	}

	function read(from: number, to: number): InlineSpan[] {
		const out: InlineSpan[] = [];
		// Joined to the words before them, so that however a string was read it is the same tree.
		const push = (...spans: InlineSpan[]) => {
			for (const span of spans) {
				const last = out.at(-1);
				if (span.kind === 'plain' && last?.kind === 'plain') last.text += span.text;
				else if (span.kind !== 'plain' || span.text) out.push({ ...span });
			}
		};
		const plain = (text: string) => push({ kind: 'plain', text });

		for (let i = from; i < to; ) {
			const mark = source[i]!;
			if (escaped(i, to)) {
				plain(source[i + 1]!);
				i += 2;
			} else if (mark === '`') {
				const run = runLength(i, to);
				const next = pastCode(i, to);
				if (next === i + run) plain(source.slice(i, next));
				else push({ kind: 'code', text: trimCode(source.slice(i + run, next - run)) });
				i = next;
			} else if (mark === '[') {
				const found = link(i, to);
				if (found) {
					const children = read(i + 1, found.labelEnd);
					if (isLinkableUrl(found.url)) push({ kind: 'link', url: found.url, children });
					else push(...children);
				} else plain(mark);
				i = found?.next ?? i + 1;
			} else if (mark === '*' || mark === '_' || mark === '~') {
				const run = runLength(i, to);
				const found = emphasis(i, to, run);
				plain(source.slice(i, i + (found?.literal ?? run)));
				if (found) push(found.span);
				i = found?.next ?? i + run;
			} else {
				plain(mark);
				i++;
			}
		}
		return out;
	}

	return read(0, source.length);
}

/** One space off each end, which is what lets code hold a backtick. */
const trimCode = (text: string) => (text.trim() && text.startsWith(' ') && text.endsWith(' ') ? text.slice(1, -1) : text);
