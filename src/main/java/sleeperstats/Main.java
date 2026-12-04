package sleeperstats;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Milestone 1: print the league name and every team's owner. */
public class Main {
    public static void main(String[] args) throws Exception {
        Config config = Config.load("config.properties");
        SleeperClient client = new SleeperClient(config.getLeagueId());

        League league = client.getLeague();
        List<User> users = client.getUsers();
        List<Roster> rosters = client.getRosters();

        System.out.println(league.getName() + " (" + league.getSeason() + ", "
                + league.getTotalRosters() + " teams)");
        System.out.println();

        // Build a lookup table: user_id -> User, so each roster can find its owner fast.
        Map<String, User> usersById = new HashMap<>();
        for (User user : users) {
            usersById.put(user.getUserId(), user);
        }

        // Go through rosters (not users), because a co-owner is a "user" without
        // their own team. Rosters give us exactly one line per team.
        for (Roster roster : rosters) {
            User owner = usersById.get(roster.getOwnerId());
            System.out.printf("Team %2d: %s%n", roster.getRosterId(), describe(owner));
        }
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
}
