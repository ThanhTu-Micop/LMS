# Person 2 TODO — Controller/Service must fix known gaps

| Field | Value |
|---|---|
| Status | COMPLETE — Controller/Service implemented and verified with Maven, Tomcat, PostgreSQL, and HTTP smoke tests |
| Owner | Person 2 (Controller, Service, transaction, build, HTTP integration) |
| Created | 2026-11-01 |
| Last updated | 2026-11-14 |
| Related | `docs/phase1-plan.md`, `docs/implementation-plan.md` |

> This checklist is a condition for Person 2's Controller/Service work. The DAO layer is
> implemented and tested; the gaps below are in the missing Controller/Service path or in
> display fields that the DAO deliberately does not populate.

## Implementation progress (2026-11-13)

| Area | State |
|---|---|
| Service layer | `BookService`, `MemberService`, `LoanService`, and `LoanPolicy` implemented with transaction boundaries |
| Book controllers | List, detail, create, edit, delete implemented and registered in `web.xml` |
| Member controllers | List, create, edit implemented and registered in `web.xml` |
| Loan controllers | Borrow, return, history, overdue implemented and registered in `web.xml` |
| Dashboard | Existing `DashboardServlet` retained and registered |
| Overdue fields | Computed by the service for history, overdue, and active-loan views |
| Book detail authors | `BookService.getBookById` loads `BookAuthorDAO.findByBookId` into `book.authors` |
| CSRF, flash, encoding | Filters implemented; forms already contain `_csrf` |
| Build | `mvn clean package` produces `target/library-management-system.war`; `mvn clean test` passes 89/89 |
| Tests | 75 DAO tests, 1 criteria test, 1 entity-identity test, 4 `LoanPolicyTest` tests, and 8 `ServiceIntegrationTest` tests pass under Surefire |
| Code style | Person 2 code reviewed on 2026-11-14 for course-level Java: explicit `Connection` transactions, no callback/functional interface, no `Objects.requireNonNull`/`orElseThrow`, no unused helpers or constructor overloads; production has only the 15 DAO `RowMapper` lambdas |
| Deployment | WAR deployed and verified on Tomcat 10.1.61 against PostgreSQL 16.15 |
| HTTP evidence | Dashboard, books, book detail authors, members, borrow, return, history, overdue, CSRF 403, and 400/404/409/500 verified on 2026-11-13 |
| Open items | None for Person 2; both previously Person 1-owned preferences are now fixed and tested |


## Person 1 baseline at the time of the checklist (2026-11-07)

> Historical snapshot retained for reference. The current full project is 76 main files, 18 test files, 89/89 Maven tests, and a working WAR.

| Item | State |
|---|---|
| Compilation | 39/39 main Java files, 14/14 test files, 40 main class files |
| Tests | 74/74 pass across 12 test classes, 0 skipped, 15/15 JUnit containers successful (2026-11-07 re-run) |
| DAO API | Unchanged by the course-level review: `findById` still returns `Optional<T>`, and `insert` still returns the affected-row count (`1`) while writing the generated ID into the model |
| Production Java style | 15 `RowMapper` lambdas, 0 method references, 0 `java.util.function` imports; `List<?>` replaced by `List<Object>` |
| Build | Person 2 now supplies `pom.xml`, Maven Wrapper, `web.xml`, and `context.xml`; `mvn clean package` produces a WAR (2026-11-13) |
| Dead code | `LoanState` and `DatabaseConnection.closeQuietly` have been removed; do not reference them |
| Constants available | `AppConfig.SQLSTATE_UNIQUE_VIOLATION`, `SQLSTATE_FOREIGN_KEY_VIOLATION`, `SQLSTATE_CHECK_VIOLATION`, `LOAN_PERIOD_DAYS`, `DEFAULT_PAGE`, `DEFAULT_PAGE_SIZE`, `MAX_PAGE_SIZE` |
| Encoding | 3 test files had a UTF-8 BOM regression; it is fixed. Person 2's `pom.xml` must still set `project.build.sourceEncoding=UTF-8` |

## 1. Overdue display fields

- [x] `LoanService.getBorrowingHistory(...)` must compute and set `Loan.overdue` and
  `Loan.daysOverdue` for every loan in the returned `Page<Loan>`.
- [x] `LoanService.getOverdueLoans(...)` must do the same for every overdue loan.
- [x] Rule: `overdue = returnDate == null && dueDate < today`;
  `daysOverdue = DAYS.between(dueDate, today)` when overdue, otherwise `0`.
- [x] Do not assume `JdbcLoanDAO` sets these fields. It does not; it leaves them
  `false` / `0`.
