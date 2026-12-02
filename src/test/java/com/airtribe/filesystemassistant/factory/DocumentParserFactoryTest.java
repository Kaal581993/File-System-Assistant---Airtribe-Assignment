package com.airtribe.filesystemassistant.factory;

import com.airtribe.filesystemassistant.strategy.DocumentParser;
import com.airtribe.filesystemassistant.strategy.impl.DocxDocumentParser;
import com.airtribe.filesystemassistant.strategy.impl.MarkDownFileParser;
import com.airtribe.filesystemassistant.strategy.impl.PdfDocumentParser;
import com.airtribe.filesystemassistant.strategy.impl.TxtDocumentParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DocumentParserFactoryTest {

    private DocumentParserFactory factory;

    @BeforeEach
    void setUp() {
        List<DocumentParser> parsers = List.of(
                new TxtDocumentParser(),
                new PdfDocumentParser(),
                new DocxDocumentParser(),
                new MarkDownFileParser()
        );
        factory = new DocumentParserFactory(parsers);
    }

    @Test
    void getParser_txt_returnsTxtParser() {
        // Act
        Optional<DocumentParser> parser = factory.getParser("txt");

        // Assert
        assertTrue(parser.isPresent());
        assertTrue(parser.get() instanceof TxtDocumentParser);
    }

    @Test
    void getParser_pdf_returnsPdfParser() {
        // Act
        Optional<DocumentParser> parser = factory.getParser("pdf");

        // Assert
        assertTrue(parser.isPresent());
        assertTrue(parser.get() instanceof PdfDocumentParser);
    }

    @Test
    void getParser_docx_returnsDocxParser() {
        // Act
        Optional<DocumentParser> parser = factory.getParser("docx");

        // Assert
        assertTrue(parser.isPresent());
        assertTrue(parser.get() instanceof DocxDocumentParser);
    }

    @Test
    void getParser_md_returnsMarkdownParser() {
        // Act
        Optional<DocumentParser> parser = factory.getParser("md");

        // Assert
        assertTrue(parser.isPresent());
        assertTrue(parser.get() instanceof MarkDownFileParser);
    }

    @Test
    void getParser_caseInsensitive() {
        // Act & Assert - uppercase
        Optional<DocumentParser> parser1 = factory.getParser("TXT");
        assertTrue(parser1.isPresent());
        assertTrue(parser1.get() instanceof TxtDocumentParser);

        // Act & Assert - mixed case
        Optional<DocumentParser> parser2 = factory.getParser("Md");
        assertTrue(parser2.isPresent());
        assertTrue(parser2.get() instanceof MarkDownFileParser);
    }

    @Test
    void getParser_withDot_stripsDot() {
        // Act
        Optional<DocumentParser> parser = factory.getParser(".txt");

        // Assert
        assertTrue(parser.isPresent());
        assertTrue(parser.get() instanceof TxtDocumentParser);
    }

    @Test
    void getParser_unsupported_returnsEmpty() {
        // Act
        Optional<DocumentParser> parser = factory.getParser("xyz");

        // Assert
        assertFalse(parser.isPresent());
    }

    @Test
    void getParser_null_returnsEmpty() {
        // Act
        Optional<DocumentParser> parser = factory.getParser(null);

        // Assert
        assertFalse(parser.isPresent());
    }

    @Test
    void getParser_blank_returnsEmpty() {
        // Act
        Optional<DocumentParser> parser = factory.getParser("   ");

        // Assert
        assertFalse(parser.isPresent());
    }

    @Test
    void getSupportedExtensions_returnsAll() {
        // Act
        Set<String> extensions = factory.getSupportedExtensions();

        // Assert
        assertNotNull(extensions);
        assertTrue(extensions.contains("txt"));
        assertTrue(extensions.contains("pdf"));
        assertTrue(extensions.contains("docx"));
        assertTrue(extensions.contains("md"));
        assertTrue(extensions.contains("markdown"));
    }
}
