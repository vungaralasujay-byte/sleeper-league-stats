package sleeperstats;

/** A win-loss-tie record, e.g. 7-5-0. */
public class WinLoss {
    private int wins;
    private int losses;
    private int ties;

    public WinLoss() {
    }

    public WinLoss(int wins, int losses, int ties) {
        this.wins = wins;
        this.losses = losses;
        this.ties = ties;
    }

    public void addWin() {
        wins++;
    }

    public void addLoss() {
        losses++;
    }

    public void addTie() {
        ties++;
    }

    public int getWins() {
        return wins;
    }

    public int getLosses() {
        return losses;
    }

    public int getTies() {
        return ties;
    }

    /** Fraction of games won, from 0.0 to 1.0. A tie counts as half a win. */
    public double getWinPct() {
        int games = wins + losses + ties;
        if (games == 0) {
            return 0.0;
        }
        return (wins + 0.5 * ties) / games;
    }

    @Override
    public String toString() {
        return wins + "-" + losses + "-" + ties;
    }
}
