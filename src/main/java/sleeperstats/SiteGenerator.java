package sleeperstats;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Turns the league's stats into a small static website (plain HTML + CSS files). */
public class SiteGenerator {
    private final League league;
    private final Map<Integer, String> teamNames;
    private final List<List<Matchup>> weeks; // index 0 = week 1, finished weeks only
    private final List<BenchPoints> bench;   // most points left on bench first
    private final List<Transaction> trades;  // oldest first
    private final TradeTracker tracker;
    private final Players players;

    // Worked out once here because both the overview and the rankings page use them.
    private final Map<Integer, WinLoss> allPlay;
    private final Map<Integer, WinLoss> actual = new HashMap<>();
    private final List<Integer> ranking;

    public SiteGenerator(League league, Map<Integer, String> teamNames, List<Roster> rosters,
                         List<List<Matchup>> weeks, List<BenchPoints> bench,
                         List<Transaction> trades, Players players) {
        this.league = league;
        this.teamNames = teamNames;
        this.weeks = weeks;
        this.bench = bench;
        this.trades = trades;
        this.tracker = new TradeTracker(weeks);
        this.players = players;
        this.allPlay = AllPlay.computeRecords(weeks);
        this.ranking = AllPlay.rank(allPlay);
        for (Roster roster : rosters) {
            actual.put(roster.getRosterId(), roster.getRecord());
        }
    }

    /** Writes every page plus style.css into the given folder. */
    public void writeTo(Path folder) throws IOException {
        Files.createDirectories(folder);
        String updated = ZonedDateTime.now(ZoneId.of("America/Los_Angeles"))
                .format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a z"));

        List<HtmlPage> pages = List.of(overviewPage(), recapsPage(), powerRankingsPage(),
                benchPage(), tradesPage());
        for (HtmlPage page : pages) {
            Files.writeString(folder.resolve(page.getFileName()),
                    page.render(league.getName(), updated));
        }

        // style.css lives in src/main/resources; Maven bundles it with the compiled code.
        try (InputStream css = SiteGenerator.class.getResourceAsStream("/style.css")) {
            Files.copy(css, folder.resolve("style.css"), StandardCopyOption.REPLACE_EXISTING);
        }
        // An empty .nojekyll file tells GitHub Pages to serve the files as-is,
        // instead of running them through its Jekyll site builder first.
        Files.writeString(folder.resolve(".nojekyll"), "");
    }

    // ---------- Overview (bento grid) ----------

    private HtmlPage overviewPage() {
        HtmlPage page = new HtmlPage("index.html", "Overview").hideHeading();
        int lastWeek = weeks.size();

        StringBuilder grid = new StringBuilder("<section class=\"bento\">");
        grid.append("<div class=\"tile hero span-6\">")
                .append("<p class=\"eyebrow\">Season ").append(escape(league.getSeason()))
                .append(" · Through week ").append(lastWeek).append("</p>")
                .append("<h1>").append(escape(league.getName())).append("</h1>")
                .append("<p class=\"lede\">").append(league.getTotalRosters())
                .append("-team PPR league. Every score, ranking and trade, in one place.</p>")
                .append("</div>");

        int leader = ranking.get(0);
        grid.append(tile("span-3", "power-rankings.html", "Power rankings", name(leader),
                allPlay.get(leader) + " all-play · " + pct(allPlay.get(leader).getWinPct()) + " win rate",
                "See rankings"));

        Matchup top = new WeeklyRecap(weeks.get(lastWeek - 1)).getHighest();
        grid.append(tile("span-3", "recaps.html", "Week " + lastWeek + " high score",
                pts(top.getScore()), name(top.getRosterId()), "All recaps"));

        int luckiest = mostLucky();
        grid.append(tile("span-2", "power-rankings.html", "Luckiest team", name(luckiest),
                signed(luck(luckiest)) + " above its all-play win rate", "How luck works"));

        BenchPoints worst = bench.get(0);
        grid.append(tile("span-2", "bench.html", "Most left on bench",
                pts(worst.getPointsLeft()), name(worst.getRosterId()), "Bench points"));

        String latest = trades.isEmpty() ? "None yet"
                : "Latest in week " + trades.get(trades.size() - 1).getWeek();
        grid.append(tile("span-2", "trades.html", "Trades", String.valueOf(trades.size()),
                latest, "All trades"));

        return page.raw(grid.append("</section>").toString());
    }

    /** One clickable bento tile. All text is escaped. */
    private static String tile(String span, String href, String label, String value,
                               String sub, String action) {
        return "<a class=\"tile " + span + "\" href=\"" + href + "\">"
                + "<span class=\"label\">" + escape(label) + "</span>"
                + "<span class=\"value\">" + escape(value) + "</span>"
                + "<span class=\"sub\">" + escape(sub) + "</span>"
                + "<span class=\"action\">" + escape(action) + "</span></a>";
    }

    /** Actual win % minus all-play win %. Positive = winning more than the scores deserve. */
    private double luck(int rosterId) {
        return actual.get(rosterId).getWinPct() - allPlay.get(rosterId).getWinPct();
    }

    /** The team whose real record beats its all-play record by the most. */
    private int mostLucky() {
        int best = ranking.get(0);
        for (int rosterId : ranking) {
            if (luck(rosterId) > luck(best)) {
                best = rosterId;
            }
        }
        return best;
    }

    // ---------- Weekly recaps ----------

    private HtmlPage recapsPage() {
        HtmlPage page = new HtmlPage("recaps.html", "Weekly recaps")
                .eyebrow("Weeks 1–" + weeks.size())
                .intro("The high, the low, the biggest blowout and the closest finish of every week.");

        StringBuilder cards = new StringBuilder("<section class=\"cards\">");
        for (int week = weeks.size(); week >= 1; week--) { // newest week first
            cards.append(recapCard(week, new WeeklyRecap(weeks.get(week - 1))));
        }
        return page.raw(cards.append("</section>").toString());
    }

