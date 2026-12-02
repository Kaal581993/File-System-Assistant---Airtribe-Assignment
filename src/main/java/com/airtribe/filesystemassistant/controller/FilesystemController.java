package com.airtribe.filesystemassistant.controller;

import com.airtribe.filesystemassistant.domain_records.FileMetaData;
import com.airtribe.filesystemassistant.domain_records.FileReadResult;
import com.airtribe.filesystemassistant.domain_records.FileWriteResult;
import com.airtribe.filesystemassistant.domain_records.SearchInFileResult;
import com.airtribe.filesystemassistant.facade.FileSystemService;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.inject.Inject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller("/api/filesystem")
public class FilesystemController {

    @Inject
    private FileSystemService fileSystemService;

    @Get("/root")
    public HttpResponse<?> getRootInfo() {
        return HttpResponse.ok(Map.of("rootDir", fileSystemService.getRootDir().toString()));
    }

    @Get("/read")
    public HttpResponse<?> readFile(@QueryValue("filepath") String filepath) {
        try {
            if (filepath == null || filepath.isBlank()) {
                return HttpResponse.status(HttpStatus.BAD_REQUEST).body(createErrorResponse("filepath", "File path is required"));
            }
            FileReadResult result = fileSystemService.readFile(filepath);
            return HttpResponse.ok(result);
        } catch (SecurityException e) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(createErrorResponse("security", e.getMessage()));
        } catch (Exception e) {
            return HttpResponse.status(HttpStatus.INTERNAL_SERVER_ERROR).body(createErrorResponse("server", "Internal server error: " + e.getMessage()));
        }
    }

    @Get("/list")
    public HttpResponse<?> listFiles(
            @QueryValue(value = "directory", defaultValue = ".") String directory,
            @QueryValue("extension") @Nullable String extension
    ) {
        try {
            String targetDir = (directory == null || directory.isBlank()) ? "." : directory;
            String normalizedExt = (extension == null || extension.isBlank()) ? null : extension.trim();
            List<FileMetaData> result = fileSystemService.listFiles(targetDir, normalizedExt);
            return HttpResponse.ok(result);
        } catch (SecurityException e) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(createErrorResponse("security", e.getMessage()));
        } catch (Exception e) {
            return HttpResponse.status(HttpStatus.INTERNAL_SERVER_ERROR).body(createErrorResponse("server", "Internal server error: " + e.getMessage()));
        }
    }

    @Get("/directories")
    public HttpResponse<?> listDirectories(@QueryValue(value = "directory", defaultValue = ".") String directory) {
        try {
            List<String> result = fileSystemService.listDirectories(directory);
            return HttpResponse.ok(result);
        } catch (SecurityException e) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(createErrorResponse("security", e.getMessage()));
        } catch (Exception e) {
            return HttpResponse.status(HttpStatus.INTERNAL_SERVER_ERROR).body(createErrorResponse("server", "Internal server error: " + e.getMessage()));
        }
    }

    @Post("/write")
    public HttpResponse<?> writeFile(@Body WriteFileRequest request) {
        try {
            if (request.getFilepath() == null || request.getFilepath().isBlank()) {
                return HttpResponse.status(HttpStatus.BAD_REQUEST).body(createErrorResponse("filepath", "File path is required"));
            }
            if (request.getContent() == null) {
                return HttpResponse.status(HttpStatus.BAD_REQUEST).body(createErrorResponse("content", "Content is required"));
            }
            FileWriteResult result = fileSystemService.writeFile(request.getFilepath(), request.getContent());
            return HttpResponse.ok(result);
        } catch (SecurityException e) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(createErrorResponse("security", e.getMessage()));
        } catch (Exception e) {
            return HttpResponse.status(HttpStatus.INTERNAL_SERVER_ERROR).body(createErrorResponse("server", "Internal server error: " + e.getMessage()));
        }
    }

    @Get("/search")
    public HttpResponse<?> searchInFile(
            @QueryValue("filepath") String filepath,
            @QueryValue("keyword") String keyword
    ) {
        try {
            if (filepath == null || filepath.isBlank()) {
                return HttpResponse.status(HttpStatus.BAD_REQUEST).body(createErrorResponse("filepath", "File path is required"));
            }
            if (keyword == null || keyword.isBlank()) {
                return HttpResponse.status(HttpStatus.BAD_REQUEST).body(createErrorResponse("keyword", "Keyword is required"));
            }
            SearchInFileResult result = fileSystemService.searchInFile(filepath, keyword);
            return HttpResponse.ok(result);
        } catch (SecurityException e) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(createErrorResponse("security", e.getMessage()));
        } catch (Exception e) {
            return HttpResponse.status(HttpStatus.INTERNAL_SERVER_ERROR).body(createErrorResponse("server", "Internal server error: " + e.getMessage()));
        }
    }

    private Map<String, String> createErrorResponse(String field, String message) {
        Map<String, String> error = new HashMap<>();
        error.put("field", field);
        error.put("message", message);
        return error;
    }

    @Serdeable
    public static class WriteFileRequest {
        private String filepath;
        private String content;

        public String getFilepath() {
            return filepath;
        }

        public void setFilepath(String filepath) {
            this.filepath = filepath;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}
