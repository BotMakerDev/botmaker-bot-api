# CLAUDE.md

Guidance for working in **botmaker-bot-api**, what every BotMaker bot uses, whatever its plugins.

Read the umbrella `../CLAUDE.md` first and `../docs/superpowers/specs/2026-11-29-bot-contract-design.md` for why this
module exists.

## What this module is

The contract between a bot and the host, and through the host between bots. A bot names it from its creation, plugin
or none; `botmaker-studio-api` will depend on it (plan `2026-11-29-bot-calls-local.md` phase 2), so a plugin sees
the same classes.

- `calls`: `Calls.bot(CalledBot).run()` calls a bot the pom links and waits for its `CallResult`; `Ending.fail(why)`
  is how a called bot ends failed; `CalledBot` is a linked bot's coordinate, written by the host into the bot's
  `calls/Bots.java`, never by hand.
- Each capability is answered by a `Service` the run's agent installs before the bot's `main` (`Calls.serve`), the way
  `Claims.serve` is; with none (a test, a plain `java`), each answers what a run alone would.

## Rules

- No dependency, ever: not JDT, not Jackson, not another BotMaker module. A job that needs one is the host's,
  answered through a `Service` (the spec's split of the SDK's `RunParams`, §5.1).
- No public constructor on a value: a factory (`CalledBot.from`) or the host builds it.
- Every public member says in its javadoc what it is *for*.
- A `Service` is implemented by the host only, so a member added later is abstract.
