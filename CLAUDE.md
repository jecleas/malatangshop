# Malatang Shop (Android)

A children's game: pick ingredients → choose a soup base → guess the price → get the cooked bowl and eat it. Kotlin + Jetpack Compose, one Gradle module, sister game to Christmas Town (art, drag and drop, audio and buttons come from there).

- `Data.kt`: food (weights in 50 g steps), soups, customers, prices ($1 per 50 g + the soup) and stars. The weight is never shown to the player: not seeing it is part of the guessing fun (the family asked for this). `GameState.kt`: all rules and the saved game (`Save`; give new fields defaults so old saves load). `RulesTest.kt` tests them.
- `Screens.kt`: one composable per `Step`. `Bowl.kt`: `BowlPx` draws bowl → broth → food → front of the bowl, so food is really inside it. `Drag.kt`: `DragBoard`, `Modifier.draggable` (`upDownOnly` lets a sideways swipe scroll the shelves). `Ui.kt`: stage scaling, text, buttons.
- Art: `assets/art/<name>.webp`; replace a file to change the picture. Everything should match the soft painted chibi style: no pictures put together from plain shapes, no round circle faces, original characters only.
- **Stand-ins until they are painted:** all ingredients except the carrot and noodles, the chopsticks and the star are Fluent Emoji (MIT) with a painted-style outline. The bowl, broths, pots, noodles, shelves, counter and characters are cut out of Christmas Town's paintings by `tools/art/stand_ins.py`. Briefs for the shop's own art are in `tools/art/gemini_sheets.py`: food (`veg`, `meat`, `extra`), `shop`, `soup`, `fridge`, `owner` and the `bg_*` backgrounds.
- Music: Jasmine Flower (Mo Li Hua, traditional), made by `tools/make_sounds.py`, then `ffmpeg -i in.wav -c:a aac -b:a 40k out.m4a`.
- Bump `versionCode` for every APK you hand out. This repository is public: keep personal details out.
