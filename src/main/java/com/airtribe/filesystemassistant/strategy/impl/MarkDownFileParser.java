package com.airtribe.filesystemassistant.strategy.impl;

import com.airtribe.filesystemassistant.strategy.DocumentParser;
import jakarta.inject.Singleton;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.text.TextContentRenderer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@Singleton
public class MarkDownFileParser implements DocumentParser {

    private final Parser parser = Parser.builder().build();
    private final TextContentRenderer textRenderer = TextContentRenderer.builder().build();

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("md", "markdown");
    }

    @Override
    public String parse(Path file) throws IOException {
        String rawMarkdown = Files.readString(file, StandardCharsets.UTF_8);
        Node document = parser.parse(rawMarkdown);
        return textRenderer.render(document);
    }
}