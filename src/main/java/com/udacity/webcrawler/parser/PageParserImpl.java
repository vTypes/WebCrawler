package com.udacity.webcrawler.parser;

import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
import org.jsoup.select.Evaluator;
import org.jsoup.select.NodeVisitor;

import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.regex.Pattern;

final class PageParserImpl implements PageParser {
  private static final Pattern WHITESPACE = Pattern.compile("\\s+");
  private static final Pattern NON_WORD_CHARACTERS = Pattern.compile("\\W");

  private final String uri;
  private final Duration timeout;
  private final List<Pattern> ignoredWords;

  PageParserImpl(String uri, Duration timeout, List<Pattern> ignoredWords) {
    this.uri = Objects.requireNonNull(uri);
    this.timeout = Objects.requireNonNull(timeout);
    this.ignoredWords = Objects.requireNonNull(ignoredWords);
  }

  @Override
  public Result parse() {
    URI parsedUri;
    try {
      parsedUri = new URI(uri);
    } catch (URISyntaxException e) {
      return new Result.Builder().build();  // Handle invalid URI
    }

    Document document;
    try {
      document = parseDocument(parsedUri);
    } catch (IOException e) {
      return new Result.Builder().build();  // Handle parsing failure
    }

    Result.Builder builder = new Result.Builder();
    document.traverse(new NodeVisitor() {
      @Override
      public void head(Node node, int depth) {
        if (node instanceof TextNode) {
          String text = ((TextNode) node).text().strip();
          Arrays.stream(WHITESPACE.split(text))
                  .filter(s -> !s.isBlank())
                  .filter(s -> ignoredWords.stream().noneMatch(p -> p.matcher(s).matches()))
                  .map(s -> NON_WORD_CHARACTERS.matcher(s).replaceAll(""))
                  .map(String::toLowerCase)
                  .forEach(builder::addWord);
        } else if (node instanceof Element && ((Element) node).is(new Evaluator.Tag("a")) && ((Element) node).hasAttr("href")) {
          builder.addLink(resolveLink(parsedUri, (Element) node));
        }
      }

      @Override
      public void tail(Node node, int depth) {}
    });
    return builder.build();
  }

  private Document parseDocument(URI uri) throws IOException {
    if (!isLocalFile(uri)) {
      return Jsoup.parse(uri.toURL(), (int) timeout.toMillis());  // Remote file parsing
    }
    try (InputStream in = Files.newInputStream(Path.of(uri))) {
      return Jsoup.parse(in, StandardCharsets.UTF_8.name(), "");  // Local file parsing
    }
  }

  private String resolveLink(URI baseUri, Element element) {
    if (isLocalFile(baseUri)) {
      return Path.of(baseUri).getParent().resolve(element.attr("href")).toUri().toString();
    } else {
      return element.attr("abs:href");
    }
  }

  private static boolean isLocalFile(URI uri) {
    return "file".equals(uri.getScheme());
  }
}