package com.airtribe.filesystemassistant.strategy.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MarkDownFileParserTest {

    private final MarkDownFileParser parser = new MarkDownFileParser();

    @Test
    void parse_validMarkdown_returnsPlainText(@TempDir Path tempDir) throws IOException {
        // Arrange
        Path testFile = tempDir.resolve("test.md");
        String markdown = "# Heading\n\nThis is **bold** text.\n\n- Item 1\n- Item 2";
        Files.writeString(testFile, markdown);

        // Act
        String content = parser.parse(testFile);

        // Assert
        assertNotNull(content);
        assertFalse(content.isBlank());
        assertTrue(content.contains("Heading"));
        assertTrue(content.contains("This is bold text"));
        assertTrue(content.contains("Item 1"));
        assertTrue(content.contains("Item 2"));
    }

    @Test
    void parse_fileNotFound_throwsIOException(@TempDir Path tempDir) {
        // Arrange
        Path nonExistentFile = tempDir.resolve("nonexistent.md");

        // Act & Assert
        assertThrows(IOException.class, () -> parser.parse(nonExistentFile));
    }

    @Test
    void parse_emptyFile_returnsEmptyString(@TempDir Path tempDir) throws IOException {
        // Arrange
        Path emptyFile = tempDir.resolve("empty.md");
        Files.writeString(emptyFile, "");

        // Act
        String content = parser.parse(emptyFile);

        // Assert
        assertNotNull(content);
        assertTrue(content.isEmpty());
    }

    @Test
    void parse_markdownWithCodeBlocks_convertsToText(@TempDir Path tempDir) throws IOException {
        // Arrange
        Path testFile = tempDir.resolve("code.md");
        String markdown = "```java\npublic class Test {}\n```";
        Files.writeString(testFile, markdown);

        // Act
        String content = parser.parse(testFile);

        // Assert
        assertNotNull(content);
        assertTrue(content.contains("public class Test {}"));
    }

    @Test
    void supportedExtensions_returnsCorrectSet() {
        // Act
        Set<String> extensions = parser.supportedExtensions();

        // Assert
        assertNotNull(extensions);
        assertTrue(extensions.contains("md"));
        assertTrue(extensions.contains("markdown"));
    }
}
