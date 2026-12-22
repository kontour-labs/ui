<!--
A dusk over the river, drawn: a sky pale at the top and deep at the foot, a low
sun, and a city's edge, so that the fade under a hero's title has something busy
to soften, as a photograph would. Or another sky over the same city.
-->
<script lang="ts" module>
	export interface Sky {
		gradient: string;
		light: string;
		at: [x: number, y: number];
	}
	const dusk: Sky = { gradient: '#f6d365, #fda085, #6b3f69, #2b1f4a', light: '#fff1c1', at: [72, 58] };
	/** Dusk, a clear morning, and night. */
	export const skies: Sky[] = [
		dusk,
		{ gradient: '#8ec5fc, #b8d8f8, #e0c3fc, #7a6b9a', light: '#fffdf0', at: [28, 34] },
		{ gradient: '#0f2027, #203a43, #2c5364, #16222a', light: '#e8ecf2', at: [62, 22] },
	];

	const towers: { x: number; width: number; height: number; lit: boolean }[] = [];
	for (let [x, index] = [0, 0]; x < 100; index++) {
		const width = 5 + (4 * ((index * 7) % 5)) / 4;
		towers.push({ x, width, height: 12 + (22 * ((index * 3) % 7)) / 6, lit: index % 2 === 0 });
		x += width + 0.8;
	}
</script>

<script lang="ts">
	let { sky = dusk }: { sky?: Sky } = $props();
</script>

<div class="sky" style:background="linear-gradient({sky.gradient})">
	<div class="light" style:left="{sky.at[0]}%" style:top="{sky.at[1]}%" style:background={sky.light}></div>
	{#each towers as tower (tower.x)}
		<div class="tower" data-lit={tower.lit ? '' : undefined} style:left="{tower.x}%" style:width="{tower.width}%" style:height="{tower.height}%"></div>
	{/each}
</div>

<style>
	.sky {
		position: relative;
		container-type: size;
		width: 100%;
		height: 100%;
		overflow: hidden;
	}
	.light {
		position: absolute;
		width: 18cqmin;
		height: 18cqmin;
		border-radius: 50%;
		translate: -50% -50%;
	}
	.tower {
		position: absolute;
		bottom: 0;
		background: #1b1430;
	}
	.tower[data-lit]::after {
		content: '';
		position: absolute;
		top: 20%;
		left: 30%;
		width: 18%;
		height: 8%;
		background: #ffd27a;
	}
</style>
