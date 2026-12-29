import { enhance, type ActionResult } from '$app/forms';
import { page } from '$app/state';
import { tick } from 'svelte';
import { fromAction, type Attachment } from 'svelte/attachments';
import { SvelteSet } from 'svelte/reactivity';

/**
 * What an action says is wrong, for `fail(400, …)`:
 *
 * ```ts
 * return fail(400, { errors: { email: 'That isn’t an email address' }, values: { email } });
 * ```
 */
export interface FormProblems {
	/** By the field's `name`. The first is shown, where there are several. */
	errors?: Record<string, string | string[] | undefined>;
	/** What is wrong with all of it. */
	message?: string;
	/** What was sent, to fill the fields again for a reader without JavaScript. Never a password. */
	values?: Record<string, string | undefined>;
	/** Which form it was, on a page with several. */
	form?: string;
}

/** What a form's submission can be given. */
export interface FormSubmissionOptions {
	/** Its name, on a page with several forms: the action gives it back as `form`. */
	name?: string;
	/** Whether the fields go back to how they started once it has succeeded. They do, unless it is said. */
	reset?: boolean;
	/** Hears how it went, after the page knows. */
	onResult?: (result: ActionResult) => void;
}

/**
 * A form and its action: whether it is on its way, and what came back wrong.
 *
 * ```svelte
 * <form method="POST" {@attach login.enhance}>
 * 	<TextField label="Email" name="email" value={login.value('email')} errorMessage={login.error('email')} />
 * 	<Button type="submit" loading={login.submitting}>Sign in</Button>
 * </form>
 * ```
 *
 * where `login` is `const login = new FormSubmission();`. It works without
 * JavaScript too: the page is loaded again and says the same.
 */
export class FormSubmission {
	readonly #options: FormSubmissionOptions;
	#submitting = $state(false);
	/** Fields the reader has been back to. What was wrong with them may not be any more. */
	readonly #touched = new SvelteSet<string>();
	/** What was last sent, for fields that keep it once it has succeeded. */
	#sent = $state.raw<Record<string, string>>({});

	constructor(options: FormSubmissionOptions = {}) {
		this.#options = options;
	}

	get #problems(): FormProblems | undefined {
		const said = page.form as FormProblems | null | undefined;
		return said && typeof said === 'object' && (this.#options.name === undefined || said.form === this.#options.name) ? said : undefined;
	}

	/** Whether it has been sent and hasn't been answered. */
	get submitting(): boolean {
		return this.#submitting;
	}

	/**
	 * What is wrong with a field, until the reader changes it.
	 *
	 * @param field The field's `name` in the form.
	 */
	error(field: string): string | undefined {
		if (this.#touched.has(field)) return undefined;
		const said = this.#problems?.errors?.[field];
		return Array.isArray(said) ? said[0] : said || undefined;
	}

	/** What is wrong with all of it. */
	get message(): string | undefined {
		return this.#problems?.message;
	}

	/**
	 * What was in a field when it was sent, unless the form has started again since.
	 *
	 * @param field The field's `name` in the form.
	 */
	value(field: string): string | undefined {
		return this.#problems?.values?.[field] ?? this.#sent[field];
	}

	/** For the `<form>`, so that it is sent without loading the page again. */
	readonly enhance: Attachment<HTMLFormElement> = (form) => {
		const changed = ({ target }: Event) => {
			if (target instanceof Element && 'name' in target && target.name) this.#touched.add(String(target.name));
		};
		form.addEventListener('input', changed);
		form.addEventListener('change', changed);
		const detach = fromAction(enhance<any, any>, () => ({ cancel, formData }: { cancel: () => void; formData: FormData }) => {
			// A second press while the first is on its way.
			if (this.#submitting) return cancel();
			this.#submitting = true;
			this.#sent = Object.fromEntries([...formData].filter((entry): entry is [string, string] => typeof entry[1] === 'string'));
			return async ({ result, update }: { result: ActionResult; update: (options?: { reset?: boolean }) => Promise<void> }) => {
				const reset = this.#options.reset ?? true;
				if (reset && result.type === 'success') this.#sent = {};
				try {
					await update({ reset });
				} finally {
					this.#submitting = false;
				}
				this.#touched.clear();
				this.#options.onResult?.(result);
				if (result.type !== 'failure') return;
				await tick();
				form.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus();
			};
		})(form);
		return () => {
			detach?.();
			form.removeEventListener('input', changed);
			form.removeEventListener('change', changed);
		};
	};
}
