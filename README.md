# Configurable Web Data Extraction Platform

![Java](https://img.shields.io/badge/Java-21-blue.svg)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.1-green.svg)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-blue.svg)
![Jsoup](https://img.shields.io/badge/Jsoup-1.18-yellow.svg)

A professional, configuration-driven backend platform designed to extract, normalize, and store structured information from arbitrary websites. 

Unlike a traditional web scraper built for a single target, this project is built as a **reusable backend infrastructure**. Adding support for a new website requires zero code changes—only a new YAML configuration block.

## 🏗 Architecture & Design Patterns

The platform is designed with separation of concerns and the Open/Closed Principle at its core:

- **Configuration-Driven Engine:** Driven entirely by `application.yml`, allowing dynamic definition of targets, execution schedules (Cron), and CSS extraction rules.
- **Strategy Pattern (Extraction):** HTML parsing and data extraction are decoupled from networking, utilizing `Jsoup` for DOM traversal.
- **Resilient Networking:** Built on Java's native `HttpClient` with configurable timeouts, automatic GZIP decompression, and a custom Retry Handler for transient network failures.
- **Ethical Crawling:** Implements thread-safe crawl delays (`crawlDelayMs`) to prevent overwhelming target servers (DDoS prevention).
- **Content-Based Deduplication:** Generates cryptographic hashes (fingerprints) of extracted JSON data to enforce database uniqueness, regardless of URL structure.
- **Stateless REST API:** Exposes the normalized, stored data via Spring MVC controllers.

## ✨ Features

- **Multi-Item Extraction:** Capable of scraping lists of items (e.g., 100 job postings) from a single page using a `baseSelector` container pattern.
- **Automated Scheduling:** Jobs run autonomously in a background thread pool governed by configurable Cron expressions.
- **Data Normalization:** Raw string extraction is cleaned and trimmed via a dedicated `DataNormalizer` component.
- **Persistent Storage:** Data is persisted to a PostgreSQL database using Spring Data JPA and Hibernate.

## 🚀 Getting Started

### Prerequisites
- Java 21+
- Maven
- PostgreSQL running locally on port `5432`

### Configuration
Configure your PostgreSQL credentials and define your scraping jobs in `src/main/resources/application.yml`:

```yaml
scraper:
  jobs:
    - name: "job-scraper"
      url:  "https://realpython.github.io/fake-jobs/"
      schedule: "*/40 * * * * *"
      timeoutSeconds: 10 
      crawlDelayMs: 1000 
      baseSelector: ".card-content"
      fields:
          - name: "job-title"
            selector: ".title"
          - name: "company"
            selector: ".company"
```

### Run the Application
```bash
./mvnw spring-boot:run
```
The Spring scheduler will automatically begin executing jobs based on their defined Cron schedules.

## 📡 REST API Reference

The platform exposes the scraped data via a REST API:

#### Get All Results
```http
GET /api/results
```

#### Get Results by Scraper Name
```http
GET /api/results/{scraperName}
```
*Example: `GET /api/results/job-scraper`*

## 💡 Future Enhancements
- **Proxy Rotation:** Integrate a proxy pool to bypass IP bans.
- **Headless Browser Support:** Add Selenium or Playwright integration for SPA (Single Page Application) JavaScript rendering.
- **Distributed Queues:** Migrate the internal scheduler to Kafka or RabbitMQ for distributed cluster deployments.
