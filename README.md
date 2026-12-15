# Parallel Web Crawler: Multithreaded Java Crawler and Profiler

[![CI](https://github.com/vTypes/WebCrawler/actions/workflows/ci.yml/badge.svg)](https://github.com/vTypes/WebCrawler/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)
![Tests](https://img.shields.io/badge/tests-38%20passing-brightgreen)
![License: Udacity](https://img.shields.io/badge/License-Udacity%20educational-lightgrey.svg)

A multithreaded web crawler that follows links from a set of start pages, counts the most
popular words it finds, and profiles its own performance. A slow **sequential crawler** is
replaced by a **parallel crawler** built on Java's `ForkJoinPool`, and a custom
**annotation-driven profiler** measures the difference.

> Project 2 of the **Cognizant Java Full Stack Developer Nanodegree** (Udacity).
> See [Credentials](#credentials).

---

## Table of contents

- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Features](#features)
- [Getting started](#getting-started)
- [Configuration reference](#configuration-reference)
- [Testing](#testing)
- [Project structure](#project-structure)
- [What I built](#what-i-built)
- [Credentials](#credentials)
- [License](#license)

## Architecture

```mermaid
flowchart LR
    config[/"JSON config"/] --> loader[ConfigurationLoader]
    loader --> guice{{Guice module}}
    guice -->|parallelism = 1| seq[SequentialWebCrawler]
    guice -->|parallelism > 1| par[ParallelWebCrawler]
    par --> pool[(ForkJoinPool)]
    pool --> task["CrawlTask<br/>(RecursiveAction)"]
    task -->|parse page| parser[PageParser + jsoup]
    task -->|new links| task
    task --> counts[(ConcurrentHashMap<br/>word counts)]
    counts --> sort[WordCounts.sort<br/>Stream API]
    sort --> out[/"crawl results JSON"/]
    profiler[[Profiler<br/>dynamic proxy]] -. times @Profiled methods .-> par
    profiler --> prof[/"profile data"/]
```

| Component | Responsibility |
|---|---|
| `WebCrawlerMain` | Entry point: loads the config, builds the object graph with Guice, writes results and profile data |
| `ParallelWebCrawler` | Crawls with a `ForkJoinPool`, one recursive `CrawlTask` per page |
| `SequentialWebCrawler` | Single-threaded baseline, chosen when `parallelism` is 1 |
| `PageParser` | Downloads and parses HTML with jsoup, returning word counts and links |
| `WordCounts` | Ranks the top *N* words using only the Stream API |
| `Profiler` | Wraps objects in dynamic proxies and times every `@Profiled` method |

Each `CrawlTask` checks the deadline, the depth limit, the ignored-URL patterns and the
visited set before it fetches a page. It then merges that page's word counts into a shared
`ConcurrentHashMap` and forks a sub-task for every link it found. When the pool finishes,
the top words are written as JSON to a file or to standard output.

## Tech stack

- **Language:** Java 17
- **Concurrency:** `ForkJoinPool`, `RecursiveAction`, `ConcurrentHashMap`
- **Libraries:** Google Guice (dependency injection), Jackson (JSON), jsoup (HTML parsing)
- **Reflection:** `java.lang.reflect.Proxy`, custom `@Profiled` annotation
- **Testing:** JUnit 5, Google Truth
- **Build and CI:** Maven, GitHub Actions

## Features

- Parallel crawling with a recursive `ForkJoinPool` task per page
- Thread-safe shared state, so no page is crawled twice
- Deadline and depth limits checked before every fetch, so a crawl always finishes on time
- Word ranking by count, then word length, then alphabetically, using only streams and lambdas
- Regex filters for URLs to skip and words to ignore
- A reusable method profiler built on dynamic proxies
- The sequential or parallel crawler is picked from the config with Guice

## Getting started

### Prerequisites

- JDK 17 or newer
- Maven 3.6+

### Build and test

```bash
git clone https://github.com/vTypes/WebCrawler.git
cd WebCrawler
mvn clean verify          # compiles, runs all 38 tests and builds the JAR
```

### Run the crawler

```bash
java -jar target/udacity-webcrawler-1.0.jar src/main/config/sample_config.json
```

`mvn package` builds a single runnable JAR with all dependencies included. The result is a
JSON object with the top words and the number of pages visited:

```json
{"wordCounts":{"<word>":<count>, ...},"urlsVisited":<pages>}
```

## Configuration reference

The crawler is driven entirely by a JSON file:

```json
{
  "startPages": ["https://www.udacity.com/"],
  "ignoredUrls": ["https://blog.udacity.com/.*"],
  "ignoredWords": ["^.{1,3}$"],
  "parallelism": 4,
  "maxDepth": 2,
  "timeoutSeconds": 5,
  "popularWordCount": 5,
  "profileOutputPath": "profileData.txt"
}
```

| Field | Meaning |
|---|---|
| `startPages` | URLs the crawl starts from |
| `ignoredUrls` | Regex patterns for links that should never be followed |
| `ignoredWords` | Regex patterns for words left out of the counts (the example skips words of 3 letters or fewer) |
| `parallelism` | Number of worker threads. `1` selects the sequential crawler |
| `implementationOverride` | Optional fully qualified class name to force a specific crawler |
| `maxDepth` | How many links deep to follow from a start page |
| `timeoutSeconds` | Hard deadline for the whole crawl |
| `popularWordCount` | How many top words to return |
| `resultPath` | Optional file for the JSON result. Printed to standard output if empty |
| `profileOutputPath` | Optional file for profiler output. Printed to standard output if empty |

## Testing

```bash
mvn clean verify
```

| Area | Tests |
|---|---|
| Crawlers (`WebCrawlerTest`, `SequentialWebCrawlerTest`, `ParallelWebCrawlerTest`) | 24 tests run both crawlers against local HTML fixtures, including dead ends and infinite link loops |
| Profiler (`ProfilerImplTest`) | 7 tests for proxy behaviour, timing and report output |
| JSON (`ConfigurationLoaderTest`, `CrawlResultWriterTest`) | 3 tests for reading configs and writing results |
| Parsing and ranking (`PageParserImplTest`, `WordCountsTest`) | 4 tests for HTML parsing and word ordering |

Every push and pull request runs the same command on JDK 17 in [GitHub Actions](.github/workflows/ci.yml).

## Project structure

```
WebCrawler/
├── pom.xml                          # Maven build; packages a runnable JAR with dependencies
└── src/
    ├── main/
    │   ├── config/                  # sample crawler configurations
    │   └── java/com/udacity/webcrawler/
    │       ├── ParallelWebCrawler.java   # ForkJoinPool implementation
    │       ├── SequentialWebCrawler.java
    │       ├── WordCounts.java      # Stream API ranking
    │       ├── json/                # config loading and result writing (Jackson)
    │       ├── main/                # WebCrawlerMain entry point
    │       ├── parser/              # HTML parsing with jsoup
    │       └── profiler/            # @Profiled annotation, dynamic proxy, reporting
    └── test/
        ├── data/                    # HTML fixtures
        └── java/                    # JUnit 5 + Truth tests
```

## What I built

Udacity provided the sequential crawler, the HTML parser interfaces and the test suite. My work:

- Wrote `ParallelWebCrawler`, a `ForkJoinPool` crawler with recursive tasks and thread-safe shared state
- Rewrote `WordCounts.sort` using only streams, lambdas and method references
- Implemented `ConfigurationLoader` and `CrawlResultWriter` with Jackson
- Built the profiler: `ProfilerImpl` creates dynamic proxies and `ProfilingMethodInterceptor`
  times every `@Profiled` method call
- Finished `WebCrawlerMain` to write results and profile data to files or standard output

## Credentials

Built as part of the **Cognizant Java Full Stack Developer Nanodegree** from Udacity,
completed October 2024.
[Verify the certificate](https://www.udacity.com/certificate/e/cf77540a-69f0-11ef-aded-970daf20341a).

Related projects from the same program:

- [HotelResApp](https://github.com/vTypes/HotelResApp): core Java, OOP and collections
- [VehiclesAPI](https://github.com/vTypes/VehiclesAPI): Spring Boot microservices with Eureka

## License

The starter code is Udacity educational content, used under the terms in [LICENSE.md](LICENSE.md).
