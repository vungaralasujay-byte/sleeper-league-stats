package sleeperstats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Prints the league's teams, a recap of one week, all-play power rankings,
 * points left on the bench, and every trade.
 *
 * Usage: mvn -q compile exec:java                      (most recent finished week)
 *        mvn -q compile exec:java -Dexec.args="5"      (week 5)
 */
public class Main {
    public static void main(String[] args) throws Exception {
        Config config = Config.load("config.properties");
        SleeperClient client = new SleeperClient(config.getLeagueId());

        League league = client.getLeague();
        List<Roster> rosters = client.getRosters();
        Map<Integer, String> teamNames = buildTeamNames(client.getUsers(), rosters);

        System.out.println(league.getName() + " (" + league.getSeason() + ", "
                + league.getTotalRosters() + " teams)");
        System.out.println();
        for (Map.Entry<Integer, String> team : teamNames.entrySet()) {
            System.out.printf("Team %2d: %s%n", team.getKey(), team.getValue());
        }
        System.out.println();

        int week = chooseWeek(args, league);
        WeeklyRecap recap = new WeeklyRecap(client.getMatchups(week));
        printRecap(week, recap, teamNames);
        System.out.println();

        List<List<Matchup>> allWeeks = fetchAllWeeks(client, league);
        printPowerRankings(allWeeks, rosters, teamNames);
        System.out.println();

        Players players = Players.load(client);
        OptimalLineup lineup = new OptimalLineup(league.getRosterPositions(), players);
        printBenchPoints(BenchPoints.compute(allWeeks, lineup), teamNames);
        System.out.println();

        printTrades(fetchTrades(client, league), new TradeTracker(allWeeks), players, teamNames);
    }

    /** Every completed trade this season, oldest first. */
    private static List<Transaction> fetchTrades(SleeperClient client, League league)
            throws Exception {
        List<Transaction> trades = new ArrayList<>();
        for (int week = 1; week <= league.getCurrentWeek(); week++) {
            for (Transaction t : client.getTransactions(week)) {
                if (t.isCompletedTrade()) {
                    trades.add(t);
                }
            }
        }
        trades.sort(Comparator.comparingLong(Transaction::getCreated));
        return trades;
    }

    private static void printTrades(List<Transaction> trades, TradeTracker tracker,
                                    Players players, Map<Integer, String> teamNames) {
        System.out.println("=== Trades (" + trades.size() + ") ===");
        System.out.println("Points = what each player scored in his new team's starting lineup since the trade.");
        for (Transaction trade : trades) {
            System.out.println();
            List<String> sides = new ArrayList<>();
            for (int rosterId : trade.getRosterIds()) {
                sides.add(teamNames.get(rosterId));
            }
            System.out.println("Week " + trade.getWeek() + ": " + String.join("  <->  ", sides));

            for (int rosterId : trade.getRosterIds()) {
                List<String> received = trade.playersAddedTo(rosterId);
                double total = tracker.pointsForTeam(received, rosterId, trade.getWeek());
                System.out.printf("  %s got (%.2f pts):%n", teamNames.get(rosterId), total);
                if (received.isEmpty()) {
                    System.out.println("    (nothing)");
                }
                for (String playerId : received) {
                    System.out.printf("    %-28s %.2f%n", players.nameOf(playerId),
                            tracker.pointsForTeam(playerId, rosterId, trade.getWeek()));
                }
            }
        }
    }

    private static void printBenchPoints(List<BenchPoints> teams, Map<Integer, String> teamNames) {
        System.out.println("=== Points left on bench (season) ===");
        System.out.printf("%-40s %-9s %-9s %-9s %s%n",
                "Team", "Optimal", "Actual", "Left", "Worst week");
        for (BenchPoints t : teams) {
            System.out.printf("%-40s %-9.2f %-9.2f %-9.2f Week %d (%.2f)%n",
                    teamNames.get(t.getRosterId()), t.getOptimalTotal(), t.getActualTotal(),
                    t.getPointsLeft(), t.getWorstWeek(), t.getWorstWeekLeft());
        }
    }

