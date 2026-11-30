# Changelog

What each released version of `botmaker-bot-api` changes, in a few bullets. sluice refuses to cut a version with no
section here; the release stamps `## [Unreleased]` with the version and date.

Sections are `## [x.y.z] — YYYY-MM-DD`, newest first.

## [Unreleased]

### Added

- **`Calls.call(bot)`** (2026-12-02): runs a linked bot and goes on only when it did what it is for; a call that
  failed or was stopped fails this run, saying which bot and why. The editor's built-in *Call a Bot* block writes it.
- **Linked parameters** (2026-11-30, spec `2026-11-30-linked-parameters-design.md`): `Link<T>` in
  `com.botmaker.bot.calls`, written by BotMaker into the bot's `calls/Links.java`, names the called bots' parameters
  that take one of the bot's own parameters' value. Nothing applies it at a call yet.

### Changed

- A part such as `Login::name` names the parameter of the bot's own groups (in `params/` or `params/bot/`) when one
  holds the type; the copy of a called bot's group, or a plugin's, counts only when none does.

## [0.1.0] — 2026-11-30

### Added

- **Calls of another bot** (2026-11-29, spec `2026-11-29-bot-contract-design.md`): `Calls.bot(Bots.X).run()` runs the
  bot the pom links and waits for its `CallResult` (`Done`, `Failed(why)`, `Stopped`); a called bot ends failed by
  `Ending.fail(why)`. `CalledBot` names a linked bot by its coordinate; the host writes each one into `calls/Bots.java`.
  Served by the run's agent (`Calls.serve`); with none, a call answers `Failed`.
- `ParamsMemory.setValues()` and `forgotten()` (2026-11-29): what a run set or forgot, which a call hands on.
- **A bot's parameters, pools, claims and secrets** (2026-11-29), moved here from the contract and the SDK:
  `com.botmaker.bot.params.Param` and `Params`, `com.botmaker.bot.pools.Pools`, `Pool` and `Claims`,
  `com.botmaker.bot.secrets.Secret`. `Pool.fills` takes a `Params.Of`. A condition on a parameter stays the SDK's
  (`Need.when`).
- **`Params` keeps the run's memory itself** (2026-11-29): `ParamsMemory` holds what a run set, each value's kept
  time, staleness and a reloaded generation, with the JDK only. Two doors the bot's runtime registers
  (`ServiceLoader`): `ParamsWriter` writes a kept value into `params/` (with none, the value stays in memory, one
  warning) and `Refresh` knows the game's facts (with none, `Params.refresh` answers `known`).
