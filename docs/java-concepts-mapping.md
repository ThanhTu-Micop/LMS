# Java Concepts Mapping

> Related plan: [Consolidated Implementation Plan](implementation-plan.md)

## Purpose

This document maps the nine Java course topics to the Library Management System. It records the Java concepts that the current source actually uses, without adding artificial code or claiming coverage that the source does not support.

Status meanings:

- **Implemented** means the concept exists in the current source and has been inspected.
- **Partially implemented** means some source evidence exists, but the topic is only covered in part.
- **Planned** means the concept is a design intention only; no source evidence exists yet.
- **Not applicable** means the chosen architecture does not use the concept, with an explanation.

## Current Verification Status

| Item | Value |
|---|---|
| Last reviewed | 2026-11-14 |
| Repository state | Person 1 and Person 2 code complete; course-level Java style review applied; no known functional gap in the agreed MVP scope |
| Git state | `main` includes `f4f894b` and the 2026-11-14 Person 2 course-style refactor; see `git log` |
| Java source inspected | 76 main files, 18 test files (16 test classes plus `TestDatabase` and `TestFixtures`) |
| Source pattern inventory | 9 DAO interfaces, 9 JDBC DAOs, 2 shared JDBC support classes, 4 service interfaces, 4 service implementations, 1 policy class, 15 controller classes, 3 filters, 3 utility classes, 5 config classes, 5 exception classes, 3 enums |
| Production Java style | 15 `RowMapper` lambdas; 0 other production lambdas; 0 method references; 0 `@FunctionalInterface`; 0 streams; 0 `Objects.requireNonNull`; 0 `orElseThrow`; 0 `switch` |
| Test pattern inventory | 169 lambdas in JUnit assertions, including 40 `assertAll` groups |
| JSP/CSS/JS source inspected | 15 JSPs, 1 shared tag, `app.css`, `app.js` |
| SQL source inspected | `schema.sql`, `seed.sql` |
| Compilation evidence | Maven compiles 76 main and 18 test files with `maven.compiler.release=17` (2026-11-14) |
| Test evidence | `mvn clean test` / `mvn clean package`: **89/89 tests pass**, 0 failures, 0 errors, 0 skipped across 16 test classes (2026-11-14) |
| Deployment evidence | `target/library-management-system.war` built; WAR deployed on Tomcat 10.1.61 and primary HTTP flows verified on 2026-11-13 |
| JSP evidence | Tomcat `JspC`: 15 JSPs + 1 tag produced 16 Java/class files with 0 errors (2026-11-07) |
| Course material files in workspace | None |

## Ownership

Both implementation areas are complete:

- Person 1: database schema, SQL, models, DAO interfaces/JDBC implementations, JSP/CSS/JS UI, DAO tests, and database/UI documentation.
- Person 2: service layer, business rules, transaction boundaries, servlet controllers, filters, Maven build, WAR packaging, deployment, HTTP integration, and integration documentation.

The rows below are evidence rows, not a division of unfinished work.

## Mapping Table

