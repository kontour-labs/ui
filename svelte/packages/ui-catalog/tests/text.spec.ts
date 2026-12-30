import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const caret = (field: Locator) => field.evaluate((it: HTMLInputElement) => it.selectionStart);
const place = (field: Locator, at: number, to = at) =>
	field.evaluate((it: HTMLInputElement, [from, end]) => it.setSelectionRange(from!, end!), [at, to]);

/** What a form round the demo would send. */
const sent = (field: Locator) =>
	field.evaluate((it: HTMLInputElement) => {
		const form = document.createElement('form');
		it.closest('.stage')!.append(form);
		it.setAttribute('form', (form.id = 'sent'));
		const values = [...new FormData(form).entries()].map(([name, value]) => [name, value instanceof File ? value.name : value]);
		it.removeAttribute('form');
		form.remove();
		return values;
	});

/** A paste, without the machine's own clipboard: what the browser says before it, and what it does if it may. */
const paste = (field: Locator, text: string) =>
	field.evaluate((it: HTMLInputElement, data) => {
		const event = { inputType: 'insertFromPaste', data, bubbles: true };
		if (!it.dispatchEvent(new InputEvent('beforeinput', { ...event, cancelable: true }))) return;
		it.setRangeText(data, it.selectionStart!, it.selectionEnd!, 'end');
		it.dispatchEvent(new InputEvent('input', event));
	}, text);

test('a field with an error stays the error’s colour while it has the focus', async ({ page }) => {
	await open(page, '/specimen/textfield-error?motion=reduced');
	const input = page.locator('.k-field-input');
	const colours = () =>
		input.evaluate((it) => {
			const field = it.closest('.field')!;
			return [getComputedStyle(field.querySelector('.label')!).color, getComputedStyle(field.querySelector('.frame')!, '::after').borderTopColor];
		});
	const before = await colours();
	await input.focus();
	await page.evaluate(() => new Promise((done) => setTimeout(done, 300)));
	expect(await colours()).toEqual(before);
});

