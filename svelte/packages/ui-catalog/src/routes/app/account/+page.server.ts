import { fail, type Actions } from '@sveltejs/kit';

export const load = () => ({ title: 'Account' });

export const actions: Actions = {
	default: async ({ request }) => {
		const data = await request.formData();
		const email = String(data.get('email') ?? '');
		const name = String(data.get('name') ?? '');
		await new Promise((done) => setTimeout(done, 150));
		const errors = {
			name: name ? undefined : 'Say what to call you',
			email: /^\S+@\S+$/.test(email) ? undefined : 'That isn’t an email address',
		};
		if (errors.name || errors.email) return fail(400, { errors, values: { email, name } });
		return { saved: email };
	},
};
