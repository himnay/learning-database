# <span style="color:hsl(102,80%,58%)">database-graph — SQL/PGQ Property Graphs in PostgreSQL 19 beta</span>

<img src="../image/spring-logo.png" alt="Spring" width="70"/> <img src="../image/postgresql-logo.png" alt="PostgreSQL" width="70"/>

Some questions are about connections: who knows a friend of Alice, or what else did people buy who bought these headphones? In plain SQL each step of such a path is one more join, and the joins soon hide the question. **SQL/PGQ**, part 16 of the SQL:2023 standard (ISO/IEC 9075-16), lets you write the path as a pattern instead, over the tables you already have.

This module of the [learning-database](../README.md) project shows it in PostgreSQL. **It only runs on the PostgreSQL 19 betas up to 19beta3**: the feature was removed in 19beta4 (September 2026) and is not in PostgreSQL 19 itself. [Status & Limitations](#11-status--limitations-postgresql-19-betas) has the details.

> Based on [Handling graphs with SQL/PGQ in PostgreSQL (Cybertec)](https://www.cybertec-postgresql.com/en/handling-graphs-with-sql-pgq-in-postgresql/), [PostgreSQL 19: Native Graph Queries Are Here (Medium)](https://dataengg22.medium.com/postgresql-19-native-graph-queries-are-here-and-you-dont-need-a-new-database-5cab9295631a) and the PostgreSQL 19 beta property-graph docs ([archived copy](https://web.archive.org/web/20260912053436/https://www.postgresql.org/docs/19/ddl-property-graphs.html) — the page was removed with the revert).

---

<a id="table-of-contents"></a>
## <span style="color:hsl(240,80%,58%)"><a name="h-00-table-of-contents"><img src="images/icons/heading/README/00-table-of-contents.svg" height="36" align="middle" alt="Table of Contents"></a></span>

1. 🕸️ [What is SQL/PGQ?](#1-what-is-sqlpgq)
2. 🚀 [Quick Start](#2-quick-start)
3. 🏗️ [Module Structure](#3-module-structure)
4. 🗄️ [Defining a Property Graph](#4-defining-a-property-graph)
5. 🔍 [Your First Graph Query](#5-your-first-graph-query)
6. 🔗 [Single-Hop and Multi-Hop Traversals](#6-single-hop-and-multi-hop-traversals)
7. ↔️ [Edge Directions: `->`, `<-`, `-`](#7-edge-directions)
8. 🧩 [Heterogeneous Graphs & Multiple Labels](#8-heterogeneous-graphs--multiple-labels)
9. 🧮 [Mixing GRAPH_TABLE with Classic SQL](#9-mixing-graph_table-with-classic-sql)
10. ⚙️ [Under the Hood — EXPLAIN](#10-under-the-hood--explain)
11. ⚠️ [Status & Limitations (PostgreSQL 19 betas)](#11-status--limitations-postgresql-19-betas)
12. 🌐 [REST Endpoints](#12-rest-endpoints)

---

<a id="1-what-is-sqlpgq"></a>
## <span style="color:hsl(17,80%,58%)">1. 🕸️ <a name="h-01-what-is-sql-pgq"><img src="images/icons/heading/README/01-what-is-sql-pgq.svg" height="36" align="middle" alt="What is SQL/PGQ?"></a></span>

The PostgreSQL 19 betas (up to 19beta3) add two SQL constructs:

<img src="images/tables/README/the-postgresql-19-betas-up-to-19beta3-add-two-sql.webp" width="700" alt="Table: The PostgreSQL 19 betas (up to 19beta3) add two SQL constructs (CREATE PROPERTY GRAPH, GRAPH_TABLE (...))">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: The PostgreSQL 19 betas (up to 19beta3) add two SQL constructs -->
| Construct               | Purpose                                                               |
|-------------------------|-----------------------------------------------------------------------|
| `CREATE PROPERTY GRAPH` | Defines a graph **as metadata** on top of existing tables             |
| `GRAPH_TABLE (...)`     | Queries that graph with Cypher-like `MATCH` patterns inside plain SQL |

</details>

Key design principles:

- **No extension is installed. No data is copied.** The graph is a read-only view over tables you already have.
- Vertices (nodes) come from *vertex tables*, edges (relationships) from *edge tables*. **Labels** categorize elements; **properties** expose columns (optionally renamed).
- Queries are rewritten into ordinary joins and planned by the regular optimizer, so existing indexes, statistics, transactions and tools all apply ([section 10](#10-under-the-hood--explain) shows the plan).
- The syntax is an ISO standard, not one vendor's language like Neo4j's Cypher.

Two graphs are built in this module:

<img src="images/tables/README/two-graphs-are-built-in-this-module.webp" width="700" alt="Table: Two graphs are built in this module (social, myshop)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Two graphs are built in this module -->
| Graph    | Migrations | Shape                                                                                                                   |
|----------|------------|-------------------------------------------------------------------------------------------------------------------------|
| `social` | `V1`, `V2` | Homogeneous: `person` vertices, `knows` edges — "friends of friends"                                                    |
| `myshop` | `V3`, `V4` | Heterogeneous: `customer` / `"order"` / `product` / `employee` vertices; `has_placed` / `contains` / `related_to` edges |

</details>

All objects live in the dedicated **`graph` schema** of the `postgres` database. The module has its own container (`postgres-graph`), separate from the one of `database-core`.

<a id="2-quick-start"></a>
## <span style="color:hsl(155,80%,58%)">2. 🚀 <a name="h-02-quick-start"><img src="images/icons/heading/README/02-quick-start.svg" height="36" align="middle" alt="Quick Start"></a></span>

```bash
# 1. Start PostgreSQL 19beta3 (from the repository root)
docker compose stop postgres              # both databases use port 5432
docker compose up -d postgres-graph

# 2. Run this module (Flyway creates tables, seed data and both property graphs)
mvn -pl database-graph spring-boot:run

# 3. Try a graph query
curl "http://localhost:8081/api/graph/social/friends-of-friends?name=Alice"
```

To run the SQL snippets below by hand, open `docker exec -it learning-db-postgres-graph psql -U admin -d postgres` and first `SET search_path = graph;` — every object of this module lives in the `graph` schema.

<a id="3-module-structure"></a>
## <span style="color:hsl(292,80%,58%)">3. 🏗️ <a name="h-03-module-structure"><img src="images/icons/heading/README/03-module-structure.svg" height="36" align="middle" alt="Module Structure"></a></span>

```
database-graph/
├── pom.xml
└── src/
    ├── main/resources/
    │   ├── application.yml                    ← port 8081, flyway schema "graph"
    │   └── db/migration/
    │       ├── V1__social_network_tables.sql  ← person + knows + seed data
    │       ├── V2__social_property_graph.sql  ← CREATE PROPERTY GRAPH social
    │       ├── V3__shop_tables.sql            ← customers/orders/products/… + seed
    │       └── V4__shop_property_graph.sql    ← CREATE PROPERTY GRAPH myshop
    ├── main/java/com/learning/graph/
    │   ├── DatabaseGraphApplication.java
    │   ├── controller/GraphController.java    ← REST endpoints for every demo
    │   └── service/
    │       ├── SocialGraphService.java        ← homogeneous graph queries
    │       └── ShopGraphService.java          ← heterogeneous graph queries
    └── test/java/com/learning/graph/
        ├── SocialGraphIT.java                 ← Testcontainers, postgres:19beta3
        └── ShopGraphIT.java
```

Queries run through [`JdbcTemplate`][JdbcTemplate] — Hibernate cannot parse `GRAPH_TABLE`, and it doesn't need to: the SQL is rewritten server-side.

<a id="4-defining-a-property-graph"></a>
## <span style="color:hsl(70,80%,50%)">4. 🗄️ <a name="h-04-defining-a-property-graph"><img src="images/icons/heading/README/04-defining-a-property-graph.svg" height="36" align="middle" alt="Defining a Property Graph"></a></span>

Take the smallest possible social network — a `person` table and a `knows` table mapping who knows whom:

```sql
CREATE TABLE person (
    id   int  PRIMARY KEY,
    name text NOT NULL,
    age  int  NOT NULL,
    city text NOT NULL
);

CREATE TABLE knows (
    a     int NOT NULL REFERENCES person(id),
    b     int NOT NULL REFERENCES person(id),
    since int NOT NULL,
    PRIMARY KEY (a, b)
);
```

The property graph is defined on top ([V2](src/main/resources/db/migration/V2__social_property_graph.sql)):

```sql
CREATE PROPERTY GRAPH social
    VERTEX TABLES (
        person KEY (id)
            LABEL person PROPERTIES (id, name, age, city)
    )
    EDGE TABLES (
        knows KEY (a, b)
            SOURCE      KEY (a) REFERENCES person (id)
            DESTINATION KEY (b) REFERENCES person (id)
            LABEL knows PROPERTIES (since)
    );
```

Read it like a contract: all rows in `person` are vertices labelled `person`, exposing four columns as properties. Rows in `knows` are directed edges from `person(a)` to `person(b)`, exposing `since`. With the seed data from V1, the graph looks like this (edge labels are `since`):

<img src="images/diagrams/readme-01-defining-a-property-graph.jpg" width="1000" alt="Defining a Property Graph">

Full syntax (from `\h CREATE PROPERTY GRAPH`):

```
CREATE [ TEMP | TEMPORARY ] PROPERTY GRAPH name
    [ {VERTEX|NODE} TABLES ( vertex_table_definition [, ...] ) ]
    [ {EDGE|RELATIONSHIP} TABLES ( edge_table_definition [, ...] ) ]

vertex_table_definition:
    vertex_table_name [ AS alias ] [ KEY ( column_name [, ...] ) ]
        [ element_table_label_and_properties ]

edge_table_definition:
    edge_table_name [ AS alias ] [ KEY ( column_name [, ...] ) ]
        SOURCE      [ KEY ( column_name [, ...] ) REFERENCES ] source_table [ ( column_name [, ...] ) ]
        DESTINATION [ KEY ( column_name [, ...] ) REFERENCES ] dest_table   [ ( column_name [, ...] ) ]
        [ element_table_label_and_properties ]

element_table_label_and_properties:
    NO PROPERTIES | PROPERTIES ALL COLUMNS | PROPERTIES ( expr [ AS name ] [, ...] )
  | { LABEL label_name | DEFAULT LABEL } [ ...properties... ] [...]
```

Notes:
- Every vertex/edge table needs a key (primary key, or explicit `KEY (...)`).
- `SOURCE`/`DESTINATION` keys can be inferred from foreign keys when unambiguous.
- Reserved words used as labels must be quoted (`LABEL "order"`).

<a id="5-your-first-graph-query"></a>
## <span style="color:hsl(207,80%,58%)">5. 🔍 <a name="h-05-your-first-graph-query"><img src="images/icons/heading/README/05-your-first-graph-query.svg" height="36" align="middle" alt="Your First Graph Query"></a></span>

```sql
SELECT name
FROM GRAPH_TABLE (social
    MATCH (p IS person)
    COLUMNS (p.name)
)
ORDER BY name;
```

```
 name
-------
 Alice
 Bob
 Carol
 Dan
 Eve
 Frank
(6 rows)
```

Logically equivalent to `SELECT name FROM person ORDER BY name`. Gotchas:

- `COLUMNS` takes an explicit list — `COLUMNS (p.*)` fails with `ERROR: "*" is not supported here`.
- A `WHERE` clause may appear **inside** an element pattern — `(p IS person WHERE p.city = 'Berlin')` — or after the whole `MATCH`.

<a id="6-single-hop-and-multi-hop-traversals"></a>
## <span style="color:hsl(345,80%,58%)">6. 🔗 <a name="h-06-single-hop-and-multi-hop-traversals"><img src="images/icons/heading/README/06-single-hop-and-multi-hop-traversals.svg" height="36" align="middle" alt="Single-Hop and Multi-Hop Traversals"></a></span>

**Who knows whom** — `(a)-[IS knows]->(b)` is an edge pattern; the arrow follows the edge in its declared direction (SOURCE → DESTINATION):

```sql
SELECT *
FROM GRAPH_TABLE (social
    MATCH (p IS person)-[k IS knows]->(p2 IS person)
    COLUMNS (p.name AS who, k.since AS since, p2.name AS knows)
);
```

**Friends of friends** — chain edge patterns for fixed-depth traversal, and use the in-graph `WHERE` to drop `Alice → Bob → Alice` cycles:

```sql
SELECT *
FROM GRAPH_TABLE (social
    MATCH (a IS person)-[IS knows]->
          (b IS person)-[IS knows]->(c IS person)
    WHERE a.id <> c.id
    COLUMNS (a.name AS a, b.name AS via, c.name AS c)
)
ORDER BY a, c, via;
```

```
   a   |  via  |   c
-------+-------+-------
 Alice | Carol | Bob
 Alice | Bob   | Carol
 Alice | Carol | Dan
 ...
(11 rows)
```

<a id="7-edge-directions"></a>
## <span style="color:hsl(122,80%,58%)">7. ↔️ <a name="h-07-edge-directions"><img src="images/icons/heading/README/07-edge-directions.svg" height="36" align="middle" alt="Edge Directions"></a></span>

<img src="images/tables/README/edge-directions.webp" width="700" alt="Table: Edge Directions ((a)-[IS knows]-&gt;(b), (a)&lt;-[IS knows]-(b), (a)-[IS knows]-(b))">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Edge Directions -->
| Pattern               | Meaning                                                  |
|-----------------------|----------------------------------------------------------|
| `(a)-[IS knows]->(b)` | Follow edge in declared direction (source → destination) |
| `(a)<-[IS knows]-(b)` | Follow edge backwards (who points *at* `a`)              |
| `(a)-[IS knows]-(b)`  | Undirected — match the edge either way                   |

</details>

See `SocialGraphService.whoIsKnownBy()` and `.connections()` for both variants.

<a id="8-heterogeneous-graphs--multiple-labels"></a>
## <span style="color:hsl(260,80%,58%)">8. 🧩 <a name="h-08-heterogeneous-graphs-multiple-labels"><img src="images/icons/heading/README/08-heterogeneous-graphs-multiple-labels.svg" height="36" align="middle" alt="Heterogeneous Graphs &amp; Multiple Labels"></a></span>

Real graphs mix vertex types. The `myshop` graph ([V4](src/main/resources/db/migration/V4__shop_property_graph.sql)) exercises the full DDL feature set:

```sql
CREATE PROPERTY GRAPH myshop
    VERTEX TABLES (
        products KEY (product_no)
            LABEL product PROPERTIES (product_no, name, category, price),
        customers KEY (customer_id)
            LABEL customer PROPERTIES (customer_id, name, address)
            LABEL person   PROPERTIES (name),                    -- ← 2nd label
        orders KEY (order_id)
            LABEL "order" PROPERTIES (order_id, ordered_when),   -- ← quoted label
        employees KEY (employee_id)
            LABEL employee PROPERTIES (employee_id, department)
            LABEL person   PROPERTIES (employee_name AS name)    -- ← renamed property
    )
    EDGE TABLES (
        order_items KEY (order_items_id)
            SOURCE      KEY (order_id)   REFERENCES orders (order_id)
            DESTINATION KEY (product_no) REFERENCES products (product_no)
            LABEL contains PROPERTIES (quantity),
        customer_orders KEY (customer_orders_id)
            SOURCE      KEY (customer_id) REFERENCES customers (customer_id)
            DESTINATION KEY (order_id)    REFERENCES orders (order_id)
            LABEL has_placed NO PROPERTIES,                      -- ← no properties
        also_bought KEY (product_id, related_id)
            SOURCE      KEY (product_id) REFERENCES products (product_no)
            DESTINATION KEY (related_id) REFERENCES products (product_no)
            LABEL related_to PROPERTIES (weight)                 -- ← weighted, self-referencing
    );
```

Capabilities demonstrated:

- **Custom labels** — table name ≠ label name (`customer_orders` → `has_placed`).
- **Multiple labels per table** — `customers` and `employees` both carry `person`; the same label on different tables must expose matching properties (same name & type), hence `employee_name AS name`. `MATCH (p IS person)` then returns rows from **both** tables.
- **Cross-type paths** — customer → order → product in one pattern:

```sql
SELECT *
FROM GRAPH_TABLE (myshop
    MATCH (c IS customer)-[IS has_placed]->(o IS "order")
          -[i IS contains]->(p IS product)
    COLUMNS (c.name AS customer, o.order_id, p.name AS product, i.quantity, p.price)
);
```

- **Edge-property filters + recommendations** ("customers who bought X also bought Y", 2 hops over the weighted self-edge):

```sql
SELECT DISTINCT rec_name, rec_category
FROM GRAPH_TABLE (myshop
    MATCH (a IS product WHERE a.name = 'Wireless Headphones')
          -[e1 IS related_to WHERE e1.weight >= 0.5]->(b IS product)
          -[e2 IS related_to]->(c IS product)
    COLUMNS (c.name AS rec_name, c.category AS rec_category)
)
WHERE rec_name <> 'Wireless Headphones'
ORDER BY rec_name;
```

  The weight limit applies to the first hop only. The answer is Laptop Stand (headphones → charger 0.9 → stand 0.4) and Mechanical Keyboard (headphones → speaker 0.7 → keyboard 0.6).

<a id="9-mixing-graph_table-with-classic-sql"></a>
## <span style="color:hsl(37,80%,58%)">9. 🧮 <a name="h-09-mixing-graph-table-with-classic-sql"><img src="images/icons/heading/README/09-mixing-graph-table-with-classic-sql.svg" height="36" align="middle" alt="Mixing GRAPH_TABLE with Classic SQL"></a></span>

`GRAPH_TABLE` yields an ordinary row set, so CTEs, joins and aggregation compose naturally:

```sql
WITH spend AS (
    SELECT customer_id, SUM(price * quantity) AS total
    FROM GRAPH_TABLE (myshop
        MATCH (c IS customer)-[IS has_placed]->(o IS "order")
              -[i IS contains]->(p IS product)
        COLUMNS (c.customer_id AS customer_id, i.quantity AS quantity, p.price AS price)
    )
    GROUP BY customer_id
)
SELECT c.name, COALESCE(s.total, 0) AS total_spend
FROM customers c
LEFT JOIN spend s ON s.customer_id = c.customer_id
ORDER BY total_spend DESC, name;
```

The pattern exposes `customer_id` for the grouping and the join, because two customers may share a name.

<a id="10-under-the-hood--explain"></a>
## <span style="color:hsl(175,80%,58%)">10. ⚙️ <a name="h-10-under-the-hood-explain"><img src="images/icons/heading/README/10-under-the-hood-explain.svg" height="36" align="middle" alt="Under the Hood — EXPLAIN"></a></span>

`EXPLAIN` on the friends-of-friends query shows **no graph executor nodes** — only ordinary hash joins over `person` and `knows`:

```
 Sort  (cost=575.72..588.55 rows=5132 width=96)
   Sort Key: person.name, person_2.name, person_1.name
   ->  Hash Join
         Hash Cond: (knows_1.b = person_2.id)
         Join Filter: (person.id <> person_2.id)
         ->  Hash Join
               Hash Cond: (knows.b = person_1.id)
               ->  Hash Join
                     Hash Cond: (knows.a = person.id)
                     ->  Seq Scan on knows
                     ->  Hash → Seq Scan on person
               ...
```

So a graph query is exactly as fast as the joins you would have written by hand. What you gain is a query that reads like the question, and a `CREATE PROPERTY GRAPH` statement that documents how your tables connect. Try it live: `GET /api/graph/social/explain`.

<a id="11-status--limitations-postgresql-19-betas"></a>
## <span style="color:hsl(312,80%,58%)">11. ⚠️ <a name="h-11-status-limitations-postgresql-19-betas"><img src="images/icons/heading/README/11-status-limitations-postgresql-19-betas.svg" height="36" align="middle" alt="Status &amp; Limitations (PostgreSQL 19 betas)"></a></span>

> ⚠️ **SQL/PGQ is not in PostgreSQL 19.** It was reverted in 19beta4 ([announcement](https://www.postgresql.org/about/news/postgresql-19-beta-4-released-3386/), 2026-09-24); the earliest release that could bring it back is PostgreSQL 20. On PostgreSQL 19.0 `CREATE PROPERTY GRAPH` fails with `syntax error at or near "PROPERTY"`.

This module therefore pins `postgres:19beta3`, the last version that has the feature. Data directories don't carry over between betas, so moving the container to another version needs `pg_dump`/`pg_upgrade` or a fresh volume.

What the betas can and cannot do:

- **Patterns have a fixed depth.** Variable-length quantifiers (`+`, `*`, `{2,5}`) fail with `element pattern quantifier is not supported`, and there is no shortest-path search. A traversal of open depth still needs a recursive CTE, as in `SocialGraphService.reachable()`:

```sql
WITH RECURSIVE reachable AS (
    SELECT k.b AS id, 1 AS depth
    FROM knows k JOIN person s ON s.id = k.a
    WHERE s.name = 'Alice'
    UNION
    SELECT k.b, r.depth + 1
    FROM knows k JOIN reachable r ON k.a = r.id
    WHERE r.depth < LEAST(4, (SELECT COUNT(*) FROM person))
)
SELECT p.name, MIN(r.depth) AS depth
FROM reachable r JOIN person p ON p.id = r.id
GROUP BY p.name
ORDER BY depth, name;
```

  `UNION` matters here, because the graph has cycles. It removes duplicates, so a person reached by several paths of the same length is followed once. With `UNION ALL` every path becomes a row: on these 6 people and 9 edges, depth 30 already produced 30 million rows. The `LEAST(…)` stops the search at the number of people, since no shortest path is longer.

- `COLUMNS (p.*)` is not supported — properties must be listed explicitly.
- Property graphs are **read-only views**; you still modify data through the underlying tables.
- For billion-edge workloads and advanced graph algorithms (PageRank, community detection), dedicated graph databases remain the better tool.

<a id="12-rest-endpoints"></a>
## <span style="color:hsl(90,80%,58%)">12. 🌐 <a name="h-12-rest-endpoints"><img src="images/icons/heading/README/12-rest-endpoints.svg" height="36" align="middle" alt="REST Endpoints"></a></span>

<img src="images/tables/README/rest-endpoints.webp" width="860" alt="Table: REST Endpoints (GET /api/graph/social/persons, GET /api/graph/social/knows, GET /api/graph/social/friends-of-friends?name=Alice, GET /api/graph/social/known-by?name=Alice, GET …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: REST Endpoints -->
| Endpoint                                                                          | Demonstrates                              |
|-----------------------------------------------------------------------------------|-------------------------------------------|
| `GET /api/graph/social/persons`                                                   | Simplest vertex-only `MATCH`              |
| `GET /api/graph/social/knows`                                                     | Single hop + edge property                |
| `GET /api/graph/social/friends-of-friends?name=Alice`                             | Two hops, in-pattern & in-graph `WHERE`   |
| `GET /api/graph/social/known-by?name=Alice`                                       | Reversed arrow `<-`                       |
| `GET /api/graph/social/connections?name=Alice`                                    | Undirected edge `-`                       |
| `GET /api/graph/social/reachable?name=Alice&maxDepth=4`                           | Recursive-CTE fallback for variable depth |
| `GET /api/graph/social/explain`                                                   | Query plan — graph rewritten to joins     |
| `GET /api/graph/shop/customer-orders`                                             | Heterogeneous hop, quoted label `"order"` |
| `GET /api/graph/shop/order-contents`                                              | Three vertex types in one path            |
| `GET /api/graph/shop/persons`                                                     | Multi-label match across two tables       |
| `GET /api/graph/shop/recommendations?product=Wireless%20Headphones&minWeight=0.5` | Weighted self-edge, edge-property filter  |
| `GET /api/graph/shop/top-customers`                                               | `GRAPH_TABLE` inside CTE + aggregation    |

</details>

<!-- Library classes mentioned above, linked to their source at the versions this project builds with. -->

[JdbcTemplate]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-jdbc/src/main/java/org/springframework/jdbc/core/JdbcTemplate.java
