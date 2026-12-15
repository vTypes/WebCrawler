package com.udacity.webcrawler.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Utility class to write a {@link CrawlResult} to file.
 */
public final class CrawlResultWriter {
  private final CrawlResult result;

  /**
   * Creates a new {@link CrawlResultWriter} that will write the given {@link CrawlResult}.
   */
  public CrawlResultWriter(CrawlResult result) {
    this.result = Objects.requireNonNull(result);
  }

  /**
   * Formats the {@link CrawlResult} as JSON and writes it to the given {@link Path}.
   *
   * <p>If a file already exists at the path, the existing file should not be deleted; new data
   * should be appended to it.
   *
   * @param path the file path where the crawl result data should be written.
   */
  public void write(Path path) throws IOException {
    Objects.requireNonNull(path);
    try (Writer writer = Files.newBufferedWriter(path)) {
      write(writer);
      writer.flush(); // Flush to ensure everything is written before the writer is closed.
    }
  }

  /**
   * Formats the {@link CrawlResult} as JSON and writes it to the given {@link Writer}.
   *
   * @param writer the destination where the crawl result data should be written.
   */
  public void write(Writer writer) {
    Objects.requireNonNull(writer);

    try {
      ObjectMapper objectMapper = new ObjectMapper();

      // Disable auto-closing the writer to avoid double-closing issues
      objectMapper.disable(com.fasterxml.jackson.core.JsonGenerator.Feature.AUTO_CLOSE_TARGET);

      // Serialize the CrawlResult object to JSON and write to the writer
      objectMapper.writeValue(writer, result);

      writer.flush();  // Flush to ensure everything is properly written to the stream
    } catch (IOException e) {
      throw new RuntimeException("Failed to write the crawl result to JSON", e);
    }
  }
}
