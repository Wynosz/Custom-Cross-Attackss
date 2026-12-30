# Customizer crosshair and attack indicator
Author: Wynos_ | Fabric, client side | Minecraft 1.21.1, 1.21.4, 1.21.5, 1.21.6, 1.21.11

This is the SOURCE project. It has to be built into .jar files.

## Build with GitHub (nothing to install)
1. Create a GitHub repository and upload the contents of this folder, including the hidden `.github` folder.
2. Open the Actions tab, run "build", then download the jar for your version from the run page.

## Build on your PC
Install JDK 21 and Gradle 9.2+, then run `build_all.bat` (jars appear in `dist/`)
or one version: `gradle build -Pmc=1.21.4`

## Install
Put the jar and Fabric API into `.minecraft/mods`.

## Use
Default key: Right Shift (Options > Controls > Key Binds > "Customizer (Cross & Attack)").
- Canvas: left = draw, right = erase, middle = move, wheel = zoom. Drawing switches the shape to CUSTOM.
- Thickness, Length and Gap apply to preset shapes (they redraw the shape).
- Size and position are in real screen pixels.
- Adaptive color estimates the background from the block's map color and light (or the sky); it does not read screen pixels.
- With the custom indicator on, set vanilla "Attack Indicator" to Crosshair or Off to avoid a second one on the hotbar.
