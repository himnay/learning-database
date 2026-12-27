# <span style="color:hsl(69,80%,50%)">database-core — Spring Boot + PostgreSQL</span>

<img src="../image/spring-logo.png" alt="Spring" width="70"/> <img src="../image/postgresql-logo.png" alt="PostgreSQL" width="70"/>

The core module of the [learning-database](../README.md) project. It is a runnable Spring Boot application (port **8080**) for learning two things side by side: the **SQL** that interviewers like to ask about, and what **Spring Data JPA** really does with a database.

<a id="table-of-contents"></a>
## <span style="color:hsl(207,80%,58%)"><a name="h-00-table-of-contents"><img src="images/icons/heading/README/00-table-of-contents.svg" height="36" align="middle" alt="Table of Contents"></a></span>

- 📌 [What database-core does](#what-database-core-does)
1. 🚀 [Quick Start](#1-quick-start)
2. 🏗️ [Project Structure](#2-project-structure)
3. 🗄️ [Flyway Migrations](#3-flyway-migrations)
4. 🗄️ [SQL Interview Query Problems](#4-sql-interview-query-problems)
   - [Q1 Employee & Department Problem](#q1)
   - [Q2 Find Departments with More Than X Employees](#q2)
   - [Q3 ROW_NUMBER() vs RANK() vs DENSE_RANK()](#q3)
   - [Q4 Find the Nth Highest Salary](#q4)
   - [Q5 Nth Highest Salary with Index](#q5)
   - [Q6 Pivot Table (Rows → Columns)](#q6)
   - [Q7 Swap Two Columns Without a Temp Table](#q7)
   - [Q8 NTILE() Function](#q8)
   - [Q9 LAG() and LEAD() Functions](#q9)
   - [Q10 Find Restaurants with ≥ 4 Ratings and Never Rated Below 4](#q10)
5. 🗄️ [Spring Data JPA Concepts](#5-spring-data-jpa-concepts)
   - [5.1 JPA, Hibernate and Spring Data](#5-1)
   - [5.2 Relationships](#5-2)
   - [5.3 Cascade and orphan removal](#5-3)
   - [5.4 Composite keys](#5-4)
   - [5.5 Inheritance](#5-5)
   - [5.6 Converters](#5-6)
   - [5.7 Computed fields](#5-7)
   - [5.8 JSON without endless loops](#5-8)
   - [5.9 Fetching and the N+1 problem](#5-9)
   - [5.10 Projections](#5-10)
   - [5.11 Dynamic queries with Specification](#5-11)
   - [5.12 Dynamic queries with Query By Example](#5-12)
   - [5.13 Paging: Page, Slice and Window](#5-13)
   - [5.14 Auditing](#5-14)
   - [5.15 Soft delete](#5-15)
   - [5.16 Bulk updates and upserts](#5-16)
   - [5.17 Transactions](#5-17)
   - [5.18 Locking](#5-18)
   - [5.19 Functions and stored procedures](#5-19)
   - [5.20 JDBC with JdbcTemplate](#5-20)
   - [5.21 The connection pool](#5-21)
6. 🗄️ [Database Schema Overview](#6-database-schema-overview)
7. 🗄️ [Connect to the Database](#7-connect-to-the-database)
8. 🌐 [REST API Endpoints](#8-rest-api-endpoints)

<a id="what-database-core-does"></a>
## <span style="color:hsl(344,80%,58%)"><a name="h-00-what-database-core-does"><img src="images/icons/heading/README/00-what-database-core-does.svg" height="36" align="middle" alt="What database-core does"></a></span>

Tutorials often show SQL and JPA separately, with examples too small to go wrong. The interesting questions start where the two meet. Why does a harmless loop run hundreds of queries? What happens when two requests change the same row at the same moment? Why did the audit entry survive although the transaction was rolled back?

This module answers such questions with code you can run:

- **The schema** is built by 15 Flyway migrations, which also insert the sample data. There is nothing to set up by hand.
- **Ten SQL interview problems** ([section 4](#4-sql-interview-query-problems)) run against that data: window functions, pivot, Nth-highest salary, `HAVING` against `WHERE` and more.
- **The Spring Data JPA topics** ([section 5](#5-spring-data-jpa-concepts)) each have an entity, repository or service in `src/main/java`.
- **REST endpoints** ([section 8](#8-rest-api-endpoints)) call those classes. Hibernate's SQL is printed to the log, so you can watch what every call does.

The tables live in the `database_core` schema of the `postgres` database, on PostgreSQL 19. Nothing here needs more than PostgreSQL 14. The sibling module [`database-graph`](../database-graph/README.md) has its own container.

### <span style="color:hsl(122,80%,58%)">Architecture at a glance</span>

<img src="images/diagrams/readme-01-architecture-at-a-glance.jpg" width="612" alt="Architecture at a glance">

A simple read goes from the controller straight to a repository. Where several steps belong together, a service with a transaction stands in between. Hibernate turns the repository call into SQL. `JdbcTemplate` is the shorter road for SQL you write yourself. Both borrow their connections from the same pool.

---

<a id="1-quick-start"></a>
## <span style="color:hsl(259,80%,58%)">1. 🚀 <a name="h-01-quick-start"><img src="images/icons/heading/README/01-quick-start.svg" height="36" align="middle" alt="Quick Start"></a></span>

You need JDK 27, Maven 3.9+ and Docker.

```bash
# 1. Start PostgreSQL (from the repository root)
docker compose -f docker-compose.postgres.yml up -d --wait

# 2. Run the application; Flyway creates and fills the tables
mvn -pl database-core spring-boot:run

# 3. Try it
curl "http://localhost:8080/api/employees/top-earner"
```

To try the SQL problems, open `interview-queries.sql` in any SQL client. [Section 7](#7-connect-to-the-database) has the connection details.

`mvn -pl database-core verify` runs the tests. They start their own throwaway PostgreSQL with Testcontainers and don't touch the database above.

---

<a id="2-project-structure"></a>
## <span style="color:hsl(37,80%,58%)">2. 🏗️ <a name="h-02-project-structure"><img src="images/icons/heading/README/02-project-structure.svg" height="36" align="middle" alt="Project Structure"></a></span>

```
learning-database/
│
├── docker-compose.postgres.yml           ← PostgreSQL 19, shared by all projects
├── interview-queries.sql                 ← all 10 interview queries, ready to run
├── insomnia-collection.json              ← every REST endpoint below, ready to import
├── pom.xml                               ← parent aggregator POM
│
└── database-core/                        ← this module
    ├── pom.xml
    └── src/
        ├── main/resources/
        │   ├── application.yml           ← DB config + JPA + HikariCP
        │   └── db/migration/             ← V1 … V15 (section 3)
        │
        ├── main/java/com/learning/database/
        │   ├── LearningDatabaseApplication.java
        │   ├── ApiExceptionHandler.java  ← 409 constraint violation or outdated version / 404 missing id / 400 bad argument
        │   │
        │   ├── audit/
        │   │   ├── config/AuditConfig.java      ← @EnableJpaAuditing + AuditorAware
        │   │   └── entity/AuditableBase.java    ← @MappedSuperclass: @CreatedDate, @LastModifiedDate, @Version
        │   │
        │   ├── employee/                 ← maps the V1/V2 interview tables
        │   │   ├── controller/           ← EmployeeController, DepartmentController
        │   │   ├── entity/               ← DepartmentEntity (@Formula, @BatchSize, @JsonManagedReference)
        │   │   │                            EmployeeEntity (@NamedEntityGraph, @NamedStoredProcedureQuery, @Version)
        │   │   ├── projection/           ← EmployeeNameView (interface), EmployeeSummaryDTO (record)
        │   │   ├── repository/           ← EmployeeRepository (@EntityGraph, @Lock, @Modifying, Window, @Procedure)
        │   │   │                            DepartmentRepository (JOIN FETCH)
        │   │   └── service/              ← EmployeeService (transactions around the @Lock demos)
        │   │
        │   ├── product/
        │   │   ├── controller/           ← ProductController
        │   │   ├── converter/            ← Priority enum + PriorityConverter (@Converter(autoApply = true))
        │   │   ├── entity/               ← ProductEntity (@SQLDelete + @Filter soft delete, extends AuditableBase)
        │   │   ├── repository/           ← ProductRepository (Specifications, Window, @Modifying, ON CONFLICT upsert)
        │   │   ├── service/              ← ProductService (soft delete, Specification, QBE, paging, scrolling, procedure)
        │   │   └── specification/        ← ProductSpecification (composable predicates)
        │   │
        │   ├── relationship/             ← @OneToOne User↔Address, @OneToMany Customer↔Order, @ManyToMany Student↔Course
        │   ├── embeddable/               ← OrderItemId (@Embeddable) + OrderItemEntity (@EmbeddedId)
        │   ├── inheritance/              ← SINGLE_TABLE (Vehicle), JOINED (Payment), TABLE_PER_CLASS (Animal),
        │   │                                @MappedSuperclass (DeviceBase → Computer, MobilePhone)
        │   ├── softdelete/               ← StockItemEntity (@SQLRestriction), NoteEntity (@SoftDelete)
        │   ├── transaction/              ← TransactionDemoService (all 7 propagations, 4 isolation levels), AuditLogService
        │   └── jdbc/                     ← JdbcDemoService (RowMapper, ResultSetExtractor, RowCallbackHandler, batchUpdate)
        │
        └── test/java/com/learning/database/     ← all against real PostgreSQL (Testcontainers)
            ├── SchemaIT.java             ← entities match the migrated tables, seed data fits the questions
            ├── EmployeeLockingIT.java    ← the @Lock demos
            ├── TransactionDemoIT.java    ← propagation and isolation
            ├── BulkUpdateIT.java         ← bulk statements, @Version and the persistence context
            ├── ProductServiceIT.java     ← search, soft delete, upsert, paging
            ├── ProductScrollIT.java      ← offset and keyset scrolling
            ├── RelationshipIT.java       ← association mappings
            └── ApiErrorIT.java           ← 4xx answers
```

---

<a id="3-flyway-migrations"></a>
## <span style="color:hsl(174,80%,58%)">3. 🗄️ <a name="h-03-flyway-migrations"><img src="images/icons/heading/README/03-flyway-migrations.svg" height="36" align="middle" alt="Flyway Migrations"></a></span>

The application never creates tables itself, and neither do you. Every change to the schema is a numbered SQL file in [`db/migration`](src/main/resources/db/migration), and **Flyway** runs the files that a database hasn't seen yet. So every copy of the database goes through the same steps in the same order.

On each start, before the application accepts requests, Flyway does this:

<img src="images/diagrams/readme-02-flyway-migrations.jpg" width="1000" alt="Flyway Migrations">

It records each file with a checksum in the table `flyway_schema_history`. The checksum is why **an applied migration must never be edited**, not even its comments. You correct a mistake with a new migration. V12 and V15 do exactly that.

<img src="images/tables/README/flyway-migrations.webp" width="787" alt="Table: Flyway Migrations (V1, V2, V3, V4, V5, V6, V7, V8, V9, V10, V11, V12, V13, V14, V15)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Flyway Migrations -->
| Version | File                                  | What it does                                                                                                                                       |
|---------|---------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------|
| V1      | `create_departments.sql`              | `departments` table + 4 rows                                                                                                                       |
| V2      | `create_employees.sql`                | `employees` table + 10 rows across 4 departments                                                                                                   |
| V3      | `create_emp_test.sql`                 | `emp_test` table (A/B/C/D + salaries) + salary index                                                                                               |
| V4      | `create_scores.sql`                   | `scores` table (Aarav/Priya/Rahul, 3 subjects each)                                                                                                |
| V5      | `create_deliveries.sql`               | `deliveries` table (10 restaurant orders)                                                                                                          |
| V6      | `jpa_relationship_tables.sql`         | `jpa_address`, `jpa_user`, `jpa_customer`, `jpa_order`, `jpa_student`, `jpa_course`, `jpa_student_course`                                          |
| V7      | `jpa_inheritance_tables.sql`          | `vehicle`, `payment`, `credit_card_payment`, `bank_transfer_payment`, `computer`, `mobile_phone`, `dog`, `cat`, `animal_seq`                       |
| V8      | `jpa_other_tables.sql`                | `jpa_order_item` (composite key), `product` (soft delete + audit columns)                                                                          |
| V9      | `stored_procedures.sql`               | 3 functions: `get_total_employees`, `get_employee_count_by_dept`, `get_dept_salary_stats`                                                          |
| V10     | `additional_columns.sql`              | `priority` column on `product`, new table `stock_item`                                                                                             |
| V11     | `note_table_and_product_unique.sql`   | `note` table, `UNIQUE (name)` on `product` (the upsert needs it)                                                                                   |
| V12     | `fix_sequences_and_priority_case.sql` | Moves the `departments`/`employees` sequences past the seeded ids; writes `product.priority` in lowercase, as `PriorityConverter` expects          |
| V13     | `dept_stats_procedure.sql`            | `proc_dept_salary_stats`, a real `PROCEDURE` with 1 `IN` and 3 `OUT` parameters                                                                     |
| V14     | `employee_version_column.sql`         | `version` column on `employees` for optimistic locking                                                                                             |
| V15     | `priority_default_and_delivery_seed.sql` | Column default of `product.priority` (and the rows that got it) in lowercase too; a fourth rating for Sushi Star, so that Q10 has an answer                                |

</details>

Hibernate's own table creation is switched off (`ddl-auto: none`), because two tools changing one schema would drift apart. Whether the entities still match the migrated tables is checked by [`SchemaIT`](src/test/java/com/learning/database/SchemaIT.java).

---

<a id="4-sql-interview-query-problems"></a>
## <span style="color:hsl(312,80%,58%)">4. 🗄️ <a name="h-04-sql-interview-query-problems"><img src="images/icons/heading/README/04-sql-interview-query-problems.svg" height="36" align="middle" alt="SQL Interview Query Problems"></a></span>

Run these from `interview-queries.sql`, or paste them from here. The original questions used Oracle syntax (`VARCHAR2`, `NUMBER`, `ROWNUM`); everything below is PostgreSQL.

<a id="q1"></a>
### <span style="color:hsl(89,80%,58%)">Q1 — Employee & Department Problem</span>

**Tables:** `employees`, `departments`

```sql
-- All employees with their department name
SELECT e.first_name, e.last_name, d.dept_name
FROM employees e
JOIN departments d ON e.dept_id = d.dept_id;

-- Number of employees per department
SELECT d.dept_name, COUNT(*) AS num_employees
FROM employees e
JOIN departments d ON e.dept_id = d.dept_id
GROUP BY d.dept_name;

-- Highest salary across all departments
SELECT MAX(salary) AS highest_salary
FROM employees;

-- Highest salary per department
SELECT d.dept_name, MAX(e.salary) AS highest_salary
FROM employees e
JOIN departments d ON e.dept_id = d.dept_id
GROUP BY d.dept_name;
```

The counts are Engineering 4, Marketing 2, Sales 3 and HR 1. A department without employees would be missing from the list, because an inner `JOIN` drops it. To show it with 0, start from `departments`, use `LEFT JOIN employees` and count `e.emp_id` instead of `*`.

<a id="q2"></a>
### <span style="color:hsl(227,80%,58%)">Q2 — Find Departments with More Than X Employees</span>

This needs `HAVING`, not `WHERE`. The reason is the order in which a query is evaluated, which is not the order in which you write it:

<img src="images/diagrams/readme-03-find-departments-with-more-than-x-employees.jpg" width="360" alt="Find Departments with More Than X Employees">

`WHERE` runs before the rows are grouped, so there is no count to compare yet. `HAVING` runs after:

```sql
-- WRONG: aggregate functions are not allowed in WHERE
SELECT dept_id, COUNT(*)
FROM employees
WHERE COUNT(*) > 2
GROUP BY dept_id;

-- CORRECT
SELECT dept_id, COUNT(*) AS num_employees
FROM employees
GROUP BY dept_id
HAVING COUNT(*) > 2;  -- Engineering (4) and Sales (3)
```

The same order explains two more classic questions. A column alias from `SELECT` can't be used in `WHERE`, because it doesn't exist yet. And you can't filter on a window function in the same query, which is why Q4 needs a subquery.

<a id="q3"></a>
### <span style="color:hsl(4,80%,58%)">Q3 — ROW_NUMBER() vs RANK() vs DENSE_RANK()</span>

`GROUP BY` turns many rows into one. A **window function** keeps every row and adds a value computed from the rows around it. `OVER (ORDER BY salary DESC)` says in which order to look at them; an optional `PARTITION BY` would start again for each group.

The three ranking functions differ only when two rows are equal:

<img src="images/tables/README/the-three-ranking-functions-differ-only-when-two-r.webp" width="700" alt="Table: The three ranking functions differ only when two rows are equal (ROW_NUMBER(), RANK(), DENSE_RANK())">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: The three ranking functions differ only when two rows are equal -->
| Function       | Rows with equal values                | Next number after a tie |
|----------------|---------------------------------------|-------------------------|
| `ROW_NUMBER()` | different numbers, in arbitrary order | continues               |
| `RANK()`       | same number                           | skips (1, 2, 2, **4**)  |
| `DENSE_RANK()` | same number                           | no gap (1, 2, 2, **3**) |

</details>

The table `emp_test` has such a tie on purpose: B and C both earn 4000.

```sql
SELECT
    emp_name,
    salary,
    ROW_NUMBER()  OVER (ORDER BY salary DESC) AS row_num,
    RANK()        OVER (ORDER BY salary DESC) AS rnk,
    DENSE_RANK()  OVER (ORDER BY salary DESC) AS dense_rnk
FROM emp_test
ORDER BY salary DESC, emp_name;
```

```
emp_name | salary | row_num | rnk | dense_rnk
---------+--------+---------+-----+-----------
A        |  5000  |    1    |  1  |     1
B        |  4000  |    2    |  2  |     2
C        |  4000  |    3    |  2  |     2      ← tie with B (their row_num could be swapped)
D        |  3000  |    4    |  4  |     3
```

<a id="q4"></a>
### <span style="color:hsl(142,80%,58%)">Q4 — Find the Nth Highest Salary</span>

Rank the salaries, then keep the rank you want. `DENSE_RANK()` is the right one, because "second highest salary" means the second *different* salary.

```sql
-- N = 2
SELECT emp_name, salary, dense_rnk
FROM (
    SELECT
        emp_name,
        salary,
        DENSE_RANK() OVER (ORDER BY salary DESC) AS dense_rnk
    FROM emp_test
) ranked
WHERE dense_rnk = 2;
-- B and C, both with 4000
```

The often-seen `MAX(salary)` of everything below the `MAX(salary)` works for the 2nd place only, and gets one level deeper for every further N.

<a id="q5"></a>
### <span style="color:hsl(279,80%,58%)">Q5 — Nth Highest Salary with Index</span>

If you need only the salary and not the people, let an index do the work. V3 created one: `CREATE INDEX idx_emp_test_salary_desc ON emp_test (salary DESC)`.

```sql
-- N = 2: skip N - 1 different salaries, take the next one
SELECT DISTINCT salary
FROM emp_test
ORDER BY salary DESC
OFFSET 1 LIMIT 1;
-- 4000
```

On a large table PostgreSQL reads the index from the top and stops after a few entries. We checked this with 200,000 rows and N = 2: it read 3 of them. (On the 4 rows of `emp_test` it may simply scan the table, which is just as fast.)

You will also meet an older version of this query, derived from Oracle's `ROWNUM`: take the top N, then their `MIN`.

```sql
SELECT MIN(salary) AS nth_highest_salary
FROM (SELECT DISTINCT salary FROM emp_test ORDER BY salary DESC LIMIT 2) top_n;
```

It has a trap. If there are fewer than N different salaries, it returns the lowest one instead of nothing. Ask it for the 10th highest here and it answers 3000.

<a id="q6"></a>
### <span style="color:hsl(57,80%,50%)">Q6 — Pivot Table (Rows → Columns)</span>

`scores` holds one row per student and subject. The goal is one row per student with a column for each subject.

```sql
SELECT
    name,
    MAX(CASE WHEN subject = 'Math'    THEN score END) AS math,
    MAX(CASE WHEN subject = 'Science' THEN score END) AS science,
    MAX(CASE WHEN subject = 'English' THEN score END) AS english
FROM scores
GROUP BY name
ORDER BY name;
```

```
name  | math | science | english
------+------+---------+---------
Aarav |  85  |   90    |   78
Priya |  92  |   88    |   95
Rahul |  70  |   65    |   80
```

Each `CASE` returns the score for one subject and `NULL` for the others. `MAX` ignores the `NULL`s, so it picks the one score that is left. It is there because of a rule: in a `GROUP BY` query, every selected column must be grouped or wrapped in an aggregate function.

<a id="q7"></a>
### <span style="color:hsl(194,80%,58%)">Q7 — Swap Two Columns Without a Temp Table</span>

```sql
UPDATE employees
SET col_a = col_b,
    col_b = col_a;

-- Verify; running the UPDATE again swaps them back
SELECT emp_id, first_name, col_a, col_b FROM employees LIMIT 3;
```

This works because standard SQL computes every right-hand side from the *old* row before it assigns anything.

> **Not on MySQL.** It assigns from left to right, so `col_b` receives the value `col_a` has just been given, and both columns end up the same (tested on MySQL 8.4).

<a id="q8"></a>
### <span style="color:hsl(332,80%,58%)">Q8 — NTILE() Function</span>

`NTILE(N)` sorts the rows and deals them into N buckets of equal size, as far as that is possible. Typical uses are quartiles and percentiles.

```sql
SELECT
    first_name,
    salary,
    NTILE(4) OVER (ORDER BY salary DESC) AS quartile   -- 1 = top earners
FROM employees
ORDER BY salary DESC;
```

With 10 employees and 4 buckets, the first two buckets get 3 rows and the last two get 2.

<a id="q9"></a>
### <span style="color:hsl(109,80%,58%)">Q9 — LAG() and LEAD() Functions</span>

`LAG` reads a value from the previous row and `LEAD` from the next one. Without them you would have to join the table with itself.

```sql
SELECT
    first_name,
    salary,
    LAG(first_name)  OVER (ORDER BY salary DESC) AS prev_emp_name,
    LAG(salary)      OVER (ORDER BY salary DESC) AS prev_salary,
    LEAD(first_name) OVER (ORDER BY salary DESC) AS next_emp_name,
    LEAD(salary)     OVER (ORDER BY salary DESC) AS next_salary
FROM employees
ORDER BY salary DESC;
```

The first 4 rows:

```
first_name | salary    | prev_emp_name | prev_salary | next_emp_name | next_salary
-----------+-----------+---------------+-------------+---------------+-------------
Eve        | 90000.00  | (null)        | (null)      | Frank         | 85000.00
Frank      | 85000.00  | Eve           | 90000.00    | Alice         | 80000.00
Alice      | 80000.00  | Frank         | 85000.00    | Bob           | 75000.00
Bob        | 75000.00  | Alice         | 80000.00    | Henry         | 70000.00
```

<a id="q10"></a>
### <span style="color:hsl(247,80%,58%)">Q10 — Find Restaurants with ≥ 4 Ratings and Never Rated Below 4</span>

"Never below 4" sounds like a condition on every row, but it is one on the group: the *lowest* rating must be at least 4.

```sql
SELECT
    restaurant,
    COUNT(*)    AS total_ratings,
    MIN(rating) AS min_rating
FROM deliveries
GROUP BY restaurant
HAVING COUNT(*) >= 4
   AND MIN(rating) >= 4;
```

```
restaurant  | total_ratings | min_rating
------------+---------------+------------
Sushi Star  |       4       |     4
```

Pizza Palace has good ratings, but only 3 of them. Burger Barn and Taco Town have too few, and each has one below 4.

---

<a id="5-spring-data-jpa-concepts"></a>
## <span style="color:hsl(24,80%,58%)">5. 🗄️ <a name="h-05-spring-data-jpa-concepts"><img src="images/icons/heading/README/05-spring-data-jpa-concepts.svg" height="36" align="middle" alt="Spring Data JPA Concepts"></a></span>

The topics follow the life of your data. First how [tables become classes](#5-1), then how to [read](#5-9) them, how to [write](#5-14) them, what happens when [several transactions](#5-17) do that at once, and finally the layers [below JPA](#5-19). Each topic links to its code. Call the matching endpoint from [section 8](#8-rest-api-endpoints) and watch the SQL in the log.

<a id="5-1"></a>
### <span style="color:hsl(162,80%,58%)">5.1 JPA, Hibernate and Spring Data</span>

Three names are often used as if they meant the same thing:

- **JPA** is a specification: annotations such as `@Entity` and interfaces such as `EntityManager`, all in `jakarta.persistence.*`. It contains no working code.
- **Hibernate** (`org.hibernate.*`) implements it. It turns your calls into SQL and rows into objects. EclipseLink is another implementation.
- **Spring Data JPA** sits on top and writes the repositories for you. You declare a method such as `findByLastName` in an interface, and it derives the query from the name.

Two Hibernate terms appear in almost every section below. The **persistence context** (also called first-level cache) holds every entity loaded in the current transaction; one row is always one object. At the end of the transaction, Hibernate compares these objects with what it loaded and writes the changes. That is **dirty checking**: you change a field, and the `UPDATE` happens without a `save()`. Sending the pending changes to the database is called a **flush**.

A repository interface collects its methods from its parents:

```
CrudRepository                 save, findById, findAll, deleteById, count
PagingAndSortingRepository     findAll(Sort), findAll(Pageable)
QueryByExampleExecutor         findAll(Example)
JpaRepository                  all of the above + flush, saveAndFlush, deleteAllInBatch
JpaSpecificationExecutor       findAll(Specification), added separately when needed
```

Extend [`JpaRepository`][JpaRepository] and you have everything except specifications ([5.11](#5-11)). Prefer JPA annotations, and use Hibernate's own ones, such as [`@SQLDelete`][SQLDelete] or [`@Formula`][Formula], where JPA has no equivalent.

<a id="5-2"></a>
### <span style="color:hsl(299,80%,58%)">5.2 Relationships</span>

In a database, a relationship is a foreign key in **one** of the two tables. In Java, both classes can point at each other. JPA has to know which of the two references stands for the foreign key, and calls it the **owning side**. The other one is the **inverse side**, marked with `mappedBy`.

Only the owning side is written to the database. If you set the reference on the inverse side alone, nothing is saved and no error appears. That is why entities have small helper methods that set both, such as [`CustomerEntity.addOrder`](src/main/java/com/learning/database/relationship/entity/CustomerEntity.java). The foreign key columns are drawn in [section 6](#6-database-schema-overview).

<img src="images/tables/README/relationships.webp" width="700" alt="Table: Relationships (@OneToOne, @OneToMany / @ManyToOne, @ManyToMany)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Relationships -->
| Relationship | Example | Foreign key (owning side) | Inverse side |
|---|---|---|---|
| [`@OneToOne`][OneToOne] | user – address | `jpa_user.address_id` | `AddressEntity.user` |
| [`@OneToMany`][OneToMany] / [`@ManyToOne`][ManyToOne] | customer – orders, department – employees | always in the "many" table: `jpa_order.customer_id`, `employees.dept_id` | the collection |
| [`@ManyToMany`][ManyToMany] | students – courses | a third table, `jpa_student_course` | the side with `mappedBy` |

</details>

#### <span style="color:hsl(77,80%,58%)">One to one</span>

```java
// UserEntity, owning side
@JoinColumn(name = "address_id", unique = true)
@OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
private AddressEntity address;

// AddressEntity, inverse side
@OneToOne(mappedBy = "address")
private UserEntity user;
```

[`@JoinColumn`][JoinColumn] names the foreign key column. The unique constraint is what makes this one-to-one: without it, several users could share an address.

The inverse side has a hidden cost. An address row doesn't say whether a user belongs to it, so Hibernate has to look, even if you ask for `LAZY`. Loading 2 addresses on their own runs 3 queries. `findAllWithAddress()` goes from user to address instead and needs one. It uses a `LEFT` join, so users without an address are listed too.

#### <span style="color:hsl(214,80%,58%)">One to many</span>

```java
// CustomerEntity, inverse side
@OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
private List<OrderEntity> orders = new ArrayList<>();

// OrderEntity, owning side
@JoinColumn(name = "customer_id")
@ManyToOne(fetch = FetchType.LAZY)
private CustomerEntity customer;
```

[5.3](#5-3) explains `cascade` and `orphanRemoval`, [5.9](#5-9) explains `fetch`.

#### <span style="color:hsl(352,80%,58%)">Many to many</span>

Neither table can hold the key, because each student has many courses and each course many students. So the pairs get a table of their own, described by [`@JoinTable`][JoinTable] on the owning side:

```java
// StudentEntity, owning side
@ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.LAZY)
@JoinTable(
    name = "jpa_student_course",
    joinColumns        = @JoinColumn(name = "student_id"),
    inverseJoinColumns = @JoinColumn(name = "course_id")
)
private Set<CourseEntity> courses = new LinkedHashSet<>();

// CourseEntity, inverse side
@ManyToMany(mappedBy = "courses", fetch = FetchType.LAZY)
private List<StudentEntity> students = new ArrayList<>();
```

Hibernate writes the join table for you when `courses` changes. **Use a `Set` on the owning side.** With a `List`, Hibernate can't tell which rows changed, so it deletes all of the student's rows and inserts them again. Enrolling a student with 2 courses in a third took 1 `DELETE` and 3 `INSERT`s with a `List`, and 1 `INSERT` with a `Set`.

If the pair needs data of its own, such as an enrolment date, map the join table as an entity instead.

**Code:** [`relationship/`](src/main/java/com/learning/database/relationship) · **Test:** [`RelationshipIT`](src/test/java/com/learning/database/RelationshipIT.java)

<a id="5-3"></a>
### <span style="color:hsl(129,80%,58%)">5.3 Cascade and orphan removal</span>

Saving a customer should save the new orders in it as well. `cascade` says which operations on the parent are passed on to its children:

<img src="images/tables/README/cascade-and-orphan-removal.webp" width="700" alt="Table: Cascade and orphan removal (PERSIST, MERGE, REMOVE, REFRESH, DETACH, ALL)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Cascade and orphan removal -->
| [`CascadeType`][CascadeType] | Passed on to the children |
|---|---|
| `PERSIST` | saving a new parent |
| `MERGE` | merging a detached parent (what `save()` does for an existing one) |
| `REMOVE` | deleting the parent |
| `REFRESH` | reloading the parent from the database |
| `DETACH` | removing the parent from the persistence context |
| `ALL` | all of these |

</details>

Use `ALL` only when the children belong to one parent, as orders belong to a customer. On a many-to-many relationship, `REMOVE` (and so `ALL`) would delete a student's courses together with the student, although others attend them too.

`orphanRemoval = true` covers another case: the parent stays, but a child is taken out of its collection.

<img src="images/tables/README/cascadetype-remove-orphanremoval-true.webp" width="700" alt="Table: CascadeType.REMOVE, orphanRemoval = true (Triggered by, Deletes)">

<details><summary>Table as text (to search, copy and use the links)</summary>

| | `CascadeType.REMOVE` | `orphanRemoval = true` |
|---|---|---|
| Triggered by | deleting the parent | removing a child from the parent's collection |
| Deletes | all its children | that one child |

</details>

```java
// inside a transaction
CustomerEntity customer = customerRepository.findByIdWithOrders(2L).orElseThrow();
customer.removeOrder(customer.getOrders().get(0));   // orphanRemoval: DELETE for this order

customerRepository.delete(customer);                 // REMOVE: DELETE for the rest, then the customer
```

To try it, use order 3 of customer 2: `DELETE /api/relationships/customers/2/orders/3`. Orders 1 and 2 have rows in `jpa_order_item`, so the database refuses to delete them and you get a `409`.

<a id="5-4"></a>
### <span style="color:hsl(267,80%,58%)">5.4 Composite keys</span>

An order item has no `id` column. The order and the product code together identify it, so the primary key is the pair `(order_id, product_code)`. In Java, that pair becomes a class of its own, marked [`@Embeddable`][Embeddable], and the entity uses it as its [`@EmbeddedId`][EmbeddedId]:

```java
@Embeddable
@EqualsAndHashCode                                  // Lombok; also a no-arg constructor
public class OrderItemId implements Serializable {
    private Long orderId;
    private String productCode;
}

@Entity
public class OrderItemEntity {
    @EmbeddedId
    private OrderItemId id;
    private Integer quantity;
    private BigDecimal price;
}
```

The key class must have `equals()` and `hashCode()`, because Hibernate uses it to find the entity in the persistence context. It must also be `Serializable`. A table that refers to such a pair needs a foreign key with two columns, which you map with `@JoinColumns` and one `@JoinColumn` for each.

The repository takes the key class as its ID type. Derived queries can look inside it:

```java
public interface OrderItemRepository extends JpaRepository<OrderItemEntity, OrderItemId> {
    List<OrderItemEntity> findById_OrderId(Long orderId);
}

repository.findById(new OrderItemId(1L, "LAP-001"));
```

[`@IdClass`][IdClass] is the alternative. It repeats the key fields in both the entity and the key class, so `@EmbeddedId` is usually simpler.

**Code:** [`embeddable/`](src/main/java/com/learning/database/embeddable)

<a id="5-5"></a>
### <span style="color:hsl(44,80%,58%)">5.5 Inheritance</span>

Java has class hierarchies, a relational database has only tables. JPA offers four ways to store one in the other, and this module has an example of each. Two questions decide between them:

<img src="images/diagrams/readme-04-inheritance.jpg" width="859" alt="Inheritance">

<img src="images/tables/README/inheritance.webp" width="700" alt="Table: Inheritance (@MappedSuperclass, SINGLE_TABLE, JOINED, TABLE_PER_CLASS)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Inheritance -->
| Strategy | Tables | A query for the parent type | Subclass columns `NOT NULL`? |
|---|---|---|---|
| [`@MappedSuperclass`][MappedSuperclass] | one per subclass | not possible | yes |
| `SINGLE_TABLE` | one for all | one table, the fastest | not directly |
| `JOINED` | parent + one per subclass | joins every child table | yes |
| `TABLE_PER_CLASS` | one per subclass | `UNION ALL` over all of them | yes |

</details>

#### <span style="color:hsl(182,80%,58%)">@MappedSuperclass: shared fields only</span>

```
computer     (id, brand, name, os)
mobile_phone (id, brand, name, color)
```

`DeviceBase` is not an entity, just a place to write common fields once. It has no table, so you can't query "all devices" and no foreign key can point to one. This is the usual choice for technical fields such as the audit columns in [5.14](#5-14).

#### <span style="color:hsl(319,80%,58%)">SINGLE_TABLE: everything in one table</span>

```
vehicle (id, dtype, brand, model, num_doors, engine_capacity_cc)
```

```java
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "dtype")
public abstract class VehicleEntityInheritanceType { ... }

@DiscriminatorValue("Car")
public class CarEntity extends VehicleEntityInheritanceType { private Integer numDoors; }
```

The **discriminator** column `dtype` says which class a row belongs to. Every query reads one table, which makes this the fastest strategy. The price is that `num_doors` has to allow `NULL`, because motorcycles have none. A `CHECK` constraint on `dtype` could still enforce it for cars.

#### <span style="color:hsl(97,80%,58%)">JOINED: a table for each class</span>

```
payment               (id, amount, payment_date, dtype)
credit_card_payment   (id → payment.id, card_number, card_holder)
bank_transfer_payment (id → payment.id, bank_name, account_number)
```

The common columns are in the parent table, the special ones in a child table that shares its primary key ([`CreditCardPaymentEntity`](src/main/java/com/learning/database/inheritance/entity/CreditCardPaymentEntity.java) names it with `@PrimaryKeyJoinColumn`). Every column can be `NOT NULL`. In return, loading a credit card payment joins two tables, and loading "any payment" joins all three.

#### <span style="color:hsl(234,80%,58%)">TABLE_PER_CLASS: complete, separate tables</span>

```
dog (id, name, breed)
cat (id, name, color)
```

The tables look like those of `@MappedSuperclass`, but `AnimalEntityInheritanceType` *is* an entity, so you can query all animals. Hibernate then has to combine the tables, even when you look up a single id:

```sql
select … from (
    select id, name, color, cast(null as varchar) as breed, 1 as clazz_ from cat
    union all
    select id, name, cast(null as varchar) as color, breed, 2 as clazz_ from dog
) where id = ?
```

For that lookup to have one answer, a dog and a cat must never share an id. So both tables take their ids from one sequence, `animal_seq`, and can't use an identity column.

**Code:** [`inheritance/`](src/main/java/com/learning/database/inheritance)

<a id="5-6"></a>
### <span style="color:hsl(12,80%,58%)">5.6 Converters</span>

How should the enum `Priority { LOW, NORMAL, HIGH }` be stored? By default JPA stores the position: 0, 1, 2. Insert a new constant in the middle and every existing row changes its meaning. [`EnumType.STRING`][EnumType] stores the name instead, which breaks when you rename a constant.

An [`AttributeConverter`][AttributeConverter] lets you decide yourself. Each constant carries its database value, and the converter translates:

```java
public enum Priority {
    LOW("low"), NORMAL("normal"), HIGH("high");
    ...
}

@Converter(autoApply = true)   // for every field of type Priority
public class PriorityConverter implements AttributeConverter<Priority, String> {

    public String convertToDatabaseColumn(Priority attribute) {
        return attribute == null ? null : attribute.getDbValue();      // HIGH → "high"
    }

    public Priority convertToEntityAttribute(String dbData) {
        return dbData == null ? null : Priority.fromDbValue(dbData);   // "high" → HIGH
    }
}
```

Without `autoApply`, you put [`@Convert(converter = PriorityConverter.class)`][Convert] on each field that needs it.

The converter also runs on query parameters, but not on SQL you write yourself. This project got that wrong twice. V10 stored `'HIGH'` in capitals, so `findByPriority(HIGH)`, which searches for `'high'`, found nothing until V12 corrected the rows. The column's default value stayed `'NORMAL'` until V15.

**Code:** [`product/converter/`](src/main/java/com/learning/database/product/converter)

<a id="5-7"></a>
### <span style="color:hsl(149,80%,58%)">5.7 Computed fields</span>

Sometimes an entity should have a value that no column holds, such as the number of employees in a department. [`@Formula`][Formula] maps a field to a piece of SQL:

```java
// DepartmentEntity
@Formula("(SELECT COUNT(*) FROM employees e WHERE e.dept_id = dept_id)")
private Integer employeeCount;
```

Hibernate puts the expression into the `SELECT` list and adds the table alias to `dept_id`:

```sql
select de1_0.dept_id, de1_0.dept_name,
       (SELECT COUNT(*) FROM employees e WHERE e.dept_id = de1_0.dept_id)
from departments de1_0
```

Things to know:

- Write column names (`dept_id`), not field names, and put a subquery in parentheses.
- The value is as old as the entity. It doesn't change when you add an employee in Java.
- You can use the field in JPQL, for example `WHERE d.employeeCount > 2`. Hibernate repeats the whole subquery there.
- It runs for every department you load, whether you need the number or not. For an expensive one, prefer a projection ([5.10](#5-10)).

<a id="5-8"></a>
### <span style="color:hsl(287,80%,58%)">5.8 JSON without endless loops</span>

A department has employees, and each employee has a department. Turned into JSON naively, that never ends. Jackson needs to know where to stop, and there are two ways to tell it.

For **one-to-many**, one side is clearly the parent. Mark the two ends as a pair:

```java
// DepartmentEntity: written to JSON
@JsonManagedReference("dept-employee")
private List<EmployeeEntity> employees;

// EmployeeEntity: left out
@JsonBackReference("dept-employee")
private DepartmentEntity department;
```

```json
{ "deptId": 1, "deptName": "Engineering",
  "employees": [ { "empId": 1, "firstName": "Alice", … } ] }
```

The cost is that an employee's JSON never contains the department, whichever endpoint returns it.

For **many-to-many** that is too strict: you want a student with courses *and* a course with students. [`@JsonIgnoreProperties`][JsonIgnoreProperties] stops one level later. It leaves out a property only for objects reached through this field:

```java
// StudentEntity
@JsonIgnoreProperties("students")          // courses in here, without their students
private Set<CourseEntity> courses;

// CourseEntity
@JsonIgnoreProperties("courses")           // students in here, without their courses
private List<StudentEntity> students;
```

Both are only about the shape of the JSON. They don't load anything: a lazy collection still has to be fetched before it is serialized, which is the next topic. In a larger application you would return DTOs and need neither.

<a id="5-9"></a>
### <span style="color:hsl(64,80%,50%)">5.9 Fetching and the N+1 problem</span>

Loading a department should not drag in all its employees, unless you need them. So every relationship has a fetch type:

<img src="images/tables/README/fetching-and-the-n-1-problem.webp" width="700" alt="Table: Fetching and the N+1 problem (LAZY, EAGER)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Fetching and the N+1 problem -->
| [`FetchType`][FetchType] | Related data is loaded | Default for |
|---|---|---|
| `LAZY` | on first access | [`@OneToMany`][OneToMany], [`@ManyToMany`][ManyToMany] |
| `EAGER` | always, together with the entity | [`@ManyToOne`][ManyToOne], [`@OneToOne`][OneToOne] |

</details>

This project sets `LAZY` on the to-one relationships too, because an `EAGER` one can't be switched off again where you don't need it.

With `LAZY`, a simple getter can run a query. Two problems follow from that.

**Outside a transaction it fails.** The getter needs an open Hibernate session, otherwise it throws a [`LazyInitializationException`][LazyInitializationException]. Spring Boot hides this by default: `spring.jpa.open-in-view` keeps the session open until the response is written. This project sets it to `false`. The setting would hold a database connection for the whole request and let queries run unnoticed while the JSON is written. It is better to load what you need on purpose.

**In a loop it is slow.** This is the N+1 problem: one query for the list, and one more for each of its N entries.

```java
List<DepartmentEntity> departments = departmentRepository.findAll();
for (DepartmentEntity d : departments) {
    d.getEmployees().size();
}
```

<img src="images/diagrams/readme-05-fetching-and-the-n-1-problem.jpg" width="1000" alt="Fetching and the N+1 problem">

There are four remedies. The first two load everything in one query, so there is nothing lazy left to load.

**`JOIN FETCH`** says it in the query itself:

```java
@Query("SELECT d FROM DepartmentEntity d LEFT JOIN FETCH d.employees")
List<DepartmentEntity> findAllWithEmployees();
```

**[`@EntityGraph`][EntityGraph]** says it next to the method. The method name can still define the query, so you don't have to write JPQL. You either list the fields or refer to a graph declared on the entity:

```java
@EntityGraph(attributePaths = {"department"})
Page<EmployeeEntity> findAll(Pageable pageable);

@EntityGraph("Employee.withDepartment")                    // @NamedEntityGraph on EmployeeEntity
List<EmployeeEntity> findByFirstNameContaining(String name);
```

The other two keep the collection lazy but load it for many parents at once. They are Hibernate annotations on the collection and help everywhere, without touching a query.

**[`@BatchSize(size = 20)`][BatchSize]** loads the collections of up to 20 waiting departments when you access the first one. `DepartmentEntity` has it, so the loop above really runs 2 queries here, not 5:

```sql
select … from employees where dept_id = any (?)     -- ? = [1, 2, 3, 4]
```

**[`@Fetch(FetchMode.SUBSELECT)`][Fetch]** loads the collections of *all* departments from the original query, by repeating that query as a subselect. It is an alternative to `@BatchSize`, so choose one; a comment in `DepartmentEntity` shows where it would go.

<img src="images/tables/README/remedy-extra-queries-for-n-parents-choose-it-when.webp" width="700" alt="Table: Remedy, Extra queries for N parents, Choose it when (none, JOIN FETCH, @EntityGraph, @BatchSize(size = 20), @Fetch(SUBSELECT))">

<details><summary>Table as text (to search, copy and use the links)</summary>

| Remedy | Extra queries for N parents | Choose it when |
|---|---|---|
| none | N | you rarely touch the collection |
| `JOIN FETCH` | 0 | one query needs the data, and you write JPQL anyway |
| `@EntityGraph` | 0 | the same, with a derived query method |
| `@BatchSize(size = 20)` | N / 20, rounded up | you want a safety net for all queries |
| `@Fetch(SUBSELECT)` | 1 | you usually need the collections of all parents |

</details>

A join repeats the department's columns for every employee. Fetching one collection that way is fine. Fetching two in the same query multiplies their rows.

Can you combine a fetch with paging? For a to-one relationship, yes, as `findAll(Pageable)` above does. For a collection, the limit must count departments and not joined rows. Hibernate 7.4 solves that on PostgreSQL by limiting the departments in a subquery. Older versions read everything and cut the page in memory, with a warning in the log.

**Code:** [`DepartmentRepository`](src/main/java/com/learning/database/employee/repository/DepartmentRepository.java), [`EmployeeRepository`](src/main/java/com/learning/database/employee/repository/EmployeeRepository.java), [`DepartmentEntity`](src/main/java/com/learning/database/employee/entity/DepartmentEntity.java)

<a id="5-10"></a>
### <span style="color:hsl(202,80%,58%)">5.10 Projections</span>

If you only want to show names, don't load whole entities. A **projection** selects just the columns you need. It also skips the persistence context, so there is no dirty checking. There are three kinds:

**An interface**, for which Spring creates the objects. The getters match the column aliases:

```java
public interface EmployeeNameView {
    String getFirstName();
    String getLastName();

    @Value("#{target.firstName + ' ' + target.lastName}")
    String getFullName();
}

@Query("SELECT e.firstName AS firstName, e.lastName AS lastName FROM EmployeeEntity e")
List<EmployeeNameView> findEmployeeNames();
```

**A record**, created by the query itself. It is an ordinary class, easy to test and to pass around:

```java
public record EmployeeSummaryDTO(String firstName, String lastName, BigDecimal salary) { ... }

@Query("""
       SELECT new com.learning.database.employee.projection.EmployeeSummaryDTO(e.firstName, e.lastName, e.salary)
       FROM EmployeeEntity e""")
List<EmployeeSummaryDTO> findEmployeeSummaries();
```

**A [`Tuple`][Tuple]**, for results that don't deserve a class. You ask for each value by alias and type:

```java
@Query("SELECT e.empId AS id, e.firstName AS firstName, e.salary AS salary FROM EmployeeEntity e")
List<Tuple> findEmployeeTuples();

Integer id = tuple.get("id", Integer.class);
```

The compiler checks neither. A misspelled alias or a wrong type, such as `Long.class` here, fails only when the line runs. Prefer the record by default.

**Code:** [`employee/projection/`](src/main/java/com/learning/database/employee/projection)

<a id="5-11"></a>
### <span style="color:hsl(339,80%,58%)">5.11 Dynamic queries with Specification</span>

A search form has several fields, and the user fills in only some of them. Writing one query for every combination is hopeless. A [`Specification`][Specification] is one condition as an object, and you combine the ones you need:

```java
Specification<ProductEntity> spec = ProductSpecification.isNotDeleted()
        .and(ProductSpecification.hasCategory(category))
        .and(ProductSpecification.priceBetween(minPrice, maxPrice))
        .and(ProductSpecification.nameContains(keyword));
return productRepository.findAll(spec);
```

Each condition is a small function. `cb.conjunction()` means "always true", so an empty field doesn't filter anything:

```java
public static Specification<ProductEntity> hasCategory(String category) {
    return (root, query, cb) ->
        category == null ? cb.conjunction()
                         : cb.equal(root.get("category"), category);
}
```

`root` is the entity in the `FROM` clause, `cb` (the `CriteriaBuilder`) creates conditions, and `query` is the whole query, rarely needed. The repository must also extend [`JpaSpecificationExecutor`][JpaSpecificationExecutor].

The values become bind parameters, so SQL injection is not possible. `LIKE` still has its own special characters, though: a user who searches for `50%` means the percent sign. `nameContains` therefore escapes `%` and `_`. Derived methods such as `findByFirstNameContaining` do this by themselves, a hand-built `cb.like` doesn't.

If the conditions are always the same, a method name or [`@Query`][Query] is simpler.

**Code:** [`ProductSpecification`](src/main/java/com/learning/database/product/specification/ProductSpecification.java)

<a id="5-12"></a>
### <span style="color:hsl(117,80%,58%)">5.12 Dynamic queries with Query By Example</span>

For simple searches there is an even shorter way: fill in an entity as an example, and Spring searches for rows like it.

```java
EmployeeEntity probe = new EmployeeEntity();
probe.setFirstName("ali");

ExampleMatcher matcher = ExampleMatcher.matchingAll()
        .withMatcher("firstName", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
        .withIgnoreNullValues()
        .withIgnorePaths("empId", "salary", "colA", "colB");

employeeRepository.findAll(Example.of(probe, matcher));   // WHERE lower(first_name) LIKE '%ali%'
```

The [`ExampleMatcher`][ExampleMatcher] says how to compare. Fields that are `null` are ignored. That is the default, but watch out for primitive fields: an `int` in the entity is never `null` and would search for 0.

<img src="images/tables/README/dynamic-queries-with-query-by-example.webp" width="700" alt="Table: Dynamic queries with Query By Example (withIgnoreCase(&quot;field&quot;), withStringMatcher(CONTAINING), withIgnorePaths(&quot;field&quot;), withIncludeNullValues())">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Dynamic queries with Query By Example -->
| Matcher method | Effect |
|---|---|
| `withIgnoreCase("field")` | compare without upper and lower case |
| `withStringMatcher(CONTAINING)` | `LIKE '%value%'` for all text fields |
| `withIgnorePaths("field")` | leave this field out |
| `withIncludeNullValues()` | a `null` field means `IS NULL` |

</details>

It can't express ranges ("price between 10 and 20"). For those, use a Specification.

**Code:** [`ProductService.findEmployeesByExample`](src/main/java/com/learning/database/product/service/ProductService.java)

<a id="5-13"></a>
### <span style="color:hsl(254,80%,58%)">5.13 Paging: Page, Slice and Window</span>

Nobody wants 100,000 rows at once. Spring Data offers three ways to return them in portions:

<img src="images/tables/README/paging-page-slice-and-window.webp" width="700" alt="Table: Paging: Page, Slice and Window (Knows, Extra query, Finds its place by, Jump to page 7, Good for)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Paging: Page, Slice and Window -->
| | [`Page`][Page] | [`Slice`][Slice] | [`Window`][Window] (keyset) |
|---|---|---|---|
| Knows | the total and whether there is more | whether there is more | whether there is more |
| Extra query | `COUNT` | none (reads one row more) | none (reads one row more) |
| Finds its place by | skipping rows (`OFFSET`) | skipping rows | the last row you saw |
| Jump to page 7 | yes | yes | no, only onwards |
| Good for | "page 3 of 7" | "load more" | endless lists that change while you read |

</details>

```java
Page<EmployeeEntity>   findAll(Pageable pageable);
Slice<EmployeeEntity>  findByFirstName(String firstName, Pageable pageable);
Window<EmployeeEntity> findTop10By(ScrollPosition position, Sort sort);
```

To walk through all slices, process first and ask `hasNext()` afterwards, or you miss the last one:

```java
Pageable next = PageRequest.of(0, 10, Sort.by("name"));
Slice<ProductEntity> slice;
do {
    slice = productRepository.findByCategoryAndDeletedFalse("Book", next);
    slice.forEach(this::process);
    next = slice.nextPageable();
} while (slice.hasNext());
```

#### <span style="color:hsl(32,80%,58%)">Always sort by something unique</span>

Each page is a separate query. If you sort by salary only and many employees earn the same, the database may order them differently each time. We tried it with 200 equal salaries: walking through all pages returned 210 rows, but only 171 different employees. The other 39 never appeared. So add the id at the end:

```java
Sort.by("salary").descending().and(Sort.by("empId"))
```

#### <span style="color:hsl(169,80%,58%)">The two problems with OFFSET</span>

`OFFSET 1000` makes the database read 1,000 rows and throw them away. The further you scroll, the slower it gets. And if somebody inserts a row on page 1 while you read it, everything moves down by one, and page 2 begins with a row you have already seen.

**Keyset scrolling** solves the second problem completely. It remembers the last row you saw and asks for the rows after it. Spring Data adds the id to the sort by itself:

```java
Sort sort = Sort.by(Sort.Direction.DESC, "salary");
Window<EmployeeEntity> first = employeeRepository.findTop10By(ScrollPosition.keyset(), sort);
if (first.hasNext()) {
    ScrollPosition next = first.positionAt(first.size() - 1);
    Window<EmployeeEntity> second = employeeRepository.findTop10By(next, sort);
}
```

```sql
-- the last row was salary 75000, emp_id 2
WHERE salary < 75000 OR salary = 75000 AND emp_id > 2
ORDER BY salary DESC, emp_id
FETCH FIRST 11 ROWS ONLY
```

**The first problem is not solved by this SQL alone.** With an index on `(salary DESC, emp_id)` you would expect PostgreSQL to jump straight to the cursor. But it can't turn this `OR` into a starting point. We measured it in the middle of a table with 200,000 rows:

<img src="images/tables/README/the-two-problems-with-offset.webp" width="700" alt="Table: The two problems with OFFSET (OFFSET 100000, keyset, as Spring Data writes it, keyset, plus AND salary &lt;= ? (the cursor's salary))">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: The two problems with OFFSET -->
| Query for 10 rows | Rows read and thrown away |
|---|---|
| `OFFSET 100000` | 100,000 |
| keyset, as Spring Data writes it | 99,998 |
| keyset, plus `AND salary <= ?` (the cursor's salary) | almost none |

</details>

The extra condition doesn't change the result, but it gives the index a place to start. For a large table, write the query yourself and add it. (The demo tables are small and have no such index.)

#### <span style="color:hsl(307,80%,58%)">Two traps in the Window API</span>

- `ScrollPosition.offset(n)` means *after* the row with index n. The first window starts at `ScrollPosition.offset()`, and `offset(0)` skips the first row.
- Don't use one repository method for both offset and keyset scrolling. Spring Data JPA 4.1 caches the SQL of the first call and reuses it for the other kind, without the cursor. `ProductRepository` therefore has two methods.

**Code:** [`ProductService`](src/main/java/com/learning/database/product/service/ProductService.java) · **Tests:** [`ProductScrollIT`](src/test/java/com/learning/database/ProductScrollIT.java), [`ProductServiceIT`](src/test/java/com/learning/database/ProductServiceIT.java)

<a id="5-14"></a>
### <span style="color:hsl(84,80%,58%)">5.14 Auditing</span>

Who created this row, and when was it changed last? Spring Data can fill in such fields whenever an entity is saved. They live in a base class ([`@MappedSuperclass`](#5-5)), and `ProductEntity` extends it:

```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class AuditableBase {
    @CreatedBy        private String createdBy;
    @CreatedDate      private LocalDateTime createdDate;
    @LastModifiedBy   private String lastModifiedBy;
    @LastModifiedDate private LocalDateTime lastModifiedDate;
    @Version          private Long version;      // not auditing, see 5.18
}
```

`@EnableJpaAuditing` switches it on, and an `AuditorAware` bean answers the question "who?". Here it always says `system`; a real application would ask Spring Security for the current user.

This works through entity events, so **SQL that doesn't go through an entity isn't audited**. After a bulk update or an upsert ([5.16](#5-16)), `lastModifiedDate` still shows the old date. If you need a complete record, use a database trigger or set the columns in the statement.

**Code:** [`audit/`](src/main/java/com/learning/database/audit)

<a id="5-15"></a>
### <span style="color:hsl(222,80%,58%)">5.15 Soft delete</span>

A soft delete keeps the row and only marks it: `deleted = true`. That is useful when people want things back or when other rows still refer to it. It takes two parts: turning `DELETE` into an `UPDATE`, and hiding the marked rows from queries. Hibernate offers three ways, and the module has one entity for each:

<img src="images/tables/README/soft-delete.webp" width="700" alt="Table: Soft delete (Hides deleted rows, Can show deleted rows, Applies to findById, Turns DELETE into UPDATE, deleted is a field of the entity, Since Hibernate)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Soft delete -->
| | [`@Filter`][Filter] (`ProductEntity`) | [`@SQLRestriction`][SQLRestriction] (`StockItemEntity`) | [`@SoftDelete`][SoftDelete] (`NoteEntity`) |
|---|---|---|---|
| Hides deleted rows | only while you enable it | always | always |
| Can show deleted rows | yes | only with native SQL | only with native SQL |
| Applies to `findById` | **no** | yes | yes |
| Turns `DELETE` into `UPDATE` | with `@SQLDelete` | with `@SQLDelete` | by itself |
| `deleted` is a field of the entity | yes | yes | no, Hibernate manages the column |
| Since Hibernate | – | 6.3 (replaces `@Where`) | 6.4 |

</details>

If deleted simply means gone, take `@SoftDelete`. It is one annotation:

```java
@Entity
@SoftDelete(columnName = "deleted")
public class NoteEntity { ... }
```

`@SQLRestriction` needs the SQL for the delete as well:

```java
@SQLDelete(sql = "UPDATE stock_item SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
public class StockItemEntity { ... }
```

Choose `@Filter` if some screens must show the deleted rows, for example for an administrator. The filter has a parameter, and you switch it on in the current session:

```java
@SQLDelete(sql = "UPDATE product SET deleted = true WHERE id = ? AND version = ?")
@FilterDef(name = "deletedProductFilter", parameters = @ParamDef(name = "isDeleted", type = Boolean.class))
@Filter(name = "deletedProductFilter", condition = "deleted = :isDeleted")
public class ProductEntity extends AuditableBase { ... }

// ProductService
private List<ProductEntity> findAllWithFilter(boolean isDeleted) {
    Session session = entityManager.unwrap(Session.class);
    session.enableFilter("deletedProductFilter").setParameter("isDeleted", isDeleted);
    List<ProductEntity> products = productRepository.findAll();
    session.disableFilter("deletedProductFilter");
    return products;
}
```

The danger is forgetting it: without the filter, every query returns deleted rows too. `ProductRepository` therefore puts the condition into its method names, as in `findByDeletedFalse`.

Whatever you choose, **a deleted row still counts for unique constraints**. Product names are unique, so you can't create a new "Old Keyboard" while the deleted one is there: the answer is `409`. The upsert in the next section brings the old one back instead.

**Code:** [`softdelete/`](src/main/java/com/learning/database/softdelete), [`ProductEntity`](src/main/java/com/learning/database/product/entity/ProductEntity.java)

<a id="5-16"></a>
### <span style="color:hsl(359,80%,58%)">5.16 Bulk updates and upserts</span>

To give a whole department a raise, you could load every employee, change the salary and let Hibernate write one `UPDATE` each. One statement does the same without loading anything:

```java
@Transactional
@Modifying(clearAutomatically = true, flushAutomatically = true)
@Query("UPDATE VERSIONED EmployeeEntity e SET e.salary = e.salary * :multiplier WHERE e.department.deptId = :deptId")
int updateSalaryByDepartment(@Param("deptId") Integer deptId, @Param("multiplier") BigDecimal multiplier);
```

[`@Modifying`][Modifying] tells Spring Data that this is not a `SELECT`. `@Transactional` is needed because your own query methods don't get a transaction automatically.

The statement goes straight to the database, past the persistence context. The other three words deal with what can go wrong there:

- **`clearAutomatically`**: entities you have already loaded still show the old salary. This empties the persistence context, so the next `findById` reads again.
- **`flushAutomatically`**: emptying it would also throw away changes that are not written yet, silently. This writes them first.
- **`VERSIONED`**: a plain bulk `UPDATE` doesn't touch the `@Version` column. Somebody who loaded an employee before the raise could then save the old salary over the new one, and the version check ([5.18](#5-18)) wouldn't notice. `VERSIONED` is Hibernate's addition to JPQL. In plain SQL, write `version = version + 1`.

With `nativeQuery = true` you use table and column names, and annotations such as `@SQLDelete` play no part. `purgeDeletedByCategory` uses that to really delete rows.

#### <span style="color:hsl(137,80%,58%)">Upsert</span>

"Insert it, or update it if it exists" looks like a `findByName` followed by a `save`. But two requests can both find nothing and both insert. PostgreSQL does it in one atomic statement:

```sql
INSERT INTO product (name, price, category, priority, deleted, version)
VALUES (:name, :price, :category, 'normal', false, 0)
ON CONFLICT (name) DO UPDATE SET
    price    = EXCLUDED.price,
    category = EXCLUDED.category,
    deleted  = false,
    version  = product.version + 1
```

`EXCLUDED` is the row that could not be inserted. `ON CONFLICT (name)` needs a unique constraint on that column, which V11 adds. `deleted = false` brings a soft-deleted product back. Without it, the call would report success for a product nobody can see.

#### <span style="color:hsl(274,80%,58%)">Batching for saveAll()</span>

When there are many different rows to write, the trips to the database cost more than the statements. `application.yml` lets Hibernate send up to 50 at a time:

```yaml
spring.jpa.properties.hibernate:
  jdbc.batch_size: 50
  order_inserts: true    # sort by entity type, so that equal statements stay together
  order_updates: true
```

**This has no effect on inserts of entities with `GenerationType.IDENTITY`**, and most entities here use it. The database creates such an id during the insert, so Hibernate has to run each one at once to learn it. Batched inserts need `GenerationType.SEQUENCE`, best with an `allocationSize` such as 50, so that one call to the sequence yields many ids. Or use JDBC ([5.20](#5-20)).

**Code:** [`EmployeeRepository`](src/main/java/com/learning/database/employee/repository/EmployeeRepository.java), [`ProductRepository`](src/main/java/com/learning/database/product/repository/ProductRepository.java) · **Test:** [`BulkUpdateIT`](src/test/java/com/learning/database/BulkUpdateIT.java)

<a id="5-17"></a>
### <span style="color:hsl(52,80%,50%)">5.17 Transactions</span>

A transaction makes several statements one unit: either all of them happen, or none. In Spring you put [`@Transactional`][Transactional] on a method. Spring wraps the object in a proxy that opens a transaction before the method and commits it afterwards. The proxy only sees calls from outside. **If a method calls another method of its own class, the annotation on the second one has no effect.**

The annotation has settings for four questions: what if there already is a transaction, what may it see of others, when does it roll back, and how long may it take?

#### <span style="color:hsl(189,80%,58%)">Propagation: is there already a transaction?</span>

<img src="images/tables/README/propagation-is-there-already-a-transaction.webp" width="860" alt="Table: Propagation: is there already a transaction? (REQUIRED (default), REQUIRES_NEW, SUPPORTS, NOT_SUPPORTED, MANDATORY, NEVER, NESTED)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Propagation: is there already a transaction? -->
| Propagation | Caller has a transaction | Caller has none |
|---|---|---|
| `REQUIRED` *(default)* | join it | start one |
| `REQUIRES_NEW` | pause it and start a separate one | start one |
| `SUPPORTS` | join it | run without |
| `NOT_SUPPORTED` | pause it and run without | run without |
| `MANDATORY` | join it | throw [`IllegalTransactionStateException`][IllegalTransactionStateException] |
| `NEVER` | throw `IllegalTransactionStateException` | run without |
| `NESTED` | set a savepoint and roll back only to that (**not with JPA**, see below) | start one |

</details>

`REQUIRED` is right almost always. The usual reason for `REQUIRES_NEW` is an audit entry: it should say what was attempted, *especially* if the attempt failed. In a joined transaction, the rollback would erase the entry as well.

```java
// TransactionDemoService
@Transactional
public void giveRaiseWithAudit(Integer deptId, BigDecimal multiplier) {
    int updated = employeeRepository.updateSalaryByDepartment(deptId, multiplier);
    auditLogService.log("Salary updated for " + updated + " employees in dept " + deptId);
    // an exception from here on undoes the raise, but not the audit entry
}

// AuditLogService, a different class, so that the call goes through its proxy
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void log(String message) { ... }
```

<img src="images/diagrams/readme-06-propagation-is-there-already-a-transaction.jpg" width="1000" alt="Propagation: is there already a transaction?">

The diagram shows a real audit table. The demo's `log()` only writes a line to the application log.

A paused transaction keeps its connection, so `REQUIRES_NEW` needs a second one from the [pool](#5-21). If many requests do this at once, they can all hold one connection and wait forever for another.

`NESTED` doesn't work with JPA. Inside a transaction, Spring's `JpaTransactionManager` refuses it with a `NestedTransactionNotSupportedException`. A savepoint could undo the rows, but not the entities Hibernate has already changed in memory. With plain JDBC and `JdbcTransactionManager` it works.

#### <span style="color:hsl(327,80%,58%)">Isolation: what may it see of others?</span>

If nobody else used the database, a transaction would never be surprised. The SQL standard names three surprises, each a bit more subtle than the one before:

- **Dirty read:** you see a change that another transaction has not committed. If it rolls back, you have read something that never existed.
- **Non-repeatable read:** you read a row twice and get two different values, because someone committed a change in between.
- **Phantom read:** you run a query twice and get different *rows*, because someone inserted or deleted some in between.

<img src="images/diagrams/readme-07-isolation-what-may-it-see-of-others.jpg" width="1000" alt="Isolation: what may it see of others?">

The isolation level decides which of them you accept. The standard only sets a minimum, and **PostgreSQL is stricter than it has to be**:

<img src="images/tables/README/isolation-what-may-it-see-of-others.webp" width="700" alt="Table: Isolation: what may it see of others? (READ_UNCOMMITTED, READ_COMMITTED (PostgreSQL's default), REPEATABLE_READ, SERIALIZABLE)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Isolation: what may it see of others? -->
| Level | Dirty read | Non-repeatable read | Phantom read |
|---|---|---|---|
| `READ_UNCOMMITTED` | allowed, but never in PostgreSQL | possible | possible |
| `READ_COMMITTED` *(PostgreSQL's default)* | no | possible | possible |
| `REPEATABLE_READ` | no | no | allowed, but never in PostgreSQL |
| `SERIALIZABLE` | no | no | no |

</details>

PostgreSQL treats the first two levels the same. For `REPEATABLE_READ`, it gives the whole transaction one snapshot of the database, so nothing new can appear in it.

A snapshot still leaves one problem, called **write skew**. Two doctors are on call, and at least one must stay. Both ask for the evening off at the same moment. Each transaction looks at its own snapshot, sees two doctors and removes one. They changed different rows, so neither notices the other, and nobody is on call. Only `SERIALIZABLE` detects this.

The two strict levels report a conflict by aborting one of the transactions with SQLSTATE `40001` ("could not serialize access"). **Whoever uses them must be ready to run the transaction again.** The PostgreSQL manual has the [exact rules](https://www.postgresql.org/docs/18/transaction-iso.html).

```java
@Transactional(isolation = Isolation.REPEATABLE_READ, readOnly = true)
public List<EmployeeEntity> repeatableReadExample() { ... }
```

#### <span style="color:hsl(104,80%,58%)">Rollback rules</span>

An exception rolls the transaction back if it is a `RuntimeException` or an `Error`. **After a checked exception, Spring commits.** Both can be changed:

```java
@Transactional(rollbackFor = Exception.class)                       // checked exceptions too
@Transactional(noRollbackFor = IllegalArgumentException.class)      // commit despite this one
```

An exception that you catch inside the method never reaches the proxy, so it doesn't roll anything back either.

#### <span style="color:hsl(242,80%,58%)">Timeout and read-only</span>

`@Transactional(timeout = 3)` gives the transaction 3 seconds. No clock interrupts your Java code, though. Each statement gets the time that is left, and the first database access after the deadline fails: a query with a `TransactionTimedOutException`, a `findById` with a `JpaSystemException`. A slow HTTP call in between runs to its end.

`@Transactional(readOnly = true)` belongs on every method that only reads. It does two things here:

- Hibernate skips dirty checking, which saves memory and time.
- PostgreSQL enforces it: a write fails with `cannot execute UPDATE in a read-only transaction`. So does a row lock.

An application can also use the flag to send such transactions to a read replica, but it has to set up that routing itself.

**Code:** [`transaction/`](src/main/java/com/learning/database/transaction) · **Test:** [`TransactionDemoIT`](src/test/java/com/learning/database/TransactionDemoIT.java)

<a id="5-18"></a>
### <span style="color:hsl(19,80%,58%)">5.18 Locking</span>

Even with transactions, two people can overwrite each other's work. Employee 5 earns 50,000 and is to get two raises:

<img src="images/diagrams/readme-08-locking.jpg" width="817" alt="Locking">

This is a **lost update**, and no error appears anywhere. PostgreSQL's default level `READ_COMMITTED` allows it. There are two ways to prevent it. The *optimistic* one assumes that collisions are rare and only checks for them. The *pessimistic* one makes the others wait.

#### <span style="color:hsl(157,80%,58%)">Optimistic: check before writing</span>

The entity gets a version number, which Hibernate raises with every change:

```java
@Version
private Long version;
```

Every `UPDATE` now says which version it is based on. If someone else was faster, that version is gone and the statement finds no row:

<img src="images/diagrams/readme-09-optimistic-check-before-writing.jpg" width="1000" alt="Optimistic: check before writing">

Hibernate reports the 0 rows as an exception, which reaches your code as Spring's `OptimisticLockingFailureException`. The loser has to read the row again and decide anew. This application answers with `409 Conflict`.

This also works over a longer time, without any open transaction: a web form can carry the version along while a person thinks. The protection has a gap, though. SQL that you write yourself has to raise the version too, as shown in [5.16](#5-16).

`@Version` needs no further annotation. [`@Lock(LockModeType.OPTIMISTIC)`][Lock] is for a rarer case: your transaction only *reads* a row, but its result is valid only if that row hasn't changed by the end. Hibernate then reads the version once more before the commit. `findByEmail` shows it.

#### <span style="color:hsl(294,80%,58%)">Pessimistic: make the others wait</span>

Here the row is locked at the moment you read it:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT e FROM EmployeeEntity e WHERE e.empId = :id")
Optional<EmployeeEntity> findByIdForUpdate(@Param("id") Integer id);
```

<img src="images/diagrams/readme-10-pessimistic-make-the-others-wait.jpg" width="966" alt="Pessimistic: make the others wait">

A lock lives as long as its transaction. Outside of one, Hibernate refuses the query ("No active transaction"). That is why `EmployeeService` wraps these methods. An ordinary `SELECT` doesn't wait: it reads the last committed value.

Two variants of the lock are worth knowing:

- **`FOR NO KEY UPDATE`** is what Hibernate 7 uses on PostgreSQL. The better-known `FOR UPDATE` is a little stronger: it also blocks inserts of rows that *refer to* the locked one, because their foreign key check needs it.
- **`PESSIMISTIC_READ`** becomes `FOR SHARE`. Several transactions can hold it at the same time, and writers wait for all of them. Use it when a row must not change while you work with it. It isn't a safe way to start an update: if two transactions both hold it and both want to write, each waits for the other, and PostgreSQL has to abort one (deadlock).

#### <span style="color:hsl(72,80%,58%)">Which one?</span>

<img src="images/tables/README/which-one.webp" width="700" alt="Table: Which one? (On a conflict, Cost without a conflict, Good for, Watch out for)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Which one? -->
| | Optimistic (`@Version`) | Pessimistic (`@Lock`) |
|---|---|---|
| On a conflict | the later one fails and must retry | the later one waits |
| Cost without a conflict | almost none | a lock and an open transaction |
| Good for | most web applications, few conflicts | many writers on one row, such as a stock counter |
| Watch out for | handling the exception | long transactions and deadlocks |

</details>

Start with `@Version` on every entity that people can edit. Add a lock where conflicts are frequent.

**Code:** [`EmployeeRepository`](src/main/java/com/learning/database/employee/repository/EmployeeRepository.java), [`EmployeeService`](src/main/java/com/learning/database/employee/service/EmployeeService.java) · **Test:** [`EmployeeLockingIT`](src/test/java/com/learning/database/EmployeeLockingIT.java)

<a id="5-19"></a>
### <span style="color:hsl(209,80%,58%)">5.19 Functions and stored procedures</span>

Sometimes the logic already lives in the database. PostgreSQL distinguishes two things, and you call them differently:

<img src="images/tables/README/functions-and-stored-procedures.webp" width="700" alt="Table: Functions and stored procedures (Call, Result, Here)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Functions and stored procedures -->
| | Function | Procedure |
|---|---|---|
| Call | `SELECT get_total_employees()` | `CALL proc_dept_salary_stats(...)` |
| Result | a return value | `OUT` parameters |
| Here | `get_total_employees`, `get_employee_count_by_dept`, `get_dept_salary_stats` (V9) | `proc_dept_salary_stats` (V13) |

</details>

For a **function**, a native query in the repository is all you need. For example:

```java
@Query(nativeQuery = true, value = "SELECT get_employee_count_by_dept(:deptId)")
Integer getCountByDept(@Param("deptId") Integer deptId);
```

JPA's own way is to declare it on an entity and refer to it in the repository with [`@Procedure`][Procedure]. Despite the name, that also works for a function, but Hibernate has to be told. Otherwise it sends a `CALL`, which PostgreSQL rejects:

```java
// EmployeeEntity
@NamedStoredProcedureQuery(
    name = "Employee.getTotalCount",
    procedureName = "get_total_employees",
    hints = @QueryHint(name = "org.hibernate.callableFunction", value = "true")
)

// EmployeeRepository; must be called inside a transaction
@Procedure(name = "Employee.getTotalCount")
Integer getTotalEmployeeCount();
```

For a **procedure** with several `OUT` parameters, use a [`StoredProcedureQuery`][StoredProcedureQuery]:

```java
// ProductService
StoredProcedureQuery query = entityManager.createStoredProcedureQuery("proc_dept_salary_stats");
query.registerStoredProcedureParameter("p_dept_id", Integer.class,    ParameterMode.IN);
query.registerStoredProcedureParameter("p_min_sal", BigDecimal.class, ParameterMode.OUT);
query.registerStoredProcedureParameter("p_max_sal", BigDecimal.class, ParameterMode.OUT);
query.registerStoredProcedureParameter("p_avg_sal", BigDecimal.class, ParameterMode.OUT);
query.setParameter("p_dept_id", deptId);
query.execute();
BigDecimal min = (BigDecimal) query.getOutputParameterValue("p_min_sal");
```

<a id="5-20"></a>
### <span style="color:hsl(347,80%,58%)">5.20 JDBC with JdbcTemplate</span>

Reports, bulk loads and hand-tuned queries gain little from entities. [`JdbcTemplate`][JdbcTemplate] lets you write the SQL and takes care of the rest: connection, statement, exceptions and closing everything. It takes part in the same transactions as JPA.

#### <span style="color:hsl(124,80%,58%)">Reading: three callbacks</span>

You tell it what to do with the rows by passing one of three callbacks:

<img src="images/tables/README/you-tell-it-what-to-do-with-the-rows-by-passing-on.webp" width="700" alt="Table: You tell it what to do with the rows by passing one of three callbacks (RowMapper, ResultSetExtractor, RowCallbackHandler)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: You tell it what to do with the rows by passing one of three callbacks -->
| Callback | You handle | You get | Use it for |
|---|---|---|---|
| [`RowMapper`][RowMapper] | one row at a time | a `List` | almost everything |
| [`ResultSetExtractor`][ResultSetExtractor] | the whole result | one object of your choice | grouping rows, such as a map of department to employees |
| [`RowCallbackHandler`][RowCallbackHandler] | one row at a time | nothing | writing rows to a file without collecting them |

</details>

```java
RowMapper<EmployeeRow> mapper = (rs, rowNum) -> new EmployeeRow(
        rs.getInt("emp_id"),
        rs.getString("first_name"),
        rs.getString("last_name"),
        rs.getBigDecimal("salary"));           // money: never getDouble
List<EmployeeRow> employees =
        jdbcTemplate.query("SELECT emp_id, first_name, last_name, salary FROM employees", mapper);
```

```java
ResultSetExtractor<Map<String, List<String>>> extractor = rs -> {
    Map<String, List<String>> result = new LinkedHashMap<>();
    while (rs.next()) {
        result.computeIfAbsent(rs.getString("dept_name"), k -> new ArrayList<>())
              .add(rs.getString("full_name"));
    }
    return result;                             // {Engineering=[Alice Murphy, …], HR=[…], …}
};
```

`RowCallbackHandler` is often recommended for huge results, because it doesn't build a list. **On PostgreSQL that alone saves nothing.** The driver first reads the complete result into memory and only then hands out the first row. It reads in portions if you set a fetch size *and* are in a transaction. With 10,000 rows, the server had produced all of them before the first was handled, and only 50 with both settings:

```java
@Transactional(readOnly = true)
public int printHighEarners(BigDecimal minSalary) {
    ...
    jdbcTemplate.query(connection -> {
        PreparedStatement ps = connection.prepareStatement(sql);
        ps.setFetchSize(50);
        ps.setBigDecimal(1, minSalary);
        return ps;
    }, handler);
```

#### <span style="color:hsl(262,80%,58%)">Named parameters</span>

With several `?` in a statement it is easy to mix up their order. [`NamedParameterJdbcTemplate`][NamedParameterJdbcTemplate] uses names instead:

```java
String sql = """
        SELECT emp_id, first_name, last_name, salary
        FROM employees
        WHERE dept_id = :deptId AND salary > :minSalary
        """;
Map<String, Object> params = Map.of("deptId", deptId, "minSalary", minSalary);
return namedJdbc.query(sql, params, mapper);
```

Both ways send the values separately from the SQL, so they are safe from SQL injection. Never build a statement by joining strings with user input.

#### <span style="color:hsl(39,80%,58%)">Writing many rows</span>

One `update()` per row means one trip to the database per row. `batchUpdate` sends many at once:

```java
@Transactional
public int[][] batchInsertEmployees(List<NewEmployee> employees) {
    String sql = "INSERT INTO employees (first_name, last_name, salary, dept_id) VALUES (?, ?, ?, ?)";
    return jdbcTemplate.batchUpdate(sql, employees, 50,        // 50 rows per batch
        (ps, emp) -> {
            ps.setString(1, emp.firstName());
            ps.setString(2, emp.lastName());
            ps.setBigDecimal(3, emp.salary());
            ps.setInt(4, emp.deptId());
        });
}
```

10,000 rows take 200 batches of 50 instead of 10,000 single statements. The result contains the number of affected rows, one array per batch.

With named parameters, you pass one set of values per row. [`SqlParameterSourceUtils`][SqlParameterSourceUtils] creates them from a list of beans or records. This version has no batch size and sends everything in one batch, so split a very long list yourself:

```java
String sql = "UPDATE employees SET salary = :salary, version = version + 1 WHERE emp_id = :id";
SqlParameterSource[] batch = SqlParameterSourceUtils.createBatch(rows);   // record components id, salary, …
return namedJdbc.batchUpdate(sql, batch);
```

Put `@Transactional` on such a method. Without it, a failure in the middle leaves some rows written and others not.

**Code:** [`JdbcDemoService`](src/main/java/com/learning/database/jdbc/service/JdbcDemoService.java)

<a id="5-21"></a>
### <span style="color:hsl(177,80%,58%)">5.21 The connection pool</span>

Opening a connection to PostgreSQL is slow compared to a simple query: there is a network handshake, a login, and the server starts a new process for it. A **pool** opens a few connections once and lends them out. Spring Boot uses **HikariCP** for that.

<img src="images/diagrams/readme-11-the-connection-pool.jpg" width="730" alt="The connection pool">

`close()` on a pooled connection only gives it back. The settings from `application.yml`:

<img src="images/tables/README/the-connection-pool.webp" width="700" alt="Table: The connection pool (maximum-pool-size, minimum-idle, idle-timeout, max-lifetime, connection-timeout, leak-detection-threshold)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: The connection pool -->
| `spring.datasource.hikari.*` | Here | Meaning |
|---|---|---|
| `maximum-pool-size` | 10 | never more connections than this |
| `minimum-idle` | 2 | keep at least 2 ready |
| `idle-timeout` | 30 s | close an unused connection after this time, down to the minimum |
| `max-lifetime` | 30 min | replace a connection at this age, but never while it is in use |
| `connection-timeout` | 20 s | how long a request waits for a connection before it fails |
| `leak-detection-threshold` | 5 s | log a warning if a connection is not returned within this time |

</details>

The last one finds **leaks**. A connection that is never closed is lost to the pool. After 10 of them, every request waits 20 seconds and fails. The warning contains the stack trace of the code that borrowed the connection. `JdbcTemplate` and JPA return theirs by themselves, so in practice the cause is hand-written JDBC, or not a leak at all but a transaction that takes too long.

**How big should it be?** Smaller than most people expect, because the database can only work on a few queries at the same time. A common starting point is

```
connections = (CPU cores of the database server × 2) + number of disks
```

For 4 cores and 1 disk that is 9. Measure from there. The database serves *all* instances of an application, so divide the number between them.

---

<a id="6-database-schema-overview"></a>
## <span style="color:hsl(314,80%,58%)">6. 🗄️ <a name="h-06-database-schema-overview"><img src="images/icons/heading/README/06-database-schema-overview.svg" height="36" align="middle" alt="Database Schema Overview"></a></span>

This is what the [migrations](#3-flyway-migrations) create, grouped by what each table is for.

#### <span style="color:hsl(92,80%,58%)">Tables for the interview problems (V1–V5)</span>

<img src="images/diagrams/readme-12-tables-for-the-interview-problems-v1-v5.jpg" width="1000" alt="Tables for the interview problems (V1–V5)">

`emp_test`, `scores` and `deliveries` each hold the data for one kind of problem and refer to nothing. `departments` and `employees` are also mapped as entities and appear in most of section 5.

#### <span style="color:hsl(229,80%,58%)">Tables for the relationships (V6, V8)</span>

<img src="images/diagrams/readme-13-tables-for-the-relationships-v6-v8.jpg" width="1000" alt="Tables for the relationships (V6, V8)">

#### <span style="color:hsl(7,80%,58%)">Tables for the inheritance strategies (V7)</span>

[Section 5.5](#5-5) lists their columns next to the mapping. Only `JOINED` connects its tables with foreign keys: `credit_card_payment.id` and `bank_transfer_payment.id` both refer to `payment.id`.

#### <span style="color:hsl(144,80%,58%)">Tables for soft delete, auditing and converters (V8–V11)</span>

<img src="images/diagrams/readme-14-tables-for-soft-delete-auditing-and-converters.jpg" width="1000" alt="Tables for soft delete, auditing and converters (V8–V11)">

---

<a id="7-connect-to-the-database"></a>
## <span style="color:hsl(282,80%,58%)">7. 🗄️ <a name="h-07-connect-to-the-database"><img src="images/icons/heading/README/07-connect-to-the-database.svg" height="36" align="middle" alt="Connect to the Database"></a></span>

<img src="images/tables/README/connect-to-the-database.webp" width="700" alt="Table: Connect to the Database (Host, Port, Database, User / password, JDBC URL)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Connect to the Database -->
| Property | Value |
|---|---|
| Host | `localhost` |
| Port | `5432` |
| Database | `postgres` |
| User / password | `admin` / `admin` |
| JDBC URL | `jdbc:postgresql://localhost:5432/postgres` |

</details>

Any client works, such as DBeaver or DataGrip. On the command line, from the repository root:

```bash
# with a local psql
PGOPTIONS='-c search_path=database_core' psql -h localhost -p 5432 -U admin -d postgres

# or with the one inside the container
docker exec -it -e PGOPTIONS='-c search_path=database_core' shared-postgres psql -U admin -d postgres
```

In `psql`, `\dt` lists the tables. This runs all interview queries at once:

```bash
docker exec -i -e PGOPTIONS='-c search_path=database_core' shared-postgres psql -U admin -d postgres < interview-queries.sql
```

---

<a id="8-rest-api-endpoints"></a>
## <span style="color:hsl(59,80%,50%)">8. 🌐 <a name="h-08-rest-api-endpoints"><img src="images/icons/heading/README/08-rest-api-endpoints.svg" height="36" align="middle" alt="REST API Endpoints"></a></span>

The endpoints exist to make each feature visible: call one with `curl` and read the SQL in the application log. `insomnia-collection.json` contains them ready to send.

Requests that can't succeed are answered by [`ApiExceptionHandler`](src/main/java/com/learning/database/ApiExceptionHandler.java): `400` for a bad argument, `404` for an id that a locking or relationship endpoint can't find, `409` for a violated constraint or an outdated version.

### <span style="color:hsl(197,80%,58%)">`/api/employees`: queries, projections, paging, locking, procedures</span>

<img src="images/tables/README/api-employees-queries-projections-paging-locking-p.webp" width="678" alt="Table: Api/employees: queries, projections, paging, locking, procedures (GET /api/employees?page=&amp;size=, GET /api/employees/by-dept/{deptId}, GET /api/employees/top-earner, /top5?minSalary=, GET …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Api/employees: queries, projections, paging, locking, procedures -->
| Endpoint | Demonstrates |
|---|---|
| `GET /api/employees?page=&size=` | [`Page`][Page] (data + `COUNT` query) with `@EntityGraph` ([5.9](#5-9), [5.13](#5-13)) |
| `GET /api/employees/by-dept/{deptId}` | derived query on a nested property (`findByDepartment_DeptId`) |
| `GET /api/employees/top-earner`, `/top5?minSalary=` | `findFirstByOrderBy…`, `findTop5By…` |
| `GET /api/employees/salary-range?min=&max=` | JPQL [`@Query`][Query] with named parameters |
| `GET /api/employees/by-dept/{deptId}/with-department` | `JOIN FETCH` ([5.9](#5-9)) |
| `GET /api/employees/search?name=` | named `@EntityGraph` on a derived query ([5.9](#5-9)) |
| `GET /api/employees/by-last-name/{lastName}` | native SQL query |
| `GET /api/employees/projections/names`, `/summaries`, `/tuples` | interface, record and tuple [projections](#5-10) |
| `GET /api/employees/slice?firstName=&page=&size=` | [`Slice`][Slice], no `COUNT` query ([5.13](#5-13)) |
| `GET /api/employees/scroll[?lastSalary=&lastEmpId=]` | keyset scrolling ([5.13](#5-13)) |
| `GET /api/employees/qbe?firstName=` | [Query By Example](#5-12) |
| `PUT /api/employees/raise?deptId=&percentage=` | bulk `UPDATE` ([5.16](#5-16)) |
| `PUT /api/employees/{id}/email?email=` | the same for one row |
| `DELETE /api/employees/{id}/hard` | native `DELETE` |
| `PUT /api/employees/{id}/salary-locked?salary=` | `SELECT … FOR NO KEY UPDATE` ([5.18](#5-18)) |
| `GET /api/employees/{id}/shared-lock` | `SELECT … FOR SHARE` ([5.18](#5-18)) |
| `GET /api/employees/by-email?email=` | `@Lock(OPTIMISTIC)` ([5.18](#5-18)) |
| `GET /api/employees/procedures/total-count` | a function called with `@Procedure` ([5.19](#5-19)) |
| `GET /api/employees/procedures/dept-stats/{deptId}` | a procedure with 3 `OUT` parameters ([5.19](#5-19)) |
| `GET /api/employees/window-functions` | `ROW_NUMBER`, `RANK`, `DENSE_RANK`, `NTILE`, `LAG`, `LEAD` in one native query |
| `GET /api/employees/exists?email=` | `existsBy…` |

</details>

### <span style="color:hsl(334,80%,58%)">`/api/products`: Specification, soft delete, upsert, auditing</span>

<img src="images/tables/README/api-products-specification-soft-delete-upsert-audi.webp" width="860" alt="Table: Api/products: Specification, soft delete, upsert, auditing (POST /api/products, GET /api/products/{id}, /exists?name=, GET /api/products/search?category=&amp;minPrice=&amp;maxPrice=&amp;keyword=, DELETE …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Api/products: Specification, soft delete, upsert, auditing -->
| Endpoint | Demonstrates |
|---|---|
| `POST /api/products` | `save()`; the response shows the [audit fields](#5-14) and the version |
| `GET /api/products/{id}`, `/exists?name=` | `findById` (also finds deleted products), `existsBy…` |
| `GET /api/products/search?category=&minPrice=&maxPrice=&keyword=` | [`Specification`](#5-11), every parameter optional |
| `DELETE /api/products/{id}` | [soft delete](#5-15) with `@SQLDelete` |
| `GET /api/products/active`, `/deleted` | `@Filter`, switched on per session ([5.15](#5-15)) |
| `GET /api/products/page`, `/slice?category=` | [`Page` and `Slice`](#5-13) |
| `GET /api/products/scroll/offset[?offset=]`, `/scroll/keyset[?lastPrice=&lastId=]` | [`Window`](#5-13); send back the values from `nextCursor` |
| `GET /api/products/high-priority` | enum [converter](#5-6) in a query |
| `PUT /api/products/price-adjust?category=&factor=` | bulk `UPDATE` ([5.16](#5-16)) |
| `DELETE /api/products/category/{category}`, `…/purge` | bulk soft delete, and really deleting the marked rows |
| `POST /api/products/upsert?name=&price=&category=` | `ON CONFLICT` [upsert](#5-16); run it twice |

</details>

### <span style="color:hsl(112,80%,58%)">`/api/soft-delete`: the styles that always hide deleted rows</span>

<img src="images/tables/README/api-soft-delete-the-styles-that-always-hide-delete.webp" width="700" alt="Table: Api/soft-delete: the styles that always hide deleted rows (GET, POST /api/soft-delete/stock-items, DELETE …/{id}, PUT /api/soft-delete/stock-items/{id}/add-stock?qty=, GET, POST /api/soft-delete/notes, DELETE …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Api/soft-delete: the styles that always hide deleted rows -->
| Endpoint | Demonstrates |
|---|---|
| `GET`, `POST /api/soft-delete/stock-items`, `DELETE …/{id}` | `@SQLDelete` + `@SQLRestriction` ([5.15](#5-15)) |
| `PUT /api/soft-delete/stock-items/{id}/add-stock?qty=` | `UPDATE` without reading first |
| `GET`, `POST /api/soft-delete/notes`, `DELETE …/{id}` | `@SoftDelete` ([5.15](#5-15)) |

</details>

### <span style="color:hsl(249,80%,58%)">`/api/departments`, `/api/relationships`: associations</span>

<img src="images/tables/README/api-departments-api-relationships-associations.webp" width="860" alt="Table: Api/departments, /api/relationships: associations (GET /api/departments, /{deptId}, GET /api/relationships/users, GET /api/relationships/customers/{id}, POST /api/relationships/customers, DELETE …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Api/departments, /api/relationships: associations -->
| Endpoint | Demonstrates |
|---|---|
| `GET /api/departments`, `/{deptId}` | [`@OneToMany`](#5-2) with `JOIN FETCH` |
| `GET /api/relationships/users` | [`@OneToOne`](#5-2) with `LEFT JOIN FETCH` |
| `GET /api/relationships/customers/{id}` | `@OneToMany` and the [JSON annotations](#5-8) |
| `POST /api/relationships/customers` | [cascade](#5-3): one `save()` stores customer and orders |
| `DELETE /api/relationships/customers/{customerId}/orders/{orderId}` | [orphan removal](#5-3) |
| `GET /api/relationships/students/{id}`, `/courses/{id}` | [`@ManyToMany`](#5-2) from both sides |
| `POST /api/relationships/students/{studentId}/courses/{courseId}` | one `INSERT` into the join table |
| `GET /api/relationships/courses/enrollments` | `LEFT JOIN` + `COUNT` over the join table |
| `GET /api/relationships/order-items/{orderId}/{productCode}` | lookup by [composite key](#5-4) |

</details>

### <span style="color:hsl(27,80%,58%)">`/api/inheritance`: the four mapping strategies</span>

<img src="images/tables/README/api-inheritance-the-four-mapping-strategies.webp" width="700" alt="Table: Api/inheritance: the four mapping strategies (GET /api/inheritance/vehicles, /vehicles/cars?brand=&amp;doors=, GET /api/inheritance/payments, /payments/above?amount=, GET /api/inheritance/animals, …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Api/inheritance: the four mapping strategies -->
| Endpoint | Strategy ([5.5](#5-5)) |
|---|---|
| `GET /api/inheritance/vehicles`, `/vehicles/cars?brand=&doors=` | `SINGLE_TABLE`: all vehicles, or one subclass |
| `GET /api/inheritance/payments`, `/payments/above?amount=` | `JOINED` |
| `GET /api/inheritance/animals`, `/animals/dogs?breed=` | `TABLE_PER_CLASS` |
| `GET /api/inheritance/computers`, `/computers/by-os/{os}` | `@MappedSuperclass`: no query for the parent type |

</details>

### <span style="color:hsl(164,80%,58%)">`/api/jdbc`: Spring JDBC</span>

<img src="images/tables/README/api-jdbc-spring-jdbc.webp" width="700" alt="Table: Api/jdbc: Spring JDBC (GET /api/jdbc/employees, GET /api/jdbc/employees/by-department, GET /api/jdbc/employees/high-earners?minSalary=, GET /api/jdbc/employees/search?deptId=&amp;minSalary=, PUT …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Api/jdbc: Spring JDBC -->
| Endpoint | Demonstrates ([5.20](#5-20)) |
|---|---|
| `GET /api/jdbc/employees` | `RowMapper` |
| `GET /api/jdbc/employees/by-department` | `ResultSetExtractor` |
| `GET /api/jdbc/employees/high-earners?minSalary=` | `RowCallbackHandler`, streaming to the log |
| `GET /api/jdbc/employees/search?deptId=&minSalary=` | named parameters |
| `PUT /api/jdbc/employees/{id}/email?email=` | `update` with named parameters |
| `POST /api/jdbc/employees/batch` (JSON array) | batch `INSERT` |
| `PUT /api/jdbc/employees/salaries` (`{"1": 75000}`) | batch `UPDATE` |
| `POST /api/jdbc/products/batch-upsert` (JSON array) | batch `ON CONFLICT` upsert |

</details>

### <span style="color:hsl(302,80%,58%)">`/api/transactions`: @Transactional settings</span>

<img src="images/tables/README/api-transactions-transactional-settings.webp" width="700" alt="Table: Api/transactions: @Transactional settings (GET /api/transactions/propagation/{type}, GET /api/transactions/isolation/{level}, POST /api/transactions/no-rollback/{empId}, GET /api/transactions/timeout, …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Api/transactions: @Transactional settings -->
| Endpoint | Demonstrates ([5.17](#5-17)) |
|---|---|
| `GET /api/transactions/propagation/{type}` | `required`, `requires-new`, `mandatory`, `supports`, `not-supported`, `never`, `nested`. The controller has no transaction, so `mandatory` reports an exception: that is the lesson |
| `GET /api/transactions/isolation/{level}` | `read-uncommitted`, `read-committed`, `repeatable-read`, `serializable` |
| `POST /api/transactions/no-rollback/{empId}` | `noRollbackFor`: an exception, and still a commit (use an id that doesn't exist) |
| `GET /api/transactions/timeout`, `/read-only` | `timeout`, `readOnly` |
| `POST /api/transactions/raise-with-audit?deptId=&multiplier=` | `REQUIRES_NEW` |

</details>

<!-- Library classes mentioned above, linked to their source at the versions this project builds with. -->

[AttributeConverter]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/AttributeConverter.java
[BatchSize]: https://github.com/hibernate/hibernate-orm/blob/7.4.13/hibernate-core/src/main/java/org/hibernate/annotations/BatchSize.java
[CascadeType]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/CascadeType.java
[Convert]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/Convert.java
[Embeddable]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/Embeddable.java
[EmbeddedId]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/EmbeddedId.java
[EntityGraph]: https://github.com/spring-projects/spring-data-jpa/blob/4.1.2/spring-data-jpa/src/main/java/org/springframework/data/jpa/repository/EntityGraph.java
[EnumType]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/EnumType.java
[ExampleMatcher]: https://github.com/spring-projects/spring-data-commons/blob/4.1.2/src/main/java/org/springframework/data/domain/ExampleMatcher.java
[Fetch]: https://github.com/hibernate/hibernate-orm/blob/7.4.13/hibernate-core/src/main/java/org/hibernate/annotations/Fetch.java
[FetchType]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/FetchType.java
[Filter]: https://github.com/hibernate/hibernate-orm/blob/7.4.13/hibernate-core/src/main/java/org/hibernate/annotations/Filter.java
[Formula]: https://github.com/hibernate/hibernate-orm/blob/7.4.13/hibernate-core/src/main/java/org/hibernate/annotations/Formula.java
[IdClass]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/IdClass.java
[IllegalTransactionStateException]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-tx/src/main/java/org/springframework/transaction/IllegalTransactionStateException.java
[JdbcTemplate]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-jdbc/src/main/java/org/springframework/jdbc/core/JdbcTemplate.java
[JoinColumn]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/JoinColumn.java
[JoinTable]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/JoinTable.java
[JpaRepository]: https://github.com/spring-projects/spring-data-jpa/blob/4.1.2/spring-data-jpa/src/main/java/org/springframework/data/jpa/repository/JpaRepository.java
[JpaSpecificationExecutor]: https://github.com/spring-projects/spring-data-jpa/blob/4.1.2/spring-data-jpa/src/main/java/org/springframework/data/jpa/repository/JpaSpecificationExecutor.java
[JsonIgnoreProperties]: https://github.com/FasterXML/jackson-annotations/blob/jackson-annotations-2.21/src/main/java/com/fasterxml/jackson/annotation/JsonIgnoreProperties.java
[LazyInitializationException]: https://github.com/hibernate/hibernate-orm/blob/7.4.13/hibernate-core/src/main/java/org/hibernate/LazyInitializationException.java
[Lock]: https://github.com/spring-projects/spring-data-jpa/blob/4.1.2/spring-data-jpa/src/main/java/org/springframework/data/jpa/repository/Lock.java
[ManyToMany]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/ManyToMany.java
[ManyToOne]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/ManyToOne.java
[MappedSuperclass]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/MappedSuperclass.java
[Modifying]: https://github.com/spring-projects/spring-data-jpa/blob/4.1.2/spring-data-jpa/src/main/java/org/springframework/data/jpa/repository/Modifying.java
[NamedParameterJdbcTemplate]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-jdbc/src/main/java/org/springframework/jdbc/core/namedparam/NamedParameterJdbcTemplate.java
[OneToMany]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/OneToMany.java
[OneToOne]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/OneToOne.java
[Page]: https://github.com/spring-projects/spring-data-commons/blob/4.1.2/src/main/java/org/springframework/data/domain/Page.java
[Procedure]: https://github.com/spring-projects/spring-data-jpa/blob/4.1.2/spring-data-jpa/src/main/java/org/springframework/data/jpa/repository/query/Procedure.java
[Query]: https://github.com/spring-projects/spring-data-jpa/blob/4.1.2/spring-data-jpa/src/main/java/org/springframework/data/jpa/repository/Query.java
[ResultSetExtractor]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-jdbc/src/main/java/org/springframework/jdbc/core/ResultSetExtractor.java
[RowCallbackHandler]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-jdbc/src/main/java/org/springframework/jdbc/core/RowCallbackHandler.java
[RowMapper]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-jdbc/src/main/java/org/springframework/jdbc/core/RowMapper.java
[Slice]: https://github.com/spring-projects/spring-data-commons/blob/4.1.2/src/main/java/org/springframework/data/domain/Slice.java
[SoftDelete]: https://github.com/hibernate/hibernate-orm/blob/7.4.13/hibernate-core/src/main/java/org/hibernate/annotations/SoftDelete.java
[Specification]: https://github.com/spring-projects/spring-data-jpa/blob/4.1.2/spring-data-jpa/src/main/java/org/springframework/data/jpa/domain/Specification.java
[SQLDelete]: https://github.com/hibernate/hibernate-orm/blob/7.4.13/hibernate-core/src/main/java/org/hibernate/annotations/SQLDelete.java
[SqlParameterSourceUtils]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-jdbc/src/main/java/org/springframework/jdbc/core/namedparam/SqlParameterSourceUtils.java
[SQLRestriction]: https://github.com/hibernate/hibernate-orm/blob/7.4.13/hibernate-core/src/main/java/org/hibernate/annotations/SQLRestriction.java
[StoredProcedureQuery]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/StoredProcedureQuery.java
[Transactional]: https://github.com/spring-projects/spring-framework/blob/v7.0.10/spring-tx/src/main/java/org/springframework/transaction/annotation/Transactional.java
[Tuple]: https://github.com/jakartaee/persistence/blob/3.2-3.2.0-RELEASE/api/src/main/java/jakarta/persistence/Tuple.java
[Window]: https://github.com/spring-projects/spring-data-commons/blob/4.1.2/src/main/java/org/springframework/data/domain/Window.java
