package com.magicloader.app.pack;

public abstract class ImportResult {
    public static final class Imported extends ImportResult {
        private final String id;
        private final String name;
        private final PackType type;
        public Imported(String id, String name, PackType type) {
            this.id = id;
            this.name = name;
            this.type = type;
        }
        public String getId() { return id; }
        public String getName() { return name; }
        public PackType getType() { return type; }
    }
    public static final class Failed extends ImportResult {
        private final String reason;
        public Failed(String reason) { this.reason = reason; }
        public String getReason() { return reason; }
    }
}
