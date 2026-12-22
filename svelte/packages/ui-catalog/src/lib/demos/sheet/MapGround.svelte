<!-- A street map for a sheet to sit over, quiet enough that the sheet is what is being shown. Compose's of the same name. -->
<script lang="ts">
	const down = [12, 31, 50, 69, 88];
	const across = [8, 22, 36, 50, 64];
</script>

<div class="map" aria-hidden="true">
	<svg viewBox="0 0 100 100" preserveAspectRatio="none">
		<rect x="58" y="10" width="30" height="18" rx="2" class="park" />
		<path class="river" d="M0 72C30 64 55 86 100 74V86C55 98 30 76 0 84Z" />
		<g class="street">
			{#each down as x (x)}<path d="M{x} 0L{x + 4} 100" />{/each}
			{#each across as y (y)}<path d="M0 {y}L100 {y - 3}" />{/each}
		</g>
		<path class="road" d="M0 43L100 30M40 0L47 100" />
		<path class="line" d="M5 5L30 26Q42 36 56 38L98 44" />
	</svg>
	<span class="station"></span>
</div>

<style>
	.map {
		position: absolute;
		inset: 0;
		background: var(--k-colour-surface-sunken);
	}
	svg {
		display: block;
		width: 100%;
		height: 100%;
	}
	path {
		fill: none;
		stroke: var(--k-colour-surface);
		stroke-linecap: round;
		vector-effect: non-scaling-stroke;
	}
	.park {
		fill: var(--k-colour-success-container);
	}
	path.river {
		fill: var(--k-colour-info-container);
		stroke: none;
	}
	.street path {
		stroke-width: 3px;
	}
	.road {
		stroke-width: 7px;
	}
	path.line {
		stroke: var(--k-colour-accent-solid);
		stroke-width: 4px;
	}
	.station {
		position: absolute;
		left: 44%;
		top: 36.5%;
		box-sizing: border-box;
		width: 21px;
		height: 21px;
		margin: -10.5px;
		border: 3px solid var(--k-colour-accent-solid);
		border-radius: 50%;
		background: var(--k-colour-surface);
	}
</style>