test.describe('a masked field', () => {
	const card = async (page: Page) => {
		await open(page, '/components/phone-field');
		await choose(page, 'Show', 'card');
		return page.getByLabel('Card number');
	};

	test('is masked in the first HTML', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/specimen/phonefield');
		await expect(page.getByLabel('Mobile')).toHaveValue('0412 345 678');
		await context.close();
	});

	test('shows the groups and holds the digits', async ({ page }) => {
		const field = await card(page);
		await field.pressSequentially('12345678x9');
		await expect(field).toHaveValue('1234 5678 9');
		await expect(page.getByText('Held as 123456789')).toBeVisible();
	});

	test('keeps the caret where the reader is typing', async ({ page }) => {
		const field = await card(page);
		await field.pressSequentially('12345678');
		await place(field, 2);
		await field.pressSequentially('99');
		await expect(field).toHaveValue('1299 3456 78');
		expect(await caret(field)).toBe(4);
		await page.keyboard.press('Backspace');
		await expect(field).toHaveValue('1293 4567 8');
		expect(await caret(field)).toBe(3);
	});

	test('deletes the digit past a separator, from either side', async ({ page }) => {
		const field = await card(page);
		await field.pressSequentially('12345678');
		await place(field, 5);
		await page.keyboard.press('Backspace');
		await expect(field).toHaveValue('1235 678');
		expect(await caret(field)).toBe(3);
		await place(field, 4);
		await page.keyboard.press('Delete');
		await expect(field).toHaveValue('1235 78');
		expect(await caret(field)).toBeGreaterThanOrEqual(4);
	});

	test('can be undone and done again', async ({ page }) => {
		const field = await card(page);
		await field.pressSequentially('123456');
		await expect(field).toHaveValue('1234 56');
		for (let step = 0; step < 12 && (await field.inputValue()) !== ''; step++) await page.keyboard.press('ControlOrMeta+z');
		await expect(field).toHaveValue('');
		await expect(page.getByText('Held as nothing yet')).toBeVisible();
		for (let step = 0; step < 12 && (await field.inputValue()) !== '1234 56'; step++) await page.keyboard.press('ControlOrMeta+Shift+z');
		await expect(field).toHaveValue('1234 56');
		await expect(page.getByText('Held as 123456', { exact: true })).toBeVisible();
	});

	test('takes a paste with its separators, or none of one that is too long', async ({ page }) => {
		const field = await card(page);
		await field.focus();
		await paste(field, '1234 5678 9012 3456');
		await expect(field).toHaveValue('1234 5678 9012 3456');
		await field.fill('');
		await field.focus();
		await paste(field, '1234 5678 9012 3456 7');
		await expect(field).toHaveValue('');
	});

	test('takes what is filled in for the reader', async ({ page }) => {
		const field = await card(page);
		await field.fill('1234567890123456');
		await expect(field).toHaveValue('1234 5678 9012 3456');
		await field.fill('not a card');
		await expect(field).toHaveValue('1234 5678 9012 3456');
	});

	test('sends a form what it holds', async ({ page }) => {
		await open(page, '/components/phone-field');
		const field = page.getByLabel('Mobile');
		await expect(field).toHaveValue('0412 345 678');
		expect(await sent(field)).toEqual([['mobile', '0412345678']]);
	});

	test('goes back to what it started with when its form is reset', async ({ page }) => {
		await open(page, '/components/phone-field');
		const field = page.getByLabel('Mobile');
		await field.fill('0498765432');
		await expect(page.getByText('Held as 0498765432')).toBeVisible();
		await field.evaluate((it: HTMLInputElement) => {
			const form = document.createElement('form');
			it.closest('.stage')!.append(form);
			it.setAttribute('form', (form.id = 'again'));
			form.reset();
		});
		await expect(field).toHaveValue('0412 345 678');
		await expect(page.getByText('Held as 0412345678')).toBeVisible();
	});

	test('keeps and masks what was typed before the JavaScript arrived', async ({ page }) => {
		let release = () => {};
		const held = new Promise<void>((resolve) => (release = resolve));
		await page.route('**/*.js', async (route) => {
			await held;
			await route.continue();
		});
		await page.goto('/components/phone-field', { waitUntil: 'commit' });
		const field = page.getByLabel('Mobile');
		await field.fill('0498 765432');
		release();
		await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
		await expect(field).toHaveValue('0498 765 432');
		await expect(page.getByText('Held as 0498765432')).toBeVisible();
	});

	test('leaves an input method to finish', async ({ page, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium can be told to compose');
		const field = await card(page);
		await field.focus();
		const session = await page.context().newCDPSession(page);
		await session.send('Input.imeSetComposition', { text: '12345', selectionStart: 5, selectionEnd: 5 });
		await expect(field).toHaveValue('12345');
		await session.send('Input.insertText', { text: '12345' });
		await expect(field).toHaveValue('1234 5');
		await session.send('Input.imeSetComposition', { text: 'ab', selectionStart: 2, selectionEnd: 2 });
		await session.send('Input.insertText', { text: 'ab' });
		await expect(field).toHaveValue('1234 5');
		await expect(page.getByText('Held as 12345', { exact: true })).toBeVisible();
	});
});

test.describe('PhoneField', () => {
	test('takes a number as someone else wrote it', async ({ page }) => {
		await open(page, '/components/phone-field');
		const field = page.getByLabel('Mobile');
		await field.selectText();
		await paste(field, '(0498) 765-432');
		await expect(field).toHaveValue('0498 765 432');
	});
});

