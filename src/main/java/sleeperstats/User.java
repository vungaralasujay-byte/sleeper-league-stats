package sleeperstats;

import com.google.gson.annotations.SerializedName;

import java.util.Map;

/** One person in the league, from GET /league/{id}/users. */
public class User {
    @SerializedName("user_id")
    private String userId;

    @SerializedName("display_name")
    private String displayName;

    // Free-form extras. The optional custom team name lives under "team_name".
    private Map<String, String> metadata;

    public String getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** The custom team name, or null if the user never set one. */
    public String getTeamName() {
        return metadata == null ? null : metadata.get("team_name");
    }
}