| Course Topic | Java Concept | File/Class/Method | How It Is Applied | Status |
|---|---|---|---|---|
| 1. Java Overview | Maven web application and layered package organization | `pom.xml`; `src/main/java/com/library/{model,dao,dao.jdbc,config,service,controller,filter,util,exception}` | Maven builds a WAR; packages separate presentation, controller, service, DAO, configuration, and utility code | Implemented |
| 2. Basic I/O, Variables, Data Types, Operators | Primitive and reference types, fields, operators, comparisons | `model/Book.java`, `Member.java`, `Loan.java`, `BookCopy.java`, `Page.java`; all JDBC DAOs and services | Identifiers use `int`; counts use `long`; text uses `String`; dates use `LocalDate`/`LocalDateTime`; flags use `boolean`; pagination and day counts use arithmetic and comparisons | Implemented |
| 2. Basic I/O, Variables, Data Types, Operators | Configuration reading | `config/DatabaseConnection.java` | Reads `DB_URL`, `DB_USER`, `DB_PASSWORD`, and optional `DB_CONFIG` from the environment with defaults; holds no password constant | Implemented |
| 2. Basic I/O, Variables, Data Types, Operators | File I/O | `config/DatabaseConnection.loadExternalPassword()` | Uses `File`, `File.canRead()`, `FileReader`, and `BufferedReader` to read an external password file outside the repository | Implemented |
| 3. Control Statements, Array, Debug | Conditions | `dao/jdbc/Jdbc*DAO.java`; `service/impl/*.java`; criteria classes | Applies nullable search filters and business checks with `if`, ternaries, enum comparisons, and result-set null checks. No `switch` is required, so none was added artificially | Implemented (no `switch`) |
| 3. Control Statements, Array, Debug | Loops and iteration | `dao/jdbc/Jdbc*DAO.java`, `JdbcBookAuthorDAO.replaceForBook`; `service/impl/LoanServiceImpl` | Iterates `ResultSet` rows, filter parameters, page contents, and initial-copy counts | Implemented |
| 3. Control Statements, Array, Debug | Arrays | `dao/jdbc/JdbcSupport.fillParams(PreparedStatement, Object...)`; `controller/BookCreateServlet.readAuthorIds(...)` | Varargs compile as arrays and are bound with an indexed loop; `request.getParameterValues("authorIds")` returns a `String[]` that is converted to author IDs | Implemented (varargs + `String[]`) |
| 3. Control Statements, Array, Debug | Debugging techniques | DAO/service tests, constraint probes, Maven compiler, `JspC`, HTTP smoke tests | JUnit assertions, SQL transaction probes, compiler diagnostics, JSP compilation, and real HTTP status checks were used to find and fix defects | Implemented (process) |
| 4. Object, Class, Method | Classes, objects, constructors, methods | `model/*.java`, `dao/*.java`, `dao/jdbc/*.java`, `service/**`, `controller/**` | Models represent records; DAOs and services implement operations through methods; constructors create configured objects | Implemented |
| 4. Object, Class, Method | Encapsulation | `model/Book.java`, `BookCopy.java`, `Member.java`, `Loan.java`, `Author.java`, `Publisher.java`, `Category.java` | Fields are private and exposed through getters/setters; services validate through those accessors | Implemented |
| 4. Object, Class, Method | `equals`, `hashCode`, `toString` | `model/Book.java`, `BookCopy.java`, `Loan.java`, `Member.java`, `Author.java`, `Category.java`, `Publisher.java`, `Page.java` | Saved entities compare by ID; unsaved entities use identity; `Page` compares by value; all provide readable `toString()` output | Implemented |
| 5. Inheritance, Package, Interface | Packages and imports | `com.library.model`, `dao`, `dao.jdbc`, `config`, `service`, `controller`, `filter`, `util`, `exception` | Enforces layer boundaries and makes dependencies explicit | Implemented |
| 5. Inheritance, Package, Interface | Interfaces and polymorphism | `dao/BookDAO.java` + `dao/jdbc/JdbcBookDAO.java`; the other 8 DAO pairs; `service/*.java` + `service/impl/*.java`; `config/ConnectionFactory.java` | Callers depend on interfaces: DAO contracts, service contracts, and the testable connection factory | Implemented |
| 5. Inheritance, Package, Interface | Inheritance | `controller/BaseServlet extends HttpServlet`; 14 concrete servlets extend `BaseServlet`; `filter/* implements Filter`; `exception/DataAccessException extends RuntimeException`; `exception/LibraryException` hierarchy; `AbstractNamedEntityDAO<T>`; `PageCriteria` | Servlet inheritance shares forwarding/error helpers; filters implement the Servlet contract; the exception hierarchy separates user-safe failures from database failures; reference DAOs and criteria reuse common state | Implemented |
| 6. Exception Handling, Enumerations, IO-Files | Exception handling and resource management | `dao/jdbc/Jdbc*DAO.java`, `config/DatabaseConnection.java`, `exception/*.java`, `service/impl/*.java` | Wraps `SQLException` in `DataAccessException`; maps validation/business/not-found failures to HTTP 400/409/404; DAO reads use try-with-resources; services close transaction connections in `finally` | Implemented |
| 6. Exception Handling, Enumerations, IO-Files | Enumerations | `model/enums/CopyStatus.java`, `MemberStatus.java`, `LoanStatus.java` | Type-safe status values mirror database CHECK constraints; overdue remains a derived display value, not a stored enum | Implemented |
| 7. Generic, ArrayList, Lambda Expression | Generics | `model/Page.java`; `dao/*.java`; `dao/jdbc/JdbcSupport.RowMapper<T>` | One generic pagination wrapper serves books, members, loans, and overdue results; generic DAO return types and the row-mapper interface avoid duplicated result classes | Implemented |
| 7. Generic, ArrayList, Lambda Expression | `ArrayList` / `List` collections | `dao/jdbc/Jdbc*DAO.java`; `service/impl/*.java` | DAO mapping accumulates rows in `ArrayList`; services return `List`/`Page` abstractions and copy page content before recalculating overdue fields | Implemented |
| 7. Generic, ArrayList, Lambda Expression | Lambda expressions | `dao/jdbc/JdbcSupport.java`; `dao/jdbc/Jdbc*DAO.java`; `src/test/java/com/library/**` | Production uses exactly 15 lambdas as `RowMapper` implementations, such as `rs -> mapBook(rs)`. Tests use lambdas with JUnit assertion helpers. No method references are used | Implemented (tests + production) |
| 8. GUI | Java Swing/AWT/JavaFX and Java event handling | None | The project uses server-rendered JSP/HTML/CSS/vanilla JavaScript. JavaScript event handling is web UI behavior, not Java GUI programming | Not applicable |
| 9. JDBC | `Connection`, `PreparedStatement`, `ResultSet`, `SQLException`, `DriverManager`, generated keys | `config/DatabaseConnection.java`; `dao/jdbc/JdbcSupport.java`; all `dao/jdbc/Jdbc*DAO.java` | Executes handwritten parameterized SQL, maps `ResultSet` rows, retrieves generated keys through a shared helper, and wraps `SQLException` | Implemented |
| 9. JDBC | Transactions, commit/rollback, row locking, batch | `util/TransactionManager.java`; `service/impl/BookServiceImpl`, `MemberServiceImpl`, `LoanServiceImpl`; `JdbcBookCopyDAO`, `JdbcLoanDAO`, `JdbcBookAuthorDAO` | Services open a connection, disable auto-commit, commit on success, roll back on failure, and close in `finally`; borrow/return use `SELECT ... FOR UPDATE`; author links use JDBC batch execution | Implemented |
| 9. JDBC | CSRF, flash, and encoding integration | `filter/CsrfFilter.java`, `FlashFilter.java`, `EncodingFilter.java`; `util/Flash.java` | Filters implement the Jakarta Servlet filter contract; CSRF uses a session UUID token; flash messages survive POST/Redirect/GET | Implemented (web integration) |

## Code Evidence Index

This table is the short answer for an oral review. Cite the class or method name; line numbers are intentionally avoided because refactoring moves code.

Path prefixes:

- `main/` = `src/main/java/com/library/`
- `test/` = `src/test/java/com/library/`
- `web/` = `src/main/webapp/`

