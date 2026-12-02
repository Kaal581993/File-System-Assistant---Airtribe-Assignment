package com.airtribe.filesystemassistant.strategy.impl;

import com.airtribe.filesystemassistant.strategy.DocumentParser;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@Singleton
public class TxtDocumentParser implements DocumentParser {

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("txt");
    }

    @Override
    public String parse(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }
}