declare module 'virtual:kontour-docs/sources' {
	const sources: string;
	export default sources;
}
declare module 'virtual:kontour-docs/site' {
	const site: import('#content/types.ts').Site;
	export default site;
}
