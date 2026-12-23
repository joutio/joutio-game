# AGENTS.md — joutio-game

Parties en duel à deux joueurs (humain ou bot) : manches, réponses, score, abandon, fin,
annulation. Package `com.joutio.game`, base `joutio_game`, port local 8082. Service headless.

Lire : `../../AGENTS.md`, [`docs/backend/axon.md`](../../docs/backend/axon.md), règles du duel dans
[`docs/produit/vision.md`](../../docs/produit/vision.md#le-duel), exposition dans
[`docs/api/parties.md`](../../docs/api/parties.md).

## Périmètre

Service de référence du [standard](../../docs/backend/standard-service.md) (ADR 0004).

- `GameAggregate` (avec cache d'agrégats Axon) : participants (`ParticipantEntity`, `ParticipantIdentifier`
  `PLAYER_1`/`PLAYER_2`) et manches (`RoundEntity`, `RoundIdentifier`), dans des `List` de la racine, sans
  `@AggregateMember`. L'agrégat ne vérifie que les transitions (partie en cours, manche courante, phase, délai). Une partie est **créée par la salle** (matchmaking) : la salle garantit la présence des deux
  joueurs et **prépare** les questions.
- `CreateGameCommand` porte :
  - `GameQuestions` : les 7 `QuestionSnapshot`, une par manche, avec tous leurs contenus localisés ;
  - les noms des joueurs (`PlayerName`) et un `PlayerProgressSnapshot` par joueur humain.

  Le mapping `theme.Question → QuestionSnapshot` est fait par l'émetteur. Autre chose que 7 questions →
  `NotEnoughQuestionsProblem` (`GameValueProblems`, levé à la construction de `GameQuestions`).
- Value objects (`domain/model`), validés à leur construction et sérialisés comme leur valeur (le JSON ne change pas) :
  `PlayerName`, `GameQuestions`, `QuestionSnapshot` (`QuestionContents` par langue, `MediaUrl`,
  `QuestionDifficulty` `EASY|MEDIUM|HARD|EXPERT`), `QuestionContent` (`QuestionText`, `QuestionAnswers` une
  par `Choice`, `ImageAlt`). En base, les contenus passent par le record de stockage `QuestionContentJson`.
- Le domaine ignore le bot : c'est un participant de type `BOT` (le compte système, `JoutioConstants.SYSTEM_USER_ID`),
  joué par `BotPlayerSaga` avec la commande ordinaire `AnswerQuestionCommand`.
- La revanche n'est pas ici : c'est un défi nominatif (matchmaking).
- Aucune dépendance sortante.

## Déroulé (`GameFlowSaga`)

- `MATCH_INTRO`, puis pour chaque manche :
  1. `StartRoundCommand` ;
  2. `QUESTION_REVEAL` → `RevealQuestionCommand` : `answerDeadlineAt = revealedAt` + 860 ms d'apparition des réponses
     (`ANSWERS_APPEAR_MS`, égale à celle de `@joutio/client`) + 10 s de chrono (`ANSWER_WINDOW_MS`). Les réponses se
     cliquent dès leur entrée ; le chrono affiché ne part qu'à la fin de l'apparition ;
  3. réponses (`AnswerQuestionCommand(round)`, idempotente : un renvoi pour une manche déjà répondue est sans effet,
     une autre manche → `RoundMismatchProblem`).
     **Temps retenu** (`Rules.retainedAnswerMs`) : `clientElapsedMs` (mesuré par le client depuis l'affichage des
     réponses) borné entre 250 ms et le temps serveur (révélation → réception par game, datée par le handler : la
     commande ne porte aucun instant) ; sans lui, le temps serveur. La latence montante ne coûte rien au joueur et une triche ne gagne pas plus que sa latence. Réponse reçue
     après `answerDeadlineAt` + 1 s (`ANSWER_GRACE_MS`), ou dont le temps retenu dépasse `ANSWER_WINDOW_MS` →
     `AnswerAfterDeadlineProblem`. Le bot répond par `BotPlayerSaga` : à la révélation elle
     tire sa réponse (`BotAnswer.draw`, selon la difficulté) et planifie `BOT_ANSWERS`, qui envoie
     `AnswerQuestionCommand` avec son temps de réflexion comme temps mesuré d'un client (le retard d'une échéance ne
     lui coûte rien) ;
  4. `ROUND_EXPIRED` à `answerDeadlineAt` + la grâce d'1 s envoie `ExpireRoundCommand(round)` : l'agrégat enregistre une réponse vide pour chaque
     participant qui n'a pas répondu, comptée fausse. Cette commande est idempotente et sans effet hors de la manche
     courante ;
  5. `CloseRoundCommand`, puis `NEXT_ROUND_STARTS`.

  La partie se termine par `EndGameCommand`.
- Score et constantes dans `Rules` : 10/20 points, bonus de vitesse jusqu'à +10/+20.
- `ForfeitGameCommand` : abandon, l'adversaire gagne. `GameForfeitHandler` l'envoie quand un joueur d'un duel humain
  passe hors ligne (`PlayerWentOfflineEvent` de player), sauf événement de plus d'une minute (rejeu).
