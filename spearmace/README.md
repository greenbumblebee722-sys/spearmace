# Spear Mace (Fabric, Minecraft 1.21.11)

A candy-striped hybrid weapon:
- Spear: jab, charge/lunge, extended reach (vanilla spear components on the diamond tier).
- Mace: hit after falling >1.5 blocks for the mace smash bonus + shockwave knockback.

Recipe (vertical): heavy core / diamond spear / breeze rod.
Creative: Combat tab, or `/give @s spearmace:spear_mace`.

## Build
1. Easiest: generate a blank project at https://fabricmc.net/develop/template (MC 1.21.11, Yarn),
   then copy `src/` over the template's `src/`, and keep the template's gradle wrapper.
2. `./gradlew build` -> jar in `build/libs/`.
If a version in gradle.properties isn't found, use the latest listed on https://fabricmc.net/develop/.
