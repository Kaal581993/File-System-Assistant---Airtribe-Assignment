package com.airtribe.filesystemassistant.strategy.impl;

import com.airtribe.filesystemassistant.strategy.DocumentParser;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

public class PdfDocumentParser implements DocumentParser{

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("pdf");
    }

    @Override
    public String parse(Path file) throws IOException {
        // Implement PDF parsing logic here, possibly using
        // a library like Apache PDFBox or iText


        try(PDDocument document = Loader.loadPDF(
                file.toFile())) {
            // Extract text from the PDF document
            String text = new org.apache.pdfbox.text.PDFTextStripper().getText(document);
            return text;
        } catch (IOException e) {
            throw new IOException("Failed to parse PDF file: " + file, e);
        }
    }
}
