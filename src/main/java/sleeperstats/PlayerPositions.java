package sleeperstats;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Which positions each NFL player can play, from GET /players/nfl.
 * That response is about 15 MB, so we save it to cache/players.json and
 * only download it again when the saved copy is more than a week old.
 */
public class PlayerPositions {
    private static final Path CACHE_FILE = Path.of("cache", "players.json");
    private static final Duration MAX_AGE = Duration.ofDays(7);

    /** The one field we need from each player entry. */
    private static class PlayerInfo {
        @SerializedName("fantasy_positions")
        private List<String> fantasyPositions;
    }

    private final Map<String, PlayerInfo> playersById;

    private PlayerPositions(Map<String, PlayerInfo> playersById) {
        this.playersById = playersById;
    }

    /** Loads players from the cache, downloading a fresh copy first if needed. */
    public static PlayerPositions load(SleeperClient client) throws IOException, InterruptedException {
        if (cacheIsStale()) {
            System.out.println("Downloading player list (about 15 MB, once a week)...");
            Files.createDirectories(CACHE_FILE.getParent());
            Files.writeString(CACHE_FILE, client.getAllPlayersJson());
        }
        String json = Files.readString(CACHE_FILE);
        Map<String, PlayerInfo> players =
                new Gson().fromJson(json, new TypeToken<Map<String, PlayerInfo>>() {}.getType());
        return new PlayerPositions(players);
    }

    private static boolean cacheIsStale() throws IOException {
        if (!Files.exists(CACHE_FILE)) {
            return true;
        }
        Instant savedAt = Files.getLastModifiedTime(CACHE_FILE).toInstant();
        return savedAt.isBefore(Instant.now().minus(MAX_AGE));
    }

    /** Positions this player is eligible at, e.g. ["RB"]. Empty if the player is unknown. */
    public List<String> positionsOf(String playerId) {
        PlayerInfo info = playersById.get(playerId);
        if (info == null || info.fantasyPositions == null) {
            return List.of();
        }
        return info.fantasyPositions;
    }
}
