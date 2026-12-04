package sleeperstats;

import java.util.List;

/**
 * Builds one HTML page piece by piece, then wraps it in the shared layout
 * (header, navigation menu, footer). Methods return "this" so calls can be chained:
 * page.heading("Week 1").paragraph("...").
 */
public class HtmlPage {
    /** File name and menu label for every page, in menu order. */
    static final String[][] NAV = {
            {"index.html", "Home"},
            {"recaps.html", "Weekly recaps"},
            {"power-rankings.html", "Power rankings"},
            {"bench.html", "Bench points"},
            {"trades.html", "Trades"},
    };

    private final String fileName;
    private final String title;
    private final StringBuilder body = new StringBuilder();

    public HtmlPage(String fileName, String title) {
        this.fileName = fileName;
        this.title = title;
    }

    public String getFileName() {
        return fileName;
    }

    public HtmlPage heading(String text) {
        body.append("<h2>").append(escape(text)).append("</h2>\n");
        return this;
    }

    public HtmlPage paragraph(String text) {
        body.append("<p>").append(escape(text)).append("</p>\n");
        return this;
    }

    /** Adds HTML exactly as given. Only use with text that was already escaped. */
    public HtmlPage raw(String html) {
        body.append(html).append("\n");
        return this;
    }

    /**
     * A table. Every header and cell is escaped. Numbers stay on one line;
     * the "Team" column is allowed to wrap so the table fits on a phone.
     */
    public HtmlPage table(List<String> headers, List<List<String>> rows) {
        int teamColumn = headers.indexOf("Team"); // -1 if there is no Team column

        // The wrapper div lets a wide table scroll sideways if it still doesn't fit.
        body.append("<div class=\"table-wrap\"><table>\n<tr>");
        for (String header : headers) {
            body.append("<th>").append(escape(header)).append("</th>");
        }
        body.append("</tr>\n");
        for (List<String> row : rows) {
            body.append("<tr>");
            for (int i = 0; i < row.size(); i++) {
                body.append(i == teamColumn ? "<td class=\"team\">" : "<td>")
                        .append(escape(row.get(i))).append("</td>");
            }
            body.append("</tr>\n");
        }
        body.append("</table></div>\n");
        return this;
    }

    /** The complete HTML document for this page. */
    public String render(String leagueName, String lastUpdated) {
        return "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n"
                + "<meta charset=\"utf-8\">\n"
                // Without this line, phones zoom out and show a tiny desktop-width page.
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
                + "<title>" + escape(title + " | " + leagueName) + "</title>\n"
                + "<link rel=\"stylesheet\" href=\"style.css\">\n"
                + "</head>\n<body>\n"
                + "<header><h1>" + escape(leagueName) + "</h1>\n" + navMenu() + "</header>\n"
                + "<main>\n<h1 class=\"page-title\">" + escape(title) + "</h1>\n" + body + "</main>\n"
                + "<footer>Last updated " + escape(lastUpdated) + ". Data from the Sleeper API.</footer>\n"
                + "</body>\n</html>\n";
    }

    private String navMenu() {
        StringBuilder nav = new StringBuilder("<nav>");
        for (String[] link : NAV) {
            String current = link[0].equals(fileName) ? " class=\"current\"" : "";
            nav.append("<a href=\"").append(link[0]).append("\"").append(current).append(">")
                    .append(link[1]).append("</a>");
        }
        return nav.append("</nav>\n").toString();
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
