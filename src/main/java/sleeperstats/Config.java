package sleeperstats;

import java.io.FileReader;
import java.io.IOException;
import java.util.Properties;

/** Reads settings (league ID, season) from config.properties. */
public class Config {
    private final String leagueId;
    private final String season;

    private Config(String leagueId, String season) {
        this.leagueId = leagueId;
        this.season = season;
    }

    /**
     * Loads a .properties file. The format is simple "key=value" lines,
     * and Java's built-in Properties class parses it for us.
     */
    public static Config load(String path) throws IOException {
        Properties props = new Properties();
        try (FileReader reader = new FileReader(path)) {
            props.load(reader);
        }
        return new Config(require(props, "league.id"), require(props, "season"));
    }

    private static String require(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing '" + key + "' in config.properties");
        }
        return value.trim();
    }

    public String getLeagueId() {
        return leagueId;
    }

    public String getSeason() {
        return season;
    }
}
