package com.komicore.translate;

/**
 * A single translation source. Implementations must be thread-safe.
 * Language codes: "en", "zh" (target), "auto" where supported.
 */
public interface Translator {

    String id();

    /** @return translated text; throws IOException on network/protocol failure. */
    String translate(String text, String from, String to) throws java.io.IOException;

    boolean isConfigured();
}
