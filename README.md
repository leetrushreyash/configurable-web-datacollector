# Configurable Web Data Extraction Platform

![Java](https://img.shields.io/badge/java-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-316192?style=for-the-badge&logo=postgresql&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)

This project is a resilient, configuration-driven web data extraction platform that dynamically schedules, fetches, parses, and persists structured data from target websites. Built to decouple hardcoded parsing logic from execution logic, it provides a maintainable infrastructure for continuous data ingestion pipelines, handling network retries and data deduplication automatically based on declarative YAML rules.

---

## Problem Statement

Traditional web scraping solutions tightly couple network fetching with DOM parsing logic. When a target website updates its HTML structure, the extraction logic breaks, forcing engineers to manually modify code, rebuild, and deploy new binaries. Additionally, managing concurrent extraction jobs, handling intermittent network flakiness, and preventing database saturation from duplicate records present significant backend challenges. This system was built to solve these maintenance bottlenecks by externalizing target definitions, selectors, and scheduling into a centralized configuration layer, abstracting the execution engine away from the parsing rules.

---

## Key Features

**YAML-Driven Extraction Rules**
*Why it exists:* To eliminate codebase modifications and recompilation when a target website alters its DOM structure.
*How it works:* The `ConfigDrivenExtractionRule` engine dynamically applies base and nested CSS selectors defined in `application.yml` to the Jsoup-parsed DOM tree.

**Cron-Based Job Orchestration**
*Why it exists:* To ensure continuous and timely data ingestion across multiple independent sources.
*How it works:* The `ScraperOrchestrator` uses Spring's `SchedulingConfigurer` to dynamically parse cron expressions from the configuration and register tasks with the task scheduler at runtime.

**Resilient Network Layer with Retries**
*Why it exists:* To handle transient network failures, read timeouts, and rate limits gracefully without failing the entire scraping job.
*How it works:* The `RetryHandler` wraps the core `HttpFetcher`, implementing an exponential backoff or fixed-delay strategy to retry failed HTTP requests before throwing a `MaxRetriesExceededException`.

**Content Hashing Deduplication**
*Why it exists:* To prevent the database from filling up with redundant records if a target site hasn't updated its content between scheduled crawls.
*How it works:* Extracted data is normalized and hashed. The `StorageService` checks this hash against indexed database records in O(1) time; if a collision occurs, the insert is skipped.

---

## High-Level Architecture

```mermaid
flowchart TD
    Config[YAML Config] --> Orchestrator[Scraper Orchestrator]
    Orchestrator --> Scheduler[Task Scheduler]
    Scheduler -. Triggers .-> Job[Scraping Job]
    
    Job --> Fetcher[HTTP Fetcher + Retry]
    Fetcher --> Parser[HTML Parser]
    Parser --> Extraction[Extraction Engine]
    Extraction --> Normalizer[Data Normalizer]
    Normalizer --> Dedup[Deduplication]
    Dedup --> Storage[Storage Service]
```

* **Scraper Orchestrator**: Reads configurations and registers scheduled tasks.
* **HTTP Fetcher**: Executes HTTP GET requests with configurable timeouts and retries.
* **HTML Parser**: Converts raw HTML strings into traversable document objects.
* **Extraction Engine**: Applies configured CSS selectors to extract target text.
* **Data Normalizer**: Cleans, trims, and standardizes extracted strings.
* **Storage Service**: Manages database persistence and uniqueness checks.
* **REST API**: Exposes endpoints for downstream data consumption.

---

## Project Structure

```text
src/main/java/com/project/web_scraper/
├── config/         # Property mappings (ScraperProperties)
├── controller/     # REST endpoints (ResultController)
├── core/           # Core domain interfaces (HttpFetcher, HtmlParser, StorageService)
├── entity/         # JPA Entities mapping to PostgreSQL tables
├── exception/      # Custom runtime exceptions
├── impl/           # Concrete technology implementations (JsoupHtmlParser, JpaStorageService)
├── model/          # DTOs, ExtractedField, and internal domain records
├── repository/     # Spring Data JPA interfaces
└── scheduler/      # Job orchestration and dynamic task registration
```
* **core package**: Defines the domain boundaries.
* **impl package**: Contains specific technology implementations, keeping the core domain logic framework-agnostic.
* **model & entity**: Separates internal data structures from persistence models.

---

## Design Decisions

### Engineering Decisions

* **Why Spring Boot?** Provides robust dependency injection, configuration binding (`@ConfigurationProperties`), and built-in asynchronous scheduling capabilities out-of-the-box.
* **Why PostgreSQL?** A reliable, ACID-compliant relational database. Well-suited for structured data storage and building efficient indexes on constraints like `contentHash` and `scraperName`.
* **Why YAML?** Offers a clean, hierarchical format for defining complex lists of scraper jobs, URLs, and nested field selectors, which is significantly more readable than properties files or JSON.
* **Why Strategy Pattern?** Used across `StorageService`, `HtmlParser`, and `HttpFetcher`. This allows swapping implementations (e.g., swapping `InMemoryStorageService` with `JpaStorageService` or Jsoup with Playwright) without modifying the core `ScraperOrchestrator`.
* **Why SHA-256?** Cryptographic hashing provides a uniform string length and an infinitesimally low collision rate, ensuring robust data deduplication compared to native Java hash codes. *(Note: pending upgrade from native `hashCode()`)*.
* **Why Scheduler?** Spring's `SchedulingConfigurer` enables dynamic task registration at runtime. This was chosen over `@Scheduled` annotations because jobs and their cron expressions are defined externally in the configuration.
* **Why REST?** Provides a stateless, standardized interface for downstream microservices, analytical dashboards, or frontend applications to consume the normalized data.
* **Why JPA?** Abstracts away boilerplate SQL, providing rapid entity mapping and straightforward repository interfaces while remaining database-agnostic for future migrations.
* **Why ExecutorService?** Underlying the task scheduler, a dedicated thread pool allows multiple scraper jobs to execute concurrently without blocking the main application thread or each other.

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
    participant Scheduler
    participant Network
    participant Extraction
    participant Normalization
    participant Hashing
    participant Database
    participant REST API

    Scheduler->>Network: Trigger Fetch (URL)
    Network-->>Extraction: Return HTML Body
    Extraction->>Normalization: Extract Fields (Selectors)
    Normalization->>Hashing: Clean & Trim Data
    Hashing->>Database: Check exists(Hash)
    
    alt is New
        Database-->>Hashing: false
        Hashing->>Database: Save Record
    else is Duplicate
        Database-->>Hashing: true
        Hashing->>Hashing: Skip Save
    end
    
    REST API->>Database: GET /api/results
    Database-->>REST API: Return JSON Payload
```

---

## API Reference

### Get All Results
**Method:** `GET`  
**Endpoint:** `/api/results`  
**Description:** Retrieves all extracted data records across all configured scraper jobs.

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
curl -X GET http://localhost:8080/api/results/quote-scraper
```

---

## Configuration

The platform's execution logic is entirely driven by `application.yml`.

```yaml
scraper:
  userAgent: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
  jobs:
    - name: "books-scraper"
      url: "https://books.toscrape.com"
      schedule: "*/30 * * * * *" 
      timeoutSeconds: 10
      crawlDelayMs: 1000 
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
* `schedule`: A Spring cron expression defining execution frequency.
* `timeoutSeconds`: The HTTP read/connect timeout threshold.
* `crawlDelayMs`: A deliberate thread sleep duration before execution to respect server rate limits.
* `baseSelector`: The CSS selector denoting the root element for a single entity/record.
* `fields`: Nested selectors scoped within the `baseSelector` to extract specific text attributes.
* `retry`: Configuration for the `RetryHandler` backoff logic.

---

## Running Locally

### Prerequisites
* Java 21+
* Maven 3.8+
* PostgreSQL 14+

### Installation
Clone the repository and ensure port `8080` is available.

### Database setup
Ensure PostgreSQL is running and execute:
```sql
CREATE DATABASE webscraper;
```
Configure credentials in `src/main/resources/application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/webscraper
    username: postgres
    password: your_password
```

### Build
```bash
./mvnw clean install
```

### Run
```bash
./mvnw spring-boot:run
```

### Testing
```bash
./mvnw test
```

---

## Performance Considerations

* **Concurrency**: Jobs are scheduled asynchronously on a background thread pool. The `ExecutorService` thread pool size must be tuned based on the number of concurrent jobs configured in YAML.
* **Memory**: The `JsoupHtmlParser` loads the entire DOM into memory. For exceptionally large payloads, this could trigger frequent GC pauses.
* **Database efficiency**: Uniqueness is determined by querying the `contentHash`.
* **Retry strategy**: Implements resilient HTTP fetching to absorb transient network latency and 5xx errors, preventing single-request failures from failing an entire job.
* **Thread safety**: Core components (`ScraperOrchestrator`, `DataNormalizer`) are stateless singletons. The `ExtractionRule` logic instantiates new state per job execution, ensuring thread safety.
* **Indexes**: *[Placeholder: Ensure proper database indexing on `contentHash` and `scraperName` columns for query optimization]*
* **Hashing**: Cryptographic hashing distributes records evenly and ensures O(1) existence checks.
* **Scalability**: Currently reliant on Spring's in-memory scheduler. Scaling horizontally requires distributing the scheduling state.
* **Potential bottlenecks**: High-frequency cron jobs against large DOMs may cause CPU spikes during Jsoup parsing. Database write locks may occur during heavy concurrent ingestion if not properly indexed.

---

## Security Considerations

* **Input validation**: The application assumes YAML configurations are securely managed by operations teams. Downstream REST API endpoints are read-only to prevent SQL injection or data tampering.
* **Rate limiting**: Not currently implemented at the API layer. *[Placeholder: Implement bucket4j or Spring Cloud Gateway rate limiting]*
* **Ethical crawling**: A configurable `crawlDelayMs` respects target server loads.
* **Timeouts**: Enforced strictly at the `HttpFetcher` level (`timeoutSeconds`) to prevent hanging threads from exhausting the server pool.
* **Exception handling**: Isolated try-catch blocks within the orchestrator ensure that a catastrophic failure in one job does not cascade.
* **Safe defaults**: The `RetryHandler` prevents aggressive rapid retries by enforcing backoff delays.

---

## Challenges Faced

* **Dynamic Schema Extraction**: Hardcoding selectors for every target site was unsustainable and required continuous deployments. **Solution**: Abstracted extraction into a `ConfigDrivenExtractionRule` engine that dynamically evaluates declarative lists of YAML fields against a base DOM node at runtime.
* **Data Duplication**: Scheduled jobs repeatedly fetched unchanged data, bloating the database. **Solution**: Implemented a normalization and hashing pipeline. By generating a hash of the structured payload, the `StorageService` drops duplicates in O(1) time without comparing string payloads.
* **Flaky Network Calls**: Read timeouts and connection resets disrupted scheduled jobs. **Solution**: Implemented the decorator pattern (`RetryHandler` wrapping `HttpFetcher`) to transparently apply configurable retry logic independently of the core orchestrator.

---

## Future Improvements

### Near-term
* **Docker**: Add a `Dockerfile` and `docker-compose.yml` to bundle the application and PostgreSQL for seamless local testing.
* **Observability**: Integrate Micrometer and Prometheus to track JVM metrics, pages scraped, duplicate rates, and error rates.
* **Metrics**: Expose a `/actuator/prometheus` endpoint for Grafana dashboards.

### Long-term
* **Redis**: Utilize Redis for distributed deduplication checks, reducing PostgreSQL read pressure.
* **Kafka / RabbitMQ**: Decouple the scheduler from worker nodes. The orchestrator produces target URLs to a topic, and stateless worker nodes consume and process the DOM.
* **Playwright**: Expand `HtmlFetcher` implementations to execute JavaScript for single-page applications (SPAs).
* **Horizontal Scaling**: Migrate scheduling from Spring's internal scheduler to a distributed task scheduler (e.g., Quartz) to run active/active instances.

---

## Lessons Learned

This project demonstrates several core backend engineering concepts:
1. **Inversion of Control & Dependency Injection**: Utilizing Spring to swap implementations via domain interfaces.
2. **Resilience Engineering**: Designing systems that expect and automatically recover from network failures.
3. **Data Pipeline Architecture**: Decoupling extraction, transformation (normalization), and loading (storage).
4. **Configuration over Code**: Reducing maintenance overhead by externalizing business rules.

---

## Screenshots

*[Placeholder: Add screenshot of Swagger UI / API documentation]*

*[Placeholder: Add screenshot of Postman executing a GET request and receiving JSON]*

*[Placeholder: Add screenshot of PostgreSQL client showing populated data]*

*[Placeholder: Add screenshot of Application Logs demonstrating cron execution and retry mechanisms]*

---

## Architecture Diagram

```mermaid
flowchart TB
    subgraph Configuration
        YAML[application.yml]
    end

    subgraph Core System
        Orchestrator[Scraper Orchestrator]
        Scheduler[Spring Task Scheduler]
        
        subgraph Worker Thread
            Fetcher[HTTP Fetcher Decorator]
            Parser[HTML Parser]
            Engine[Extraction Engine]
            Normalizer[Data Normalizer]
        end
    end
    
    subgraph Persistence
        Storage[Storage Service]
        DB[(PostgreSQL)]
    end
    
    YAML -->|Reads Rules| Orchestrator
    Orchestrator -->|Registers Jobs| Scheduler
    Scheduler -->|Spawns| Fetcher
    Fetcher -->|Raw HTML| Parser
    Parser -->|DOM Tree| Engine
    Engine -->|Raw Fields| Normalizer
    Normalizer -->|Structured Data| Storage
    Storage -->|Saves if Unique| DB
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    participant Cron
    participant Orchestrator
    participant HttpFetcher
    participant ExtractionRule
    participant StorageService
    participant Database

    Cron->>Orchestrator: Execute Scheduled Job
    Orchestrator->>HttpFetcher: fetch(url)
    activate HttpFetcher
    HttpFetcher-->>Orchestrator: HTML Response
    deactivate HttpFetcher
    
    Orchestrator->>ExtractionRule: extract(HTML, selectors)
    activate ExtractionRule
    ExtractionRule-->>Orchestrator: List<ExtractedField>
    deactivate ExtractionRule
    
    loop For each record
        Orchestrator->>Orchestrator: normalize() & hash()
        Orchestrator->>StorageService: save(record, hash)
        activate StorageService
        StorageService->>Database: SELECT count WHERE hash=?
        alt hash exists
            Database-->>StorageService: 1
            StorageService-->>Orchestrator: SKIP
        else hash is new
            Database-->>StorageService: 0
            StorageService->>Database: INSERT INTO results
            StorageService-->>Orchestrator: SAVED
        end
        deactivate StorageService
    end
```

---

## Class Diagram

```mermaid
classDiagram
    class ScraperOrchestrator {
        -HttpFetcher fetcher
        -HtmlParser parser
        -StorageService storage
        +registerJobs()
        +executeJob(JobConfig config)
    }
    
    class HttpFetcher {
        <<interface>>
        +fetch(String url) String
    }
    
    class RetryHandler {
        -HttpFetcher delegate
        -int maxRetries
        +fetch(String url) String
    }
    
    class HtmlParser {
        <<interface>>
        +parse(String html) ParsedDocument
    }
    
    class JsoupHtmlParser {
        +parse(String html) ParsedDocument
    }
    
    class ExtractionRule {
        <<interface>>
        +extract(ParsedDocument doc) List~List~ExtractedField~~
    }
    
    class ConfigDrivenExtractionRule {
        -String baseSelector
        -List~FieldDefinition~ fields
        +extract(ParsedDocument doc) List~List~ExtractedField~~
    }
    
    class StorageService {
        <<interface>>
        +saveIfUnique(Record record, String hash) boolean
    }
    
    ScraperOrchestrator --> HttpFetcher
    ScraperOrchestrator --> HtmlParser
    ScraperOrchestrator --> StorageService
    
    RetryHandler ..|> HttpFetcher
    RetryHandler --> HttpFetcher : delegates
    
    JsoupHtmlParser ..|> HtmlParser
    ConfigDrivenExtractionRule ..|> ExtractionRule
```

---

## Repository Quality

To make this repository fully production-ready, the following improvements are recommended:

1. **GitHub Actions (CI/CD)**: Implement automated testing and Maven builds on pull requests to ensure code stability.
2. **Checkstyle & Spotless**: Enforce code formatting and linting rules in the build lifecycle.
3. **Docker Support**: Include a `Dockerfile` and `docker-compose.yml` at the root for zero-friction local setups.
4. **Testcontainers**: Add integration tests utilizing Testcontainers for PostgreSQL to verify the persistence layer against a real database instance.
5. **Database Migrations**: Adopt Flyway or Liquibase for managing schema changes rather than relying on Hibernate's `ddl-auto`.
6. **Code Coverage**: Enforce a minimum Jacoco code coverage threshold (e.g., 80%) to ensure core extraction and hashing logic is fully tested.
