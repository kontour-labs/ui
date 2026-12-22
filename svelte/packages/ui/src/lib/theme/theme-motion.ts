import { enclosingTheme, useTheme } from './context.svelte.ts';
import { motion, type Motion, type Spring } from './generated/tokens.ts';
import type { Tween } from './motion.ts';

/** The theme's movements, for a component that has to move something itself. */
export interface ThemeMotion {
	readonly reduceMotion: boolean;
	/** One of the theme's springs, or its fast tween under reduced motion, as `--k-motion-spring-*` are. */
	spring(name: 'snappy' | 'default' | 'gentle' | 'bouncy'): Spring | Tween;
	/** `--k-motion-tween-*`. */
	tween(name: 'default' | 'fast' | 'exit' | 'slow'): Tween;
}

/**
 * The theme's movements as numbers. Call it while the component is being set
 * up. Where CSS can do the moving, let it: `var(--k-motion-spring-snappy)`.
 */
export function useMotion(): ThemeMotion {
	const theme = useTheme();
	const context = enclosingTheme();
	const all = (): Motion => ({ ...motion, ...context?.choices.tokens.motion });
	const tween: ThemeMotion['tween'] = (name) => {
		const { fast, slow, default: usual, standard, exit } = all();
		const duration = theme.reduceMotion || name === 'fast' || name === 'exit' ? fast : name === 'slow' ? slow : usual;
		return { duration, easing: name === 'exit' ? exit : standard };
	};
	return {
		get reduceMotion() {
			return theme.reduceMotion;
		},
		spring(name) {
			if (theme.reduceMotion) return tween('fast');
			const { springSnappy: snappy, springDefault: usual, springGentle: gentle, springBouncy: bouncy } = all();
			return { snappy, default: usual, gentle, bouncy }[name];
		},
		tween,
	};
}
