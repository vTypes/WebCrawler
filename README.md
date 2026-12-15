# Parallel Web Crawler

[![CI](https://github.com/vTypes/WebCrawler/actions/workflows/ci.yml/badge.svg)](https://github.com/vTypes/WebCrawler/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)
![Tests](https://img.shields.io/badge/tests-38%20passing-brightgreen)

A multithreaded web crawler that follows links from a set of start pages, counts the most
popular words it finds, and profiles its own performance. It turns a slow single‑threaded
crawler into a parallel one built on Java's `ForkJoinPool`, and measures the difference with
a custom, annotation‑driven method profiler.

> Project 2 of the **Cognizant Java Full Stack Developer Nanodegree** (Udacity).
> See [Credentials](#credentials).

---

## Table of contents

- [Highlights](#highlights)
- [Tech stack](#tech-stack)
- [How it works](#how-it-works)
- [Getting started](#getting-started)
- [Configuration](#configuration)
- [Testing](#testing)
- [Project structure](#project-structure)
- [What I built](#what-i-built)
- [Credentials](#credentials)
- [License](#license)

## Highlights

- **Parallel crawling** with `ForkJoinPool` and a recursive `RecursiveAction` task per page
- **Thread-safe state** with `ConcurrentHashMap` word counts and a concurrent visited-URL set, so no page is crawled twice
- **Deadline and depth limits** checked before every fetch, so a crawl always finishes on time
- **Functional word ranking** using only the Stream API: by count, then word length, then alphabetically
- **Custom profiler** built with Java reflection and dynamic proxies that times any method annotated with `@Profiled`
- **Dependency injection** with Google Guice, choosing the sequential or parallel crawler from the config
- **JSON I/O** with Jackson for reading configuration and writing results

## Tech stack

Java 17 · Maven · Google Guice · Jackson · jsoup · JUnit 5 · Google Truth · GitHub Actions

## How it works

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

1. `WebCrawlerMain` loads the JSON configuration and builds the object graph with Guice.
2. The crawler starts one `CrawlTask` per start page. Each task checks the deadline, depth,
   ignored‑URL patterns and the visited set, parses the page, merges its word counts, then
   forks a sub‑task for every link it found.
3. When the pool finishes, `WordCounts.sort` keeps the top *N* words and the result is written
   as JSON to a file or to standard output.
4. The profiler wraps the crawler in a dynamic proxy and records how long each `@Profiled`
   method took, per thread, then appends a report to the profile output file.

## Getting started

### Prerequisites

- JDK 17 or newer
- Maven 3.6+

### Build and run

```bash
git clone https://github.com/vTypes/WebCrawler.git
cd WebCrawler
mvn clean package
java -jar target/udacity-webcrawler-1.0.jar src/main/config/sample_config.json
```

`mvn package` builds a single runnable JAR with all dependencies included.

The result is a JSON object with the top words and the number of pages visited:

```json
{"wordCounts":{"<word>":<count>, ...},"urlsVisited":<pages>}
```

## Configuration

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
mvn test
```

38 tests cover both crawler implementations against local HTML fixtures in
[`src/test/data`](src/test/data), including dead ends and infinite link loops, plus the
configuration loader, result writer, page parser, word ranking and profiler. The same suite
runs on every push and pull request in [GitHub Actions](.github/workflows/ci.yml).

## Project structure

```
src/
├── main/
│   ├── config/                      # sample crawler configurations
│   └── java/com/udacity/webcrawler/
│       ├── ParallelWebCrawler.java  # ForkJoinPool implementation
│       ├── SequentialWebCrawler.java
│       ├── WordCounts.java          # Stream API ranking
│       ├── json/                    # config loading and result writing (Jackson)
│       ├── main/                    # WebCrawlerMain entry point
│       ├── parser/                  # HTML parsing with jsoup
│       └── profiler/                # @Profiled annotation, dynamic proxy, reporting
└── test/
    ├── data/                        # HTML fixtures
    └── java/                        # JUnit 5 + Truth tests
```

## What I built

Udacity provided the sequential crawler, the HTML parser interfaces and the test suite. My work:

- Wrote `ParallelWebCrawler`, a `ForkJoinPool` crawler with recursive tasks and thread‑safe shared state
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
