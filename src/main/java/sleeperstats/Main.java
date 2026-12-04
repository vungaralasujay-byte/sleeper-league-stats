package sleeperstats;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Downloads the league's data from Sleeper and writes the stats website to docs/.
 *
 * Usage: mvn -q compile exec:java
 */
public class Main {
    private static final Path OUTPUT_FOLDER = Path.of("docs");

    public static void main(String[] args) throws Exception {
        Config config = Config.load("config.properties");
        SleeperClient client = new SleeperClient(config.getLeagueId());

        League league = client.getLeague();
        List<Roster> rosters = client.getRosters();
        Map<Integer, String> teamNames = buildTeamNames(client.getUsers(), rosters);
        List<List<Matchup>> weeks = fetchFinishedWeeks(client, league);
        List<Transaction> trades = fetchTrades(client, league);
        Players players = Players.load(client);

        OptimalLineup lineup = new OptimalLineup(league.getRosterPositions(), players);
        List<BenchPoints> bench = BenchPoints.compute(weeks, lineup);

        new SiteGenerator(league, teamNames, rosters, weeks, bench, trades, players)
                .writeTo(OUTPUT_FOLDER);
        System.out.println("Wrote " + league.getName() + " site (through week " + weeks.size()
                + ") to " + OUTPUT_FOLDER.toAbsolutePath());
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

    /** One list of matchups per finished week (index 0 = week 1). */
    private static List<List<Matchup>> fetchFinishedWeeks(SleeperClient client, League league)
            throws Exception {
        List<List<Matchup>> weeks = new ArrayList<>();
        for (int week = 1; week <= league.getLastScoredWeek(); week++) {
            weeks.add(client.getMatchups(week));
        }
        return weeks;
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
}
