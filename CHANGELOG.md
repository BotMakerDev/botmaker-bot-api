# Changelog

What each released version of `botmaker-bot-api` changes, in a few bullets. sluice refuses to cut a version with no
section here; the release stamps `## [Unreleased]` with the version and date.

Sections are `## [x.y.z] — YYYY-MM-DD`, newest first.

## [0.3.0] — 2026-12-21

### Added

- `Doors` is public (`com.botmaker.bot.Doors`, was `params`' own): one way to find a door.
- `@Choices` and `Choice` (2026-12-18): a `@Choices` class of `params/` says where a list parameter's entries are
  picked from, `Choice.from(Seen::devices).ranks(Account::codeDevices)`: a list fact the bot learned. Both ends are
  method references; `Choice` checks them as it is built.

## [0.2.0] — 2026-12-14

### Removed

- `chains` whole (`Chains`, `Call`, `Chains.Says`, `Chains.Recorded`; 2026-12-14, plan
  `2026-12-13-plugin-expressions.md` phase 9, never released): nothing records the calls a value was built by. A
  plugin edits a value as the bot wrote it, the contract's `value.Expr`; the entries below that name `Chains` describe
  the unreleased design it replaced.

### Added

- `chains.Chains` and `chains.Call` (2026-12-11, spec `2026-12-11-recorded-chains-design.md`): the calls each plugin
  value was built by, kept in the value's own woven field (`Chains.Recorded`), else weakly by identity; `record` is
  what a plugin's woven methods call, its method loaded once per call site through `Chains.method`, `of`, `replay`,
  `compact` (a later call that overrides an earlier one takes its place), `without`/`withArgs` (an editor's remove and
  change), `named` (a bot constant held by its name) and `splice` (a call the host could only keep as text).
- `Chains.Says` (2026-12-12, plan `2026-12-12-chain-call-rows.md` phase 1): a link's words in Studio's value editor,
  shown under its call and in "+ add a call" instead of its javadoc's first sentence.

### Changed

- **A public constructor starts a chain** (2026-12-12, plan `2026-12-11-recorded-chains.md` phase 8): woven code
  calls `Chains.built(value, constructor, args)` after a `new X(…)` outside X's nest, so `new ImageTemplate("ore")
  .at(…)` records its head. `Call.Invoked` holds an `Executable` (a `Method` or a `Constructor`), and `replay` builds
  a constructor's head with `newInstance`.
- `Chains.without` removes an opaque call too, and `without`/`withArgs` refuse with the failing link's own message
  (2026-12-12, plan `2026-12-12-chain-call-rows.md` phase 2).

### Changed

- `CalledBot` names one copy of a linked bot, its coordinate and the version the pom pins (2026-12-09, spec
  `2026-12-09-called-bot-copies-design.md`): `CalledBot.from("g:a:version")`, `of(Coordinate, version)`, `version()`,
  equal by both, so a bot may link its folder in development and a release of one bot at once, each its own
  `Bots` constant. `from("g:a")` and `of(Coordinate)` are gone.
- `Coordinate` refuses a part that starts or ends with a dot (`.git`, `...`, `bot.`), not only `.` and `..`
  (2026-12-05, plan `2026-12-04-params-variants.md` phase 9 audit): a host makes each part a folder name.

### Added

- `pools.Rests` (2026-12-06, plan `2026-12-06-tool-walks-and-rests.md` phase 2): `rest(Farm::account, time, why)` or
  `rest(GoogleAccount.class, time, why)` rests what a pool dealt this run, for that parameter or by the pool of that
  type, so no run of any bot on this computer is dealt it until its time (an account Google locked for hours). Served
  by the run's agent through `Rests.serve`, as `Claims` is; with none, nothing rests and the run's error stream says so.
  `restIdentity(time, why)` rests what the run was dealt for its identity, the parameter the host names so (phase 3:
  the SDK's end screen, which knows no parameter of the bot).
- `ParamKey.of` knows a library-bot's marker (2026-12-05, plan `2026-12-04-params-variants.md` phase 5h): a bot
  marker whose classes carry a pom declaring `<botmaker.library>true</botmaker.library>` (as the host compiles a linked
  library) is owned by that library, in whatever bot runs it; any other bot marker stays `botmaker.bot`'s.
- `ParamsMemory.heard(Method, Object, long)`, `ParamsMemory.parameter(ParamKey)` and `ValueSpeller.value(Type, String)`
  (2026-12-05, plan `2026-12-04-params-variants.md` phase 5g): a reading of a shared fact another live run kept is
  pushed into this run's memory, read by the run's own grammar, and held only when newer than what the run holds; it is
  never told back to the host.
- `keys.Key` and `Key.Identity` (2026-12-05, plan `2026-12-04-params-variants.md` phase 5d): a type the bot's author
  makes, such as a record `Shapes.Server`, whose value is one of the run's keys. A run's value of a key is its
  parameter of that type; a plugin's session lock names a key by its type, and the host fills it from the run, kept
  only as a hash of the value as written. A library-bot's key type is shared by every bot that links it.
- `Coordinate` (2026-12-04, phase 5b): a bot's or plugin's `groupId:artifactId`, checked in one place. `ParamKey`'s
  owner and `CalledBot` hold one, and `Call.set` takes a `ParamKey`: a caller names a called bot's parameter by its
  id, as `Bots.java` writes it.
- Every parameter has an id (2026-12-04, spec `2026-12-04-params-variants-design.md`): `ParamKey(owner, id)`, text
  `owner#ID`, read by `ParamKey.of(Method)` off the method's one mark. A bot's mark is its own annotation meta-annotated
  `@Param.Marker` (owner: the `botmaker.bot` system property); a plugin's is its `@ManagedMarker` (owner: the plugin
  pom in the marker's jar).
- `ValueSpeller` (2026-12-04): spells a call's value as Java, found by `ServiceLoader` (plugin-host's `RunSpeller`).
- `ParamsMemory.Kept` and `keepWith` (2026-12-04, plan `2026-12-04-params-variants.md` phase 3): the host hears each
  set and forget of a parameter, and keeps it for the next runs. Since phase 4 a fact is told too, and `Kept.set`
  carries the time it was made (`atMillis`), the fact's read time.