| Topic | Java feature | Stable code evidence | What to point out |
|---|---|---|---|
| 1. Overview | Package and layer separation | `main/model/Book.java`; `main/dao/BookDAO.java`; `main/dao/jdbc/JdbcBookDAO.java`; `main/service/BookService.java`; `main/controller/BookListServlet.java` | Five packages show model, DAO contract, JDBC implementation, service contract, and controller. |
| 1. Overview | Class, object, method | `main/model/Book.java`; `main/dao/jdbc/JdbcBookDAO.java` (`insert`, `mapBook`) | `Book` is the class; `new Book()` creates an object; getters/setters are methods. |
| 1. Overview | Constructor overloading | `main/model/Book.java`; `main/model/Loan.java` | A no-argument constructor and a full-field constructor coexist in the same class. |
| 2. Basic I/O | Variables, primitive and reference types | `main/model/Book.java`; `main/model/Loan.java`; `main/model/Member.java`; `main/model/criteria/PageCriteria.java` | `Integer`, `String`, `LocalDate`, `LocalDateTime`, `boolean`, and `long` are used for real fields. |
| 2. Basic I/O | Operators and arithmetic | `main/model/criteria/PageCriteria.java` (`getSize`); `main/model/Page.java` (constructor); `main/dao/jdbc/JdbcSupport.java` (`likePattern`); `main/service/policy/LoanPolicy.java` (`daysOverdue`) | Pagination clamps with `Math.max`/`Math.min`, page counts use division and `Math.ceil`, and overdue day counts use date arithmetic. |
| 2. Basic I/O | File I/O | `main/config/DatabaseConnection.java` (`loadExternalPassword`) | `File.canRead()`, `FileReader`, `BufferedReader`, `IOException`, and try-with-resources read an external password file. |
| 3. Control | `if` and ternary conditions | `main/dao/jdbc/JdbcBookDAO.java` (`appendSearchFilters`); `main/service/impl/MemberServiceImpl.java` (`validateMember`); `main/controller/BaseServlet.java` | Nullable filters and validation branches use `if`; there is no `switch` in the project. |
| 3. Control | Loops | `main/dao/jdbc/JdbcSupport.java` (`fillParams`, `queryList`); `main/dao/jdbc/JdbcBookAuthorDAO.java` (`replaceForBook`); `main/service/impl/LoanServiceImpl.java` (`enrichPage`) | `while (rs.next())` maps rows; enhanced `for` iterates lists and parameters; the indexed loop reads the varargs array. |
| 3. Control | Array through varargs and request parameters | `main/dao/jdbc/JdbcSupport.java` (`fillParams`); `main/controller/BookCreateServlet.java` (`readAuthorIds`) | `Object...` compiles as an array with `params.length`/`params[i]`; `getParameterValues` returns `String[]`. |
| 4. Object | Encapsulation | `main/model/Book.java`; `main/model/Page.java`; `main/model/criteria/PageCriteria.java` | Fields are private; access is through public getters/setters; `Page.content` is `private final`. |
| 4. Object | `equals`, `hashCode`, `toString` | `main/model/Book.java`; `main/model/Page.java` | Saved entities compare by ID, unsaved entities by identity; `Page` compares by value; all provide readable `toString()` output. |
| 5. Inheritance | `extends` | `main/controller/BaseServlet.java`; `main/controller/BookListServlet.java`; `main/filter/EncodingFilter.java`; `main/exception/DataAccessException.java`; `main/dao/jdbc/AbstractNamedEntityDAO.java` | `BaseServlet` extends `HttpServlet`; concrete servlets extend `BaseServlet`; filters implement `Filter`; `DataAccessException` extends `RuntimeException`; reference DAOs extend a generic base class. |
| 5. Interface | `interface` contract | `main/dao/BookDAO.java`; `main/service/BookService.java`; `main/config/ConnectionFactory.java` | DAO, service, and connection contracts declare operations without implementation details. |
| 5. Interface | `implements` and polymorphism | `main/dao/jdbc/JdbcBookDAO.java`; `main/service/impl/BookServiceImpl.java`; `test/dao/JdbcBookDAOTest.java` | JDBC DAO implements its DAO contract; service implementation implements its service contract; tests depend on interfaces. |
| 6. Exception | Catch and wrap | `main/dao/jdbc/JdbcSupport.java`; `main/exception/DataAccessException.java`; `main/service/impl/BookServiceImpl.java` (`translateWriteFailure`) | A checked `SQLException` is wrapped with context and cause; SQLState is translated into a field or business message. |
| 6. Exception | Try-with-resources and `finally` | `main/dao/jdbc/JdbcSupport.java`; `main/config/DatabaseConnection.java`; `main/service/impl/BookServiceImpl.java` (`createBook`) | Reads close JDBC resources automatically; transaction methods close the connection in `finally`. |
| 6. Enum | Enumeration | `main/model/enums/LoanStatus.java`; `main/model/enums/CopyStatus.java`; `main/model/enums/MemberStatus.java` | Status values are type-safe constants and mirror database `CHECK` constraints. |
| 7. Generic | Generic class and generic parameter | `main/model/Page.java`; `main/dao/BookDAO.java`; `main/dao/jdbc/JdbcSupport.java` (`RowMapper<T>`) | `Page<T>`, `List<T>`, and `RowMapper<T>` reuse one implementation across entity types. |
| 7. Collection | `ArrayList`, `List`, `Set`, `Map` | `main/model/Page.java`; `main/dao/jdbc/JdbcSupport.java`; `main/service/impl/BookServiceImpl.java` (`validateBook`, `validateAuthors`) | `ArrayList` copies page contents; `List` is the return abstraction; `LinkedHashSet` removes duplicate author IDs; `LinkedHashMap` preserves field-error order. |
| 7. Lambda | Lambda expression | `main/dao/jdbc/JdbcSupport.java`; `main/dao/jdbc/Jdbc*DAO.java`; `test/dao/JdbcBookDAOTest.java` | 169 test lambdas feed JUnit assertions; production adds exactly 15 `RowMapper` lambdas such as `rs -> mapBook(rs)`; there are no method references. |
| 8. GUI | Java GUI is not applicable | `web/WEB-INF/views/books/list.jsp`; `web/WEB-INF/tags/pagination.tag`; `web/assets/js/app.js` | The UI is JSP/JSTL/EL plus vanilla JavaScript; there is no Swing, AWT, or JavaFX. |
| 9. JDBC | `DriverManager` and `Connection` | `main/config/DatabaseConnection.java`; `main/config/DatabaseConnectionFactory.java`; `test/dao/support/TestDatabase.java` | `DriverManager.getConnection` creates the connection; the service receives it through `ConnectionFactory`; DAOs never commit, roll back, or close it. |
| 9. JDBC | `PreparedStatement` and `ResultSet` | `main/dao/jdbc/JdbcSupport.java`; `main/dao/jdbc/JdbcBookDAO.java` | SQL uses `?` placeholders, `setObject`/`setInt`/`setString` bind values, and `while (rs.next())` maps rows. |
| 9. JDBC | Transactions and row locking | `main/util/TransactionManager.java`; `main/service/impl/LoanServiceImpl.java` (`borrowBook`, `returnLoan`); `main/dao/jdbc/JdbcBookCopyDAO.java`; `main/dao/jdbc/JdbcLoanDAO.java` | Services call `begin`, `commit`, `rollback`, and `close`; three `SELECT ... FOR UPDATE` queries lock copy or loan rows inside the transaction. |
| 9. JDBC | Generated keys and batch | `main/dao/jdbc/JdbcSupport.java` (`insert`); `main/dao/jdbc/JdbcBookAuthorDAO.java` (`replaceForBook`) | `RETURN_GENERATED_KEYS` plus `getGeneratedKeys()` returns the database ID; `addBatch()`/`executeBatch()` inserts author links. |
| 9. JDBC | Accent-insensitive parameterized search | `main/dao/jdbc/JdbcBookDAO.java`; `main/dao/jdbc/JdbcMemberDAO.java`; `src/main/resources/db/schema.sql` | `unaccent()` normalizes both column and `?` pattern, so `Chí Phèo`, `Chi Pheo`, and `CHÍ PHÈO` match; LIKE wildcards are escaped. |

