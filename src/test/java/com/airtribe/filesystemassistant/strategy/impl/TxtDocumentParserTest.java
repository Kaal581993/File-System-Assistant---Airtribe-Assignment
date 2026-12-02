package com.airtribe.filesystemassistant.strategy.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TxtDocumentParserTest {

    private final TxtDocumentParser parser = new TxtDocumentParser();

    @Test
    void parse_validFile_returnsExtractedText(@TempDir Path tempDir) throws IOException {
        // Arrange
        Path testFile = tempDir.resolve("test.txt");
        Files.writeString(testFile, "Hello, World!\nThis is a test file.");

        // Act
        String content = parser.parse(testFile);

        // Assert
        assertNotNull(content);
        assertFalse(content.isBlank());
        assertTrue(content.contains("Hello, World!"));
        assertTrue(content.contains("This is a test file."));
    }

    @Test
    void parse_fileNotFound_throwsIOException(@TempDir Path tempDir) {
        // Arrange
        Path nonExistentFile = tempDir.resolve("nonexistent.txt");

        // Act & Assert
        assertThrows(IOException.class, () -> parser.parse(nonExistentFile));
    }

    @Test
    void parse_emptyFile_returnsEmptyString(@TempDir Path tempDir) throws IOException {
        // Arrange
        Path emptyFile = tempDir.resolve("empty.txt");
        Files.writeString(emptyFile, "");

        // Act
        String content = parser.parse(emptyFile);

        // Assert
        assertNotNull(content);
        assertTrue(content.isEmpty());
    }

    @Test
    void supportedExtensions_returnsCorrectSet() {
        // Act
        Set<String> extensions = parser.supportedExtensions();

        // Assert
        assertNotNull(extensions);
        assertEquals(1, extensions.size());
        assertTrue(extensions.contains("txt"));
    }
}
