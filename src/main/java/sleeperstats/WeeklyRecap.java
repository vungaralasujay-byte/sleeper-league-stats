package sleeperstats;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Highest score, lowest score, biggest blowout and closest game for one week. */
public class WeeklyRecap {
    private final Matchup highest;
    private final Matchup lowest;
    private final Game blowout;
    private final Game closest;

    public WeeklyRecap(List<Matchup> matchups) {
        List<Matchup> played = withGames(matchups);
        if (played.isEmpty()) {
            throw new IllegalArgumentException("No games were played that week");
        }
        List<Game> games = pairIntoGames(played);

        Matchup high = played.get(0);
        Matchup low = played.get(0);
        for (Matchup m : played) {
            if (m.getScore() > high.getScore()) high = m;
            if (m.getScore() < low.getScore()) low = m;
        }

        Game big = games.get(0);
        Game close = games.get(0);
        for (Game g : games) {
            if (g.getMargin() > big.getMargin()) big = g;
            if (g.getMargin() < close.getMargin()) close = g;
        }

        highest = high;
        lowest = low;
        blowout = big;
        closest = close;
    }

    /** Drops teams without a game that week (matchup_id is null, e.g. a playoff bye). */
    private static List<Matchup> withGames(List<Matchup> matchups) {
        List<Matchup> result = new ArrayList<>();
        for (Matchup m : matchups) {
            if (m.getMatchupId() != null) {
                result.add(m);
            }
        }
        return result;
    }

    /**
     * Sleeper lists each team separately. The two teams in the same game
     * share a matchup_id, so we group by that id to rebuild each game.
     */
    private static List<Game> pairIntoGames(List<Matchup> played) {
        Map<Integer, Matchup> waitingForOpponent = new HashMap<>();
        List<Game> games = new ArrayList<>();
        for (Matchup m : played) {
            // remove() returns the team already seen with this id, or null if this is the first.
            Matchup opponent = waitingForOpponent.remove(m.getMatchupId());
            if (opponent == null) {
                waitingForOpponent.put(m.getMatchupId(), m);
            } else {
                games.add(new Game(opponent, m));
            }
        }
        return games;
    }

    public Matchup getHighest() {
        return highest;
    }

    public Matchup getLowest() {
        return lowest;
    }

    public Game getBlowout() {
        return blowout;
    }

    public Game getClosest() {
        return closest;
    }
}
