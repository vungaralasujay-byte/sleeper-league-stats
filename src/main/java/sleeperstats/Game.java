package sleeperstats;

/** A single head-to-head game: two teams and their scores. */
public class Game {
    private final Matchup winner;
    private final Matchup loser;

    /** Takes the two sides in any order and works out who won. */
    public Game(Matchup a, Matchup b) {
        if (a.getScore() >= b.getScore()) {
            winner = a;
            loser = b;
        } else {
            winner = b;
            loser = a;
        }
    }

    public Matchup getWinner() {
        return winner;
    }

    public Matchup getLoser() {
        return loser;
    }

    /** How many points the winner won by (0 for a tie). */
    public double getMargin() {
        return winner.getScore() - loser.getScore();
    }
}
