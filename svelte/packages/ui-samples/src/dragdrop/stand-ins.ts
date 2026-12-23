/** What a board's cards are, and what they are carried as. */
import { DragType, type PickedFile } from '@kontour-labs/ui';

export interface Task {
	id: number;
	title: string;
}
export const taskType = new DragType<Task>('task');
export const attachmentType = new DragType<PickedFile>('attachment');
