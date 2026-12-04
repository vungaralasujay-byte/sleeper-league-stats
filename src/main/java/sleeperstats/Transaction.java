package sleeperstats;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One roster move, from GET /league/{id}/transactions/{week}.
 * Can be a trade, waiver claim, free-agent pickup or commissioner move.
 */
public class Transaction {
    private String type;   // "trade", "waiver", "free_agent" or "commissioner"
    private String status; // "complete" or "failed"

    @SerializedName("leg")
    private int week;

    private long created; // milliseconds since 1970 (a Unix timestamp)

    @SerializedName("roster_ids")
    private List<Integer> rosterIds;

    // player id -> roster that received / gave up that player.
    private Map<String, Integer> adds;
    private Map<String, Integer> drops;

    public boolean isCompletedTrade() {
        return "trade".equals(type) && "complete".equals(status);
    }

    public int getWeek() {
        return week;
    }

    public long getCreated() {
        return created;
    }

    /** Every team in the trade (usually 2, sometimes 3 or more). */
    public List<Integer> getRosterIds() {
        return rosterIds;
    }

    /** Players this roster received. */
    public List<String> playersAddedTo(int rosterId) {
        return playersFor(adds, rosterId);
    }

    /** Players this roster gave away. */
    public List<String> playersDroppedBy(int rosterId) {
        return playersFor(drops, rosterId);
    }

    private static List<String> playersFor(Map<String, Integer> moves, int rosterId) {
        List<String> result = new ArrayList<>();
        if (moves == null) {
            return result; // Sleeper sends null when nobody moved in that direction
        }
        for (Map.Entry<String, Integer> move : moves.entrySet()) {
            if (move.getValue() == rosterId) {
                result.add(move.getKey());
            }
        }
        return result;
    }
}
