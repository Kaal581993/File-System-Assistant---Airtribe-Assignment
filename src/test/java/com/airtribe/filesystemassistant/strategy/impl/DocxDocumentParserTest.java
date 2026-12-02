package com.airtribe.filesystemassistant.strategy.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DocxDocumentParserTest {

    private final DocxDocumentParser parser = new DocxDocumentParser();

    @Test
    void supportedExtensions_returnsCorrectSet() {
        // Act
        Set<String> extensions = parser.supportedExtensions();

        // Assert
        assertNotNull(extensions);
        assertEquals(1, extensions.size());
        assertTrue(extensions.contains("docx"));
    }

    @Test
    void parse_fileNotFound_throwsIOException(@TempDir Path tempDir) {
        // Arrange
        Path nonExistentFile = tempDir.resolve("nonexistent.docx");

        // Act & Assert
        assertThrows(IOException.class, () -> parser.parse(nonExistentFile));
    }

    @Test
    void parse_nullPath_throwsException(@TempDir Path tempDir) {
        // Arrange
        Path nullPath = null;

        // Act & Assert
        assertThrows(NullPointerException.class, () -> parser.parse(nullPath));
    }
}
