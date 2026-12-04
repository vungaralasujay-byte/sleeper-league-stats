package sleeperstats;

import java.util.List;

/**
 * Works out how much each traded player helped his new team.
 * "Helped" = points scored while in that team's starting lineup,
 * from the week of the trade onward. Bench points don't count, and
 * if the player is traded away again, later weeks stop counting by themselves.
 */
public class TradeTracker {
    private final List<List<Matchup>> weeks; // index 0 = week 1

    public TradeTracker(List<List<Matchup>> weeks) {
        this.weeks = weeks;
    }

    /** Starting-lineup points this player scored for this roster from fromWeek on. */
    public double pointsForTeam(String playerId, int rosterId, int fromWeek) {
        double total = 0;
        for (int week = fromWeek; week <= weeks.size(); week++) {
            Matchup m = findTeam(weeks.get(week - 1), rosterId);
            if (m != null && m.started(playerId)) {
                total += m.getPlayerPoints(playerId);
            }
        }
        return total;
    }

    /** Total of pointsForTeam over a group of players (one side of a trade). */
    public double pointsForTeam(List<String> playerIds, int rosterId, int fromWeek) {
        double total = 0;
        for (String playerId : playerIds) {
            total += pointsForTeam(playerId, rosterId, fromWeek);
        }
        return total;
    }

    private static Matchup findTeam(List<Matchup> week, int rosterId) {
        for (Matchup m : week) {
            if (m.getRosterId() == rosterId) {
                return m;
            }
        }
        return null;
    }
}
