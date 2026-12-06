package app.mahmoud.kora;

import java.util.ArrayList;
import java.util.List;

/** Plain data holders. */
public class Models {

    public static class NewsItem {
        public String title = "";
        public String link = "";
        public String image = "";
        public String source = "";
        public long time = 0;
        public boolean local = false;
    }

    public static class MatchItem {
        public long gameId = 0;
        public int homeId = 0;
        public int awayId = 0;
        public String homeLogo = "";
        public String awayLogo = "";
        public int leagueId = 0;
        public String leagueName = "";
        public String leagueLogo = "";
        public String group = "";
        public String home = "";
        public String away = "";
        public String homeAr = "";
        public String awayAr = "";
        public int homeScore = -1;
        public int awayScore = -1;
        public String status = "";
        public String statusLong = "";
        public int elapsed = -1;
        public long kickoff = 0;
        public boolean timeUnconfirmed = false;
        public boolean live = false;
        public boolean finished = false;
        /** True while the source says the match is between the halves. */
        public boolean breakTime = false;
        public String channel = "";
        public String stadium = "";
        public String referee = "";
    }

    public static class StandingRow {
        public int rank = 0;
        public String logo = "";
        public String team = "";
        public String teamAr = "";
        public int played = 0;
        public int win = 0;
        public int draw = 0;
        public int loss = 0;
        public int gd = 0;
        public int points = 0;
    }

    public static class LeagueTable {
        public int leagueId = 0;
        public String leagueName = "";
        public String group = "";
        public List<StandingRow> rows = new ArrayList<StandingRow>();
        public String note = "";
    }
}
