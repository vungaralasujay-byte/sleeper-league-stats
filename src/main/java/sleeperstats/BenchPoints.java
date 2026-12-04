package sleeperstats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One team's season of points left on the bench (optimal lineup minus actual lineup). */
public class BenchPoints {
    private final int rosterId;
    private double optimalTotal;
    private double actualTotal;
    private int worstWeek;
    private double worstWeekLeft = -1;

    private BenchPoints(int rosterId) {
        this.rosterId = rosterId;
    }

    /**
     * Works out bench points for every team across the given weeks.
     * Returns teams sorted by most points left on the bench first.
     */
    public static List<BenchPoints> compute(List<List<Matchup>> weeks, OptimalLineup lineup) {
        Map<Integer, BenchPoints> byTeam = new HashMap<>();
        for (int i = 0; i < weeks.size(); i++) {
            int week = i + 1; // the list starts at week 1
            for (Matchup m : weeks.get(i)) {
                BenchPoints team = byTeam.computeIfAbsent(m.getRosterId(), BenchPoints::new);
                team.addWeek(week, lineup.bestPoints(m), m.getLineupPoints());
            }
        }

        List<BenchPoints> result = new ArrayList<>(byTeam.values());
        result.sort(Comparator.comparingDouble(BenchPoints::getPointsLeft).reversed());
        return result;
    }

    private void addWeek(int week, double optimal, double actual) {
        optimalTotal += optimal;
        actualTotal += actual;
        double left = optimal - actual;
        if (left > worstWeekLeft) {
            worstWeekLeft = left;
            worstWeek = week;
        }
    }

    public int getRosterId() {
        return rosterId;
    }

    public double getOptimalTotal() {
        return optimalTotal;
    }

    public double getActualTotal() {
        return actualTotal;
    }

    public double getPointsLeft() {
        return optimalTotal - actualTotal;
    }

    public int getWorstWeek() {
        return worstWeek;
    }

    public double getWorstWeekLeft() {
        return worstWeekLeft;
    }
}
