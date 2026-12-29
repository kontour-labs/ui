import { describe, expect, test } from 'vitest';
import fixture from '../../../../../../design/fixtures/command-palette.json' with { type: 'json' };
import { commandMatches, commandsFor, commandSimilarity, type Command, commandRuns } from './command-matching.ts';

const command = (label: string, keywords: string[]): Command => ({ id: label, label, keywords, onAction: () => {} });
const lists = Object.fromEntries(Object.entries(fixture.commands).map(([name, list]) => [name, list.map((each) => command(...(each as [string, string[]])))]));

describe('design/fixtures/command-palette.json', () => {
	test.each(fixture.finds as [string, string, string[]][])('in %s, “%s” finds %j', (list, query, wanted) => {
		expect(commandsFor(lists[list]!, query, commandMatches, commandSimilarity).map((each) => each.label)).toEqual(wanted);
	});

	test.each(fixture.closeness as [string, string[], string, number][])('%s, or %j, for “%s” is %f', (label, keywords, query, wanted) => {
		expect(Math.abs(commandSimilarity(command(label, keywords), query) - wanted)).toBeLessThan(0.001);
	});
});

test('what an app gives decides what is found, and in what order', () => {
	const commands = ['Alpha', 'Beta', 'Gamma'].map((label) => command(label, []));
	const found = commandsFor(commands, 'x', (each) => each.label !== 'Beta', (each) => each.label.charCodeAt(0));
	expect(found.map((each) => each.label)).toEqual(['Gamma', 'Alpha']);
});

test('only commands beside each other with the same group are one', () => {
	const list = ['a:Trips', 'b:Trips', 'c:', 'd', 'e:Stops', 'f:Trips'].map((it) => {
		const [id, group] = it.split(':');
		return { id: id!, label: id!, onAction() {}, group };
	});
	const shape = (grouped: boolean) => commandRuns(list, grouped).map(({ group, commands }) => [group, commands.map(({ command, at }) => command.id + at).join(' ')]);
	expect(shape(true)).toEqual([['Trips', 'a0 b1'], [undefined, 'c2 d3'], ['Stops', 'e4'], ['Trips', 'f5']]);
	expect(shape(false)).toEqual([[undefined, 'a0 b1 c2 d3 e4 f5']]);
	expect(commandRuns([], true)).toEqual([]);
});