test.describe('NumberField', () => {
	const field = (page: Page) => page.getByLabel('Top up');

	test('refuses what is not part of a number, and leaves the caret', async ({ page }) => {
		await open(page, '/components/number-field');
		await field(page).pressSequentially('1a2.5-');
		await expect(field(page)).toHaveValue('125');
		await place(field(page), 1);
		await field(page).pressSequentially('x');
		await expect(field(page)).toHaveValue('125');
		expect(await caret(field(page))).toBe(1);
	});

	test('takes a decimal and a minus once it is told to', async ({ page }) => {
		await open(page, '/components/number-field');
		await page.getByLabel('Decimals').check();
		await page.getByLabel('Negatives').check();
		await field(page).pressSequentially('-0.5.1');
		await expect(field(page)).toHaveValue('-0.51');
		await expect(page.getByText('Read as -0.51')).toBeVisible();
	});

	test('is cleared by rules that no longer admit what is in it, and only then', async ({ page }) => {
		await open(page, '/components/number-field');
		await page.getByLabel('Decimals').check();
		await field(page).pressSequentially('12');
		await page.getByLabel('Decimals').uncheck();
		await expect(field(page)).toHaveValue('12');
		await page.getByLabel('Decimals').check();
		await field(page).pressSequentially('.5');
		await page.getByLabel('Decimals').uncheck();
		await expect(field(page)).toHaveValue('');
	});

	test('asks for the keyboard with the right keys', async ({ page }) => {
		await open(page, '/components/number-field');
		await expect(field(page)).toHaveAttribute('inputmode', 'numeric');
		await page.getByLabel('Decimals').check();
		await expect(field(page)).toHaveAttribute('inputmode', 'decimal');
	});
});

test.describe('PasswordField and SecretField', () => {
	test('is shown and hidden by a button that says which it will do', async ({ page }) => {
		await open(page, '/components/password-field');
		const field = page.getByLabel('Password', { exact: true });
		await field.pressSequentially('swan');
		await place(field, 2);
		await expect(field).toHaveAttribute('type', 'password');
		await page.getByRole('checkbox', { name: 'Show password' }).click();
		await expect(field).toHaveAttribute('type', 'text');
		await expect(field).toBeFocused();
		expect(await caret(field)).toBe(2);
		const hide = page.getByRole('checkbox', { name: 'Hide password' });
		await expect(hide).toBeChecked();
		await hide.click();
		await expect(field).toHaveAttribute('type', 'password');
		await expect(field).toHaveValue('swan');
	});

	test('tells a password manager which password is meant', async ({ page }) => {
		await open(page, '/components/password-field');
		await expect(page.getByLabel('Password', { exact: true })).toHaveAttribute('autocomplete', 'current-password');
		await page.getByLabel('Sign-up field').check();
		await expect(page.getByLabel('Choose a password')).toHaveAttribute('autocomplete', 'new-password');
	});

	test('is hidden again as its form is sent, so that no browser remembers it as text', async ({ page }) => {
		await open(page, '/components/password-field');
		const field = page.getByLabel('Password', { exact: true });
		await field.fill('swan');
		await page.getByRole('checkbox', { name: 'Show password' }).click();
		const type = await field.evaluate((it: HTMLInputElement) => {
			const form = document.createElement('form');
			it.closest('.stage')!.append(form);
			it.setAttribute('form', (form.id = 'signin'));
			form.addEventListener('submit', (event) => event.preventDefault());
			form.requestSubmit();
			return it.type;
		});
		expect(type).toBe('password');
		await expect(page.getByRole('checkbox', { name: 'Show password' })).toBeVisible();
	});

	test('a secret is hidden without being a password, and can’t be copied until it is shown', async ({ page }) => {
		await open(page, '/components/password-field');
		await choose(page, 'Kind', 'secret');
		const field = page.getByLabel('Timetable API key');
		await expect(field).toHaveAttribute('type', 'text');
		await expect(field).toHaveAttribute('autocomplete', 'off');
		const dots = () => field.evaluate((it) => getComputedStyle(it).getPropertyValue('-webkit-text-security'));
		const copies = () => field.evaluate((it) => it.dispatchEvent(new ClipboardEvent('copy', { bubbles: true, cancelable: true })));
		expect(await dots()).toBe('disc');
		expect(await copies()).toBe(false);
		await page.getByRole('checkbox', { name: 'Show' }).click();
		expect(await dots()).toBe('none');
		expect(await copies()).toBe(true);
	});
});

