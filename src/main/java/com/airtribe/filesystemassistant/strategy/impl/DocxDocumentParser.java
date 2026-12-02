package com.airtribe.filesystemassistant.strategy.impl;

import com.airtribe.filesystemassistant.strategy.DocumentParser;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

public class DocxDocumentParser implements DocumentParser {

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("docx");
    }

    @Override
    public String parse(Path file) throws IOException {
        // Implement DOCX parsing logic here, possibly using
        // a library like Apache POI or docx4j

        try (FileInputStream fis =
                     new FileInputStream(file.toFile());
             XWPFDocument document = new XWPFDocument(fis)) {
            XWPFWordExtractor extractor = new XWPFWordExtractor(document);
            return extractor.getText();
        } catch (IOException e) {
            throw new IOException("Failed to parse DOCX file: " + file, e);
        }
    }
}
