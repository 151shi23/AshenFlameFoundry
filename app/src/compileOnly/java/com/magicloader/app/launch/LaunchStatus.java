package com.magicloader.app.launch;

public abstract class LaunchStatus {
    public static final class Checking extends LaunchStatus {
        public static final Checking INSTANCE = new Checking();
    }
    public static final class GameMissing extends LaunchStatus {
        public static final GameMissing INSTANCE = new GameMissing();
    }
    public static final class Ready extends LaunchStatus {
        private final String gameVersion;
        public Ready(String gameVersion) { this.gameVersion = gameVersion; }
        public String getGameVersion() { return gameVersion; }
    }
    public static final class Refused extends LaunchStatus {
        private final String reason;
        public Refused(String reason) { this.reason = reason; }
        public String getReason() { return reason; }
    }
}