test.describe('CodeInput', () => {
	const at = '/components/code-input';
	const field = (page: Page) => page.getByLabel('Code from your messages');
	/** Which boxes are lit, by their place. */
	const lit = (page: Page) =>
		page.locator('.stage .box').evaluateAll((boxes) => boxes.flatMap((it, i) => (it.hasAttribute('data-active') ? [i] : [])));

	test('its boxes take a shape, colours and measurements', async ({ page }) => {
		await open(page, '/given');
		const boxes = page.locator('main .box');
		await expect(boxes).toHaveCount(4);
		await expect(boxes.first()).toHaveCSS('background-color', 'rgb(1, 2, 3)');
		expect(await boxes.first().evaluate((it) => getComputedStyle(it, '::after').borderTopColor)).toBe('rgb(4, 5, 6)');
		expect(await boxes.first().evaluate((it) => parseFloat(getComputedStyle(it).borderTopLeftRadius))).toBeLessThan(6);
		expect(await boxes.first().boundingBox()).toMatchObject({ width: 70, height: 70 });
	});

	test('fills a box for each character, and lights the next', async ({ page }) => {
		await open(page, at);
		await page.locator('.stage .box').nth(3).click({ force: true });
		await expect(field(page)).toBeFocused();
		await expect.poll(() => lit(page)).toEqual([0]);
		await page.keyboard.type('1x2 3');
		await expect(field(page)).toHaveValue('123');
		await expect.poll(() => lit(page)).toEqual([3]);
		await page.keyboard.press('Backspace');
		await expect(field(page)).toHaveValue('12');
		await expect.poll(() => lit(page)).toEqual([2]);
		await page.keyboard.type('34567');
		await expect(field(page)).toHaveValue('123456');
		await expect.poll(() => lit(page)).toEqual([5]);
	});

	test('a press goes to the end of what is typed, and a selection lights all it has', async ({ page }) => {
		await open(page, at);
		await field(page).pressSequentially('1234');
		await page.locator('.stage .box').first().click({ force: true });
		expect(await caret(field(page))).toBe(4);
		await page.keyboard.press('ControlOrMeta+a');
		await expect.poll(() => lit(page)).toEqual([0, 1, 2, 3]);
		await page.keyboard.type('9');
		await expect(field(page)).toHaveValue('9');
	});

	test('takes a paste however it is written, cut to length, and a whole one over another', async ({ page }) => {
		await open(page, at);
		await field(page).focus();
		await paste(field(page), '123-456');
		await expect(field(page)).toHaveValue('123456');
		await paste(field(page), ' 654 32100 ');
		await expect(field(page)).toHaveValue('654321');
		await paste(field(page), 'no code');
		await expect(field(page)).toHaveValue('654321');
	});

	test('says when it is complete, once each time', async ({ page }) => {
		await open(page, at);
		await field(page).pressSequentially('123456');
		await expect(page.getByText('Complete: 123456', { exact: true })).toBeVisible();
		await page.keyboard.type('7');
		await page.keyboard.press('Backspace');
		await page.keyboard.type('9');
		await expect(page.getByText('Complete: 123456, 123459', { exact: true })).toBeVisible();
		// As the browser fills one in from a message.
		await field(page).fill('654 321');
		await expect(page.getByText('Complete: 123456, 123459, 654321', { exact: true })).toBeVisible();
	});

	test('keeps letters as they are typed, where it takes them', async ({ page }) => {
		await open(page, at);
		await expect(field(page)).toHaveAttribute('inputmode', 'numeric');
		await expect(field(page)).toHaveAttribute('autocomplete', 'one-time-code');
		await page.getByLabel('Letters').check();
		await expect(field(page)).toHaveAttribute('inputmode', 'text');
		await field(page).pressSequentially('aB-3é');
		await expect(field(page)).toHaveValue('aB3');
		// And lets go of them when it doesn't.
		await page.getByLabel('Letters').uncheck();
		await expect(field(page)).toHaveValue('3');
	});

	test('hidden, it is not a password, and can’t be copied', async ({ page }) => {
		await open(page, at);
		const copies = () => field(page).evaluate((it) => it.dispatchEvent(new ClipboardEvent('copy', { bubbles: true, cancelable: true })));
		expect(await copies()).toBe(true);
		await page.getByLabel('Masked').check();
		await expect(field(page)).toHaveAttribute('type', 'text');
		expect(await field(page).evaluate((it) => getComputedStyle(it).getPropertyValue('-webkit-text-security'))).toBe('disc');
		expect(await copies()).toBe(false);
	});

	test('an error outranks the focus, and leaves the box its ground', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('Error').check();
		await field(page).focus();
		const edges = () =>
			page.locator('.stage .box').evaluateAll((boxes) => new Set(boxes.map((it) => getComputedStyle(it, '::after').borderTopColor)).size);
		const grounds = () => page.locator('.stage .box').evaluateAll((boxes) => new Set(boxes.map((it) => getComputedStyle(it).backgroundColor)).size);
		await expect.poll(edges).toBe(1);
		await expect.poll(grounds).toBe(2);
	});

	test('is sent by its form, and goes back when that is reset', async ({ page }) => {
		await open(page, at);
		await field(page).pressSequentially('1234');
		expect(await sent(field(page))).toEqual([['code', '1234']]);
		await field(page).evaluate((it: HTMLInputElement) => {
			const form = document.createElement('form');
			it.closest('.stage')!.append(form);
			it.setAttribute('form', (form.id = 'again'));
			form.reset();
		});
		await expect(field(page)).toHaveValue('');
		await field(page).pressSequentially('5');
		await expect(field(page)).toHaveValue('5');
	});

	test('is whole in the first HTML', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/specimen/codeinput');
		await expect(page.getByLabel('Code')).toHaveValue('4821');
		await expect(page.locator('.box')).toHaveCount(6);
		await context.close();
	});

	test('keeps what was typed before the JavaScript arrived', async ({ page }) => {
		let release = () => {};
		const held = new Promise<void>((resolve) => (release = resolve));
		await page.route('**/*.js', async (route) => {
			await held;
			await route.continue();
		});
		await page.goto(at, { waitUntil: 'commit' });
		await field(page).fill('123-456');
		release();
		await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
		await expect(field(page)).toHaveValue('123456');
		await expect(page.getByText('Complete: 123456', { exact: true })).toBeVisible();
	});

	test('eight boxes fit a narrow phone, with text at 200%, and run from the left in Arabic', async ({ page }) => {
		await page.setViewportSize({ width: 320, height: 640 });
		await open(page, `${at}?dir=rtl`);
		await choose(page, 'Length', '8');
		await page.addStyleTag({ content: 'html { font-size: 200% }' });
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		await field(page).pressSequentially('12345678');
		const { boxes, room, letter } = await field(page).evaluate((input) => {
			const style = getComputedStyle(input);
			const canvas = document.createElement('canvas').getContext('2d')!;
			canvas.font = `${style.fontWeight} ${style.fontSize} ${style.fontFamily}`;
			return {
				boxes: [...input.parentElement!.querySelectorAll('.box')].map((it) => it.getBoundingClientRect()).map(({ left, right }) => ({ left, right })),
				room: input.closest('.room')!.getBoundingClientRect().toJSON() as DOMRect,
				letter: canvas.measureText('8').width,
			};
		});
		expect(boxes).toHaveLength(8);
		for (const [i, box] of boxes.entries()) {
			expect(box.right - box.left).toBeGreaterThan(letter);
			if (i > 0) expect(box.left).toBeGreaterThan(boxes[i - 1]!.right);
		}
		expect(boxes[0]!.left).toBeGreaterThanOrEqual(room.left - 0.5);
		expect(boxes[7]!.right).toBeLessThanOrEqual(room.right + 0.5);
	});

	test('nothing scrolls its characters out of their boxes', async ({ page }) => {
		await open(page, at);
		await field(page).pressSequentially('123456');
		for (const key of ['Home', 'End', 'ArrowLeft', 'End']) await page.keyboard.press(key);
		expect(await field(page).evaluate((it) => it.scrollLeft)).toBe(0);
		// Each letter is a box and the space after it further along, and the first in the middle of its own.
		const off = await field(page).evaluate((it) => {
			const style = getComputedStyle(it);
			const canvas = document.createElement('canvas').getContext('2d')!;
			canvas.font = `${style.fontWeight} ${style.fontSize} ${style.fontFamily}`;
			const letter = canvas.measureText('0').width;
			const [first, second] = [...it.parentElement!.querySelectorAll('.box')].map((box) => box.getBoundingClientRect());
			return [
				Math.abs(letter + Number.parseFloat(style.letterSpacing) - (second!.left - first!.left)),
				Math.abs(Number.parseFloat(style.paddingLeft) + letter / 2 - first!.width / 2),
			];
		});
		for (const it of off) expect(it).toBeLessThan(0.2);
	});
});

