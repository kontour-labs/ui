import { foundation } from './specimens/foundation/index.ts';
import { action } from './specimens/action/index.ts';
import { selection } from './specimens/selection/index.ts';
import { text } from './specimens/text/index.ts';
import { display } from './specimens/display/index.ts';
import { indicators } from './specimens/indicators/index.ts';
import { list } from './specimens/list/index.ts';
import { overlay } from './specimens/overlay/index.ts';
import { menu } from './specimens/menu/index.ts';
import { dialog } from './specimens/dialog/index.ts';
import { toast } from './specimens/toast/index.ts';
import { sheet } from './specimens/sheet/index.ts';
import { nav } from './specimens/nav/index.ts';
import { datetime } from './specimens/datetime/index.ts';
import { table } from './specimens/table/index.ts';
import { charts } from './specimens/charts/index.ts';
import type { Specimen } from './specimen.ts';

/** Every specimen there is, which the contract and the pictures go through. */
export const specimens: Specimen[] = [...foundation, ...action, ...selection, ...text, ...display, ...indicators, ...list, ...datetime, ...table, ...charts, ...overlay, ...menu, ...dialog, ...toast, ...sheet, ...nav];
