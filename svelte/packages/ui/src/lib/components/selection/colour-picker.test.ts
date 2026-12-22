import { expect, it } from 'vitest';
import { cellColour, cellOf, channelFields, paletteColumns, paletteRows, pickedHsv, readChannel, sameColour } from './colour-picker.ts';

it('knows a colour however it is written', () => {
	expect(sameColour('#1E88E5', 'rgb(30, 136, 229)')).toBe(true);
	expect(sameColour('#1e88e5', '#1E88E5FF')).toBe(true);
	expect(sameColour('#1E88E5', '#1E88E580')).toBe(false);
});

it('keeps the hue it had when it is given a colour that has none', () => {
	for (const grey of ['#000000', '#FFFFFF', '#808080', '#010101']) expect(pickedHsv(grey, 207).hue).toBe(207);
	expect(pickedHsv('#00FF00', 207).hue).toBe(120);
});

it('finds every cell of the palette again from its colour', () => {
	for (let row = 0; row < paletteRows; row++) {
		for (let column = 0; column < paletteColumns; column++) expect(cellOf(cellColour(207, column, row))).toEqual([column, row]);
	}
	expect(cellOf({ hue: 0, saturation: 0, value: 0 })).toEqual([0, paletteRows - 1]);
});

it('writes a colour in each notation, and one with a part of it changed', () => {
	const fields = (format: 'rgb' | 'hsv' | 'hsl', withAlpha = false) => channelFields('#1E88E580', format, withAlpha);
	expect(fields('rgb', true).map((it) => [it.channel, it.value])).toEqual([
		['red', 30],
		['green', 136],
		['blue', 229],
		['alpha', 50],
	]);
	expect(fields('rgb')[0]!.with(255)).toBe('#FF88E580');
	expect(fields('rgb', true)[3]!.with(100)).toBe('#1E88E5');
	expect(fields('hsv').map((it) => it.value)).toEqual([208, 87, 90]);
	expect(fields('hsv')[2]!.with(0)).toBe('#00000080');
	expect(fields('hsl').map((it) => it.channel)).toEqual(['hue', 'saturation', 'lightness']);
	expect(fields('hsl')[2]!.with(100)).toBe('#FFFFFF80');
});

it('reads a number that the channel has, and waits for one that it hasn’t', () => {
	expect(readChannel(' 07 ', 255)).toBe(7);
	for (const text of ['', '256', '-1', '1.5', 'red']) expect(readChannel(text, 255)).toBeUndefined();
});