test.describe('SearchField', () => {
	test('asks once the typing stops, and at once for Enter', async ({ page }) => {
		await page.clock.install();
		await open(page, '/components/search-field');
		const field = page.getByRole('searchbox');
		await field.pressSequentially('quay');
		await expect(page.getByText('Perth Busport')).toBeVisible();
		await page.clock.runFor(300);
		await expect(page.getByText('Perth Busport')).toBeHidden();
		await expect(page.getByText('Elizabeth Quay')).toBeVisible();
		await page.keyboard.press('Enter');
		await expect(page.getByText('Searched for quay')).toBeVisible();
	});

	test('is cleared by a button that is only there with something to clear', async ({ page, browserName }) => {
		await open(page, '/components/search-field');
		const clear = page.getByRole('button', { name: 'Clear search' });
		const field = page.getByRole('searchbox');
		await expect(clear).toBeHidden();
		await field.pressSequentially('quay');
		await clear.click();
		await expect(field).toHaveValue('');
		await expect(field).toBeFocused();
		await expect(clear).toBeHidden();
		// WebKit takes the typing and the clearing as one thing to undo, in any input.
		if (browserName === 'webkit') return;
		await page.keyboard.press('ControlOrMeta+z');
		await expect(field).toHaveValue('quay');
	});

	test('Escape clears it, and with nothing to clear goes on to what it is in', async ({ page }) => {
		await open(page, '/components/search-field');
		await page.evaluate(() => addEventListener('keydown', (event) => document.body.setAttribute('data-taken', String(event.defaultPrevented))));
		const field = page.getByRole('searchbox');
		await field.pressSequentially('quay');
		await field.press('Escape');
		await expect(field).toHaveValue('');
		await expect(field).toBeFocused();
		await expect(page.locator('body')).toHaveAttribute('data-taken', 'true');
		await field.press('Escape');
		await expect(page.locator('body')).toHaveAttribute('data-taken', 'false');
	});
});

