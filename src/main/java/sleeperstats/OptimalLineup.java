package sleeperstats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Finds the best possible lineup score a team could have had in a week,
 * using the league's starting slots (QB, RB, RB, WR, WR, TE, FLEX, FLEX, K, DEF).
 *
 * Approach (greedy):
 *   1. Sort the team's players from most to fewest points that week.
 *   2. Fill the strictest slots first (QB, RB, ... take one position each),
 *      then the flexible ones (FLEX takes RB, WR or TE).
 *   3. Each slot takes the highest-scoring player still available who is eligible for it.
 *
 * Filling strict slots first matters: if FLEX went first it might grab the
 * team's only TE, leaving the TE slot empty. Greedy gives the true best lineup
 * as long as each player has one position and every flex slot accepts a
 * superset of a regular slot, which is true for this league. (Checked: season
 * totals match the "max points" Sleeper reports for all 10 teams.)
 */
public class OptimalLineup {
    private final List<String> startingSlots;
    private final PlayerPositions positions;

    public OptimalLineup(List<String> rosterPositions, PlayerPositions positions) {
        this.positions = positions;
        this.startingSlots = new ArrayList<>();
        for (String slot : rosterPositions) {
            if (!slot.equals("BN")) { // bench slots don't score
                startingSlots.add(slot);
            }
        }
        // Strictest first: a slot that accepts fewer positions gets filled earlier.
        startingSlots.sort(Comparator.comparingInt(slot -> eligiblePositions(slot).size()));
    }

    /** The most points this team could have scored with its players that week. */
    public double bestPoints(Matchup matchup) {
        List<String> available = new ArrayList<>(matchup.getPlayers());
        available.sort(Comparator.comparingDouble(matchup::getPlayerPoints).reversed());

        double total = 0;
        for (String slot : startingSlots) {
            String pick = bestAvailableFor(slot, available);
            if (pick != null) {
                total += matchup.getPlayerPoints(pick);
                available.remove(pick);
            }
        }
        return total;
    }

    /** First eligible player in the (already sorted) list, or null if nobody fits. */
    private String bestAvailableFor(String slot, List<String> available) {
        Set<String> allowed = eligiblePositions(slot);
        for (String playerId : available) {
            for (String position : positions.positionsOf(playerId)) {
                if (allowed.contains(position)) {
                    return playerId;
                }
            }
        }
        return null;
    }

    /** Which player positions can go in a slot. Most slots only take their own position. */
    private static Set<String> eligiblePositions(String slot) {
        return switch (slot) {
            case "FLEX" -> Set.of("RB", "WR", "TE");
            case "SUPER_FLEX" -> Set.of("QB", "RB", "WR", "TE");
            case "WRRB_FLEX" -> Set.of("RB", "WR");
            case "REC_FLEX" -> Set.of("WR", "TE");
            case "IDP_FLEX" -> Set.of("DL", "LB", "DB");
            default -> Set.of(slot);
        };
    }
}
