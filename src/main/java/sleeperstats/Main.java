package sleeperstats;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Prints the league's teams and a recap of one week.
 *
 * Usage: mvn -q compile exec:java                      (most recent finished week)
 *        mvn -q compile exec:java -Dexec.args="5"      (week 5)
 */
public class Main {
    public static void main(String[] args) throws Exception {
        Config config = Config.load("config.properties");
        SleeperClient client = new SleeperClient(config.getLeagueId());

        League league = client.getLeague();
        Map<Integer, String> teamNames = buildTeamNames(client.getUsers(), client.getRosters());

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