- `params.Facts` (2026-12-05, plan phase 5e): a fact is the bot's, whatever its plugins. `@Facts(scope = …)` on a
  `@Param` group makes its values facts, written by runs only and kept on this PC by the run's own scope and the run's
  value of each `keys.Key` type named (`Key.Identity` by default).

### Removed

- `@Param.WrittenByRun` and `Refresh.isFacts` (2026-12-05, phase 5e): a group is facts when it carries `params.Facts`,
  which bot-api reads itself; a runtime's `Refresh` only says how long a reading holds and reads it again.

- `ParamsWriter` (2026-12-04): a value set during a run lasts the run and is written into no file (`ParamsMemory` is
  memory only; its write-behind, `REWRITE_AFTER_MS` and the unwritten warning are gone). Spelling a call's value moved
  to `ValueSpeller`.
- `ParamsMemory.setValues()` and `forgotten()` (2026-12-04, phase 5): a call no longer hands the caller's values on;
  the called bot's values are the top bot's, compiled before the run.
- `RunValues`, `ParamsMemory.install` and `ParamsMemory.remembered` (2026-12-04, never released): a run's values are
  compiled into it, so nothing serves a parameter by `class#method`.
- `@Param.FromCaller`, `Call.with` and `Calls.Service`'s old run (2026-12-03, spec `2026-12-03-called-bot-takes-design.md`,
  never released): a call reaches a called bot's parameter by `Call.set("pkg.Group#method", value)` only; the entries
  below that name `FromCaller` describe the unreleased first design.
- Added for the above: `ParamsWriter.java(value)`, a value as Java, so a call can set a plugin's type.
- Added with it: `ParamsWriter.read(type, java)`, a call's value read back as the parameter's declared type.

### Added

- **`Calls.call(bot)`** (2026-12-02): runs a linked bot and goes on only when it did what it is for; a call that
  failed or was stopped fails this run, saying which bot and why. The editor's built-in *Call a Bot* block writes it.
- **What a called bot takes from its caller** (2026-12-03, spec `2026-12-03-called-bot-inputs-design.md`):
  `@Param.FromCaller` on a parameter's method; called, it takes the caller's parameter of the same type.
  `Calls.bot(bot).with(Google::work)` names which one when the caller has several of that type. `Calls.Service.run`
  takes the call's `with` list. The unreleased `Link<T>` of 2026-11-30 is removed: nothing copies or links a called
  bot's parameters any more.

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
