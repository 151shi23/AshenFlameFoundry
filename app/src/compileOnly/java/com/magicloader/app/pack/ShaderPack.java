package com.magicloader.app.pack;

public final class ShaderPack {
    private final String id;
    private final String name;
    private final String description;
    private final boolean imported;
    private final PackType type;
    public ShaderPack(String id, String name, String description, boolean imported, PackType type) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.imported = imported;
        this.type = type;
    }
    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean getImported() { return imported; }
    public PackType getType() { return type; }
}
