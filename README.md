# Sleeper League Stats

A Java program that pulls my fantasy football league's data from the [Sleeper API](https://docs.sleeper.com/) and turns it into a stats website for everyone in the league.

**Live site:** https://vungaralasujay-byte.github.io/sleeper-league-stats/

![Power rankings page](images/power-rankings.png)

## What it does

| Page | What it shows |
|---|---|
| **Weekly recaps** | Highest score, lowest score, biggest blowout and closest game for every week |
| **Power rankings** | Each team's "all-play" record: what it would be if you played every team every week. Next to the real record, it shows who's been lucky or unlucky |
| **Bench points** | The best lineup each team *could* have started each week, and how many points they left on the bench |
| **Trades** | Every trade, who got which players, and how many points those players scored for their new team |

The site is plain HTML and CSS files that the program generates into `docs/`. GitHub Pages hosts them for free, with no server and no database.

## Tech

- **Java 17**, built with **Maven**
- `java.net.http.HttpClient` (built into Java) for API requests
- **Gson** to turn JSON responses into Java objects
- **GitHub Pages** for hosting

## How to run it

You need Java 17+ and Maven.

1. Put your league ID in `config.properties`. It's the number in your league's URL: `sleeper.com/leagues/<league_id>`.
2. Run:
   ```bash
   mvn -q compile exec:java
   ```
3. The site is written to `docs/`. Open `docs/index.html` in a browser, or commit and push to update the live site.

The first run downloads Sleeper's full player list (about 15 MB) and saves it to `cache/`. Later runs reuse it for a week.

## How it's organized

```
src/main/java/sleeperstats/
  Main.java            gathers the data and writes the site
  SleeperClient.java   one method per API endpoint
  Config.java          reads config.properties
  League, User, Roster, Matchup, Transaction   classes Gson fills from JSON
  Players.java         player names and positions, cached to disk
  WeeklyRecap.java     weekly highs, lows, blowout, closest game
  AllPlay.java         all-play records and rankings
  OptimalLineup.java   best possible lineup for a team in a week
  BenchPoints.java     season bench-point totals and worst week
  TradeTracker.java    points traded players scored for their new team
  SiteGenerator.java   builds each page
  HtmlPage.java        shared page layout and HTML escaping
```

## What was hard and how it was solved

**The best possible lineup.** The league starts QB, 2 RB, 2 WR, TE, 2 FLEX (RB/WR/TE), K and DEF. A naive approach that fills slots in order can go wrong: if a FLEX slot takes the team's only tight end, the TE slot ends up empty. The fix is a greedy algorithm that fills the strictest slots first (QB, TE, K, ...) and the FLEX slots last. Each slot takes the highest-scoring eligible player who's still available. This gives the true best lineup here because every player has one position and FLEX accepts a superset of what the RB, WR and TE slots accept. To check it, the season totals were compared with the "max points" number Sleeper calculates itself, and they matched to the hundredth for all 10 teams.

**Turning a list into games.** Sleeper doesn't return games as pairs. It returns one entry per team, and the two teams in the same game share a `matchup_id`. The program rebuilds each game with a map of teams still waiting for an opponent: when a second team with the same ID arrives, the two become a game.

**11 users, 10 teams.** The league has a co-owner, so the users list is longer than the team list. Going through rosters instead of users fixed it, because each roster is exactly one team.

**A 15 MB response.** The player list is huge and barely changes, so the program saves it to disk and only downloads it again when the saved copy is a week old.

**Messy trades.** Some trades were undone minutes later, one involved three teams, and one player was traded twice in the same week. Instead of special-casing these, a player's points count for a team only in weeks when he was in *that team's* starting lineup. That handles all of those cases without extra code.

**Checking the numbers.** Every feature was checked against something independent: the Sleeper app for the weekly recaps, Sleeper's own max-points and points-for totals for the bench page, and short Python scripts for the all-play records and trade points.

## Built with

I built this with help from [Claude Code](https://claude.com/claude-code), an AI coding assistant. I used it to learn how APIs, JSON parsing and Maven work, and to write and check the code.
