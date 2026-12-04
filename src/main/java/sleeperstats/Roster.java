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

    // Nested "settings" object holding the team's season stats.
    private Settings settings;

    private static class Settings {
        private int wins;
        private int losses;
        private int ties;
    }

    /** The team's real head-to-head record so far. */
    public WinLoss getRecord() {
        return new WinLoss(settings.wins, settings.losses, settings.ties);
    }

    public int getRosterId() {
        return rosterId;
    }

    public String getOwnerId() {
        return ownerId;
    }
}