test.describe('TextArea', () => {
	test('grows with its lines, and then scrolls', async ({ page }) => {
		await open(page, '/components/text-area');
		await choose(page, 'Lines', '1 to 4');
		const field = page.getByLabel('What went wrong?');
		await field.fill('one');
		const height = () => field.evaluate((it) => it.clientHeight);
		const one = await height();
		await field.press('End');
		await page.keyboard.press('Enter');
		await expect(field).toHaveValue('one\n');
		const line = await field.evaluate((it) => Number.parseFloat(getComputedStyle(it).lineHeight));
		await expect.poll(height).toBeCloseTo(one + line, -0.5);
		await field.fill('1\n2\n3\n4\n5\n6\n7');
		await expect.poll(height).toBeCloseTo(one + 3 * line, -0.5);
		expect(await field.evaluate((it) => it.scrollHeight > it.clientHeight)).toBe(true);
	});

	test('keeps what was typed before the JavaScript arrived', async ({ page }) => {
		let release = () => {};
		const held = new Promise<void>((resolve) => (release = resolve));
		await page.route('**/*.js', async (route) => {
			await held;
			await route.continue();
		});
		await page.goto('/components/text-area', { waitUntil: 'commit' });
		const field = page.getByLabel('What went wrong?');
		await field.fill('It was late');
		release();
		await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
		await expect(field).toHaveValue('It was late');
	});
});