### 60-second answer order

1. `main/model/Book.java` — class, private fields, two constructors, getters/setters, `equals`/`hashCode`/`toString`.
2. `main/dao/BookDAO.java` — interface contract.
3. `main/dao/jdbc/JdbcBookDAO.java` — `implements`, dynamic SQL, generated keys through `JdbcSupport`.
4. `main/dao/jdbc/JdbcSupport.java` — shared JDBC mechanics, varargs, try-with-resources, exception wrapping, `RowMapper<T>`.
5. `main/model/Page.java` — generics, `ArrayList`, pagination properties.
6. `main/exception/DataAccessException.java` and `main/exception/LibraryException.java` — inheritance and constructor chaining.
7. `main/dao/jdbc/AbstractNamedEntityDAO.java` and `JdbcBookAuthorDAO.java` — generic inheritance, `List`/`Set`, enhanced `for`, batch.
8. `main/service/impl/BookServiceImpl.java` (`createBook`) — explicit transaction, validation map, rollback.
9. `main/service/impl/LoanServiceImpl.java` (`borrowBook`, `returnLoan`) — row locking, due-date policy, affected-row checks.
10. `main/controller/BookCreateServlet.java` — request parsing, `String[]`, validation, POST/Redirect/GET.
11. `main/controller/BaseServlet.java`, `main/filter/CsrfFilter.java` — servlet inheritance and CSRF/filter integration.
12. `test/dao/JdbcBookDAOTest.java` and `test/service/ServiceIntegrationTest.java` — JUnit, lambdas, transactions against `library_test`.
13. `main/config/DatabaseConnection.java` — file I/O and `DriverManager`.
14. `web/WEB-INF/views/books/list.jsp`, `web/WEB-INF/tags/pagination.tag`, and `web/assets/js/app.js` — web UI; explicitly say Java GUI is not applicable.

### Claims to avoid

- Do not say Java GUI is implemented; there is no Swing/AWT/JavaFX code.
- Do not say production has no lambdas: exactly 15 `RowMapper` lambdas remain in the JDBC layer. Tests contain 169 lambdas. Method references are not used.
- Do not say standalone arrays are used as data structures; arrays appear through varargs and one `String[]` from `getParameterValues`.
- Do not say there is a large inheritance hierarchy; the hierarchy is shallow: servlet inheritance, filter implementations, exception types, one generic reference-DAO base class, and shared criteria state.
- Do not say DAOs manage transactions; they receive a caller-owned `Connection`. The service layer owns `setAutoCommit(false)`, `commit`, `rollback`, and `close` through `TransactionManager`.
- Do not say Maven, Servlet, WAR, Tomcat, or HTTP integration is unverified; they were built and exercised on 2026-11-13/14.
- Do not claim authentication or role-based authorization; they are outside the MVP scope.

## Source Pattern Inventory

The tables below record the concrete patterns found in the 76 main and 18 test Java files after the 2026-11-14 review. They provide a file-level index; they do not claim that every file in a grouped row uses every listed pattern.

### Inventory summary

