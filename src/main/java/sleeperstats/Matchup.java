package sleeperstats;

import com.google.gson.annotations.SerializedName;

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
