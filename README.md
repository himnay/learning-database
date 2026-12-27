# <span style="color:hsl(12,80%,58%)">Learning Database</span>

<img src="image/spring-logo.png" alt="Spring" width="70"/> <img src="image/postgresql-logo.png" alt="PostgreSQL" width="70"/>

Two small **Spring Boot + PostgreSQL** applications to learn from: one about SQL and Spring Data JPA, one about graph queries in SQL. Each module has its own PostgreSQL (started with Docker Compose), schema, Flyway migrations and README.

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

<img src="images/tables/README/modules.webp" width="700" alt="Table: Modules (database-core, database-graph)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Modules -->
| Module | Port | Schema | What it covers |
|---|---|---|---|
| [database-core](database-core/README.md) | 8080 | `database_core` | Ten SQL interview problems (window functions, pivot, Nth-highest salary …) and Spring Data JPA in practice: mapping, fetching, projections, paging, soft delete, locking, [`@Transactional`][Transactional], JDBC and the connection pool |
| [database-graph](database-graph/README.md) | 8081 | `graph` | **SQL/PGQ** property graphs: `CREATE PROPERTY GRAPH`, `GRAPH_TABLE` / `MATCH` patterns, several vertex types and labels, edge properties, and recursive CTEs for paths of open length |

</details>

> ⚠️ `database-core` runs on `postgres:19`, `database-graph` on `postgres:19beta3`; keep the second one there. SQL/PGQ was [removed in 19beta4](https://www.postgresql.org/about/news/postgresql-19-beta-4-released-3386/) (September 2026) and is not in PostgreSQL 19, so `database-graph` doesn't start on any later version. `database-graph` has a container of its own on port 5433.

<a id="2-quick-start"></a>
## <span style="color:hsl(65,80%,50%)">2. 🚀 <a name="h-02-quick-start"><img src="images/icons/heading/README/02-quick-start.svg" height="36" align="middle" alt="Quick Start"></a></span>

You need JDK 27, Maven 3.9+ and Docker.

```bash
# 1. Build and test everything (the tests start their own database)
mvn clean verify

# 2. Run database-core on PostgreSQL 19 (Flyway migrates its schema automatically)
mvn -pl database-core spring-boot:run     # http://localhost:8080

# 3. Or run database-graph on PostgreSQL 19beta3
docker compose up -d postgres-graph       # on port 5433
mvn -pl database-graph spring-boot:run    # http://localhost:8081
```

The database is the PostgreSQL 19 installed on the machine itself: `localhost:5432`, database `postgres`, user and password `admin`. All my projects share it, and the tables of this one are in the schema `database_core`. On a new machine, [install PostgreSQL](https://www.postgresql.org/download/) and create the user with `sudo -u postgres psql -c "create role admin superuser login password 'admin'"`.

<a id="logs-in-splunk"></a>
### <span style="color:hsl(100,80%,45%)">Logs in Splunk</span>

Every application writes its log to the console as text, and as JSON to its own file in the folder `logs`, for example `logs/database-core.log`. Splunk can collect these files and make them searchable. The code doesn't know about Splunk.

Splunk starts only when you accept its [General Terms](https://www.splunk.com/en_us/legal/splunk-general-terms.html). If you do, copy `.env.example` to `.env` and remove the `#` before the two settings. Then:

```bash
docker compose up -d splunk        # the first start takes a minute or two
docker compose rm -sfv splunk      # stop it and delete what it has collected
```

Open http://localhost:8000 (`admin` / `observability`), choose "Search & Reporting" and search for `index=services`, or for one application with `index=services service=database-core`. `index=services level=ERROR` shows only the errors.

Splunk reads the folder `logs` of this repo. `mvn spring-boot:run` always writes there; in all other cases, start the applications in the main folder of the repo, or set `LOG_DIR`. All `learning-*` projects use port 8000 for Splunk, so run it for one project at a time. [learning-observability](https://github.com/himnay/learning-observability#9-logs-in-splunk) explains how it works, and how it is done in production.

<a id="3-database-connection"></a>
## <span style="color:hsl(202,80%,58%)">3. 🔌 <a name="h-03-database-connection"><img src="images/icons/heading/README/03-database-connection.svg" height="36" align="middle" alt="Database Connection"></a></span>

<img src="images/tables/README/database-connection.webp" width="700" alt="Table: Database Connection (Host, Port, Database, Username, Password)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Database Connection -->
| Property | Value        |
|----------|--------------|
| Host     | `localhost`  |
| Port     | `5432`, or `5433` for `database-graph` |
| Database | `postgres`   |
| Username | `admin`      |
| Password | `admin`      |

</details>

<a id="4-repository-layout"></a>
## <span style="color:hsl(340,80%,58%)">4. 🏗️ <a name="h-04-repository-layout"><img src="images/icons/heading/README/04-repository-layout.svg" height="36" align="middle" alt="Repository Layout"></a></span>

```
learning-database/
├── docker-compose.yml       ← PostgreSQL 19beta3 for database-graph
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
