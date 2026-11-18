# Contributing

- Commit messages have no co-author trailers; docs, comments and READMEs use the project credits.
  Credit for the port goes to Oculifelis; the original Electro-Magic Tools authors keep
  their credit as it stands in `neoforge.mods.toml` and the README.
- Created content (research, recipes, data maps, models, lang) comes from `tools/gen_data.py`; edit the
  generator, not the JSON.
- Build with `./gradlew build --no-daemon --max-workers=2`.
