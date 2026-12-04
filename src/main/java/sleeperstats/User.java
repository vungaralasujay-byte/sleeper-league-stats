package sleeperstats;

import com.google.gson.annotations.SerializedName;

/** One person in the league, from GET /league/{id}/users. */
public class User {
    @SerializedName("user_id")
    private String userId;

    @SerializedName("display_name")
    private String displayName;

    public String getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }
}