    private String recapCard(int week, WeeklyRecap recap) {
        Matchup high = recap.getHighest();
        Matchup low = recap.getLowest();
        Game blowout = recap.getBlowout();
        Game closest = recap.getClosest();
        return "<article class=\"panel card\"><h2>Week " + week + "</h2><dl>"
                + statRow("High score", name(high.getRosterId()), pts(high.getScore()))
                + statRow("Low score", name(low.getRosterId()), pts(low.getScore()))
                + statRow("Biggest blowout", matchupText(blowout), "+" + pts(blowout.getMargin()))
                + statRow("Closest game", matchupText(closest), "+" + pts(closest.getMargin()))
                + "</dl></article>";
    }

    private String matchupText(Game g) {
        return name(g.getWinner().getRosterId()) + " over " + name(g.getLoser().getRosterId());
    }

    /** A label, a description and a number on the right. All text is escaped. */
    private static String statRow(String label, String text, String number) {
        return "<div class=\"stat\"><dt>" + escape(label) + "</dt>"
                + "<dd><span>" + escape(text) + "</span><span class=\"figure\">"
                + escape(number) + "</span></dd></div>";
    }

    // ---------- Power rankings ----------

    private HtmlPage powerRankingsPage() {
        HtmlPage page = new HtmlPage("power-rankings.html", "Power rankings")
                .eyebrow("All-play · Weeks 1–" + weeks.size())
                .intro("Every team is compared with every other team's score each week. "
                        + "Luck is actual win rate minus all-play win rate: above zero means "
                        + "a team has won more than its scores deserve.");

        List<List<String>> rows = new ArrayList<>();
        int rank = 1;
        for (int rosterId : ranking) {
            WinLoss ap = allPlay.get(rosterId);
            rows.add(List.of(String.valueOf(rank++), name(rosterId), ap.toString(),
                    pct(ap.getWinPct()), actual.get(rosterId).toString(), signed(luck(rosterId))));
        }
        return page.table(List.of("Rank", "Team", "All-play", "Win %", "Actual", "Luck"), rows,
                Set.of("All-play"));
    }

    // ---------- Bench points ----------

    private HtmlPage benchPage() {
        HtmlPage page = new HtmlPage("bench.html", "Bench points")
                .eyebrow("Season to date")
                .intro("Optimal is the best lineup each team could have started every week. "
                        + "Left on bench is optimal minus what they actually scored.");

        List<List<String>> rows = new ArrayList<>();
        for (BenchPoints t : bench) {
            rows.add(List.of(name(t.getRosterId()), pts(t.getOptimalTotal()),
                    pts(t.getActualTotal()), pts(t.getPointsLeft()),
                    "Wk " + t.getWorstWeek() + " · " + pts(t.getWorstWeekLeft())));
        }
        return page.table(List.of("Team", "Optimal", "Actual", "Left on bench", "Worst week"), rows,
                Set.of("Optimal", "Actual"));
    }

    // ---------- Trades ----------

    private HtmlPage tradesPage() {
        HtmlPage page = new HtmlPage("trades.html", "Trades")
                .eyebrow(trades.size() + " this season")
                .intro("Newest first. Points are what each player scored in his new team's "
                        + "starting lineup since the trade.");

        StringBuilder list = new StringBuilder("<section class=\"stack\">");
        for (int i = trades.size() - 1; i >= 0; i--) {
            list.append(tradeCard(trades.get(i)));
        }
        return page.raw(list.append("</section>").toString());
    }

    private String tradeCard(Transaction trade) {
        StringBuilder card = new StringBuilder("<article class=\"panel card\"><h2>Week ")
                .append(trade.getWeek());
        if (trade.getWeek() > weeks.size()) {
            card.append(" <span class=\"tag\">Not yet scored</span>");
        }
        card.append("</h2><div class=\"sides\">");

        for (int rosterId : trade.getRosterIds()) {
            List<String> received = trade.playersAddedTo(rosterId);
            double total = tracker.pointsForTeam(received, rosterId, trade.getWeek());
            card.append("<div class=\"side\"><p class=\"side-team\">").append(escape(name(rosterId)))
                    .append("</p><p class=\"side-total\">").append(pts(total))
                    .append("<span> pts</span></p><ul>");
            if (received.isEmpty()) {
                card.append("<li><span>Nothing</span></li>");
            }
            for (String playerId : received) {
                card.append("<li><span>").append(escape(players.nameOf(playerId)))
                        .append("</span><span class=\"figure\">")
                        .append(pts(tracker.pointsForTeam(playerId, rosterId, trade.getWeek())))
                        .append("</span></li>");
            }
            card.append("</ul></div>");
        }
        return card.append("</div></article>").toString();
    }

    // ---------- Small helpers ----------

    private String name(int rosterId) {
        return teamNames.get(rosterId);
    }

    private static String escape(String text) {
        return HtmlPage.escape(text);
    }

    private static String pts(double points) {
        return String.format("%.2f", points);
    }

    /** Win rate in baseball style: .745 */
    private static String pct(double winPct) {
        return String.format("%.3f", winPct).replaceFirst("^0", "");
    }

    /** Always shows the sign, baseball style: +.139 or −.213 */
    private static String signed(double value) {
        String digits = String.format("%.3f", Math.abs(value)).replaceFirst("^0", "");
        return (value < 0 ? "−" : "+") + digits; // − is a real minus sign
    }
}
