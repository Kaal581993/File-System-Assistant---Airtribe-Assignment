package com.airtribe.filesystemassistant.factory;

import com.airtribe.filesystemassistant.strategy.DocumentParser;
import jakarta.inject.Singleton;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Singleton
public class DocumentParserFactory {

    private final Map<String, DocumentParser> parserRegistry = new HashMap<>();

    // Micronaut automatically injects all @Singleton beans implementing DocumentParser
    public DocumentParserFactory(List<DocumentParser> parsers) {
        for (DocumentParser parser : parsers) {
            for (String extension : parser.supportedExtensions()) {
                parserRegistry.put(normalizeExtension(extension), parser);
            }
        }
    }

    public Optional<DocumentParser> getParser(String fileExtension) {
        if (fileExtension == null || fileExtension.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(parserRegistry.get(normalizeExtension(fileExtension)));
    }

    public Set<String> getSupportedExtensions() {
        return Set.copyOf(parserRegistry.keySet());
    }

    private String normalizeExtension(String extension) {
        String trimmed = extension.trim().toLowerCase(Locale.ROOT);
        return trimmed.startsWith(".") ? trimmed.substring(1) : trimmed;
    }
}

/**
 *
 *  Usage:
 *
 *  DocumentParser parser = documentParserFactory.getParser(extension)
 *         .orElseThrow(() -> new IllegalArgumentException(
 *                 "Unsupported file extension: ." + extension +
 *                 ". Supported formats: " + documentParserFactory.getSupportedExtensions()
 *         ));
 *
 * String content = parser.parse(path);
 *
 *
 * **/