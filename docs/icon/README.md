# IceSkates icon

## The icon

`docs/icon/icon.png` is the current icon. Its SHA-256 is `16fb724eca739fdf34d1b5a10fd8862ff5d0f282badf9de429dba9be516b9e14`.

## Making the icon

The icon is a headless Blender Cycles render. Its regeneration reads only ice-skates-improved-01.py, render_models.py, provenance.json, source-pixels.json and four texture snapshots. The committed output scene or metadata is kept when the render writes one. Files for rejected candidates, earlier icons, capture harnesses, verification runs and duplicate round-3 copies were removed because this render does not read them.

## Regenerating

```sh
cd docs/icon/provenance && nix shell nixpkgs#blender --command blender --background -noaudio --python-exit-code 1 --python ice-skates-improved-01.py
```

Compare the regenerated pixels with the committed icon. Blender renders in this repository were run headless on CPU.
