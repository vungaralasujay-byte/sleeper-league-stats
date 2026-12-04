package sleeperstats;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All-play records: what each team's record would be if it played
 * every other team every week, instead of just its scheduled opponent.
 */
public class AllPlay {

    /**
     * Builds every team's all-play record for the season.
     *
     * @param weeks one entry per week; each entry is that week's list of
     *              Matchups (one per team)
     * @return roster_id -> that team's all-play WinLoss
     */
    public static Map<Integer, WinLoss> computeRecords(List<List<Matchup>> weeks) {
        Map<Integer, WinLoss> records = new HashMap<>();
        for (List<Matchup> week : weeks) {
            for (Matchup team : week) {
                WinLoss record = records.computeIfAbsent(team.getRosterId(), id -> new WinLoss());
                for (Matchup other : week) {
                    if (other.getRosterId() == team.getRosterId()) {
                        continue; // a team doesn't play itself
                    }
                    addResult(record, team.getScore(), other.getScore());
                }
            }
        }
        return records;
    }

    /** Records one all-play game from the first team's point of view. */
    private static void addResult(WinLoss record, double myScore, double theirScore) {
        if (myScore > theirScore) {
            record.addWin();
        } else if (myScore < theirScore) {
            record.addLoss();
        } else {
            record.addTie();
        }
    }

    /**
     * Sorts teams by all-play win %, best first.
     *
     * @param records the map returned by computeRecords
     * @return roster_ids in ranked order
     */
    public static List<Integer> rank(Map<Integer, WinLoss> records) {
        List<Integer> rosterIds = new ArrayList<>(records.keySet());
        // Compare b to a (not a to b) so the highest win % comes first.
        rosterIds.sort((a, b) -> Double.compare(
                records.get(b).getWinPct(), records.get(a).getWinPct()));
        return rosterIds;
    }
}
