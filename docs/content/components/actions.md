# Actions

Things the user presses to make something happen.

| | For | Instead of |
|---|---|---|
| [`Button`](button.md) | An action with a name | An `IconButton`, when there is room for the word |
| [`IconButton`](icon-button.md) | An action with no room for a name | A `Button`, whenever there is room |
| [`TextButton`](text-button.md) | A pressable word at the size of the text | A `Button`, when it is a control and not a word |
| [`IconToggleButton`](icon-toggle-button.md) | An icon that is on or off: favourite, mute | A `Switch`, when the state deserves a label |
| [`FloatingActionButton`](fab.md) | The one action a whole screen exists for | A `Button`, for anything else |
| [`ExtendedFloatingActionButton`](extended-fab.md) | A FAB whose icon needs a word beside it | `FloatingActionButton`, when the icon carries it |
| [`FabMenu`](fab-menu.md) | Several actions behind the one FAB | A `Toolbar`, when they belong on the chrome |
| [`SplitButton`](split-button.md) | One usual action, with variants a tap away | A `Button` + menu, when there is no *usual* one |
| [`ButtonGroup`](button-group.md) | Related actions that read as one control | `SegmentedControl`, when one is *selected* |
| [`Toolbar`](toolbar.md) | A floating surface of actions over other content | `TopBar`, when it is the screen's own chrome |
| [`Modifier.pressable`](modifier-pressable.md) | Something of your own, pressed as the library's buttons are | A plain click handler, which gives you the press and nothing else |

A button that is working shows a `Spinner` in place of its label. The spinner is under
Display, beside `LinearProgress` and `Skeleton`, with the other ways to say that
something is happening. It isn't linked from here, because a component's page is filed
in the family that links to it.
