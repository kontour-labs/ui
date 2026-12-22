<!-- Something behind a bar, so that a floating one is seen to float. -->
<div class="page" aria-hidden="true">
	{#each { length: 6 }, row (row)}<div class={['line', row % 2 && 'short', row % 3 === 0 && 'accent']}></div>{/each}
</div>

<style>
	.page {
		position: absolute;
		inset: 0;
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xs);
		padding: var(--k-spacing-md);
	}
	.line {
		width: 90%;
		height: 14px;
		border-radius: var(--k-shape-capsule);
		background-color: var(--k-colour-outline);
	}
	.short {
		width: 60%;
	}
	.accent {
		background-color: var(--k-colour-accent-solid);
	}
</style>
