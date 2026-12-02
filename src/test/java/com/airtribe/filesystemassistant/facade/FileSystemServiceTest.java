package com.airtribe.filesystemassistant.facade;

import com.airtribe.filesystemassistant.domain_records.FileMetaData;
import com.airtribe.filesystemassistant.domain_records.FileReadResult;
import com.airtribe.filesystemassistant.domain_records.FileWriteResult;
import com.airtribe.filesystemassistant.domain_records.KeywordMatch;
import com.airtribe.filesystemassistant.domain_records.OperationStatus;
import com.airtribe.filesystemassistant.domain_records.SearchInFileResult;
import com.airtribe.filesystemassistant.factory.DocumentParserFactory;
import com.airtribe.filesystemassistant.strategy.DocumentParser;
import com.airtribe.filesystemassistant.strategy.impl.TxtDocumentParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileSystemServiceTest {

    private DocumentParserFactory documentParserFactory;
    private FileSystemService fileSystemService;
    private Path rootDir;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        List<DocumentParser> parsers = List.of(new TxtDocumentParser());
        documentParserFactory = new DocumentParserFactory(parsers);
        rootDir = tempDir;
        fileSystemService = new FileSystemService(documentParserFactory, rootDir.toString());
    }

    // ========== readFile Tests ==========

    @Test
    void readFile_existingTxt_returnsSuccess() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("test.txt");
        Files.writeString(testFile, "Hello World\nThis is a test");
        String relativePath = "test.txt";

        // Act
        FileReadResult result = fileSystemService.readFile(relativePath);

        // Assert
        assertEquals(OperationStatus.SUCCESS, result.status());
        assertNotNull(result.content());
        assertTrue(result.content().contains("Hello World"));
        assertTrue(result.wordCount() > 0);
        assertTrue(result.characterCount() > 0);
        assertNotNull(result.metadata());
    }

    @Test
    void readFile_missingFile_returnsError() {
        // Arrange
        String relativePath = "nonexistent.txt";

        // Act
        FileReadResult result = fileSystemService.readFile(relativePath);

        // Assert
        assertEquals(OperationStatus.ERROR, result.status());
        assertNotNull(result.errorMessage());
        assertEquals(0, result.wordCount());
        assertEquals(0, result.characterCount());
    }

    @Test
    void readFile_pathTraversal_returnsError() {
        // Act
        FileReadResult result = fileSystemService.readFile("../../etc/passwd");

        // Assert
        assertEquals(OperationStatus.ERROR, result.status());
        assertNotNull(result.errorMessage());
    }

    @Test
    void readFile_emptyFile_returnsSuccess() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("empty.txt");
        Files.writeString(testFile, "");
        String relativePath = "empty.txt";

        // Act
        FileReadResult result = fileSystemService.readFile(relativePath);

        // Assert
        assertEquals(OperationStatus.SUCCESS, result.status());
        assertEquals("", result.content());
        assertEquals(0, result.wordCount());
        assertEquals(0, result.characterCount());
    }

    // ========== listFiles Tests ==========

    @Test
    void listFiles_directoryWithFiles_returnsSortedList() throws IOException {
        // Arrange
        Files.writeString(rootDir.resolve("c.txt"), "content");
        Files.writeString(rootDir.resolve("a.txt"), "content");
        Files.writeString(rootDir.resolve("b.txt"), "content");

        // Act
        List<FileMetaData> files = fileSystemService.listFiles(".", null);

        // Assert
        assertEquals(3, files.size());
        assertEquals("a.txt", files.get(0).fileName());
        assertEquals("b.txt", files.get(1).fileName());
        assertEquals("c.txt", files.get(2).fileName());
    }

    @Test
    void listFiles_withExtensionFilter_returnsMatchingOnly() throws IOException {
        // Arrange
        Files.writeString(rootDir.resolve("a.pdf"), "content");
        Files.writeString(rootDir.resolve("b.txt"), "content");
        Files.writeString(rootDir.resolve("c.pdf"), "content");

        // Act
        List<FileMetaData> files = fileSystemService.listFiles(".", "pdf");

        // Assert
        assertEquals(2, files.size());
        assertEquals("a.pdf", files.get(0).fileName());
        assertEquals("c.pdf", files.get(1).fileName());
    }

    @Test
    void listFiles_missingDirectory_returnsEmptyList() {
        // Act
        List<FileMetaData> files = fileSystemService.listFiles("nonexistent", null);

        // Assert
        assertTrue(files.isEmpty());
    }

    @Test
    void listFiles_pathTraversal_returnsEmptyList() {
        // Act
        List<FileMetaData> files = fileSystemService.listFiles("../../", null);

        // Assert
        assertTrue(files.isEmpty());
    }

    // ========== writeFile Tests ==========

    @Test
    void writeFile_newFile_createsAndWrites() throws IOException {
        // Arrange
        String relativePath = "newdir/nested/file.txt";
        String content = "Hello, World!";

        // Act
        FileWriteResult result = fileSystemService.writeFile(relativePath, content);
        Path createdFile = rootDir.resolve(relativePath);

        // Assert
        assertTrue(result.success());
        assertTrue(Files.exists(createdFile));
        assertEquals(content, Files.readString(createdFile));
        assertTrue(result.bytesWritten() > 0);
    }

    @Test
    void writeFile_overwritesExisting() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("test.txt");
        Files.writeString(testFile, "old content");
        String relativePath = "test.txt";
        String newContent = "new content";

        // Act
        FileWriteResult result = fileSystemService.writeFile(relativePath, newContent);

        // Assert
        assertTrue(result.success());
        assertEquals(newContent, Files.readString(testFile));
    }

    @Test
    void writeFile_pathTraversal_returnsFailure() {
        // Act
        FileWriteResult result = fileSystemService.writeFile("../../evil.txt", "content");

        // Assert
        assertFalse(result.success());
        assertNotNull(result.message());
    }

    // ========== searchInFile Tests ==========

    @Test
    void searchInFile_caseInsensitive_findsMatches() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("test.txt");
        Files.writeString(testFile, "Python is great. python is fun. PYTHON is awesome.");
        String relativePath = "test.txt";

        // Act
        SearchInFileResult result = fileSystemService.searchInFile(relativePath, "python");

        // Assert
        assertEquals(OperationStatus.SUCCESS, result.status());
        assertEquals(3, result.totalMatches());
        assertFalse(result.matches().isEmpty());
    }

    @Test
    void searchInFile_specialChars_safe() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("test.txt");
        Files.writeString(testFile, "C++ is a powerful language. C++ has low-level features.");
        String relativePath = "test.txt";

        // Act - should not throw PatternSyntaxException
        SearchInFileResult result = fileSystemService.searchInFile(relativePath, "C++");

        // Assert
        assertEquals(OperationStatus.SUCCESS, result.status());
        assertEquals(2, result.totalMatches());
    }

    @Test
    void searchInFile_noMatch_returnsZero() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("test.txt");
        Files.writeString(testFile, "This is a test file");
        String relativePath = "test.txt";

        // Act
        SearchInFileResult result = fileSystemService.searchInFile(relativePath, "nonexistent");

        // Assert
        assertEquals(OperationStatus.SUCCESS, result.status());
        assertEquals(0, result.totalMatches());
        assertTrue(result.matches().isEmpty());
    }

    @Test
    void searchInFile_contextSnippet_containsSurrounding() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("test.txt");
        String longLine = "This is a very long line of text that contains the keyword somewhere in the middle and we want to verify the context snippet includes surrounding text";
        Files.writeString(testFile, longLine);
        String relativePath = "test.txt";

        // Act
        SearchInFileResult result = fileSystemService.searchInFile(relativePath, "keyword");

        // Assert
        assertEquals(OperationStatus.SUCCESS, result.status());
        KeywordMatch match = result.matches().get(0);
        assertNotNull(match.contextSnippet());
        assertTrue(match.contextSnippet().length() > match.endPosition() - match.startPosition());
    }

    @Test
    void searchInFile_lineNumbers_are1Indexed() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("test.txt");
        Files.writeString(testFile, "line 1\nline 2\nline 3\nline 4\nline 5");
        String relativePath = "test.txt";

        // Act
        SearchInFileResult result = fileSystemService.searchInFile(relativePath, "line 3");

        // Assert
        assertEquals(OperationStatus.SUCCESS, result.status());
        KeywordMatch match = result.matches().get(0);
        assertEquals(3, match.lineNumber());
    }

    @Test
    void searchInFile_emptyKeyword_returnsError() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("test.txt");
        Files.writeString(testFile, "content");
        String relativePath = "test.txt";

        // Act
        SearchInFileResult result = fileSystemService.searchInFile(relativePath, "");

        // Assert
        assertEquals(OperationStatus.ERROR, result.status());
        assertNotNull(result.errorMessage());
    }

    @Test
    void searchInFile_nullKeyword_returnsError() throws IOException {
        // Arrange
        Path testFile = rootDir.resolve("test.txt");
        Files.writeString(testFile, "content");
        String relativePath = "test.txt";

        // Act
        SearchInFileResult result = fileSystemService.searchInFile(relativePath, null);

        // Assert
        assertEquals(OperationStatus.ERROR, result.status());
        assertNotNull(result.errorMessage());
    }
}
