package com.airtribe.filesystemassistant.facade;

import com.airtribe.filesystemassistant.domain_records.*;
import com.airtribe.filesystemassistant.factory.DocumentParserFactory;
import com.airtribe.filesystemassistant.strategy.DocumentParser;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import io.micronaut.context.annotation.Value;
import io.micronaut.core.annotation.Nullable;
import jakarta.inject.Singleton;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Singleton
public class FileSystemService {

    private static final int CONTEXT_WINDOW = 60;

    private final DocumentParserFactory documentParserFactory;
    private final Path rootDir;

    public FileSystemService(
            DocumentParserFactory documentParserFactory,
            @Value("${filesystem.root-dir:.}") String rootDirPath) {
        this.documentParserFactory = documentParserFactory;
        this.rootDir = Paths.get(rootDirPath).toAbsolutePath().normalize();
    }

    public Path getRootDir() {
        return rootDir;
    }

    // -------------------------------------------------------------------------
    // 1. read_file
    // -------------------------------------------------------------------------

    @Tool("Reads a document file (PDF, TXT, DOCX, MD) and returns its text content and metadata")
    public FileReadResult readFile(
            @P("Path to the file to read, relative to the root directory (e.g. 'sample.txt' or 'resumes/john_doe.pdf')")
            String filepath) {
        try {
            Path path = resolveSafePath(filepath);

            if (!Files.exists(path) || !Files.isRegularFile(path)) {
                return buildReadError("File not found: " + filepath);
            }

            String extension = extractExtension(path.getFileName().toString());
            DocumentParser parser = documentParserFactory.getParser(extension)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Unsupported file extension: ." + extension +
                                    ". Supported formats: " + documentParserFactory.getSupportedExtensions()
                    ));

            String content = parser.parse(path);
            FileMetaData metaData = buildMetaData(path);

            int charCount = content.length();
            int wordCount = content.isBlank() ? 0 : content.trim().split("\\s+").length;