- [x] Verify `loans/history.jsp` shows the Overdue badge and
  `loans/overdue.jsp` shows the correct day count (verified over HTTP: 10 days).

## 2. Book authors on the detail page

- [x] `BookService.getBookById(int)` must call
  `JdbcBookAuthorDAO.findByBookId(Connection, int)` and
  `book.setAuthors(...)`.
- [x] `books/view.jsp` reads `book.authors`; there is no separate `authors`
  request attribute on the detail page.
- [x] Do not confuse this with `${authors}` on `books/form.jsp`, which is the
  full author list used by the multi-select.

## 3. Controller/Service for all 12 functions

- [x] Implement Servlets and Services for the 12 functions in
  `docs/implementation-plan.md`.
- [x] One transaction per write operation: `setAutoCommit(false)`, `commit()` or
  `rollback()`, close in `finally`.
- [x] Apply POST/Redirect/GET and forward field/global errors back to the form.
- [x] Map `DataAccessException` SQLState values to friendly
  `ValidationException` / `BusinessRuleException` messages.
- [x] Provide 404 and 500 error handling.

## 4. `LoanSearchCriteria.today`

- [x] The Service must call `criteria.setToday(LocalDate.now())` before
  `JdbcLoanDAO.search(...)` when `overdueOnly` is true.
- [x] Do not rely on an implicit default; set `today` explicitly so the query is
  deterministic.
- [x] Preferred fix implemented: `today` now defaults to `null`, and
  `JdbcLoanDAO` throws `IllegalStateException` when `overdueOnly == true` and
  `today == null`.
- [x] `LoanService` still sets `today` explicitly before every overdue query.
- [x] Added `LoanSearchCriteriaTest` for the null default/setter and a DAO test
  proving the guard rejects an overdue query without an explicit date.

## 5. `equals`/`hashCode` with null id

- [x] Fixed in `Book`, `BookCopy`, `Loan`, `Member`, `Author`, `Category`, and
  `Publisher`: unsaved entities (`id == null`) compare by identity, while saved
  entities compare by primary key.
- [x] `hashCode` uses `System.identityHashCode(this)` for unsaved entities and the
  id hash for saved entities, preserving the equals/hashCode contract.
- [x] Added `EntityIdentityTest` proving two unsaved entities are not equal and
  that two saved entities with the same id are equal.
- [x] This was fixed on 2026-11-13, after the 2026-11-07 course-level review.

## 6. CSRF

- [x] Add a CSRF filter that validates `_csrf` on `POST`/`PUT`/`DELETE`.
- [x] Generate the token in the session and expose `csrfToken` as a request
  attribute.
- [x] JSP forms already contain `_csrf`; no JSP change is required.
- [x] Return HTTP 403 for a missing or invalid token.

## 7. Build and deployment

- [x] Add `pom.xml`: Java 17, Jakarta Servlet 6.0, JSP 3.1, JSTL 3.0.1,
  PostgreSQL driver `42.7.14`, JUnit 5, `maven-war-plugin`.
- [x] Add `src/main/webapp/WEB-INF/web.xml`: welcome file, error pages, filter
  mappings, session configuration.
- [x] `mvn clean package` produces a WAR.
- [x] Deploy on Tomcat 10.1.61 and smoke-test all 12 functions.

## 8. Integration tests

- [x] Borrow: loan `ACTIVE`, copy `BORROWED` (`ServiceIntegrationTest`, plus HTTP borrow).
- [x] Return: loan `RETURNED`, copy `AVAILABLE` (`ServiceIntegrationTest`, plus HTTP return).
- [x] Overdue: `overdue = true`, `daysOverdue > 0` (`ServiceIntegrationTest`, plus HTTP history/overdue pages).
- [x] Book detail: `book.authors` is populated (`ServiceIntegrationTest`, plus HTTP book detail).
- [x] Member update: `INACTIVE` is rejected while active loans exist (`ServiceIntegrationTest`).
- [x] CSRF: `POST` without a token returns 403 (HTTP smoke test).
- [x] HTTP smoke test for dashboard, books, members, and loans (all returned 200; PRG verified for create/borrow/return).

## Acceptance criteria

- `mvn clean test` passes (75 DAO tests + 1 criteria test + 1 entity-identity test + 4 policy tests + 8 service tests).
- The WAR deploys on Tomcat 10.1.61.
- All 12 functions work end to end through HTTP.
- No overdue badge/column shows `false` / `0` for an actually overdue loan.
- Book detail shows the linked authors.
- `POST` without a CSRF token is rejected.

### Verification evidence (2026-11-13)

