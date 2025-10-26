# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Java 25 concurrency demonstration project comparing three different approaches for managing concurrent API calls with bounded parallelism:
1. Virtual threads with Semaphore
2. Fixed thread pool (classic approach)
3. Structured concurrency with StructuredTaskScope (Java 21+)

The demo simulates fetching ticket details from a slow remote service and benchmarks each strategy.

## Build & Test Commands

**Compile and run:**
```bash
mvn compile exec:java -Dexec.mainClass="com.example.concurrent.App"
```

**Run tests:**
```bash
mvn test
```

**Run single test:**
```bash
mvn test -Dtest=TicketServiceTest
```

**Clean build:**
```bash
mvn clean install
```

## Important Build Configuration

- Java 25 with preview features enabled (`--enable-preview`)
- Maven compiler configured for Java 25 in pom.xml:39
- Structured concurrency requires preview features in Java 21-24, stable in Java 25+

## Architecture

### Core Flow
`App.java` → `TicketService` → `TicketGateway` → `TicketMapper`

### Key Components

**TicketService** (src/main/java/com/example/concurrent/service/TicketService.java)
- Contains three implementations for comparison:
  - `buildWithSemaphore()`: Virtual threads + Semaphore to throttle concurrency
  - `buildWithFixedPool()`: Classic fixed-size thread pool (pool size bounds concurrency naturally)
  - `buildWithStructuredScope()`: Modern structured concurrency with fail-fast behavior
- All methods take `List<Integer> ids` and `int maxConcurrent` parameter
- Semaphore-based approaches use the semaphore as a concurrency limiter to control how many tasks can execute simultaneously

**TicketGateway** (src/main/java/com/example/concurrent/infra/TicketGateway.java)
- Simulates remote service with configurable latency (uses Thread.sleep)
- Returns `Optional<TicketDetails>` to handle interruption gracefully

**Model classes** (src/main/java/com/example/concurrent/model/)
- Simple records: `TicketDetails` (raw data) and `TicketSummary` (transformed output)
- `TicketMapper` transforms Details → Summary

### Testing Strategy

The test in `TicketServiceTest.java` verifies:
1. All three strategies return the correct number of results
2. Performance is within expected bounds: `ceil(n/concurrency) * latency + slack`
3. Each strategy completes in comparable time (within 1000ms slack for JVM/CI variance)

## When Modifying Concurrency Code

- The semaphore acts as a **limiter** for the number of concurrent operations, not as a lock for protecting shared state
- `buildWithStructuredScope()` uses `ShutdownOnFailure` which fails fast if any subtask throws
- Virtual threads are cheap: the executor creates one virtual thread per task, but the semaphore prevents overwhelming the downstream service
- Fixed pool naturally bounds concurrency via pool size (no explicit semaphore needed)
