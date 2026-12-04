package sleeperstats;

import java.util.List;
import java.util.Set;

/**
 * Builds one HTML page piece by piece, then wraps it in the shared layout
 * (frosted navigation bar, page heading, footer). Methods return "this" so
 * calls can be chained: page.intro("...").table(...).
 */
public class HtmlPage {
    /** File name and menu label for every page, in menu order. */
    static final String[][] NAV = {
            {"index.html", "Overview"},
            {"recaps.html", "Recaps"},
            {"power-rankings.html", "Rankings"},
            {"bench.html", "Bench"},
            {"trades.html", "Trades"},
    };

    private final String fileName;
    private final String title;
    private String eyebrow;
    private String intro;
    private boolean showHeading = true;
    private final StringBuilder body = new StringBuilder();

    public HtmlPage(String fileName, String title) {
        this.fileName = fileName;
        this.title = title;
    }

    public String getFileName() {
        return fileName;
    }

    /** Small line of text shown above the page title, e.g. "Through week 12". */
    public HtmlPage eyebrow(String text) {
        this.eyebrow = text;
        return this;
    }

    /** One short paragraph shown under the page title. */
    public HtmlPage intro(String text) {
        this.intro = text;
        return this;
    }

    /** For pages (like the overview) that draw their own heading. */
    public HtmlPage hideHeading() {
        this.showHeading = false;
        return this;
    }

    /** Adds HTML exactly as given. Only use with text that was already escaped. */
    public HtmlPage raw(String html) {
        body.append(html).append("\n");
        return this;
    }

    /**
     * A table inside a panel. Every header and cell is escaped.
     * The "Team" column may wrap so the table fits on a phone; the "Rank"
     * column is muted; every other column is a number and is right-aligned.
     */
    public HtmlPage table(List<String> headers, List<List<String>> rows) {
        return table(headers, rows, Set.of());
    }

    /** Same as above, but the columns named in hideOnPhone are hidden on small screens. */
    public HtmlPage table(List<String> headers, List<List<String>> rows, Set<String> hideOnPhone) {
        body.append("<div class=\"panel table-wrap\"><table>\n<thead><tr>");
        for (String header : headers) {
            body.append("<th class=\"").append(cellClass(header, hideOnPhone)).append("\">")
                    .append(escape(header)).append("</th>");
        }
        body.append("</tr></thead>\n<tbody>\n");
        for (List<String> row : rows) {
            body.append("<tr>");
            for (int i = 0; i < row.size(); i++) {
                body.append("<td class=\"").append(cellClass(headers.get(i), hideOnPhone)).append("\">")
                        .append(escape(row.get(i))).append("</td>");
            }
            body.append("</tr>\n");
        }
        body.append("</tbody></table></div>\n");
        return this;
    }

    private static String cellClass(String header, Set<String> hideOnPhone) {
        String cls = columnClass(header);
        return hideOnPhone.contains(header) ? cls + " wide-only" : cls;
    }

    private static String columnClass(String header) {
        switch (header) {
            case "Team":
                return "team";
            case "Rank":
                return "rank";
            default:
                return "num";
        }
    }

    /** The complete HTML document for this page. */
    public String render(String leagueName, String lastUpdated) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n")
                .append("<meta charset=\"utf-8\">\n")
                // Without this line, phones zoom out and show a tiny desktop-width page.
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
                // Lets the browser use its own light or dark controls to match the page.
                .append("<meta name=\"color-scheme\" content=\"light dark\">\n")
                .append("<title>").append(escape(title + " · " + leagueName)).append("</title>\n")
                .append("<link rel=\"stylesheet\" href=\"style.css\">\n")
                .append("</head>\n<body>\n")
                .append("<header class=\"bar\"><div class=\"bar-inner\">")
                .append("<a class=\"brand\" href=\"index.html\">").append(escape(leagueName)).append("</a>")
                .append(navMenu())
                .append("</div></header>\n<main>\n");

        if (showHeading) {
            html.append("<section class=\"page-head\">");
            if (eyebrow != null) {
                html.append("<p class=\"eyebrow\">").append(escape(eyebrow)).append("</p>");
            }
            html.append("<h1>").append(escape(title)).append("</h1>");
            if (intro != null) {
                html.append("<p class=\"lede\">").append(escape(intro)).append("</p>");
            }
            html.append("</section>\n");
        }

        html.append(body)
                .append("</main>\n<footer>Updated ").append(escape(lastUpdated))
                .append(" · Data from the Sleeper API</footer>\n</body>\n</html>\n");
        return html.toString();
    }

    private String navMenu() {
        StringBuilder nav = new StringBuilder("<nav>");
        for (String[] link : NAV) {
            String current = link[0].equals(fileName) ? " aria-current=\"page\"" : "";
            nav.append("<a href=\"").append(link[0]).append("\"").append(current).append(">")
                    .append(link[1]).append("</a>");
        }
        return nav.append("</nav>").toString();
    }

    /**
     * Makes text safe to put inside HTML. A team named "<b>me</b>" would otherwise
     * turn into bold text (or worse, a script) instead of showing those characters.
     */
    public static String escape(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
