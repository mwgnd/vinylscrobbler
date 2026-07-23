# Play Store assets

Everything in this folder is upload-ready — the sizes and colour modes are the ones the Play
Console accepts, so these files go up as they are.

| File | Console slot | Spec |
|---|---|---|
| `icon-512.png` | App icon | 512×512, opaque PNG |
| `feature-graphic-1024x500.png` | Feature graphic | exactly 1024×500, no alpha |
| `screenshot-1-connect.png` | Phone screenshots | 1440×2332, no alpha |
| `screenshot-2-collection.png` | Phone screenshots | 1440×2332, no alpha |
| `screenshot-3-tracklist.png` | Phone screenshots | 1440×2332, no alpha |

`source/` holds the higher-resolution originals the uploads were derived from. Edit those, then
re-export into this folder — Play rejects a feature graphic that is not exactly 1024×500 or that
carries an alpha channel.

The launcher icon in `app/src/main/res/drawable-*/ic_launcher_foreground.webp` is generated from
`icon-512.png` (disc masked out at radius 167 of 512, scaled to 68dp inside the 108dp adaptive
canvas), so replacing the store icon means regenerating those too.
