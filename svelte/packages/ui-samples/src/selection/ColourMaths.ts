import { colourFromHex, hsvToColour, toHsv } from '@kontour-labs/ui';
import { colour, fallback } from './stand-ins.ts'; // not shown

const warmer = hsvToColour({ ...toHsv(colour), hue: 30 });
const fromBrandSheet = colourFromHex('#3355AA') ?? fallback;
export { fromBrandSheet, warmer }; // not shown
