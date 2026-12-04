package sleeperstats;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

/**
 * Talks to the Sleeper API. Each method makes one HTTP GET request
 * and uses Gson to turn the JSON response into Java objects.
 */
public class SleeperClient {
    private static final String BASE_URL = "https://api.sleeper.app/v1";

    private final HttpClient http = HttpClient.newHttpClient();
    private final Gson gson = new Gson();
    private final String leagueId;

    public SleeperClient(String leagueId) {
        this.leagueId = leagueId;
    }

    /** GET /league/{id}: league name and settings. */
    public League getLeague() throws IOException, InterruptedException {
        return gson.fromJson(get("/league/" + leagueId), League.class);
    }

    /** GET /league/{id}/users: everyone in the league, with display names. */
    public List<User> getUsers() throws IOException, InterruptedException {
        // A plain List.class would lose the "of User" part, because Java erases
        // generic types at runtime. TypeToken keeps it so Gson knows what to build.
        return gson.fromJson(get("/league/" + leagueId + "/users"),
                new TypeToken<List<User>>() {}.getType());
    }

    /** GET /league/{id}/rosters: one entry per team, linking roster_id to owner_id. */
    public List<Roster> getRosters() throws IOException, InterruptedException {
        return gson.fromJson(get("/league/" + leagueId + "/rosters"),
                new TypeToken<List<Roster>>() {}.getType());
    }

    /** GET /league/{id}/matchups/{week}: every team's score for that week. */
    public List<Matchup> getMatchups(int week) throws IOException, InterruptedException {
        return gson.fromJson(get("/league/" + leagueId + "/matchups/" + week),
                new TypeToken<List<Matchup>>() {}.getType());
    }

    /** GET /league/{id}/transactions/{week}: trades, waivers and pickups that week. */
    public List<Transaction> getTransactions(int week) throws IOException, InterruptedException {
        return gson.fromJson(get("/league/" + leagueId + "/transactions/" + week),
                new TypeToken<List<Transaction>>() {}.getType());
    }

    /** GET /players/nfl: every NFL player, as raw JSON text (about 15 MB). */
    public String getAllPlayersJson() throws IOException, InterruptedException {
        return get("/players/nfl");
    }

    /** Sends a GET request and returns the response body as text. */
    private String get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path)).GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());

        // 200 means "OK". Anything else (404 not found, 429 too many requests, ...) is an error.
        if (response.statusCode() != 200) {
            throw new IOException("GET " + path + " failed with HTTP " + response.statusCode());
        }
        return response.body();
    }
}
