# Module kontour-ui-nav3

Navigation 3 scene strategies that lay a back stack out with kui's pane
scaffolds: a list beside its detail, and a main pane with a supporting one that
becomes a sheet on a narrow window.

A module of its own so that the library takes no navigation dependency: the
scaffolds work for anyone, and this is the part that reads a back stack.

**This is the reference, not the documentation.** How to set it up, and why the
scenes are keyed the way they are, is in [the Navigation 3 guide](https://docs.kontour.io/ui/compose/navigation-3).

# Package io.kontour.ui.nav3

`rememberListDetailSceneStrategy` with `listPane` and `detailPane`, and
`rememberSupportingPaneSceneStrategy` with `mainPane` and `supportingPane`.