            return FileReadResultBuilder.builder()
                    .status(OperationStatus.SUCCESS)
                    .wordCount(wordCount)
                    .characterCount(charCount)
                    .content(content)
                    .metadata(metaData)
                    .build();

        } catch (Exception e) {
            return buildReadError(e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // 2. list_files
    // -------------------------------------------------------------------------
    @Tool("Lists files in a directory with an optional extension filter")
    public List<FileMetaData> listFiles(
            @P("Directory path relative to root directory (e.g. '.' or 'resumes')")
            String directory,
            @P(value = "Optional file extension filter (e.g. 'pdf', 'txt', 'docx'). Omit or pass null/empty to list all files.", required = false)
            @Nullable String extension) {
        try {
            String targetDir = (directory == null || directory.isBlank()) ? "." : directory;
            Path dirPath = resolveSafePath(targetDir);

            if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
                return List.of();
            }

            String normalizedFilter = normalizeExtension(extension);

            try (Stream<Path> stream = Files.list(dirPath)) {
                return stream
                        .filter(Files::isRegularFile)
                        .filter(p -> normalizedFilter == null ||
                                extractExtension(p.getFileName().toString()).equals(normalizedFilter))
                        .map(this::buildMetaDataUnchecked)
                        .sorted()
                        .toList();
            }
        } catch (Exception e) {
            return List.of();
        }
    }

    // -------------------------------------------------------------------------
    // 2.5. list_directories
    // -------------------------------------------------------------------------
    @Tool("Lists subdirectories in a given directory")
    public List<String> listDirectories(
            @P("Directory path relative to root directory (e.g. '.' or 'resumes')")
            String directory) {
        try {
            String targetDir = (directory == null || directory.isBlank()) ? "." : directory;
            Path dirPath = resolveSafePath(targetDir);

            if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
                return List.of();
            }

            try (Stream<Path> stream = Files.list(dirPath)) {
                return stream
                        .filter(Files::isDirectory)
                        .map(p -> p.getFileName().toString())
                        .filter(name -> !name.startsWith("."))
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .toList();
            }
        } catch (Exception e) {
            return List.of();
        }
    }

    // -------------------------------------------------------------------------
    // 3. write_file
    // -------------------------------------------------------------------------
    @Tool("Writes text content to a file, creating parent directories if needed")
    public FileWriteResult writeFile(
            @P("Target file path relative to root directory (e.g. 'summary.txt' or 'resumes/summary.txt')")
            String filepath,
            @P("Text content to write to the file")
            String content) {
        try {
            Path targetPath = resolveSafePath(filepath);

            if (targetPath.getParent() != null) {
                Files.createDirectories(targetPath.getParent());
            }

            String safeContent = (content == null) ? "" : content;
            byte[] bytes = safeContent.getBytes(StandardCharsets.UTF_8);
            Files.write(targetPath, bytes);

            return FileWriteResultBuilder.builder()
                    .success(true)
                    .path(rootDir.relativize(targetPath).toString())
                    .bytesWritten(bytes.length)
                    .message("File written successfully")
                    .build();

        } catch (Exception e) {
            return FileWriteResultBuilder.builder()
                    .success(false)
                    .path(filepath != null ? filepath : "")
                    .bytesWritten(0L)
                    .message("Failed to write file: " + e.getMessage())
                    .build();
        }
    }

    // -------------------------------------------------------------------------
    // 4. search_in_file
    // -------------------------------------------------------------------------
    @Tool("Searches case-insensitively for a keyword in a file and returns matches with surrounding context")
    public SearchInFileResult searchInFile(
            @P("Path to the file to search in, relative to root directory")
            String filepath,
            @P("Keyword to search for (case-insensitive)")
            String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return buildSearchError(filepath, "", "Keyword must not be empty");
        }

        FileReadResult readResult = readFile(filepath);
        if (readResult.status() == OperationStatus.ERROR || readResult.content() == null) {
            return buildSearchError(filepath, keyword, readResult.errorMessage());
        }

        List<KeywordMatch> matches = new ArrayList<>();
        Pattern pattern = Pattern.compile(Pattern.quote(keyword), Pattern.CASE_INSENSITIVE);
        String[] lines = readResult.content().split("\\R");

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            Matcher matcher = pattern.matcher(line);

            while (matcher.find()) {
                int start = matcher.start();
                int end = matcher.end();

                int snippetStart = Math.max(0, start - CONTEXT_WINDOW);
                int snippetEnd = Math.min(line.length(), end + CONTEXT_WINDOW);
                String snippet = line.substring(snippetStart, snippetEnd).trim();

                matches.add(KeywordMatchBuilder.builder()
                        .lineNumber(i + 1)
                        .contextSnippet(snippet)
                        .startPosition(start)
                        .endPosition(end)
                        .build());
            }
        }

        String resolvedPath = readResult.metadata() != null
                ? readResult.metadata().filePath()
                : filepath;

        return SearchInFileResultBuilder.builder()
                .status(OperationStatus.SUCCESS)
                .filePath(resolvedPath)
                .keyword(keyword)
                .totalMatches(matches.size())
                .matches(List.copyOf(matches))
                .build();
    }

    // -------------------------------------------------------------------------
    // Private Helpers
    // -------------------------------------------------------------------------

    private Path resolveSafePath(String inputPath) {
        if (inputPath == null || inputPath.isBlank()) {
            throw new IllegalArgumentException("Path must not be empty");
        }

        // If input is already absolute, use it directly (after normalization)
        // Otherwise, resolve relative to rootDir
        Path input = Paths.get(inputPath);
        Path resolved;
        if (input.isAbsolute()) {
            resolved = input.normalize();
        } else {
            resolved = rootDir.resolve(input).normalize();
        }

        if (!resolved.startsWith(rootDir)) {
            throw new SecurityException("Access denied: Path escapes sandbox root directory (" + inputPath + ")");
        }
        return resolved;
    }

    private FileMetaData buildMetaData(Path path) throws IOException {
        BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
        String fileName = path.getFileName().toString();

        return FileMetaDataBuilder.builder()
                .fileName(fileName)
                .filePath(rootDir.relativize(path).toString())
                .fileExtension(extractExtension(fileName))
                .fileSizeInBytes(attrs.size())
                .fileCreationDate(attrs.creationTime().toInstant())
                .fileLastModifiedTime(attrs.lastModifiedTime().toInstant())
                .fileLastAccessTime(attrs.lastAccessTime().toInstant())
                .build();
    }

    private FileMetaData buildMetaDataUnchecked(Path path) {
        try {
            return buildMetaData(path);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file metadata for: " + path, e);
        }
    }

    private String extractExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot == -1 || lastDot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(lastDot + 1).toLowerCase(Locale.ROOT);
    }

    private @Nullable String normalizeExtension(@Nullable String extension) {
        if (extension == null || extension.isBlank()) {
            return null;
        }
        String trimmed = extension.trim().toLowerCase(Locale.ROOT);
        return trimmed.startsWith(".") ? trimmed.substring(1) : trimmed;
    }

    private FileReadResult buildReadError(String message) {
        return FileReadResultBuilder.builder()
                .status(OperationStatus.ERROR)
                .wordCount(0)
                .characterCount(0)
                .errorMessage(message)
                .build();
    }

    private SearchInFileResult buildSearchError(String filepath, String keyword, String message) {
        return SearchInFileResultBuilder.builder()
                .status(OperationStatus.ERROR)
                .filePath(filepath != null ? filepath : "")
                .keyword(keyword)
                .totalMatches(0)
                .matches(List.of())
                .errorMessage(message)
                .build();
    }
}
