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

/** Turns the league's stats into a small static website (plain HTML + CSS files). */
public class SiteGenerator {
    private final League league;
    private final Map<Integer, String> teamNames;
    private final List<Roster> rosters;
    private final List<List<Matchup>> weeks; // index 0 = week 1, finished weeks only
    private final List<BenchPoints> bench;
    private final List<Transaction> trades;
    private final TradeTracker tracker;
    private final Players players;

    public SiteGenerator(League league, Map<Integer, String> teamNames, List<Roster> rosters,
                         List<List<Matchup>> weeks, List<BenchPoints> bench,
                         List<Transaction> trades, Players players) {
        this.league = league;
        this.teamNames = teamNames;
        this.rosters = rosters;
        this.weeks = weeks;
        this.bench = bench;
        this.trades = trades;
        this.tracker = new TradeTracker(weeks);
        this.players = players;
    }

    /** Writes every page plus style.css into the given folder. */
    public void writeTo(Path folder) throws IOException {
        Files.createDirectories(folder);
        String updated = ZonedDateTime.now(ZoneId.of("America/Los_Angeles"))
                .format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a z"));

        List<HtmlPage> pages = List.of(homePage(), recapsPage(), powerRankingsPage(),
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

    private HtmlPage homePage() {
        HtmlPage page = new HtmlPage("index.html", "Season " + league.getSeason());
        page.paragraph(league.getTotalRosters() + "-team PPR league. Stats through week "
                + weeks.size() + ".");

        StringBuilder links = new StringBuilder("<div class=\"links\">");
        links.append(linkCard("recaps.html", "Weekly recaps",
                "Highest and lowest scores, biggest blowout and closest game every week."));
        links.append(linkCard("power-rankings.html", "Power rankings",
                "Your record if you played every team every week. Who's lucky, who's not."));
        links.append(linkCard("bench.html", "Bench points",
                "Points left on the bench compared with the best possible lineup."));
        links.append(linkCard("trades.html", "Trades",
                "Every trade and how many points each side got out of it."));
        page.raw(links.append("</div>").toString());

        int lastWeek = weeks.size();
        page.heading("Week " + lastWeek + " at a glance");
        page.raw(recapCard(lastWeek, new WeeklyRecap(weeks.get(lastWeek - 1))));
        return page;
    }

    private static String linkCard(String href, String title, String description) {
        return "<a href=\"" + href + "\"><div class=\"card\"><h3>" + HtmlPage.escape(title)
                + "</h3><span class=\"muted\">" + HtmlPage.escape(description)
                + "</span></div></a>";
    }

    private HtmlPage recapsPage() {
        HtmlPage page = new HtmlPage("recaps.html", "Weekly recaps");
        for (int week = weeks.size(); week >= 1; week--) { // newest week first
            page.raw(recapCard(week, new WeeklyRecap(weeks.get(week - 1))));
        }
        return page;
    }

    private String recapCard(int week, WeeklyRecap recap) {
        Matchup high = recap.getHighest();
        Matchup low = recap.getLowest();
        return "<div class=\"card\"><h3>Week " + week + "</h3><ul>"
                + item("Highest score", name(high) + ", " + pts(high.getScore()))
                + item("Lowest score", name(low) + ", " + pts(low.getScore()))
                + item("Biggest blowout", gameText(recap.getBlowout()))
                + item("Closest game", gameText(recap.getClosest()))
                + "</ul></div>";
    }

    private String gameText(Game g) {
        return name(g.getWinner()) + " beat " + name(g.getLoser()) + ", "
                + pts(g.getWinner().getScore()) + " to " + pts(g.getLoser().getScore())
                + " (by " + pts(g.getMargin()) + ")";
    }

    private static String item(String label, String text) {
        return "<li><strong>" + HtmlPage.escape(label) + ":</strong> " + HtmlPage.escape(text) + "</li>";
    }

    private HtmlPage powerRankingsPage() {
        HtmlPage page = new HtmlPage("power-rankings.html", "All-play power rankings");
        page.paragraph("Each week, every team is compared with every other team's score that week. "
                + "Luck = actual win % minus all-play win %. Positive means a team has won more "
                + "than its scores deserve.");

        Map<Integer, WinLoss> allPlay = AllPlay.computeRecords(weeks);
        Map<Integer, WinLoss> actual = new HashMap<>();
        for (Roster roster : rosters) {
            actual.put(roster.getRosterId(), roster.getRecord());
        }

        List<List<String>> rows = new ArrayList<>();
        int rank = 1;
        for (int rosterId : AllPlay.rank(allPlay)) {
            WinLoss ap = allPlay.get(rosterId);
            WinLoss real = actual.get(rosterId);
            rows.add(List.of(String.valueOf(rank++), teamNames.get(rosterId), ap.toString(),
                    String.format("%.3f", ap.getWinPct()), real.toString(),
                    String.format("%+.3f", real.getWinPct() - ap.getWinPct())));
        }
        page.table(List.of("Rank", "Team", "All-play", "Win %", "Actual", "Luck"), rows);
        return page;
    }

    private HtmlPage benchPage() {
        HtmlPage page = new HtmlPage("bench.html", "Points left on bench");
        page.paragraph("Optimal = the best lineup each team could have started every week. "
                + "Left on bench = optimal minus what they actually scored.");

        List<List<String>> rows = new ArrayList<>();
        for (BenchPoints t : bench) {
            rows.add(List.of(teamNames.get(t.getRosterId()), pts(t.getOptimalTotal()),
                    pts(t.getActualTotal()), pts(t.getPointsLeft()),
                    "Week " + t.getWorstWeek() + " (" + pts(t.getWorstWeekLeft()) + ")"));
        }
        page.table(List.of("Team", "Optimal", "Actual", "Left on bench", "Worst week"), rows);
        return page;
    }

    private HtmlPage tradesPage() {
        HtmlPage page = new HtmlPage("trades.html", "Trades");
        page.paragraph(trades.size() + " trades this season, newest first. Points = what each "
                + "player scored in his new team's starting lineup since the trade.");

        for (int i = trades.size() - 1; i >= 0; i--) {
            page.raw(tradeCard(trades.get(i)));
        }
        return page;
    }

    private String tradeCard(Transaction trade) {
        StringBuilder card = new StringBuilder("<div class=\"card\"><h3>Week ")
                .append(trade.getWeek());
        if (trade.getWeek() > weeks.size()) {
            card.append(" <span class=\"muted\">(no games scored yet)</span>");
        }
        card.append("</h3>");
        for (int rosterId : trade.getRosterIds()) {
            List<String> received = trade.playersAddedTo(rosterId);
            double total = tracker.pointsForTeam(received, rosterId, trade.getWeek());
            card.append("<strong>").append(HtmlPage.escape(teamNames.get(rosterId)))
                    .append("</strong> got <span class=\"muted\">(").append(pts(total))
                    .append(" pts)</span><ul>");
            if (received.isEmpty()) {
                card.append("<li>Nothing</li>");
            }
            for (String playerId : received) {
                card.append("<li>").append(HtmlPage.escape(players.nameOf(playerId))).append(", ")
                        .append(pts(tracker.pointsForTeam(playerId, rosterId, trade.getWeek())))
                        .append("</li>");
            }
            card.append("</ul>");
        }
        return card.append("</div>").toString();
    }

    private String name(Matchup m) {
        return teamNames.get(m.getRosterId());
    }

    private static String pts(double points) {
        return String.format("%.2f", points);
    }
}
