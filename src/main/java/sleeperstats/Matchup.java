package sleeperstats;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

/**
 * One team's result for one week, from GET /league/{id}/matchups/{week}.
 * The two teams that played each other share the same matchup_id.
 */
public class Matchup {
    @SerializedName("roster_id")
    private int rosterId;

    // Integer (not int) because Sleeper sends null for teams with no game that week.
    @SerializedName("matchup_id")
    private Integer matchupId;

    private double points;

    // Set only when the commissioner manually overrides a score; null otherwise.
    @SerializedName("custom_points")
    private Double customPoints;

    // Everyone on the team that week (starters, bench and IR), by player id.
    private List<String> players;

    // player id -> fantasy points that player scored that week.
    @SerializedName("players_points")
    private Map<String, Double> playersPoints;

    // Player ids in the lineup the manager actually set.
    private List<String> starters;

    /** True if this player was in the starting lineup this week. */
    public boolean started(String playerId) {
        return starters.contains(playerId);
    }

    public List<String> getPlayers() {
        return players;
    }

    /** Points a player scored this week, or 0 if Sleeper has none for them. */
    public double getPlayerPoints(String playerId) {
        Double pts = playersPoints.get(playerId);
        return pts == null ? 0.0 : pts;
    }

    /** Points from the lineup the manager actually set (ignores commissioner overrides). */
    public double getLineupPoints() {
        return points;
    }

    public int getRosterId() {
        return rosterId;
    }

    public Integer getMatchupId() {
        return matchupId;
    }

    /** The score Sleeper shows: the commissioner's override if there is one. */
    public double getScore() {
        return customPoints != null ? customPoints : points;
    }
}
