package sleeperstats;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * One league, as returned by GET /league/{id}.
 * Gson fills in fields whose names match JSON keys and ignores every other key.
 */
public class League {
    private String name;
    private String season;

    // JSON uses snake_case ("total_rosters"), Java uses camelCase.
    // @SerializedName tells Gson which JSON key goes with this field.
    @SerializedName("total_rosters")
    private int totalRosters;

    @SerializedName("roster_positions")
    private List<String> rosterPositions;

    // The JSON "settings" object is nested, so it gets its own small class.
    private Settings settings;

    /** The few fields we use from the league's "settings" object. */
    private static class Settings {
        @SerializedName("last_scored_leg")
        private int lastScoredWeek;

        // "leg" is Sleeper's word for week.
        @SerializedName("leg")
        private int currentWeek;
    }

    public String getName() {
        return name.trim(); // the league name in Sleeper has a trailing space
    }

    public String getSeason() {
        return season;
    }

    public int getTotalRosters() {
        return totalRosters;
    }

    public List<String> getRosterPositions() {
        return rosterPositions;
    }

    /** The most recent week with final scores (0 before the season starts). */
    public int getLastScoredWeek() {
        return settings.lastScoredWeek;
    }

    /** The week in progress (can be past the last scored week). */
    public int getCurrentWeek() {
        return settings.currentWeek;
    }
}