test.describe('ImeChain', () => {
	test('Enter goes to the next field, and submits from the last', async ({ page }) => {
		await open(page, '/components/email-field');
		const email = page.getByLabel('Email');
		const password = page.getByLabel('Password', { exact: true });
		await expect(email).toHaveAttribute('enterkeyhint', 'next');
		await expect(password).toHaveAttribute('enterkeyhint', 'done');
		await email.press('Enter');
		await expect(password).toBeFocused();
		await password.press('Enter');
		await expect(page.getByText('Signed in')).toBeVisible();
	});

	test('in several lines Enter is a new one, though it is the last field', async ({ page }) => {
		await open(page, '/given');
		await page.getByLabel('Subject').press('Enter');
		const note = page.getByLabel('Note');
		await expect(note).toBeFocused();
		await expect(note).toHaveAttribute('enterkeyhint', 'enter');
		await page.keyboard.type('Late');
		await page.keyboard.press('Enter');
		await page.keyboard.type('again');
		await expect(note).toHaveValue('Late\nagain');
		await expect(page.getByText('Sent')).toHaveCount(0);
	});
});

const files = (page: Page) => page.locator('.stage input[type=file]');

/** Drags files over an element, and lets them go if it is asked to. */
const drag = (onto: Locator, events: string[], ...names: [string, string][]) =>
	onto.evaluate(
		(it, { events, names }) => {
			const dataTransfer = new DataTransfer();
			for (const [name, type] of names) dataTransfer.items.add(new File(['x'], name, { type }));
			return events.map((type) => it.dispatchEvent(new DragEvent(type, { dataTransfer, bubbles: true, cancelable: true })));
		},
		{ events, names },
	);

