import type { Specimen } from '../../specimen.ts';

export const display: Specimen[] = [
	// No role: a `<summary>` has none of its own that every browser agrees on. `display.spec.ts` presses it.
	{ name: 'Accordion', slug: 'accordion', draw: 'Accordion', role: null },
	{ name: 'Accordion expanded', slug: 'accordion-expanded', draw: 'Accordion', props: { expanded: true }, role: null },
	{ name: 'AnimatedBanner', slug: 'animatedbanner', draw: 'AnimatedBanner', role: null },
	{ name: 'AnimatedCounter', slug: 'animatedcounter', draw: 'AnimatedCounter', role: null },
	{ name: 'Avatar', slug: 'avatar', draw: 'Avatar', role: null },
	{ name: 'Badge', slug: 'badge', draw: 'Badge', role: null },
	{ name: 'Banner', slug: 'banner', draw: 'Banner', role: 'button', accessibleName: 'Dismiss', minimumTarget: true },
	{ name: 'Banner dismissible', slug: 'banner-dismissible', draw: 'BannerDismissible', role: 'button', accessibleName: 'Dismiss' },
	{ name: 'BranchTimeline', slug: 'branchtimeline', draw: 'BranchTimeline', role: null },
	{ name: 'Callout', slug: 'callout', draw: 'Callout', role: null },
	{
		name: 'Callout warning',
		slug: 'callout-warning',
		draw: 'Callout',
		props: { tone: 'warning', text: 'Journey planning is unavailable while the timetable reloads.' },
		role: null,
	},
	{ name: 'Card', slug: 'card', draw: 'Card', role: null },
	// `carousel.spec.ts` turns it: a press on it does nothing.
	{ name: 'Carousel', slug: 'carousel', draw: 'Carousel', role: null },
	{ name: 'Carousel worm', slug: 'carousel-worm', draw: 'CarouselWorm', role: null },
	{ name: 'ChatBubble', slug: 'chatbubble', draw: 'ChatBubble', role: null },
	{ name: 'Kbd', slug: 'kbd', draw: 'Kbd', role: null },
	{ name: 'KeyValueList', slug: 'keyvaluelist', draw: 'KeyValueList', role: null },
	{ name: 'DropZone', slug: 'dropzone', draw: 'DropZone', role: null },
	{ name: 'Spinner', slug: 'spinner', draw: 'Spinner', role: 'progressbar', accessibleName: 'Loading' },
	{ name: 'Tag', slug: 'tag', draw: 'Tag', role: null },
	{ name: 'TagGroup', slug: 'taggroup', draw: 'TagGroup', role: 'button', accessibleName: 'Route 960', reportsDisabled: true },
	{ name: 'Timeline', slug: 'timeline', draw: 'Timeline', role: null },
	{ name: 'TimelineList', slug: 'timelinelist', draw: 'TimelineList', role: null },
	{ name: 'HorizontalTimeline', slug: 'horizontaltimeline', draw: 'HorizontalTimeline', role: null },
	{ name: 'ThumbnailStrip', slug: 'thumbnailstrip', draw: 'ThumbnailStrip', role: 'radio', accessibleName: 'Page 2 of 12', reportsDisabled: true },
];
