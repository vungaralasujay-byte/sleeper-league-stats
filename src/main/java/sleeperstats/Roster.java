package sleeperstats;

import com.google.gson.annotations.SerializedName;

/**
 * One team, from GET /league/{id}/rosters.
 * Matchups refer to teams by roster_id, so this is how we connect
 * a matchup back to the person who owns that team.
 */
public class Roster {
    @SerializedName("roster_id")
    private int rosterId;

    @SerializedName("owner_id")
    private String ownerId;

    public int getRosterId() {
        return rosterId;
    }

    public String getOwnerId() {
        return ownerId;
    }
}