    /** One list of matchups per finished week (index 0 = week 1). */
    private static List<List<Matchup>> fetchAllWeeks(SleeperClient client, League league)
            throws Exception {
        List<List<Matchup>> weeks = new ArrayList<>();
        for (int week = 1; week <= league.getLastScoredWeek(); week++) {
            weeks.add(client.getMatchups(week));
        }
        return weeks;
    }

    private static void printPowerRankings(List<List<Matchup>> weeks, List<Roster> rosters,
                                           Map<Integer, String> teamNames) {
        Map<Integer, WinLoss> allPlay = AllPlay.computeRecords(weeks);
        Map<Integer, WinLoss> actual = new HashMap<>();
        for (Roster roster : rosters) {
            actual.put(roster.getRosterId(), roster.getRecord());
        }

        System.out.println("=== All-play power rankings (weeks 1-" + weeks.size() + ") ===");
        System.out.printf("%-4s %-40s %-10s %-6s %-8s %s%n",
                "Rank", "Team", "All-play", "Pct", "Actual", "Luck");
        int rank = 1;
        for (int rosterId : AllPlay.rank(allPlay)) {
            WinLoss ap = allPlay.get(rosterId);
            WinLoss real = actual.get(rosterId);
            // Luck: how much better (+) or worse (-) the real record is than the scores deserve.
            double luck = real.getWinPct() - ap.getWinPct();
            System.out.printf("%-4d %-40s %-10s %-6.3f %-8s %+.3f%n",
                    rank++, teamNames.get(rosterId), ap, ap.getWinPct(), real, luck);
        }
    }

    /**
     * Maps roster_id -> a readable name. We go through rosters (not users),
     * because a co-owner is a "user" without their own team.
     */
    private static Map<Integer, String> buildTeamNames(List<User> users, List<Roster> rosters) {
        Map<String, User> usersById = new HashMap<>();
        for (User user : users) {
            usersById.put(user.getUserId(), user);
        }

        Map<Integer, String> names = new TreeMap<>(); // TreeMap keeps roster ids in order
        for (Roster roster : rosters) {
            names.put(roster.getRosterId(), describe(usersById.get(roster.getOwnerId())));
        }
        return names;
    }

    /** "displayName (Team Name)", or just the display name if there's no team name. */
    private static String describe(User owner) {
        if (owner == null) {
            return "(no owner)"; // an orphaned team nobody controls
        }
        String teamName = owner.getTeamName();
        if (teamName == null || teamName.isBlank()) {
            return owner.getDisplayName();
        }
        return owner.getDisplayName() + " (" + teamName + ")";
    }

    /** Uses the week given on the command line, or the last finished week. */
    private static int chooseWeek(String[] args, League league) {
        int lastWeek = league.getLastScoredWeek();
        if (args.length == 0) {
            return lastWeek;
        }
        int week = Integer.parseInt(args[0]);
        if (week < 1 || week > lastWeek) {
            throw new IllegalArgumentException(
                    "Week must be between 1 and " + lastWeek + " (the last finished week)");
        }
        return week;
    }

    private static void printRecap(int week, WeeklyRecap recap, Map<Integer, String> teamNames) {
        System.out.println("=== Week " + week + " recap ===");
        System.out.println("Highest score: " + scoreLine(recap.getHighest(), teamNames));
        System.out.println("Lowest score:  " + scoreLine(recap.getLowest(), teamNames));
        System.out.println("Biggest blowout: " + gameLine(recap.getBlowout(), teamNames));
        System.out.println("Closest game:    " + gameLine(recap.getClosest(), teamNames));
    }

    private static String scoreLine(Matchup m, Map<Integer, String> teamNames) {
        return String.format("%s, %.2f", teamNames.get(m.getRosterId()), m.getScore());
    }

    private static String gameLine(Game g, Map<Integer, String> teamNames) {
        return String.format("%s beat %s, %.2f to %.2f (margin %.2f)",
                teamNames.get(g.getWinner().getRosterId()),
                teamNames.get(g.getLoser().getRosterId()),
                g.getWinner().getScore(), g.getLoser().getScore(), g.getMargin());
    }
}
