# <span style="color:hsl(12,80%,58%)">Learning Database</span>

<img src="image/spring-logo.png" alt="Spring" width="70"/> <img src="image/postgresql-logo.png" alt="PostgreSQL" width="70"/>

Two small **Spring Boot + PostgreSQL** applications to learn from: one about SQL and Spring Data JPA, one about graph queries in SQL. They share a database (`learningdb`, started with Docker Compose), but each module has its own schema, Flyway migrations and README.

![Architecture diagram](image/architecture-diagram.png)

<a id="table-of-contents"></a>
## <span style="color:hsl(150,80%,58%)"><a name="h-00-table-of-contents"><img src="images/icons/heading/README/00-table-of-contents.svg" height="36" align="middle" alt="Table of Contents"></a></span>

1. 📦 [Modules](#1-modules)
2. 🚀 [Quick Start](#2-quick-start)
3. 🔌 [Database Connection](#3-database-connection)
4. 🏗️ [Repository Layout](#4-repository-layout)

---

<a id="1-modules"></a>
## <span style="color:hsl(287,80%,58%)">1. 📦 <a name="h-01-modules"><img src="images/icons/heading/README/01-modules.svg" height="36" align="middle" alt="Modules"></a></span>

| Module | Port | Schema | What it covers |
|---|---|---|---|
| [database-core](database-core/README.md) | 8080 | `public` | Ten SQL interview problems (window functions, pivot, Nth-highest salary …) and Spring Data JPA in practice: mapping, fetching, projections, paging, soft delete, locking, [`@Transactional`][Transactional], JDBC and the connection pool |
| [database-graph](database-graph/README.md) | 8081 | `graph` | **SQL/PGQ** property graphs: `CREATE PROPERTY GRAPH`, `GRAPH_TABLE` / `MATCH` patterns, several vertex types and labels, edge properties, and recursive CTEs for paths of open length |

> ⚠️ Keep the image at `postgres:19beta3`. SQL/PGQ was [removed in 19beta4](https://www.postgresql.org/about/news/postgresql-19-beta-4-released-3386/) (September 2026) and is not in PostgreSQL 19, so `database-graph` doesn't start on any later version. `database-core` needs nothing newer than PostgreSQL 14.

<a id="2-quick-start"></a>
## <span style="color:hsl(65,80%,50%)">2. 🚀 <a name="h-02-quick-start"><img src="images/icons/heading/README/02-quick-start.svg" height="36" align="middle" alt="Quick Start"></a></span>

You need JDK 27, Maven 3.9+ and Docker.

```bash
# 1. Start PostgreSQL 19beta3 (shared by all modules)
docker compose up -d

# 2. Build and test everything (the tests start their own database)
mvn clean verify

# 3. Run a module (Flyway migrates its schema automatically)
mvn -pl database-core  spring-boot:run   # http://localhost:8080
mvn -pl database-graph spring-boot:run   # http://localhost:8081
```

<a id="3-database-connection"></a>
## <span style="color:hsl(202,80%,58%)">3. 🔌 <a name="h-03-database-connection"><img src="images/icons/heading/README/03-database-connection.svg" height="36" align="middle" alt="Database Connection"></a></span>

| Property | Value        |
|----------|--------------|
| Host     | `localhost`  |
| Port     | `5433` (host; container 5432) |
| Database | `learningdb` |
| Username | `postgres`   |
| Password | `postgres`   |

<a id="4-repository-layout"></a>
## <span style="color:hsl(340,80%,58%)">4. 🏗️ <a name="h-04-repository-layout"><img src="images/icons/heading/README/04-repository-layout.svg" height="36" align="middle" alt="Repository Layout"></a></span>

```
learning-database/
├── docker-compose.yml       ← PostgreSQL 19beta3 container (pinned: 19beta4 dropped SQL/PGQ)
├── interview-queries.sql    ← ready-to-run SQL for database-core
├── insomnia-collection.json ← every REST endpoint, ready to import into Insomnia
├── image/                   ← shared README assets
├── pom.xml                  ← parent aggregator POM
├── database-core/           ← SQL + Spring Data JPA deep dive
└── database-graph/          ← SQL/PGQ property graphs
```

Each module's README explains its topic from the start. Begin with [database-core](database-core/README.md).

<!-- Library classes mentioned above, linked to their source at the versions this project builds with. -->

[Transactional]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-tx/src/main/java/org/springframework/transaction/annotation/Transactional.java