- `CancelGameCommand` : annulation sans vainqueur (motif `PLAYER_CANCELLED`, `GAME_EXPIRED`,
  `GAME_STALLED`, `ACCOUNT_DELETED`). Sans effet sur une partie terminée.
- Filet `GAME_EXPIRED` (24 h) : partie non démarrée → annulée ; en cours → close au score.
- Filet `GameStallService` (tâche récurrente db-scheduler de `SweepTaskConfiguration`, 1 min, une exécution dans le cluster) :
  partie en cours sans échéance de manche depuis 2 min (deadline en mémoire perdue avec son pod) →
  `CancelGameCommand` motif `GAME_STALLED`.
- `GameEndedEvent` porte les faits utiles à la progression : réponses correctes et rapides,
  bonnes réponses sur image, `botGame`, nul. Profile ignore les gains d'un entraînement.

## Lectures fournies (`GameQuery`)

Les lectures renvoient le record servi `Game` (`@QueryModel`, `domain/query`), tel que `GameProjection` le tient :
chaque `GameEvent` s'y applique (`Game.apply(event, séquence)`, `version` = séquence), puis la projection pousse
la partie entière aux abonnés de `GetGameQuery` de la même partie, au commit. `WatchGamesQuery(playerId)` est une
veille (aucune valeur initiale) : la projection n'y pousse une partie qu'à sa création et à chaque changement de
statut (fin, annulation), jamais le déroulé des manches ; le fil du BFF en tire son signal `GAMES`. `Game` liste ses
participants (`GameParticipant`) et ses manches (`GameRound`, réponses `RoundAnswer` par participant).

Compteur `joutio_game_started_total{opponent}`.

Persistance, une ligne par fait lu (`V4`) : `game_entry` (partie, `last_scheduled_at` pour le balayeur),
`game_participant` (un joueur vu de son côté : adversaire, score, issue `GameOutcome` ; table `@Searchable` de son
historique), `round_entry` (question figée à la création, contenus localisés, sans repli de langue),
`round_answer`. Méthodes dérivées seulement, aucune `@Query`. La projection relit et réécrit la partie entière à chaque événement :
`application.yml` charge les collections par lots (`default_batch_fetch_size`) et envoie les écritures par lots
(`jdbc.batch_size`, `order_inserts`, `order_updates`).

| Requête | Usage |
|---|---|
| `GetGameQuery(gameId)` | **requête d'abonnement** (canal de jeu du BFF) : la partie, `null` tant que la projection ne l'a pas écrite, puis la partie à chaque changement |
| `GetActiveGamesQuery(playerId)` | `List<Game>` des parties `IN_PROGRESS` du joueur, les plus récentes d'abord ; lue une fois |
| `GetPlayerHistoryQuery(playerId, SearchRequest)` | historique en `SearchResponse<Game>` ; filtres `topicId`, `opponentId`, `opponentType`, `outcome` (vu du joueur) ; tris `createdAt` (défaut, décroissant), `score` |
| `GetHeadToHeadQuery(playerId, againstId)` | bilan des duels terminés entre deux joueurs (`HeadToHead`) |
| `GetTopicCompletionQuery(playerId, topicId)` | questions du sujet déjà répondues par le joueur |
| `GetPlayedQuestionIdsQuery(topicId, playerIds)` | questions déjà affichées aux joueurs (préparation de salle) |

Événements consommés ailleurs : `GameCreatedEvent` (theme), `QuestionAnsweredEvent`
(difficulté dans theme), `GameEndedEvent` (profile, leaderboard, matchmaking).

## Commandes

```bash
mvn -q -pl joutio-game-domain test
mvn -pl joutio-game-infrastructure test
```

## Pièges

- `GameFlowSaga` reste déterministe : deadlines planifiées aux instants des événements ; réponses vides (datées de
  `answerDeadlineAt`) appliquées par l'agrégat. Le tirage du bot vit dans l'état de `BotPlayerSaga`, déterministe au
  rejeu. Sous forte charge, si `ROUND_EXPIRED` passe avant `BOT_ANSWERS`, le bot reçoit une réponse vide.
- 3 deadlines par manche : c'est le principal coût sous charge (`stress-test/INFRA.md`).
- `game-flow-saga` et `game-projection` restent à 2 segments chacun (4 segments sur `game-projection` saturent le
  heap de 179 Mo en SerialGC dès 50 VU : GC thrash ; essai HPA 1–2 et `bot-player-saga` à 2 segments rejeté en
  campagne #15 : rééquilibrage ~5 min, `pi-node2` saturé, SLO dégradés ; depuis, une réplique à 2 cœurs, heap à 50 %
  de la limite) et sont segmentés (`application.yml`,
  [axon](../../docs/backend/axon.md#segments-et-répliques)) : le nombre de segments est posé à la création du token,
  un changement n'atteint une base existante qu'après split/reset du token store. Le cache d'agrégats est propre au
  pod ; après un changement de topologie, un agrégat périmé échoue une fois puis Axon l'évince.
