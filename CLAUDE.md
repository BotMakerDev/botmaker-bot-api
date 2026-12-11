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
  `calls/Bots.java`, never by hand; `Call.set(ParamKey, value)` is the only way a caller reaches a called bot's
  parameter, which the host's generated builder in `Bots.java` wraps as a setter, each key written from the called
  bot's marks (2026-12-03, spec `2026-12-03-called-bot-takes-design.md`; `@Param.FromCaller` and `Call.with` removed;
  by key since 2026-12-04, plan `2026-12-04-params-variants.md` phase 5b). `Coordinate` is a bot's or plugin's
  `groupId:artifactId`, checked to be a folder name at construction.
- `params`: `@Param` groups and `Params` (set, get, known, forget, refresh a parameter by its method reference);
  `pools`: `@Pools`, `Pool`, `Claims`, `Rests` (2026-12-06: a run rests a candidate it was dealt, kept by the host
  in its run registry); `secrets`: `Secret`, a secret's name, never its value (moved in 2026-11-29);
  `keys`: `Key` and `Key.Identity` (2026-12-05), marker interfaces a type the author makes implements so its parameter
  is one of the run's keys, which a plugin's session lock names by type.
  A condition on a parameter names the SDK's `Condition`, so it is the SDK's `Need.when`.
- `chains` (2026-12-11, spec `2026-12-11-recorded-chains-design.md`): `Chains`, the calls each plugin value was built
  by, which a plugin's woven methods report (`record`) and the host reads and writes Java from; `Call` is one of them.
  A woven class keeps its calls in a synthetic field behind `Chains.Recorded` (a weak map alone cost about 2.5 µs per
  value, the user picked the field, 2026-12-11); other values go to a weak identity map.
  Here because woven code links to it in every JVM that loads a plugin, and every bot has bot-api.
- Each capability is answered by a `Service` the run's agent installs before the bot's `main` (`Calls.serve`,
  `Claims.serve`, `Rests.serve`); with none (a test, a plain `java`), each answers what a run alone would.
- `Params` keeps the run's memory itself (`ParamsMemory`: values set, kept time, staleness, parts, a reloaded
  generation; 2026-11-29), memory only since 2026-12-04: a value set lasts the run, and keeping one for the next run is
  the host's (plan `2026-12-04-params-variants.md`), told each set and forget of a parameter, a fact's with its read
  time, by the `ParamsMemory.Kept` the agent installs (`keepWith`). A fact is the bot's, whatever its plugins (2026-12-05, plan
  phase 5e, the user's call): a group marked `params.Facts`, whose `scope` names the `keys.Key` types it is filed by
  beside the run's own scope; `@Param.WrittenByRun`, `@Param.KeyedBy` and the SDK's own `@Facts` are gone. Two doors
  are found by `ServiceLoader`: `ValueSpeller` spells a call's value as Java (plugin-host's `RunSpeller`), `Refresh`
  says how long a fact's reading holds and reads it again (the SDK's `SdkRefresh`; none: never stale, `refresh` is
  `known`).

## Rules

- No dependency, ever: not JDT, not Jackson, not another BotMaker module. A job that needs one is the host's,
  answered through a `Service` or a `ServiceLoader` door (`ValueSpeller`).
- No public constructor on a value: a factory (`CalledBot.from`) or the host builds it.
- Every public member says in its javadoc what it is *for*.
- A `Service` is implemented by the host only, so a member added later is abstract.