test.describe('FileField', () => {
	const pdf = { name: 'times.pdf', mimeType: 'application/pdf', buffer: Buffer.from('x') };
	const png = { name: 'stop.png', mimeType: 'image/png', buffer: Buffer.from('xy') };

	test('adds each pick to the last, once each, and sends them', async ({ page }) => {
		await open(page, '/components/file-field');
		await page.getByLabel('Start with files').uncheck();
		await files(page).setInputFiles([pdf]);
		await files(page).setInputFiles([pdf, png]);
		await expect(page.getByRole('button', { name: /^Remove/ })).toHaveCount(2);
		expect(await sent(files(page))).toEqual([['attachments', 'times.pdf'], ['attachments', 'stop.png']]);
		await page.getByRole('button', { name: 'Remove times.pdf' }).click();
		await expect(page.getByRole('button', { name: 'Remove stop.png' })).toBeFocused();
		expect(await sent(files(page))).toEqual([['attachments', 'stop.png']]);
		await page.keyboard.press('Enter');
		await expect(files(page)).toBeFocused();
	});

	test('holds one, and changes it for another', async ({ page }) => {
		await open(page, '/components/file-field');
		await page.getByLabel('Several files').uncheck();
		await files(page).setInputFiles([pdf]);
		await expect(page.getByText('times.pdf')).toBeVisible();
		await files(page).setInputFiles([png]);
		await expect(page.getByText('times.pdf')).toBeHidden();
		await page.getByRole('button', { name: 'Remove stop.png' }).click();
		await expect(page.getByText('Choose file…')).toBeVisible();
	});

	test('is as tall with files in it as without', async ({ page }) => {
		await open(page, '/components/file-field');
		const height = () => page.locator('.stage .frame').evaluate((it) => it.getBoundingClientRect().height);
		const full = await height();
		await page.getByLabel('Start with files').uncheck();
		expect(await height()).toBe(full);
	});

	test('takes files that are dropped, of its own types only', async ({ page }) => {
		await open(page, '/components/file-field');
		await page.getByLabel('Start with files').uncheck();
		await page.getByLabel('Images only').check();
		const field = files(page);
		await drag(field, ['dragenter', 'dragover'], ['stop.png', 'image/png']);
		await expect(page.getByText('Drop files here')).toBeVisible();
		await drag(field, ['drop'], ['stop.png', 'image/png'], ['times.pdf', 'application/pdf']);
		await expect(page.getByText('stop.png')).toBeVisible();
		await expect(page.getByText('times.pdf')).toBeHidden();
		// Turned away, and still kept from the browser, which would open it over the page.
		expect(await drag(field, ['dragenter', 'dragover', 'drop'], ['times.pdf', 'application/pdf'])).toEqual([false, false, false]);
		await expect(page.getByText('times.pdf')).toBeHidden();
	});

	// A page each: Chromium doesn't always open a second picker straight after a first.
	for (const [where, spot] of Object.entries({ 'on a file': '.name', 'at its end': '.frame .end' })) {
		test(`a press ${where} opens the picker`, async ({ page }) => {
			// Listened for before the page is there: told to as the press is on its way, Chromium may be too late.
			const picker = page.waitForEvent('filechooser');
			await open(page, '/components/file-field');
			const box = (await page.locator(`.stage ${spot}`).first().boundingBox())!;
			await page.mouse.click(box.x + box.width / 2, box.y + box.height / 2);
			await picker;
		});
	}
});

test.describe('DropZone', () => {
	test('says how a drag stands with it', async ({ page }) => {
		await open(page, '/components/drop-zone');
		const zone = page.locator('.stage .zone');
		await expect(zone).toHaveAttribute('data-status', 'idle');
		await drag(page.locator('h1'), ['dragenter'], ['a.pdf', 'application/pdf']);
		await expect(zone).toHaveAttribute('data-status', 'available');
		await drag(zone, ['dragenter', 'dragover'], ['a.pdf', 'application/pdf']);
		await expect(zone).toHaveAttribute('data-status', 'over');
		await drag(page.locator('h1'), ['dragenter', 'dragleave'], ['a.pdf', 'application/pdf']);
		await expect(zone).toHaveAttribute('data-status', 'idle');
		await drag(zone, ['dragenter', 'dragover'], ['a.txt', 'text/plain']);
		await expect(zone).toHaveAttribute('data-status', 'idle');
	});

	test('takes what is dropped, and not while it is disabled', async ({ page }) => {
		await open(page, '/components/drop-zone');
		const zone = page.locator('.stage .zone');
		await page.getByLabel('Disabled').check();
		await drag(zone, ['dragenter', 'dragover', 'drop'], ['a.pdf', 'application/pdf']);
		await expect(zone).not.toContainText('a.pdf');
		await page.getByLabel('Disabled').uncheck();
		await drag(zone, ['dragenter', 'dragover', 'drop'], ['a.pdf', 'application/pdf']);
		await expect(zone).toContainText('a.pdf');
		await expect(zone).toHaveAttribute('data-status', 'idle');
	});

	test('its button opens the same picker', async ({ page }) => {
		await open(page, '/components/drop-zone');
		const picker = page.waitForEvent('filechooser');
		await page.getByRole('button', { name: 'Choose files' }).click();
		await (await picker).setFiles({ name: 'b.csv', mimeType: 'text/csv', buffer: Buffer.from('x') });
		await expect(page.locator('.stage .zone')).toContainText('b.csv');
	});
});
