import { describe, expect, it } from 'vitest';
import { IconIndex } from './icon-index.ts';
import { nearly, searchIcons } from './search.ts';

/*
 * The icon browser's search: by name, by Tabler's tags, by the synonyms the tags
 * miss, by plural and by one letter wrong, closest first. The cases are those of
 * the Compose site's `IconSearchTest`.
 *
 * Over real entries: these lines are Tabler 3.48's own, as `docs/checks/icondata.py`
 * lays them out.
 */
const index = IconIndex.parse(
	[
		'tabler\t3.48.0\t24\t11\t128',
		'a-b-2\tText\ttest,visual,user,design\t0',
		'adjustments-cog\tSystem\tsettings,gear,mechanism,machinery,wheel,engine,operation,control,process,system\t0',
		'arrow-big-up\tArrows\tdirection,north,pointer,top,increase,navigation,flow,navigate\t1',
		'arrow-left\tArrows\tback,swipe,return,direction,pointer,navigation,flow,navigate\t0',
		'arrow-up\tArrows\ttop,point,direction,pointer,increase,navigation,flow,navigate,move\t0',
		'arrows-up\tArrows\tdirection,north,top,increase,navigation,flow,rise,upward\t0',
		'auth-2fa\tDevelopment\tlogin,password,verification,code,two-step,programming,software,coding\t0',
		'building\tBuildings\tflat,office,city,urban,scyscraper,architecture,construction,structure,property\t0',
		'check\tSystem\ttick,yes,confirm,control,operation,approve,function,interface,management\t1',
		'cube-3d-sphere\tSystem\tprinting,vector,shape\t0',
		'door\tSystem\tentrance,home,house,room\t0',
		'fence\tBuildings\tgarden,home,house,farm,wood,barrier,architecture,structure,construction\t1',
		'home\tBuildings\thouse,dashboard,living,building,main,architecture,structure,start,construction\t1',
		'home-2\tBuildings\thouse,dashboard,living,building,main,architecture,structure,start,construction\t1',
		'home-check\tBuildings\thouse,tick,mark,assure,safety,main,architecture,structure\t0',
		'number-123\tNumbers\tnumbers,digit,one,two,three,numeric,numeral,count\t0',
		'search\tSystem\tfind,magnifier,magnifying glass,look,seek,query,browse\t1',
		'settings\tSystem\tcog,edit,gear,preferences,tools,config,options,control,operation\t1',
		'settings-2\tSystem\tcog,edit,gear,preferences,tools,config,options,control,operation\t0',
		'trash\tSystem\tgarbage,delete,remove,bin,ash-bin,uninstall,dustbin,control,operation\t1',
		'user\tSystem\tperson,account,control,operation,profile,member,function,interface,management\t1',
		'window\tBuildings\thouse,view,glass,apartment,vehicle,light,frame,home,building\t0',
		'x\tSystem\tcancel,remove,delete,empty,close\t1',
		'zoom\tMap\tfind,magnifier,magnifying glass,location,navigation,magnify,enlarge,scale,focus\t1',
	].join('\n'),
)!;
const names = (query: string) => searchIcons(index.entries, query).map(({ name }) => name);

describe('searching the icons', () => {
	it('lists every icon alphabetically when nothing is typed', () => {
		expect(names('')).toHaveLength(index.entries.length);
		expect(names('')).toEqual(names('').toSorted());
	});

	it('takes a house for a home', () => {
		expect(names('house')[0]).toBe('home');
		expect(names('house')).toEqual(expect.arrayContaining(['window', 'door']));
	});

	it('puts the name itself first', () => {
		expect(names('home').slice(0, 3)).toEqual(['home', 'home-2', 'home-check']);
		expect(names('HOME')[0]).toBe('home');
	});

	it('finds for a plural what its singular does', () => {
		expect(names('houses')).toEqual(names('house'));
	});

	it('needs every word to answer', () => {
		const found = names('arrow up');
		expect(found[0]).toBe('arrow-up');
		expect(found).not.toContain('arrow-left');
		expect(found.filter((name) => !name.includes('arrow'))).toEqual([]);
	});

	it('is led to an icon by a synonym its tags miss', () => {
		expect(names('gear')[0]).toBe('settings');
		expect(names('close')[0]).toBe('x');
		expect(names('delete')[0]).toBe('trash');
	});

	it('still finds something for a word typed wrong', () => {
		expect(names('hosue')).toEqual(expect.arrayContaining(['home', 'door']));
		expect(names('qqqqq')).toEqual([]);
	});

	it('knows words that are one edit apart', () => {
		expect(nearly('house', 'hosue')).toBe(true);
		expect(nearly('house', 'hous')).toBe(true);
		expect(nearly('house', 'houses')).toBe(true);
		expect(nearly('house', 'horse ')).toBe(false);
		expect(nearly('house', 'mouse2')).toBe(false);
	});
});
