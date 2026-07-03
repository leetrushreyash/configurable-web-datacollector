# Configurable Web Data Extraction Platform

![Java](https://img.shields.io/badge/java-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-316192?style=for-the-badge&logo=postgresql&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)

This project is a resilient, configuration-driven web data extraction platform built with Java 21 and Spring Boot. It dynamically schedules, fetches, parses, and persists structured data from target websites based on YAML configurations. By externalizing extraction rules, the system eliminates the need for code recompilation when target DOM structures change, solving the maintenance bottleneck typically associated with hardcoded web scraping solutions.

---

## Problem Statement

Traditional web scrapers tightly couple fetching logic with DOM parsing rules. When a target website updates its HTML structure, the extraction logic breaks, requiring engineers to modify code, run tests, and deploy new binaries. Additionally, managing concurrent scraping jobs, handling network flakiness, and preventing duplicate data ingestion present significant backend challenges. 

This system was built to decouple configuration from execution. By defining target URLs, CSS selectors, and cron schedules in a centralized YAML configuration, operations can be updated dynamically. The architecture natively handles retries, deduplication, and scheduled orchestration, providing a maintainable infrastructure for data pipelines.

---

## Key Features

**YAML-Driven Extraction Rules**
*Why it exists:* To prevent codebase changes every time a target website alters its UI.
*How it works:* The `ConfigDrivenExtractionRule` dynamically applies CSS selectors defined in `application.yml` to the parsed DOM tree, extracting nested fields generically.

**Cron-Based Job Orchestration**
*Why it exists:* To ensure continuous and timely data ingestion across multiple disparate sources.
*How it works:* The `ScraperOrchestrator` implements `SchedulingConfigurer` to dynamically register cron tasks based on the application configuration.

**Resilient Network Layer with Retries**
*Why it exists:* To handle transient network failures, timeouts, and rate limits gracefully.
*How it works:* The `RetryHandler` wraps the `HttpFetcher`, implementing exponential backoff (or fixed delays) to retry failed requests before throwing a `MaxRetriesExceededException`.

**Content Hashing Deduplication**
*Why it exists:* To prevent the database from filling up with duplicate records if a target site hasn't updated its content between crawls.
*How it works:* Extracted fields are normalized, hashed, and checked against the database via the `StorageService`. If the hash exists, the record is skipped.

---

## High-Level Architecture

```mermaid
flowchart TD
    subgraph Spring Context
        Configuration[YAML Config] --> Orchestrator
        Orchestrator[Scraper Orchestrator] --> Scheduler[Spring Task Scheduler]
        Scheduler -. Triggers .-> Job[Scraping Job]
        
        Job --> Fetcher[HTTP Fetcher + RetryHandler]
        Fetcher --> Parser[Jsoup HTML Parser]
        Parser --> Extraction[Config-Driven Extraction]
        Extraction --> Normalizer[Data Normalizer]
        Normalizer --> Deduplication[Hash Checker]
        
        Deduplication -->|New Data| Storage[Storage Service]
    end
    
    subgraph External
        Fetcher -. HTTP GET .-> Target[Target Website]
        Storage --> DB[(PostgreSQL)]
        Client([API Client]) -. HTTP GET .-> REST[Result Controller]
        REST --> DB
    end
```

### Component Responsibilities
* **Scraper Orchestrator**: Reads configurations and registers scheduled tasks.
* **HTTP Fetcher**: Executes HTTP requests with configurable timeouts and retries.
* **HTML Parser**: Converts raw HTML strings into traversable document objects (Jsoup).
* **Extraction**: Applies configured base and field CSS selectors to extract target text.
* **Data Normalizer**: Cleans and trims extracted strings.
* **Storage Service**: Manages persistence and uniqueness checks.
* **Result Controller**: Exposes a REST interface for downstream data consumption.

---

## Project Structure

```text
src/main/java/com/project/web_scraper/
├── config/         # Property mappings (ScraperProperties)
├── controller/     # REST endpoints (ResultController)
├── core/           # Core interfaces (HttpFetcher, HtmlParser, StorageService)
├── entity/         # JPA Entities
├── exception/      # Custom runtime exceptions
├── impl/           # Concrete implementations (JsoupHtmlParser, RetryHandler, etc.)
├── model/          # DTOs and internal domain records
├── repository/     # Spring Data JPA repositories
└── scheduler/      # Job scheduling and orchestration
```

* **core package**: Defines the domain interfaces, allowing implementations to be swapped without affecting orchestrator logic.
* **impl package**: Contains specific technology implementations (e.g., Jsoup for parsing, JPA for storage).
* **model & entity**: Separates the internal data structures from database persistence models.

---

## Design Decisions

**Engineering Decisions**

* **Why Spring Boot?** Provides robust dependency injection, configuration binding (`@ConfigurationProperties`), and built-in scheduling capabilities.
* **Why PostgreSQL?** A reliable, ACID-compliant relational database. It is well-suited for structured data storage and indexing on constraints like scraper names and content hashes.
* **Why YAML?** Offers a clean, hierarchical format for defining complex lists of scraper jobs, URLs, and nested field selectors, which is much more readable than properties files.
* **Why Strategy Pattern?** Used for `StorageService`, `HtmlParser`, and `HttpFetcher` (defined in the `core` package). This allows swapping implementations (e.g., swapping `InMemoryStorageService` with `JpaStorageService`) without changing the `ScraperOrchestrator`.
* **Why SHA-256?** *(Note: The current implementation utilizes `hashCode()`, but SHA-256 is the intended design).* Cryptographic hashing provides a uniform string length and an infinitesimally low collision rate for robust data deduplication compared to native Java hash codes.
* **Why Scheduler?** Spring's `SchedulingConfigurer` allows dynamic task registration at runtime, which is necessary since jobs are defined in external configurations rather than hardcoded `@Scheduled` methods.
* **Why REST?** Provides a stateless, standardized interface for downstream microservices or frontend dashboards to consume the extracted data.
* **Why JPA?** Abstracts away boilerplate SQL, providing rapid entity mapping and simple repository interfaces (`findByName`) while remaining database agnostic.
* **Why ExecutorService?** Underlying the Spring task scheduler, a thread pool allows multiple scraper jobs to execute concurrently without blocking the main application thread.

---

## Technology Stack

| Technology | Purpose | Reason for choosing |
| :--- | :--- | :--- |
| **Java 21** | Core Language | Virtual threads, records, and modern language features. |
| **Spring Boot 3.x** | Application Framework | Rapid setup, dependency injection, and configuration management. |
| **PostgreSQL** | Relational Database | Data integrity, reliability, and robust querying. |
| **Spring Data JPA** | ORM / Persistence | Reduces database boilerplate and simplifies CRUD operations. |
| **Jsoup** | HTML Parsing | Industry standard for reliable DOM traversal and CSS selector matching in Java. |
| **Lombok** | Code Generation | Reduces boilerplate for constructors, getters, and setters. |

---

## Workflow

```mermaid
sequenceDiagram
    participant S as Scheduler
    participant O as Orchestrator
    participant N as Network (HttpFetcher)
    participant P as Parser
    participant E as Extraction
    participant DB as PostgreSQL

    S->>O: Trigger Job (Cron)
    O->>N: fetch(url, timeout)
    N-->>O: HTML Body (200 OK)
    O->>P: parse(HTML)
    P-->>O: ParsedDocument
    O->>E: extract(document, selectors)
    E-->>O: List<ExtractedField>
    
    loop Every Record
        O->>O: Normalize Data
        O->>O: Generate Hash
        O->>DB: exists(hash)?
        alt is New
            O->>DB: save(record)
        else is Duplicate
            O->>O: skip
        end
    end
```

---

## API Reference

### Get All Results
**Method:** `GET`
**Endpoint:** `/api/results`
**Description:** Retrieves all extracted data records across all scraper jobs.

**Example Request:**
```bash
curl -X GET http://localhost:8080/api/results
```
**Example Response:**
```json
[
  {
    "id": 1,
    "url": "https://quotes.toscrape.com/",
    "scraperName": "quote-scraper",
    "extractedData": {
      "quote": "“The world as we have created it...”",
      "author": "Albert Einstein"
    },
    "contentHash": "-19827391",
    "fetchedAt": "2026-07-03T10:00:00"
  }
]
```

### Get Results by Scraper Name
**Method:** `GET`
**Endpoint:** `/api/results/{scraperName}`
**Description:** Retrieves extracted data specific to a named configuration job.

**Example Request:**
```bash
curl -X GET http://localhost:8080/api/results/hacker-news-scraper
```

---

## Configuration

The system is highly configurable via `application.yml`. 

```yaml
scraper:
  userAgent: "Mozilla/5.0..."
  jobs:
    - name: "books-scraper"
      url: "https://books.toscrape.com"
      schedule: "*/30 * * * * *" # Cron expression
      timeoutSeconds: 10
      crawlDelayMs: 1000 # Delay to respect server rate limits
      baseSelector: "article.product_pod"
      fields:
        - name: "title"
          selector: "h3 > a"
        - name: "price"
          selector: ".price_color"
retry:
  maxRetries: 3
  initialDelayMs: 1000
```

* `jobs`: A list of targets to scrape.
* `schedule`: A Spring cron expression defining the frequency.
* `crawlDelayMs`: A thread sleep duration before execution to prevent aggressive scraping.
* `baseSelector`: The CSS selector denoting the root element for a single record.
* `fields`: Nested selectors scoped within the `baseSelector` to extract specific text nodes.
* `retry`: Configuration for the `RetryHandler` backoff logic.

---

## Running Locally

### Prerequisites
* Java 21+
* Maven
* PostgreSQL 14+

### Database Setup
Ensure PostgreSQL is running and execute:
```sql
CREATE DATABASE webscraper;
```
Configure credentials in `application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/webscraper
    username: postgres
    password: your_password
```

### Build and Run
```bash
# Build the project
./mvnw clean install

# Run the application
./mvnw spring-boot:run
```

### Testing
```bash
./mvnw test
```

---

## Performance Considerations

* **Concurrency**: Jobs are scheduled on a background thread pool, preventing blocking operations. Thread pool size should be tuned based on the number of configured jobs.
* **Database Efficiency**: Using a `contentHash` column allows for O(1) existence checks when properly indexed, significantly speeding up the deduplication process.
* **Retry Strategy**: Implements resilient fetching to absorb network latency and temporary 5xx errors without failing the entire job.
* **Indexes**: *[Placeholder: Ensure indexes are added on `contentHash` and `scraperName` in production schemas]*
* **Scalability**: Currently relies on Spring's in-memory scheduler. Scaling horizontally requires distributing the scheduling (e.g., Quartz or Redis-based distributed locks).
* **Potential Bottlenecks**: High frequency cron jobs on massive DOMs may cause CPU spikes during Jsoup parsing.

---

## Security Considerations

* **Input Validation**: Assumes YAML configuration is securely managed. Downstream API usage is read-only.
* **Ethical Crawling**: `crawlDelayMs` is implemented to respect target server loads. `userAgent` spoofing is configurable but should adhere to `robots.txt` guidelines.
* **Timeouts**: Enforced at the HTTP client level (`timeoutSeconds`) to prevent hanging threads on unresponsive servers.
* **Exception Handling**: Isolated try-catch blocks in the orchestrator ensure that a failure in one job does not cascade and crash the thread pool.
* **Safe Defaults**: The system avoids aggressive retries by enforcing backoff delays.

---

## Challenges Faced

1. **Dynamic Schema Extraction**: Hardcoding selectors for every site was unsustainable. *Solution*: Abstracted extraction into a `ConfigDrivenExtractionRule` engine that dynamically evaluates lists of YAML fields against a base DOM node.
2. **Data Duplication**: Scheduled jobs repeatedly fetched unchanged data. *Solution*: Implemented a normalization and hashing pipeline. By generating a hash of the structured payload, the `StorageService` drops duplicates in O(1) time.
3. **Flaky Network Calls**: Read timeouts and connection resets disrupted scheduled jobs. *Solution*: Implemented the decorator pattern (`RetryHandler` wrapping `HttpFetcher`) to transparently apply retry logic independently of the orchestrator.

---

## Future Improvements

### Near-term
* **Database Indexing**: Add database constraints and indexes on `contentHash` to optimize the `exists()` query.
* **Observability**: Integrate Micrometer and Prometheus to track metrics (e.g., pages scraped, duplicate rates, error rates).
* **Dockerization**: Create a `Dockerfile` and `docker-compose.yml` to bundle the application and PostgreSQL for seamless deployment.

### Long-term
* **Playwright/Selenium Integration**: Expand `HtmlFetcher` implementations to execute JavaScript for single-page applications (SPAs).
* **Distributed Queueing (Kafka/RabbitMQ)**: Decouple the scheduler from the worker nodes. The orchestrator drops URLs into a queue, and stateless worker nodes process the DOM parsing.
* **Redis Caching**: Utilize Redis for distributed deduplication checks, reducing PostgreSQL read pressure.
* **Horizontal Scaling**: Migrate scheduling from Spring `@Scheduled` to a distributed task scheduler to run active/active instances.

---

## Lessons Learned

This project demonstrates core backend engineering concepts:
1. **Inversion of Control & Dependency Injection**: Utilizing Spring to swap implementations via interfaces.
2. **Resilience Engineering**: Designing systems that expect and recover from network failures.
3. **Data Pipeline Architecture**: Decoupling extraction, transformation (normalization), and loading (storage).
4. **Configuration over Code**: Reducing maintenance overhead by externalizing business rules.

---

## Screenshots

*[Placeholder: Add screenshot of Swagger UI / API documentation]*

*[Placeholder: Add screenshot of Postman executing a GET request and receiving JSON]*

*[Placeholder: Add screenshot of PostgreSQL client showing populated data]*

*[Placeholder: Add screenshot of Application Logs demonstrating cron execution and retry mechanisms]*

---

## Repository Quality Recommendations

To make this repository fully production-ready, the following are recommended:
1. **GitHub Actions / CI Pipeline**: Implement automated testing and Maven builds on pull requests.
2. **Checkstyle & Spotless**: Enforce code formatting and linting rules.
3. **Docker Support**: Include a `Dockerfile` and `docker-compose.yml` at the root.
4. **Enhanced Test Coverage**: Add integration tests utilizing Testcontainers for PostgreSQL to verify the persistence layer.
5. **Database Migrations**: Adopt Flyway or Liquibase for managing schema changes rather than `hibernate.ddl-auto`.
