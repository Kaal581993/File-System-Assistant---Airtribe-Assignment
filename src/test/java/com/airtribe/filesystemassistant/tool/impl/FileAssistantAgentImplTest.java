package com.airtribe.filesystemassistant.tool.impl;

import com.airtribe.filesystemassistant.domain_records.FileMetaData;
import com.airtribe.filesystemassistant.domain_records.FileMetaDataBuilder;
import com.airtribe.filesystemassistant.domain_records.FileReadResult;
import com.airtribe.filesystemassistant.domain_records.FileReadResultBuilder;
import com.airtribe.filesystemassistant.domain_records.FileWriteResult;
import com.airtribe.filesystemassistant.domain_records.FileWriteResultBuilder;
import com.airtribe.filesystemassistant.domain_records.OperationStatus;
import com.airtribe.filesystemassistant.domain_records.SearchInFileResult;
import com.airtribe.filesystemassistant.domain_records.SearchInFileResultBuilder;
import com.airtribe.filesystemassistant.facade.FileSystemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FileAssistantAgentImplTest {

    @Mock
    private FileSystemService fileSystemService;

    private FileAssistantAgentImpl agent;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        agent = new FileAssistantAgentImpl(fileSystemService);
    }

    @Test
    void readFile_delegatesToService() {
        // Arrange
        String filepath = "test.txt";
        FileReadResult expectedResult = FileReadResultBuilder.builder()
                .status(OperationStatus.SUCCESS)
                .wordCount(5)
                .characterCount(20)
                .content("test content")
                .build();
        when(fileSystemService.readFile(filepath)).thenReturn(expectedResult);

        // Act
        FileReadResult result = agent.readFile(filepath);

        // Assert
        assertEquals(expectedResult, result);
        verify(fileSystemService, times(1)).readFile(filepath);
    }

    @Test
    void listFiles_delegatesToService() {
        // Arrange
        String directory = ".";
        String extension = "txt";
        List<FileMetaData> expectedList = List.of(
                FileMetaDataBuilder.builder()
                        .fileName("test.txt")
                        .filePath("test.txt")
                        .fileExtension("txt")
                        .fileSizeInBytes(100L)
                        .fileCreationDate(java.time.Instant.now())
                        .fileLastModifiedTime(java.time.Instant.now())
                        .build()
        );
        when(fileSystemService.listFiles(directory, extension)).thenReturn(expectedList);

        // Act
        List<FileMetaData> result = agent.listFiles(directory, extension);

        // Assert
        assertEquals(expectedList, result);
        verify(fileSystemService, times(1)).listFiles(directory, extension);
    }

    @Test
    void writeFile_delegatesToService() {
        // Arrange
        String filepath = "test.txt";
        String content = "test content";
        FileWriteResult expectedResult = FileWriteResultBuilder.builder()
                .success(true)
                .path("test.txt")
                .bytesWritten(12L)
                .message("File written successfully")
                .build();
        when(fileSystemService.writeFile(filepath, content)).thenReturn(expectedResult);

        // Act
        FileWriteResult result = agent.writeFile(filepath, content);

        // Assert
        assertEquals(expectedResult, result);
        verify(fileSystemService, times(1)).writeFile(filepath, content);
    }

    @Test
    void searchInFile_delegatesToService() {
        // Arrange
        String filepath = "test.txt";
        String keyword = "test";
        SearchInFileResult expectedResult = SearchInFileResultBuilder.builder()
                .status(OperationStatus.SUCCESS)
                .filePath("test.txt")
                .keyword("test")
                .totalMatches(1)
                .matches(List.of())
                .build();
        when(fileSystemService.searchInFile(filepath, keyword)).thenReturn(expectedResult);

        // Act
        SearchInFileResult result = agent.searchInFile(filepath, keyword);

        // Assert
        assertEquals(expectedResult, result);
        verify(fileSystemService, times(1)).searchInFile(filepath, keyword);
    }
}