| Pattern | Observed evidence |
|---|---|
| DAO interface / implementation | 9 `public interface ...DAO` contracts and 9 `implements ...DAO` JDBC classes, plus 2 shared JDBC support classes |
| Service interface / implementation | 4 service interfaces and 4 implementations; 1 shared `LoanPolicy` |
| Controller / filter | 15 controller classes (14 servlets plus `BaseServlet` and `RequestParams`); 3 filters |
| Enumerations | 3: `CopyStatus`, `LoanStatus`, `MemberStatus` |
| Generated keys | 1 `getGeneratedKeys()` call site in `JdbcSupport.insert`, which returns the generated ID to 5 insert implementations |
| Row-locking SQL | 3 `SELECT ... FOR UPDATE` queries: `JdbcBookCopyDAO.FIND_BY_ID_FOR_UPDATE`, `JdbcLoanDAO.FIND_BY_ID_FOR_UPDATE`, and `JdbcLoanDAO.FIND_ACTIVE_BY_COPY_ID` |
| Varargs / arrays | 8 `Object...` methods in `JdbcSupport`, `TestDatabase.firstNonBlank(String...)`, one `String[]` from `getParameterValues`, and one `Object...` test helper |
| Lambda expressions | 169 in JUnit assertions across 18 test files; 15 in main source as `RowMapper` implementations; 0 method references |
| `switch` statements | 0; conditions use `if` and ternary operators |
| Java GUI classes | 0 Swing/AWT/JavaFX classes; the UI is JSP/HTML/CSS/vanilla JavaScript |

### Configuration, exception, models, criteria, and enums

