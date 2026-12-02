package com.airtribe.filesystemassistant.tool;

import com.airtribe.filesystemassistant.domain_records.FileMetaData;
import com.airtribe.filesystemassistant.domain_records.FileReadResult;
import com.airtribe.filesystemassistant.domain_records.FileWriteResult;
import com.airtribe.filesystemassistant.domain_records.SearchInFileResult;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

public interface FileAssistantAgent {

    @Tool("Reads the content of a file and provides metadata, word count, and character count.")
    FileReadResult readFile(String filepath);

    @Tool("Lists files in a directory, optionally filtered by extension")
    List<FileMetaData> listFiles(String directory, String extension);

    @Tool("Writes content to a file, creating directories if needed")
    FileWriteResult writeFile(String filepath, String content);

    @Tool("Searches for a keyword in a file and returns matches with context")
    SearchInFileResult searchInFile(String filepath, String keyword);

    /**
     * Processes a natural language user query through the LLM tool-calling loop.
     */
    String handleQuery(String userQuery);
}
