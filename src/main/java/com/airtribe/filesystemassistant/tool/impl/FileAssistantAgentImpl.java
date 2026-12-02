package com.airtribe.filesystemassistant.tool.impl;


import com.airtribe.filesystemassistant.domain_records.FileMetaData;
import com.airtribe.filesystemassistant.domain_records.FileReadResult;
import com.airtribe.filesystemassistant.domain_records.FileWriteResult;
import com.airtribe.filesystemassistant.domain_records.SearchInFileResult;
import com.airtribe.filesystemassistant.facade.FileSystemService;
import com.airtribe.filesystemassistant.tool.FileAssistantAgent;
import jakarta.inject.Singleton;

import java.util.List;

public class FileAssistantAgentImpl implements FileAssistantAgent {

    private final FileSystemService fileSystemService;

    // Constructor injection - Micronaut automatically injects FileSystemService
    public FileAssistantAgentImpl(FileSystemService fileSystemService) {
        this.fileSystemService = fileSystemService;
    }

    @Override
    public FileReadResult readFile(String filepath) {
        return fileSystemService.readFile(filepath);
    }

    @Override
    public List<FileMetaData> listFiles(String directory, String extension) {
        return fileSystemService.listFiles(directory, extension);
    }

    @Override
    public FileWriteResult writeFile(String filepath, String content) {
        return fileSystemService.writeFile(filepath, content);
    }

    @Override
    public SearchInFileResult searchInFile(String filepath, String keyword) {
        return fileSystemService.searchInFile(filepath, keyword);
    }

    @Override
    public String handleQuery(String userQuery) {
        // This method is handled by LangChain4j's @AgenticService proxy at runtime.
        // The manual implementation below is a fallback for testing purposes.
        // In production, Micronaut injects the auto-generated @AgenticService bean
        // which handles the full LLM tool-calling loop (schema → decision → execution → synthesis).
        throw new UnsupportedOperationException(
            "handleQuery is handled by LangChain4j's @AgenticService proxy at runtime. " +
            "Inject FileAssistantAgent interface directly for LLM tool-calling."
        );
    }
}