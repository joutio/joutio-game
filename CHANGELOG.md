## [0.7.2](https://github.com/joutio/joutio-game/compare/v0.7.1...v0.7.2) (2026-12-23)

### Bug Fixes

* **deps:** pin the final domain releases ([2ba47fa](https://github.com/joutio/joutio-game/commit/2ba47fa2cf32e26401fa8ae3e5cc2901b99e9765))

## [0.7.1](https://github.com/joutio/joutio-game/compare/v0.7.0...v0.7.1) (2026-12-23)

### Bug Fixes

* **deps:** pin the published domain releases ([f28e368](https://github.com/joutio/joutio-game/commit/f28e3683d49b31d94e001f2702271d904bf9641f))

## [0.7.0](https://github.com/joutio/joutio-game/compare/v0.6.6...v0.7.0) (2026-12-23)

### ⚠ BREAKING CHANGES

* domain contracts reshaped; schema reset (V1 only).
Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
Claude-Session: https://claude.ai/code/session_01SY4koa9iWd37JKs7uutTNQ

### Features

* serve per-player game reads and keep scores live on every answer ([64fe227](https://github.com/joutio/joutio-game/commit/64fe22788b33cd995c6cecf670f8c8b0d9eac4db))

## [0.6.6](https://github.com/joutio/joutio-game/compare/v0.6.5...v0.6.6) (2026-12-15)

### Bug Fixes

* **deps:** bump joutio-parent to 0.8.1 ([e51dae6](https://github.com/joutio/joutio-game/commit/e51dae67090830503db8d91370865faad8b7ed9b))

## [0.6.5](https://github.com/joutio/joutio-game/compare/v0.6.4...v0.6.5) (2026-12-15)

### Bug Fixes

* **deps:** bump joutio-parent to 0.8.0 ([7ebdb74](https://github.com/joutio/joutio-game/commit/7ebdb748dec5538d627d44147e9a1b92bafcddfc))

## [0.6.4](https://github.com/joutio/joutio-game/compare/v0.6.3...v0.6.4) (2026-12-15)

### Performance Improvements

* **game:** batch projection reads and writes ([fd3b6b8](https://github.com/joutio/joutio-game/commit/fd3b6b8b3355a181b2c7fb9bc5e8ecf42463b4ec))

## [0.6.3](https://github.com/joutio/joutio-game/compare/v0.6.2...v0.6.3) (2026-12-14)

### Bug Fixes

* **game:** keep single-segment bot-player-saga after HPA trial ([89f509d](https://github.com/joutio/joutio-game/commit/89f509d77206b994c170ead2d448ad251d1e1c7f))

### Reverts

* **game:** keep bot-player-saga single-segment ([1e9eac7](https://github.com/joutio/joutio-game/commit/1e9eac7e90fd690decd95b9f0b166248a1481062))

## [0.6.2](https://github.com/joutio/joutio-game/compare/v0.6.1...v0.6.2) (2026-12-14)

### Bug Fixes

* **game:** use released player and identity domains ([a853485](https://github.com/joutio/joutio-game/commit/a853485ec6b2cb61803b41a622923ee6fae976e9))

## [0.6.1](https://github.com/joutio/joutio-game/compare/v0.6.0...v0.6.1) (2026-12-14)

### Bug Fixes

* **game:** document bot-player-saga segment split ([c948f6e](https://github.com/joutio/joutio-game/commit/c948f6e1fb7867d38ed56fed33ab0a81e8ed2818))

## [0.6.0](https://github.com/joutio/joutio-game/compare/v0.5.1...v0.6.0) (2026-12-14)

### Features

* **game:** segment bot-player-saga for two replicas ([22e4055](https://github.com/joutio/joutio-game/commit/22e4055f185859c61dd894eb75d11a1aa548f970))

## [0.5.1](https://github.com/joutio/joutio-game/compare/v0.5.0...v0.5.1) (2026-12-14)

### Bug Fixes

* **game:** keep game-projection at two segments ([5c9428b](https://github.com/joutio/joutio-game/commit/5c9428bd1ba57a0b62bfc670db6aa40e9a10acf2))

## [0.5.0](https://github.com/joutio/joutio-game/compare/v0.4.0...v0.5.0) (2026-12-14)

### Features

* **game:** widen projection segments and count started games ([8574d3b](https://github.com/joutio/joutio-game/commit/8574d3b85e019e71396335e72624a77fd662d0ba))

## [0.4.0](https://github.com/joutio/joutio-game/compare/v0.3.1...v0.4.0) (2026-12-10)

### ⚠ BREAKING CHANGES

* **game:** live query updates carry the query record; the read-only event types are removed.

### Features

* **game:** emit the game value to its live query ([9b039de](https://github.com/joutio/joutio-game/commit/9b039de113f600c6646b3373f32a95e42ebe3b1b))

## [0.3.1](https://github.com/joutio/joutio-game/compare/v0.3.0...v0.3.1) (2026-12-10)

### Bug Fixes

* **game:** forfeit the duel again when a player goes offline ([b35c989](https://github.com/joutio/joutio-game/commit/b35c9894a1dedae872cf11c345c23a8b26ec2445))

## [0.3.0](https://github.com/joutio/joutio-game/compare/v0.2.0...v0.3.0) (2026-12-09)

### ⚠ BREAKING CHANGES

* **game:** model the game with value objects and jMolecules stereotypes

### Code Refactoring

* **game:** model the game with value objects and jMolecules stereotypes ([fd533f6](https://github.com/joutio/joutio-game/commit/fd533f6e4155861758e58a6c90c27e95a6dfd30d))

## [0.2.0](https://github.com/joutio/joutio-game/compare/v0.1.2...v0.2.0) (2026-12-09)

### ⚠ BREAKING CHANGES

* **game:** model the game as a DDD aggregate with domain facts

### Bug Fixes

* **deps:** pin the published joutio-parent 0.3.0 ([67560f2](https://github.com/joutio/joutio-game/commit/67560f2dec95fd1ca1fafe2538af4b281fb1dc49))

### Code Refactoring

* **game:** model the game as a DDD aggregate with domain facts ([5e9c00b](https://github.com/joutio/joutio-game/commit/5e9c00bd33f1f65709581a6a7d0964edfa1533ba))

## [0.1.2](https://github.com/joutio/joutio-game/compare/v0.1.1...v0.1.2) (2026-12-08)

### Bug Fixes

* **deps:** pin the published domain contracts ([ddb29ea](https://github.com/joutio/joutio-game/commit/ddb29eaf116fd40fea7687f64761779e0548342f))

## [0.1.1](https://github.com/joutio/joutio-game/compare/v0.1.0...v0.1.1) (2026-12-03)

### Bug Fixes

* **db:** reuse the existing game_entry version column ([6b0467f](https://github.com/joutio/joutio-game/commit/6b0467ff98a1a37d3fe1b188196c0cd598085c5c))

## [0.1.0](https://github.com/joutio/joutio-game/compare/v0.0.3...v0.1.0) (2026-12-03)

### ⚠ BREAKING CHANGES

* **query:** GetGameEventsQuery, GetGameResultQuery, the active games
live list and their *Response records are removed; GetGameByIdQuery is
renamed GetGameQuery. Requires joutio-parent 0.1.0.

### Features

* **query:** serve the game record and stream its domain events ([af0cde4](https://github.com/joutio/joutio-game/commit/af0cde49d2e846b7064debb1c8ec48250a9b2637))

## [0.0.3](https://github.com/joutio/joutio-game/compare/v0.0.2...v0.0.3) (2026-12-03)

### Performance Improvements

* **deps:** bump joutio-parent to 0.0.3 ([e611c12](https://github.com/joutio/joutio-game/commit/e611c12f03daf81e48fc9e37a826ba959f7a8da2))

## [0.0.2](https://github.com/joutio/joutio-game/compare/v0.0.1...v0.0.2) (2026-12-03)

### Bug Fixes

* **deps:** bump joutio-parent to 0.0.2 ([04ee188](https://github.com/joutio/joutio-game/commit/04ee1887e01db44dad625cfdcc39142eb8a2980c))

## [0.0.1](https://github.com/joutio/joutio-game/compare/v0.0.0...v0.0.1) (2026-12-02)

### Bug Fixes

* first release ([1a073a3](https://github.com/joutio/joutio-game/commit/1a073a3c559b09dfda9f18811f2c398649189806))