| Criterion | Evidence |
|---|---|
| Maven tests | `mvn clean test`: 89 tests run, 0 failures, 0 errors, 0 skipped (75 DAO + 1 criteria + 1 entity identity + 4 policy + 8 service integration) |
| WAR build | `mvn clean package`: `target/library-management-system.war`, 4,936,612 bytes |
| Deployment | Tomcat 10.1.61 on Java 25 runtime, PostgreSQL 16.15, `library_db` seeded |
| Pages | `/dashboard`, `/books`, `/books/view?id=1`, `/members`, `/loans/borrow`, `/loans/return`, `/loans/history`, `/loans/overdue` all returned HTTP 200 |
| Create/PRG | Book and member POSTs redirected to detail/list; new book detail rendered `B5-C1` as AVAILABLE |
| Borrow | POST redirected to history; flash showed due date 2026-11-27; copy became BORROWED |
| Return | POST redirected to history; copy returned to AVAILABLE |
| Overdue | History badge showed `Overdue (10 days)`; overdue page showed `10 days` |
| All 12 functions | Add/update/delete book, search/view book, add/update/search member, borrow, return, history, and overdue were all exercised over HTTP; update/delete redirects and flash messages verified |
| Authors | Book detail rendered `Nguyen Nhat Anh` from `book.authors` |
| CSRF | POST without `_csrf` returned HTTP 403 |
| Error pages | Missing book 404, delete-with-history 409, invalid member form 400 with field messages, database-down 500 with the generic error page |

## Coordination with Person 1

- Person 1 owns the database, DAO/JDBC, models, and UI. Request changes through an
  issue/PR instead of editing those files silently.
- Confirm with Person 1 that these shared constants/fields are available:
  `AppConfig.SQLSTATE_UNIQUE_VIOLATION`,
  `AppConfig.SQLSTATE_FOREIGN_KEY_VIOLATION`,
  `AppConfig.SQLSTATE_CHECK_VIOLATION`,
  `AppConfig.LOAN_PERIOD_DAYS`,
  `Loan.overdue`, `Loan.daysOverdue`.
- The 2026-11-13 fix resolved both previously Person 1-owned preferences
  (`today` default/guard and null-id equality), so the Service workarounds are no
  longer required.
- `LoanState` no longer exists. Use `LoanStatus` for the stored loan status and
  compute overdue from `dueDate`/`returnDate`; do not recreate the enum.

## Revision history

| Date | Change |
|---|---|
| 2026-11-01 | Created with 8 gap groups and acceptance criteria (commit `b499748`) |
| 2026-11-01 | Added the current Person 1 baseline, the removed-code notice, and the explicit note that `equals`/`hashCode` and `today` are still unfixed. The baseline at creation was 124/124 tests |
| 2026-11-01 | Recombined the DAO suite from 124 to 74 methods by rule ownership without dropping assertions; the current baseline is 39/39 main, 14/14 test, 74/74 tests pass |
| 2026-11-07 | Applied the course-level review. The DAO interfaces are unchanged, so Person 2's service/controller contracts do not need to change. Production now uses 15 `RowMapper` lambdas and no method references; `JdbcSupport.insert` returns the generated ID, and each DAO still returns `1` from `insert` |
| 2026-11-13 | Implemented the Service and Controller layer for all 12 functions, `LoanPolicy`, overdue enrichment, author loading on book detail, transaction boundaries, SQLState translation, CSRF/flash filters, `web.xml` mappings, and the Maven WAR build. `LoanPolicyTest` passes 4/4; full database and HTTP smoke verification remains open |
| 2026-11-13 | Verification complete: added injectable `ConnectionFactory`, 8 `ServiceIntegrationTest` tests, and passed `mvn clean test` 86/86. Deployed the WAR on Tomcat 10.1.61 and verified all primary HTTP flows, CSRF 403, 400/404/409 handling, overdue badges, and book-detail authors |
| 2026-11-13 | Fixed both remaining Person 1-owned preferences: null-id entities now use identity equality, and `LoanSearchCriteria.today` defaults to `null` with a hard DAO guard. Added `EntityIdentityTest`, `LoanSearchCriteriaTest`, and an overdue-guard DAO test; `mvn clean test` now passes 89/89 |
| 2026-11-14 | Course-style review of Person 2 code: replaced the `TransactionManager.inTransaction` callback/functional interface with explicit `begin`/`commit`/`rollback`/`close` calls and `try/catch/finally`, removed `Objects.requireNonNull`, `orElseThrow`, unused constructors/helpers, and simplified the CSRF token to a UUID. `mvn clean package` passes 89/89 and builds the WAR; production retains only the 15 DAO `RowMapper` lambdas |
