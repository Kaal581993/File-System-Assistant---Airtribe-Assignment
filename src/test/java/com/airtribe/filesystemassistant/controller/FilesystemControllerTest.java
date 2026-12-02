package com.airtribe.filesystemassistant.controller;

import com.airtribe.filesystemassistant.domain_records.FileMetaData;
import com.airtribe.filesystemassistant.facade.FileSystemService;
import com.airtribe.filesystemassistant.factory.DocumentParserFactory;
import com.airtribe.filesystemassistant.strategy.impl.TxtDocumentParser;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FilesystemControllerTest {

    @TempDir
    Path tempDir;

    private FilesystemController controller;

    @BeforeEach
    void setUp() throws Exception {
        Files.writeString(tempDir.resolve("a.txt"), "hello");
        Files.writeString(tempDir.resolve("b.pdf"), "pdf");
        Files.createDirectories(tempDir.resolve("resumes"));
        Files.createDirectories(tempDir.resolve(".hidden"));

        DocumentParserFactory factory = new DocumentParserFactory(List.of(new TxtDocumentParser()));
        FileSystemService service = new FileSystemService(factory, tempDir.toString());

        controller = new FilesystemController();
        Field field = FilesystemController.class.getDeclaredField("fileSystemService");
        field.setAccessible(true);
        field.set(controller, service);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listFiles_withoutExtension_returnsAllFiles() {
        HttpResponse<?> response = controller.listFiles(".", null);

        assertEquals(HttpStatus.OK, response.getStatus());
        List<FileMetaData> files = (List<FileMetaData>) response.body();
        assertNotNull(files);
        assertEquals(2, files.size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void listDirectories_excludesHiddenDirs() {
        HttpResponse<?> response = controller.listDirectories(".");

        assertEquals(HttpStatus.OK, response.getStatus());
        List<String> dirs = (List<String>) response.body();
        assertNotNull(dirs);
        assertEquals(List.of("resumes"), dirs);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getRootInfo_returnsConfiguredRoot() {
        HttpResponse<?> response = controller.getRootInfo();

        assertEquals(HttpStatus.OK, response.getStatus());
        Map<String, String> body = (Map<String, String>) response.body();
        assertNotNull(body);
        assertEquals(tempDir.toAbsolutePath().normalize().toString(), body.get("rootDir"));
    }
}