| File(s) | Patterns present |
|---|---|
| `config/AppConfig.java` | `final` class, private constructor, `public static final` constants for SQLState values, loan period, and pagination defaults including `MAX_PAGE_SIZE`; no credential fields |
| `config/DatabaseConnection.java` | Static connection factory; environment-variable precedence (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_CONFIG`); `Properties`; `DriverManager`; file I/O with `File`, `File.canRead()`, `FileReader`, and `BufferedReader`; null/blank checks using `trim().isEmpty()`; try-with-resources; caller-owned transaction |
| `config/ConnectionFactory.java`, `DatabaseConnectionFactory.java` | Interface for opening a connection and the production implementation that delegates to `DatabaseConnection`; allows service tests to target `library_test` |
| `config/AppStartupListener.java` | Servlet context listener that verifies the JDBC driver/configuration at application startup |
| `exception/DataAccessException.java` | Inheritance from `RuntimeException`; overloaded constructors; exception chaining with `super(message, cause)`; SQLState field; overridden `getMessage()` |
| `exception/LibraryException.java`, `ValidationException.java`, `BusinessRuleException.java`, `NotFoundException.java` | User-safe exception hierarchy; field/global validation messages; business-rule and not-found conditions mapped to 409/404 |
| `model/Book.java`, `Author.java`, `Publisher.java`, `Category.java`, `BookCopy.java`, `Member.java`, `Loan.java`, `DashboardStats.java` | Encapsulation with private fields and accessors; default and convenience constructors; identity-aware `equals`/`hashCode`; `toString`; composition in `Book.authors`; enum and date fields |
| `model/Page.java` | Generic class `Page<T>` and generic `List<T>`; defensive copy with `ArrayList`; unmodifiable list; arithmetic for pages; bean properties `first` and `last`; `Page<?>` in `equals` |
| `model/criteria/PageCriteria.java` | Abstract shared pagination bean; `Integer page`/`size`; null-safe getters/setters; clamping through `Math.max`/`Math.min`; constants from `AppConfig`; inherited by all three search criteria |
| `model/criteria/BookSearchCriteria.java`, `MemberSearchCriteria.java`, `LoanSearchCriteria.java` | Extend `PageCriteria`; encapsulated filter beans; nullable filters; `LocalDate` ranges; caller-supplied `today` that defaults to `null` and is required by the DAO for overdue-only queries |
| `model/enums/CopyStatus.java`, `LoanStatus.java`, `MemberStatus.java` | Type-safe enum constants mirroring database CHECK constraints; overdue is derived at query/display time, not stored as an enum |

### DAO contracts and JDBC implementations

| File(s) | Patterns present |
|---|---|
| `dao/AuthorDAO.java`, `BookAuthorDAO.java`, `BookCopyDAO.java`, `BookDAO.java`, `CategoryDAO.java`, `DashboardDAO.java`, `LoanDAO.java`, `MemberDAO.java`, `PublisherDAO.java` | 9 interfaces; `Connection` as a caller-supplied parameter; `Optional`, `Page<T>`, `List<T>`, `LocalDate`, and enum parameters; interface-based polymorphism |
| `dao/jdbc/JdbcSupport.java` | Package-private final utility; private constructor; one-method `RowMapper<T>` interface implemented with 15 lambdas; `Object...`/`List<Object>` parameter binding; LIKE escaping; single-row/list/long queries; `exists`; affected-row updates; generated-key inserts; shared pagination; `DataAccessException` wrapping; no transaction ownership |
| `dao/jdbc/AbstractNamedEntityDAO.java` | Package-private generic base class; constructor-supplied table metadata; shared CRUD, keyword search, pagination, and duplicate-name check; abstract row mapping/accessors |
| `dao/jdbc/JdbcAuthorDAO.java`, `JdbcCategoryDAO.java`, `JdbcPublisherDAO.java` | `implements` their DAO interfaces and `extends AbstractNamedEntityDAO<T>`; only table metadata, row mapping, and ID/name accessors remain |
| `dao/jdbc/JdbcBookDAO.java` | CRUD; enriched joins for publisher/category; correlated subquery for available copies; `EXISTS` filters for author and availability; ISBN trimming; dynamic search/count queries |
| `dao/jdbc/JdbcBookCopyDAO.java` | `CopyStatus` enum parameter and `valueOf` mapping; `SELECT ... FOR UPDATE`; join with `books`; zero-row-tolerant delete; status update returning affected rows |
| `dao/jdbc/JdbcBookAuthorDAO.java` | Many-to-many join read; `LinkedHashSet` de-duplication; enhanced `for`; `addBatch()`/`executeBatch()`; transaction participation without commit/rollback |
| `dao/jdbc/JdbcDashboardDAO.java` | Count queries through `JdbcSupport.queryLong`; active/overdue loan counts delegated to `LoanDAO`; `LocalDate today` |
| `dao/jdbc/JdbcLoanDAO.java` | `LocalDate`/`LocalDateTime` mapping; `SELECT ... FOR UPDATE`; display joins; dynamic filters; `criteria.getToday()` for overdue queries; generated keys; return update with affected-row count |
| `dao/jdbc/JdbcMemberDAO.java` | Correlated active-loan count subquery; email normalization to `NULL`; case-insensitive `LOWER(email)` checks; dynamic search; generated keys; enum mapping |

### Service, controller, filter, and utility code

| File(s) | Patterns present |
|---|---|
| `service/BookService.java`, `MemberService.java`, `LoanService.java`, `DashboardService.java` | 4 service interfaces; business method contracts; `Page<T>`/`List<T>` return types; documented exceptions |
| `service/impl/BookServiceImpl.java`, `MemberServiceImpl.java`, `LoanServiceImpl.java` | Interface implementation; constructor injection of `ConnectionFactory`; explicit JDBC transactions with `Connection`, `try/catch/finally`; validation maps; SQLState translation; no lambdas |
| `service/impl/DashboardServiceImpl.java` | Read-only service; `LocalDate` reference date; `DashboardDAO` call |
| `service/policy/LoanPolicy.java` | Utility class with private constructor; static business rules; `ChronoUnit.DAYS.between`; derived overdue flags |
| `controller/BaseServlet.java` | Abstract class extending `HttpServlet`; forwarding/redirect helpers; validation/404/409/500 response mapping |
| `controller/*Servlet.java` | 14 concrete servlets extending `BaseServlet`; constructor injection for tests; request parsing; PRG redirects; no SQL |
| `controller/RequestParams.java` | Package-private utility; static parsing helpers; `Map<String, String>` field errors; `String[]` handling |
| `filter/CsrfFilter.java` | `implements Filter`; session UUID token; unsafe-method check; parameter/header lookup; 403 response |
| `filter/FlashFilter.java`, `EncodingFilter.java` | `implements Filter`; one-time flash messages; UTF-8 request/response encoding |
| `util/Flash.java` | Session-backed one-time messages; static helper methods |
| `util/SqlStateMapper.java` | Static predicates for unique, foreign-key, and check violations |
| `util/TransactionManager.java` | Static `begin`/`commit`/`rollback`/`close` helpers; `setAutoCommit(false)`; null-safe close |

### Tests and test support

| File(s) | Patterns present |
|---|---|
| `JdbcBookDAOTest.java`, `JdbcBookCopyDAOTest.java`, `JdbcBookAuthorDAOTest.java`, `JdbcLoanDAOTest.java`, `JdbcMemberDAOTest.java`, `JdbcDashboardDAOTest.java`, `JdbcReferenceDAOTest.java`, `LoanBusinessLogicTest.java`, `DataConsistencyTest.java`, `CrossTableSynchronizationTest.java`, `TransactionIsolationTest.java`, `DiacriticSearchTest.java` | JUnit 5 `@Test`; static assertion imports; `assertThrows`/`assertDoesNotThrow` with lambdas; try-with-resources; generated IDs; fixed `LocalDate` values; `List.of`/`Arrays.asList`; SQLState assertions; two-connection concurrency and lock-timeout tests; accent-insensitive search assertions |
| `model/EntityIdentityTest.java`, `model/criteria/LoanSearchCriteriaTest.java`, `service/policy/LoanPolicyTest.java` | Unit tests for identity equality, the overdue-date contract, and due-date/overdue policy |
| `service/ServiceIntegrationTest.java` | Service-level acceptance tests against `library_test`; injected `ConnectionFactory`; transaction rollback/commit behavior; validation and business-rule paths |
| `dao/support/TestFixtures.java` | Static fixture builders; private constructor; shared `prepare`, `newBook`, `insertBook`, `insertCopy`, `insertMember`, and `insertActiveLoan` |
| `dao/support/TestDatabase.java` | Static utility class and private constructor; environment precedence; `_test` URL guard; `Properties`; `DriverManager`; `String...` varargs; `Statement`; `TRUNCATE ... RESTART IDENTITY CASCADE`; reference-data seeding |

### UI and SQL sources

| File(s) | Patterns present |
|---|---|
| `WEB-INF/views/**/*.jsp`, `WEB-INF/tags/pagination.tag` | JSTL `jakarta.tags.core` and `jakarta.tags.functions`; EL expressions; `c:import`/`c:param`; `c:url`; `c:forEach`; `c:if`; `c:choose`; `c:out`; `fn:length`; custom tag attributes `pageData`/`baseUrl`; no Java GUI or scriptlets |
| `assets/js/app.js`, `assets/css/app.css` | Vanilla JavaScript IIFE with `'use strict'`; DOM queries and event listeners; confirm dialog; timeout; CSS custom properties, flex/grid layout, responsive rules, and status classes; no framework |
| `db/schema.sql`, `db/seed.sql` | DDL, foreign keys, CHECK constraints, unique/partial indexes, `CREATE EXTENSION IF NOT EXISTS unaccent`, `BEGIN`/`COMMIT`, `TRUNCATE ... RESTART IDENTITY CASCADE`; `CURRENT_DATE` appears in the schema default and seed data, not in DAO SQL |

### Patterns deliberately not present

- No `switch` statement was added; nullable filter and validation logic is clearer with `if` and ternaries.
- Production lambdas are limited to 15 `RowMapper` implementations in the JDBC layer; the service layer uses plain loops. No method references are used.
- No Java Swing/AWT/JavaFX code exists; the agreed UI is server-rendered JSP with browser JavaScript.
- No streams, records, sealed types, `var`, reflection, threads, custom annotations, or `Serializable` implementations are used in production code.

## Course-Level Reviews

### Person 1 review (2026-11-07)

This review checked the Person 1 production files against the nine course topics and removed syntax that was not needed for the project or the syllabus. The goal was not to remove every Java 8+ API; it was to keep every construct explainable in an oral review.

| Change | Before | After |
|---|---|---|
| Generated-key callback | `JdbcSupport.insert(..., IntConsumer idSetter, ...)` plus `id -> setId(entity, id)` | `JdbcSupport.insert(...)` returns the generated ID; each DAO calls `setXId(id)` and returns `1` |
| Method references | 19 method references such as `JdbcBookDAO::mapBook` and `book::setBookId` | 15 lambda expressions such as `rs -> mapBook(rs)`; no method references |
| Functional-interface annotation | `@FunctionalInterface` on `RowMapper` | Plain one-method interface `RowMapper<T>`; lambdas still implement it |
| Wildcard parameter | `fillParams(PreparedStatement, List<?>)` | `fillParams(PreparedStatement, List<Object>)` |
| External password file | `java.nio.file.Path` / `Files.isReadable` | `java.io.File` / `File.canRead()` |
| Blank checks | `String.isBlank()` | `String.trim().isEmpty()` |

### Person 2 review (2026-11-14)

This review simplified the Controller/Service layer so it reads like third-year course code. Business behavior, HTTP status mapping, CSRF enforcement, and the transaction boundaries were kept.

| Change | Before | After |
|---|---|---|
| Transaction API | `TransactionManager.inTransaction(...)` callback plus a nested `Transactio` functional interface | `TransactionManager.begin`, `commit`, `rollback`, and `close`; each service method uses one `Connection`, `try/catch/finally`, and explicit commit/rollback |
| Null guards | `Objects.requireNonNull` in service constructors | Direct assignment or a simple `if` guard where the value is actually validated |
| Not-found handling | `Optional.orElseThrow(...)` | `Optional.orElse(null)` followed by an explicit `if` |
| CSRF token | `SecureRandom` + `MessageDigest` + `Base64` token generation | `UUID.randomUUID().toString()` with `String.equals` |
| Unused helpers | `SqlStateMapper.friendlyMessage`, `ValidationException.hasFieldErrors/addFieldError/addGlobalError`, `RequestParams.raw` | Removed; call sites use the remaining methods |
| Constructor overloads | Multiple service constructors used only by production or only by tests | One no-argument constructor and one `ConnectionFactory` constructor per service that needs test injection |
| Comments | Long design-rationale Javadoc on every class | Short class/method comments that explain the Java concept or a non-obvious rule |

The review preserved all 12 business functions, transaction rollback behavior, SQLState translation, CSRF rejection, and 400/404/409/500 responses. After the review, `mvn clean package` compiled 76 main and 18 test files and ran **89/89 tests successfully**.

### Constructs retained deliberately

| Construct | Location | Why it stays |
|---|---|---|
| `Page<T>`, `List<T>` | `model/Page.java`; DAO/service contracts | Topic 7 covers generics; one pagination type serves books, members, loans, and overdue lists |
| `AbstractNamedEntityDAO<T>` | `dao/jdbc/AbstractNamedEntityDAO.java` | Demonstrates inheritance, abstract methods, and generics without duplicating reference-table CRUD |
| `Optional<T>` | DAO interfaces and implementations | Makes "not found" explicit in the DAO API; services unwrap it with `orElse(null)` and throw `NotFoundException` themselves |
| `RowMapper<T>` + 15 lambdas | `JdbcSupport` and `Jdbc*DAO` | A one-method interface is standard OOP; the lambdas are course topic 7 and centralize result-set mapping |
| `Page<?>` in `equals` | `model/Page.java` | Correct wildcard use for comparing two pages with unknown element types |
| `Collections.unmodifiableList` | `model/Page.java` | Defensive copy; not a language-level advanced feature |
| `LocalDate` / `LocalDateTime` | models and JDBC mapping | Java 8 date/time API used for real JDBC date columns |
| `ConnectionFactory` | `config/ConnectionFactory.java` | Small interface that lets service tests use `library_test` without changing production configuration |
| `FOR UPDATE`, batch, generated keys | `JdbcBookCopyDAO`, `JdbcLoanDAO`, `JdbcBookAuthorDAO`, `JdbcSupport` | JDBC/database techniques required by the transaction and referential-integrity rules, not Java OOP syntax |

### Remaining notes

- `Optional` and `LocalDate`/`LocalDateTime` are not explicitly named in the nine course topics; `Page<?>` is wildcard generics. All three are documented here so an oral review can explain them in one sentence.
- No production code uses streams, records, sealed types, `var`, reflection, threads, custom annotations, or `Serializable` implementations.
- `String[]` appears once because the Servlet API returns multi-valued form fields that way; it is not an artificial array exercise.

## Topic-Specific Notes

### Topic 1 — Java Overview

The layered package structure and Maven WAR build are implemented. `pom.xml` uses Jakarta Servlet 6.0, JSP 3.1, JSTL 3.0.1, pgJDBC, JUnit 5, Surefire, and `maven-war-plugin`; `mvn clean package` produces `target/library-management-system.war`.

### Topic 2 — Basic I/O, Variables, Data Types, Operators

Variables, primitive/reference types, and operators appear naturally in models, criteria, DAOs, and services. `DatabaseConnection` provides real file I/O for an optional external password file. `Properties` is used for JDBC connection properties rather than for a project configuration file.

### Topic 3 — Control Statements, Array, Debug

Conditions and loops are present in JDBC result mapping, search/filter logic, validation, and transaction handling. Arrays appear naturally as varargs in `JdbcSupport` and as the `String[]` returned by `HttpServletRequest.getParameterValues`. No standalone array field was added. Debugging is evidenced by actual tests, SQL probes, compiler output, JSP compilation, and HTTP status checks rather than by artificial source comments.

### Topic 4 — Object, Class, Method

Model, DAO, service, and controller classes provide the object-oriented structure. Encapsulation is implemented with private fields and accessors. Display projections such as `Book.publisherName`, `Book.availableCopies`, and `Loan.bookTitle` are documented as DAO-populated read-only fields.

### Topic 5 — Inheritance, Package, Interface

Interfaces are central to the architecture: 9 DAO interfaces, 4 service interfaces, and `ConnectionFactory` have concrete implementations. Inheritance is shallow and purposeful: `BaseServlet extends HttpServlet`, 14 servlets extend `BaseServlet`, filters implement `Filter`, `DataAccessException` and the `LibraryException` subtypes form a small exception hierarchy, `AbstractNamedEntityDAO<T>` supplies common reference-data CRUD/search to three DAOs, and `PageCriteria` supplies pagination to three criteria beans. No deeper hierarchy was invented to satisfy the course topic.

### Topic 6 — Exception Handling, Enumerations, IO-Files

Exception handling and resource management are central to the JDBC and service layers: `DataAccessException` preserves SQLState and cause; `ValidationException`, `BusinessRuleException`, and `NotFoundException` represent expected failures; DAO reads use try-with-resources; service transactions close their connection in `finally`. Enumerations mirror database status constraints. File I/O is implemented for the optional external password file.

### Topic 7 — Generic, ArrayList, Lambda Expression

Generics and `ArrayList` have clear roles in pagination, DAO result mapping, and service page enrichment. Lambdas appear naturally in JUnit assertions and as 15 `RowMapper` implementations in the JDBC layer; they replace repetitive row-mapping loops rather than adding artificial syntax. No method references remain, and the service layer uses plain `for` loops instead of streams.

### Topic 8 — GUI

Java GUI is **Not applicable**. The agreed UI technology is JSP/HTML/CSS/vanilla JavaScript running in a web browser. The JavaScript confirmation and validation behavior is not Java GUI programming and is not presented as such.

### Topic 9 — JDBC

JDBC is the core persistence mechanism. Evidence includes `DriverManager`, `Connection`, `PreparedStatement`, `ResultSet`, `SQLException`, generated-key retrieval, caller-owned connections, `setAutoCommit`, explicit `commit`/`rollback`, batch inserts, `FOR UPDATE` queries, and parameterized search/count queries. The search DAOs also demonstrate database-function integration: `unaccent()` normalizes Vietnamese diacritics while the keyword remains a bound `?` parameter, which prevents SQL injection. `DiacriticSearchTest` verifies accented, unaccented, uppercase, and partial input, plus LIKE-wildcard escaping.

## Code Annotation Policy

Comments are concise English explanations of the Java concept and its role in the implementation. They do not restate obvious code, annotate every getter/setter, or repeat the same explanation in every class.

| Target file(s) | Concept to explain | Comment scope | Owner |
|---|---|---|---|
| `dao/jdbc/Jdbc*DAO.java`, `JdbcSupport.java`, `AbstractNamedEntityDAO.java` | JDBC, `PreparedStatement`, `ResultSet`, try-with-resources, shared helpers | Class-level JDBC explanation plus targeted comments at SQL execution, generated-key retrieval, parameter binding, and row mapping | Person 1 |
| `config/DatabaseConnection.java` | JDBC connection management and file I/O | Explains environment precedence, external password file, and caller-owned connections | Person 1 |
| `exception/*.java` | Exception hierarchy and mapping | Explains SQLState preservation and the user-safe failure categories | Person 1/2 |
| `model/Page.java` | Generics | Explains why pagination is generic across entity types | Person 1 |
| `model/enums/*.java` | Enumerations | Explains that enum values mirror database CHECK-constrained statuses | Person 1 |
| `model/*.java` | Encapsulation/object modeling | One class-level comment where it adds value; no comments on obvious accessors | Person 1, reviewed by Person 2 |
| `service/**`, `controller/**`, `filter/**`, `util/**` | Interfaces, inheritance, arrays, exceptions, transactions | Short class/method comments; transaction comments explain commit/rollback ownership | Person 2 |
| JSP/CSS/JS | Java GUI not applicable | No Java-concept comments; UI comments only for non-obvious browser behavior | Person 1 |
| DAO/service tests | JDBC and business-rule verification | Comments only for non-obvious setup, transaction participation, or constraint scenarios | Person 1/2 |

## Update Procedure

1. Update this document after each implementation phase.
2. Mark a row **Implemented** only after inspecting the actual source file, class, or method.
3. Cite the real file path and, where practical, the class/method.
4. Record the verification date and Git commit at the top of this document.
5. Keep **Planned** and **Not applicable** rows explicit; do not upgrade a status without evidence.
6. At final verification, cross-check all **Implemented** rows against the final source and remove stale claims.

## Current Conclusion

- **Code evidence:** stable class/method pointers are listed in the Code Evidence Index above; use that table when the instructor asks which code demonstrates a Java feature.
- **Implemented:** Maven/layers, variables/types/operators, configuration and file I/O, conditions, loops, arrays (varargs + `String[]`), debugging process, classes/objects/methods, encapsulation, `equals`/`hashCode`/`toString`, packages, interfaces/polymorphism, inheritance, exception handling, enumerations, generics, collections, test and production `RowMapper` lambdas, JDBC, and explicit service transactions.
- **Not applicable:** Java GUI.
- **No planned implementation items remain** in the agreed MVP scope.

This mapping reflects the inspected full-stack source: 76 main files, 18 test files, and 89 passing Maven tests.
