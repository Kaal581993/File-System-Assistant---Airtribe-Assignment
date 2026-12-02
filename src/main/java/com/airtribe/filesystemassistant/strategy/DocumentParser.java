package com.airtribe.filesystemassistant.strategy;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

public interface DocumentParser {
  Set<String> supportedExtensions();

  String parse(Path file) throws IOException;
}
