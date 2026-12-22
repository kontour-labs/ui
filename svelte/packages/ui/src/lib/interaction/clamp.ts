export const clamp = (value: number, low = 0, high = 1): number => Math.min(high, Math.max(low, value));
