<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [
		flag('Several files', true),
		flag('Images only'),
		flag('Start with files', true),
		flag('Takes drops', true),
		flag('Error'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { FileField, FileTypes, PickedFile } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const file = (name: string, size: number) =>
		new PickedFile({ name, size, mimeType: null, read: async () => new Uint8Array(size) });
	const some = [file('platform.jpg', 2_400_000), file('timetable.pdf', 184_000), file('notes.txt', 512)];
	let files = $derived<readonly PickedFile[]>(
		values['Start with files'] ? some.slice(0, values['Several files'] ? 3 : 1) : [],
	);
</script>

<FileField
	bind:files
	name="attachments"
	label={values['Several files'] ? 'Attachments' : 'Attachment'}
	supporting={values['Images only'] ? 'Photos of the stop' : 'Anything that helps'}
	errorMessage={values['Error'] ? 'That one is too large' : undefined}
	types={values['Images only'] ? FileTypes.of('image/*') : FileTypes.any}
	multiple={values['Several files'] === true}
	acceptsDrops={values['Takes drops'] === true}
	disabled={values['Disabled'] === true}
	style="max-width: 360px"
/>
