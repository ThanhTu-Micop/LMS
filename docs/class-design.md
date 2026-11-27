# Class Design — Library Management System

> **Report scope:** Sections III–VI of the project report (Class Design including access control and OOP features, 3-Tier Model, Package Design, Interface Design).
>
> **Source basis:** current `src/main/java` tree — 76 production Java files. Person 1: 9 model classes, 4 criteria classes, 3 enums, 9 DAO interfaces, 9 JDBC DAOs, 2 shared JDBC support classes, and exception/config classes. Person 2: 4 service interfaces, 4 service implementations, 1 policy class, 15 controller classes, 3 filters, 3 utility classes, and the remaining config/exception classes. The class diagram below focuses on the domain and DAO layers; the service/controller classes are documented in the 3-tier section.
>
> **Related evidence:** `docs/java-concepts-mapping.md`, `docs/phase1-plan.md`, `docs/test-suite-report.md`.

---

## III. CLASS DESIGN

### 1. Classes

#### Figure 2. Class Diagram of Project

The diagram is split into two parts for readability. Figure 2a shows the domain model; Figure 2b shows the DAO/persistence layer. Together they form the project class diagram.

**Figure 2a — Domain model and search criteria**

[![Figure 2a — Domain model and search criteria](diagrams/figure-2a-domain-model.png)](https://github.com/ThanhTu-Micop/Library-Management-System/raw/main/docs/diagrams/figure-2a-domain-model.svg)

[Interactive SVG — click a class to open its source](https://github.com/ThanhTu-Micop/Library-Management-System/raw/main/docs/diagrams/figure-2a-domain-model.svg) · [Open PNG](diagrams/figure-2a-domain-model.png) · [Mermaid source](diagrams/figure-2a-domain-model.mmd)

> The PNG is static. Click the image or the **Interactive SVG** link to open the SVG in a browser, then click any class box to open its Java source on GitHub. The raw link is used because GitHub's file preview embeds SVGs as images, which disables their links.

<details>
<summary>Mermaid source</summary>

```mermaid
classDiagram
    direction LR

    class Page~T~ {
        -List~T~ content
        -long totalElements
        -int totalPages
        -int page
        -int size
        +getContent() List~T~
        +getTotalElements() long
        +getTotalPages() int
        +getPage() int
        +getSize() int
        +isFirst() boolean
        +isLast() boolean
        +hasNext() boolean
        +hasPrevious() boolean
    }

    class Book {
        -Integer bookId
        -String isbn
        -String title
        -Integer publisherId
        -Integer categoryId
        -Integer publicationYear
        -LocalDateTime createdAt
        -String publisherName
        -String categoryName
        -List~Author~ authors
        -Integer availableCopies
        +getBookId() Integer
        +setBookId(Integer) void
        +getAuthors() List~Author~
        +setAuthors(List~Author~) void
        +equals(Object) boolean
        +hashCode() int
        +toString() String
    }

    class BookCopy {
        -Integer copyId
        -Integer bookId
        -String copyCode
        -CopyStatus status
        -LocalDateTime createdAt
        -String bookTitle
        +getCopyId() Integer
        +getStatus() CopyStatus
        +setStatus(CopyStatus) void
    }

    class Loan {
        -Integer loanId
        -Integer copyId
        -Integer memberId
        -LocalDate loanDate
        -LocalDate dueDate
        -LocalDate returnDate
        -LoanStatus status
        -LocalDateTime createdAt
        -String bookTitle
        -String copyCode
        -String memberName
        -boolean overdue
        -long daysOverdue
        +getLoanId() Integer
        +isOverdue() boolean
        +getDaysOverdue() long
    }

    class Member {
        -Integer memberId
        -String memberCode
        -String fullName
        -String email
        -MemberStatus status
        -LocalDateTime createdAt
        -long activeLoanCount
        +getMemberId() Integer
        +getStatus() MemberStatus
    }

    class Author {
        -Integer authorId
        -String name
        -LocalDateTime createdAt
        +getAuthorId() Integer
        +getName() String
    }

    class Category {
        -Integer categoryId
        -String name
        -LocalDateTime createdAt
        +getCategoryId() Integer
        +getName() String
    }

    class Publisher {
        -Integer publisherId
        -String name
        -LocalDateTime createdAt
        +getPublisherId() Integer
        +getName() String
    }

    class DashboardStats {
        -long totalBooks
        -long totalMembers
        -long totalCopies
        -long activeLoans
        -long overdueLoans
        -long availableCopies
        +getTotalBooks() long
        +getActiveLoans() long
        +getOverdueLoans() long
    }

    class PageCriteria {
        <<abstract>>
        -Integer page
        -Integer size
        +getPage() Integer
        +setPage(Integer) void
        +getSize() Integer
        +setSize(Integer) void
    }

    class BookSearchCriteria {
        -String keyword
        -Integer publisherId
        -Integer categoryId
        -String authorName
        -Boolean availableOnly
    }

    class MemberSearchCriteria {
        -String keyword
        -MemberStatus status
    }

    class LoanSearchCriteria {
        -Integer memberId
        -Integer copyId
        -Integer bookId
        -LoanStatus status
        -LocalDate fromDate
        -LocalDate toDate
        -Boolean overdueOnly
        -LocalDate today
    }

    class CopyStatus {
        <<enumeration>>
        AVAILABLE
        BORROWED
        MAINTENANCE
    }

    class LoanStatus {
        <<enumeration>>
        ACTIVE
        RETURNED
    }

    class MemberStatus {
        <<enumeration>>
        ACTIVE
        INACTIVE
    }

    Book --> Publisher : publisherId
    Book --> Category : categoryId
    Book "1" o-- "0..*" BookCopy : has copies
    Book "0..*" -- "0..*" Author : book_authors
    BookCopy "1" o-- "0..*" Loan : appears in
    Member "1" o-- "0..*" Loan : borrows

    PageCriteria <|-- BookSearchCriteria
    PageCriteria <|-- MemberSearchCriteria
    PageCriteria <|-- LoanSearchCriteria

    BookCopy --> CopyStatus
    Loan --> LoanStatus
    Member --> MemberStatus
    LoanSearchCriteria --> LoanStatus
    MemberSearchCriteria --> MemberStatus

    %% Page<T> is returned by DAO search methods; no domain association is drawn
    %% to keep the domain relationships readable. See Table 2 and Section VI.

    click Page href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/Page.java" "Open Page.java"
    click Book href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/Book.java" "Open Book.java"
    click BookCopy href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/BookCopy.java" "Open BookCopy.java"
    click Loan href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/Loan.java" "Open Loan.java"
    click Member href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/Member.java" "Open Member.java"
    click Author href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/Author.java" "Open Author.java"
    click Category href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/Category.java" "Open Category.java"
    click Publisher href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/Publisher.java" "Open Publisher.java"
    click DashboardStats href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/DashboardStats.java" "Open DashboardStats.java"
    click PageCriteria href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/criteria/PageCriteria.java" "Open PageCriteria.java"
    click BookSearchCriteria href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/criteria/BookSearchCriteria.java" "Open BookSearchCriteria.java"
    click MemberSearchCriteria href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/criteria/MemberSearchCriteria.java" "Open MemberSearchCriteria.java"
    click LoanSearchCriteria href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/criteria/LoanSearchCriteria.java" "Open LoanSearchCriteria.java"
    click CopyStatus href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/enums/CopyStatus.java" "Open CopyStatus.java"
    click LoanStatus href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/enums/LoanStatus.java" "Open LoanStatus.java"
    click MemberStatus href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/model/enums/MemberStatus.java" "Open MemberStatus.java"
```

</details>

**Figure 2b — DAO interfaces, JDBC implementations, and shared support**

[![Figure 2b — DAO interfaces, JDBC implementations, and shared support](diagrams/figure-2b-dao-layer.png)](https://github.com/ThanhTu-Micop/Library-Management-System/raw/main/docs/diagrams/figure-2b-dao-layer.svg)

[Interactive SVG — click a class to open its source](https://github.com/ThanhTu-Micop/Library-Management-System/raw/main/docs/diagrams/figure-2b-dao-layer.svg) · [Open PNG](diagrams/figure-2b-dao-layer.png) · [Mermaid source](diagrams/figure-2b-dao-layer.mmd)

> The PNG is static. Click the image or the **Interactive SVG** link to open the SVG in a browser, then click any class box to open its Java source on GitHub. The raw link is used because GitHub's file preview embeds SVGs as images, which disables their links.

<details>
<summary>Mermaid source</summary>

```mermaid
classDiagram
    direction LR

    class BookDAO {
        <<interface>>
        +findById(Connection, int) Optional~Book~
        +search(Connection, BookSearchCriteria) Page~Book~
        +insert(Connection, Book) int
        +update(Connection, Book) void
        +delete(Connection, int) void
        +isbnExists(Connection, String, Integer) boolean
    }

    class MemberDAO {
        <<interface>>
        +findById(Connection, int) Optional~Member~
        +search(Connection, MemberSearchCriteria) Page~Member~
        +findAllActive(Connection) List~Member~
        +insert(Connection, Member) int
        +update(Connection, Member) void
        +memberCodeExists(Connection, String, Integer) boolean
        +emailExists(Connection, String, Integer) boolean
    }

    class LoanDAO {
        <<interface>>
        +insert(Connection, Loan) int
        +findByIdForUpdate(Connection, int) Optional~Loan~
        +findActiveByCopyId(Connection, int) Optional~Loan~
        +markReturned(Connection, int, LocalDate) int
        +search(Connection, LoanSearchCriteria) Page~Loan~
        +findActive(Connection) List~Loan~
        +existsByBookId(Connection, int) boolean
        +countActive(Connection) long
        +countOverdue(Connection, LocalDate) long
    }

    class BookCopyDAO {
        <<interface>>
        +findByBookId(Connection, int) List~BookCopy~
        +findByIdForUpdate(Connection, int) Optional~BookCopy~
        +insert(Connection, BookCopy) int
        +updateStatus(Connection, int, CopyStatus) int
        +deleteByBookId(Connection, int) void
        +findAvailableWithBook(Connection) List~BookCopy~
    }

    class BookAuthorDAO {
        <<interface>>
        +findByBookId(Connection, int) List~Author~
        +replaceForBook(Connection, int, List~Integer~) void
        +deleteByBookId(Connection, int) void
    }

    class AuthorDAO {
        <<interface>>
        +findById(Connection, int) Optional~Author~
        +search(Connection, BookSearchCriteria) Page~Author~
        +insert(Connection, Author) int
        +update(Connection, Author) void
        +delete(Connection, int) void
        +nameExists(Connection, String, Integer) boolean
    }
    class CategoryDAO {
        <<interface>>
        +findById(Connection, int) Optional~Category~
        +search(Connection, BookSearchCriteria) Page~Category~
        +insert(Connection, Category) int
        +update(Connection, Category) void
        +delete(Connection, int) void
        +nameExists(Connection, String, Integer) boolean
    }
    class PublisherDAO {
        <<interface>>
        +findById(Connection, int) Optional~Publisher~
        +search(Connection, BookSearchCriteria) Page~Publisher~
        +insert(Connection, Publisher) int
        +update(Connection, Publisher) void
        +delete(Connection, int) void
        +nameExists(Connection, String, Integer) boolean
    }
    class DashboardDAO {
        <<interface>>
        +getStats(Connection, LocalDate) DashboardStats
    }

    class AbstractNamedEntityDAO~T~ {
        <<abstract>>
        #mapRow(ResultSet) T
        #setId(T, int) void
        #getId(T) int
        #getName(T) String
        +findById(Connection, int) Optional~T~
        +search(Connection, BookSearchCriteria) Page~T~
        +insert(Connection, T) int
        +update(Connection, T) void
        +delete(Connection, int) void
        +nameExists(Connection, String, Integer) boolean
    }

    class JdbcBookDAO
    class JdbcMemberDAO
    class JdbcLoanDAO
    class JdbcBookCopyDAO
    class JdbcBookAuthorDAO
    class JdbcDashboardDAO
    class JdbcAuthorDAO
    class JdbcCategoryDAO
    class JdbcPublisherDAO

    class JdbcSupport {
        <<utility>>
        ~likePattern(String)$ String
        ~fillParams(PreparedStatement, Object[])$
        ~fillParams(PreparedStatement, List~Object~)$
        ~queryOne(Connection, String, String, RowMapper, Object[])$ Optional~T~
        ~queryList(Connection, String, String, RowMapper, Object[])$ List~T~
        ~queryLong(Connection, String, String, Object[])$ long
        ~exists(Connection, String, String, Object[])$ boolean
        ~update(Connection, String, String, Object[])$ int
        ~updateExpectingRow(Connection, String, String, Object[])$ void
        ~insert(Connection, String, String, Object[])$ int
        ~search(Connection, String, String, List~Object~, int, int, int, String, RowMapper)$ Page~T~
    }

    class RowMapper~T~ {
        <<interface>>
        +map(ResultSet) T
    }

    class DataAccessException {
        -String sqlState
        +getSqlState() String
        +getMessage() String
    }

    BookDAO <|.. JdbcBookDAO
    MemberDAO <|.. JdbcMemberDAO
    LoanDAO <|.. JdbcLoanDAO
    BookCopyDAO <|.. JdbcBookCopyDAO
    BookAuthorDAO <|.. JdbcBookAuthorDAO
    DashboardDAO <|.. JdbcDashboardDAO
    AuthorDAO <|.. JdbcAuthorDAO
    CategoryDAO <|.. JdbcCategoryDAO
    PublisherDAO <|.. JdbcPublisherDAO

    AbstractNamedEntityDAO~T~ <|-- JdbcAuthorDAO
    AbstractNamedEntityDAO~T~ <|-- JdbcCategoryDAO
    AbstractNamedEntityDAO~T~ <|-- JdbcPublisherDAO

    JdbcBookDAO ..> JdbcSupport : delegates
    AbstractNamedEntityDAO~T~ ..> JdbcSupport : uses

    JdbcDashboardDAO --> LoanDAO : composes
    JdbcSupport ..> RowMapper~T~ : accepts
    JdbcSupport ..> DataAccessException : throws
    DataAccessException --|> RuntimeException

    click BookDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/BookDAO.java" "Open BookDAO.java"
    click MemberDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/MemberDAO.java" "Open MemberDAO.java"
    click LoanDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/LoanDAO.java" "Open LoanDAO.java"
    click BookCopyDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/BookCopyDAO.java" "Open BookCopyDAO.java"
    click BookAuthorDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/BookAuthorDAO.java" "Open BookAuthorDAO.java"
    click AuthorDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/AuthorDAO.java" "Open AuthorDAO.java"
    click CategoryDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/CategoryDAO.java" "Open CategoryDAO.java"
    click PublisherDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/PublisherDAO.java" "Open PublisherDAO.java"
    click DashboardDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/DashboardDAO.java" "Open DashboardDAO.java"
    click AbstractNamedEntityDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/AbstractNamedEntityDAO.java" "Open AbstractNamedEntityDAO.java"
    click JdbcBookDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcBookDAO.java" "Open JdbcBookDAO.java"
    click JdbcMemberDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcMemberDAO.java" "Open JdbcMemberDAO.java"
    click JdbcLoanDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcLoanDAO.java" "Open JdbcLoanDAO.java"
    click JdbcBookCopyDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcBookCopyDAO.java" "Open JdbcBookCopyDAO.java"
    click JdbcBookAuthorDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcBookAuthorDAO.java" "Open JdbcBookAuthorDAO.java"
    click JdbcDashboardDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcDashboardDAO.java" "Open JdbcDashboardDAO.java"
    click JdbcAuthorDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcAuthorDAO.java" "Open JdbcAuthorDAO.java"
    click JdbcCategoryDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcCategoryDAO.java" "Open JdbcCategoryDAO.java"
    click JdbcPublisherDAO href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcPublisherDAO.java" "Open JdbcPublisherDAO.java"
    click JdbcSupport href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcSupport.java" "Open JdbcSupport.java"
    click RowMapper href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/dao/jdbc/JdbcSupport.java" "Open JdbcSupport.java (nested RowMapper)"
    click DataAccessException href "https://github.com/ThanhTu-Micop/Library-Management-System/blob/main/src/main/java/com/library/exception/DataAccessException.java" "Open DataAccessException.java"
    click RuntimeException href "https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/RuntimeException.html" "Open Java 17 API"
```

</details>

Legend: `+` public, `-` private, `#` protected, `~` package-private, `$` static. `..>` is a dependency; `<|--` is class inheritance; `<|..` is interface realization; `-->` is an association; `o--` is aggregation.

`Page<T>` is a DAO return wrapper rather than a domain association, so Figure 2a keeps it as a standalone generic class. Figure 2b shows one representative `JdbcBookDAO → JdbcSupport` delegation arrow and the inherited use through `AbstractNamedEntityDAO<T>`; the other direct JDBC DAOs call the same static helpers, and those repetitive arrows are omitted for readability.

#### Table 2. Details of Classes

The table covers the model, criteria, enum, configuration, exception, and JDBC implementation classes, including the two abstract classes that are summarized again in Table 3. DAO interfaces are detailed separately in Section VI.

| No | Class | Modifiers and visibility | Instance variables | Main methods | Description |
|---:|---|---|---|---|---|
| 1 | `Book` | `public class`; all fields `private`; two constructors | `bookId`, `isbn`, `title`, `publisherId`, `categoryId`, `publicationYear`, `createdAt`; display projections `publisherName`, `categoryName`, `authors`, `availableCopies` | Public getters/setters; `equals`, `hashCode`, `toString` (`@Override`) | Catalog entity. `private` fields enforce encapsulation; write operations use only persisted columns. `publisherName`, `categoryName`, and `availableCopies` are populated by DAO joins; `authors` is loaded through `BookAuthorDAO`. |
| 2 | `BookCopy` | `public class`; fields `private`; two constructors | `copyId`, `bookId`, `copyCode`, `CopyStatus status`, `createdAt`; display field `bookTitle` | Public getters/setters; `equals`, `hashCode`, `toString` | One physical copy of a book. `status` is type-safe through `CopyStatus`. `bookTitle` is a read-only display projection from a join. |
| 3 | `Loan` | `public class`; fields `private`; two constructors | `loanId`, `copyId`, `memberId`, `loanDate`, `dueDate`, `returnDate`, `LoanStatus status`, `createdAt`; display fields `bookTitle`, `copyCode`, `memberName`; derived fields `overdue`, `daysOverdue` | Public getters/setters; `isOverdue()`, `getDaysOverdue()`; `equals`, `hashCode`, `toString` | Borrowing record. `overdue` and `daysOverdue` have no database column; `LoanService` computes them after DAO reads. `bookTitle`, `copyCode`, and `memberName` come from joined reads. |
| 4 | `Member` | `public class`; fields `private`; two constructors | `memberId`, `memberCode`, `fullName`, `email`, `MemberStatus status`, `createdAt`; display field `activeLoanCount` | Public getters/setters; `equals`, `hashCode`, `toString` | Library member. `activeLoanCount` counts loans whose `return_date` is `null`; it is populated by member list queries. |
| 5 | `Author` | `public class`; fields `private`; two constructors | `authorId`, `name`, `createdAt` | Public getters/setters; `equals`, `hashCode`, `toString` | Author reference entity. `equals`/`hashCode` compare `authorId`, which lets authors participate in sets and maps. |
| 6 | `Category` | `public class`; fields `private`; two constructors | `categoryId`, `name`, `createdAt` | Public getters/setters; `equals`, `hashCode`, `toString` | Book category reference entity. Name uniqueness is case-insensitive at the database and DAO level. |
| 7 | `Publisher` | `public class`; fields `private`; two constructors | `publisherId`, `name`, `createdAt` | Public getters/setters; `equals`, `hashCode`, `toString` | Publisher reference entity. |
| 8 | `Page<T>` | `public class`; generic; all fields `private final` | `List<T> content`, `long totalElements`, `int totalPages`, `int page`, `int size` | `getContent`, `getTotalElements`, `getTotalPages`, `getPage`, `getSize`, `isFirst`, `isLast`, `hasNext`, `hasPrevious`; `equals`, `hashCode`, `toString` | Reusable pagination wrapper for books, members, loans, and reference data. The constructor stores a defensive unmodifiable copy of the content list. `final` fields make page metadata immutable after construction. |
| 9 | `DashboardStats` | `public class`; fields `private`; two constructors | Six `long` metrics: `totalBooks`, `totalMembers`, `totalCopies`, `activeLoans`, `overdueLoans`, `availableCopies` | Public getters/setters; `toString` | Read-only dashboard result object. Primitive `long` avoids `null` for counts. |
| 10 | `PageCriteria` | `public abstract class`; fields `private` | `Integer page`, `Integer size` | Concrete `getPage`, `setPage`, `getSize`, `setSize` with clamping | Shared pagination state for all search criteria. `abstract` prevents direct instantiation; subclasses add only their own filters. Getters clamp `page >= 0`, `1 <= size <= 100`. |
| 11 | `BookSearchCriteria` | `public class extends PageCriteria`; fields `private` | `keyword`, `publisherId`, `categoryId`, `authorName`, `availableOnly` | Public getters/setters; `toString` (`@Override`) | Book search filters. The DAO applies every non-null criterion and combines keyword search with `unaccent`/`ILIKE`. |
| 12 | `MemberSearchCriteria` | `public class extends PageCriteria`; fields `private` | `keyword`, `MemberStatus status` | Public getters/setters; `toString` | Member search filters. `keyword` matches full name or member code. |
| 13 | `LoanSearchCriteria` | `public class extends PageCriteria`; fields `private` | `memberId`, `copyId`, `bookId`, `LoanStatus status`, `fromDate`, `toDate`, `overdueOnly`, `today` | Public getters/setters; `toString` | Loan history/overdue filters. `today` is caller-supplied so date-sensitive tests are deterministic; it defaults to `null`, and an overdue-only query must set it explicitly. |
| 14 | `CopyStatus` | `public enum`; constants implicitly `public static final` | `AVAILABLE`, `BORROWED`, `MAINTENANCE` | Implicit `values()`, `valueOf()`, `name()` | Type-safe copy status mirroring the database `CHECK` constraint. Enums cannot be extended. |
| 15 | `LoanStatus` | `public enum` | `ACTIVE`, `RETURNED` | Implicit enum methods | Stored loan status. Overdue is derived from dates and is **not** an enum value because it has no database column. |
| 16 | `MemberStatus` | `public enum` | `ACTIVE`, `INACTIVE` | Implicit enum methods | Member status mirroring the database `CHECK` constraint. |
| 17 | `DataAccessException` | `public class extends RuntimeException`; field `private final String sqlState`; `serialVersionUID` `private static final long` | `sqlState` | Four overloaded constructors; `getSqlState()`; `getMessage()` (`@Override`) | Wraps `SQLException` so DAO interfaces do not declare checked exceptions. `RuntimeException` keeps the DAO contract simple; `getMessage()` appends `SQLState` for debugging. |
| 18 | `DatabaseConnection` | `public final class`; private constructor; constants `private static final` | No instance fields | `public static Connection getConnection()`; `private static String loadExternalPassword()` | Connection factory. `final` + private constructor prevent instantiation/inheritance. Reads `DB_URL`, `DB_USER`, `DB_PASSWORD`, and optional `DB_CONFIG`. The caller owns closing and transaction boundaries. |
| 19 | `AppConfig` | `public final class`; private constructor; constants `public static final` | No instance fields | No instance methods; constants only | Central place for SQLState values, loan period (14 days), and pagination limits (10/100/zero-based). `final` prevents subclassing; `static final` values are immutable. |
| 20 | `AbstractNamedEntityDAO<T>` | package-private `abstract class`; generic; metadata fields `private final`; constructor package-private | `table`, `idColumn`, `entityLabel`, `caseInsensitiveName` | Concrete `findById`, `search`, `insert`, `update`, `delete`, `nameExists`; `protected abstract` `mapRow`, `setId`, `getId`, `getName` | Template-method base for the three reference tables (`authors`, `categories`, `publishers`). Subclasses supply only table metadata and row mapping; CRUD/search SQL is written once. Package-private because it is an implementation detail of `com.library.dao.jdbc`. |
| 21 | `JdbcSupport` | package-private `final class`; private constructor; all methods `static` | No instance fields; nested `RowMapper<T>` interface | `likePattern`, two `fillParams` overloads, `queryOne`, `queryList`, `queryLong`, `exists`, `update`, `updateExpectingRow`, `insert`, `search` | Shared JDBC mechanics: parameter binding, LIKE escaping, reads, counts, generated keys, affected-row checks, and count+data pagination. Does not own transactions and never closes the caller's connection. Package-private so the service layer cannot bypass the DAO interfaces. |
| 22 | `JdbcBookDAO` | `public class implements BookDAO`; SQL strings `private static final` | No mutable instance fields | `findById`, `search`, `insert`, `update`, `delete`, `isbnExists`; private `appendSearchFilters`, `trimIsbn`, `mapBook` | Handwritten JDBC implementation for books. Reads join publishers/categories and compute available copies; search supports keyword, publisher, category, author name, and availability. |
| 23 | `JdbcMemberDAO` | `public class implements MemberDAO`; SQL strings `private static final` | No mutable instance fields | `findById`, `search`, `findAllActive`, `insert`, `update`, `memberCodeExists`, `emailExists`; private `appendFilters`, `normalizeEmail`, `statusName`, `mapMember` | Member persistence. Email uniqueness is case-insensitive; blank email is normalized to `NULL`; list reads include `activeLoanCount`. |
| 24 | `JdbcLoanDAO` | `public class implements LoanDAO`; SQL strings `private static final` | No mutable instance fields | `insert`, `findByIdForUpdate`, `findActiveByCopyId`, `markReturned`, `search`, `findActive`, `existsByBookId`, `countActive`, `countOverdue`; private `appendFilters`, `statusName`, `mapLoan`, `mapLoanWithDisplay` | Loan persistence. Detail/history reads join copies, books, and members; locking reads use `FOR UPDATE` on the base `loans` table so PostgreSQL accepts the lock. |
| 25 | `JdbcBookCopyDAO` | `public class implements BookCopyDAO`; SQL strings `private static final` | No mutable instance fields | `findByBookId`, `findByIdForUpdate`, `insert`, `updateStatus`, `deleteByBookId`, `findAvailableWithBook`; private `mapBookCopy`, `mapAvailableCopy` | Copy persistence. `findByIdForUpdate` locks a copy for borrow/return; `findAvailableWithBook` joins the book title for the borrow screen. |
| 26 | `JdbcBookAuthorDAO` | `public class implements BookAuthorDAO`; SQL strings `private static final` | No mutable instance fields | `findByBookId`, `replaceForBook`, `deleteByBookId`; private `mapAuthor` | Manages the `book_authors` many-to-many table. `replaceForBook` deduplicates IDs with `LinkedHashSet`, deletes old links, and batch-inserts new links inside the caller's transaction. |
| 27 | `JdbcDashboardDAO` | `public class implements DashboardDAO`; field `private final LoanDAO loanDao`; two constructors | `loanDao` | `getStats(Connection, LocalDate)` | Dashboard metrics. Composes a `LoanDAO` so active/overdue predicates exist once; the package-private constructor allows same-package test substitution. |
| 28 | `JdbcAuthorDAO` | `public class extends AbstractNamedEntityDAO<Author> implements AuthorDAO`; no instance fields | No instance fields | Public no-arg constructor; `protected` overrides `mapRow`, `setId`, `getId`, `getName` | Author DAO. Inherits CRUD/search/nameExists from the abstract base; supplies table metadata and mapping only. |
| 29 | `JdbcCategoryDAO` | `public class extends AbstractNamedEntityDAO<Category> implements CategoryDAO`; no instance fields | No instance fields | Public no-arg constructor; `protected` overrides `mapRow`, `setId`, `getId`, `getName` | Category DAO. Passes `caseInsensitiveName = true`, matching the unique lower-name index. |
| 30 | `JdbcPublisherDAO` | `public class extends AbstractNamedEntityDAO<Publisher> implements PublisherDAO`; no instance fields | No instance fields | Public no-arg constructor; `protected` overrides `mapRow`, `setId`, `getId`, `getName` | Publisher DAO. Inherits the shared reference-table behavior. |

Table 2 shows the detailed design of all 30 production classes. The model and criteria classes keep their state private and expose accessors; the JDBC DAOs are stateless apart from their SQL constants, with `JdbcDashboardDAO.loanDao` as the only dependency field; `AppConfig` and `DatabaseConnection` are final utility classes, and `DataAccessException` is the unchecked exception type. The two abstract classes appear again in Table 3 because their abstract hooks and shared concrete algorithms need a separate explanation.

#### Table 3. Details of Abstract Classes

| No | Abstract Class | Abstract methods | Concrete methods | Description |
|---:|---|---|---|---|
| 1 | `AbstractNamedEntityDAO<T>` | `protected T mapRow(ResultSet)`; `protected void setId(T, int)`; `protected int getId(T)`; `protected String getName(T)` | `public Optional<T> findById(Connection, int)`; `public Page<T> search(Connection, BookSearchCriteria)`; `public int insert(Connection, T)`; `public void update(Connection, T)`; `public void delete(Connection, int)`; `public boolean nameExists(Connection, String, Integer)` | Generic template-method base for `authors`, `categories`, and `publishers`. The concrete CRUD/search algorithms are written once; subclasses supply only the four mapping/access hooks. Package-private; extended by `JdbcAuthorDAO`, `JdbcCategoryDAO`, and `JdbcPublisherDAO`. |
| 2 | `PageCriteria` | None. It is declared `abstract` to prevent direct instantiation, not to force a method implementation. | `public Integer getPage()`; `public void setPage(Integer)`; `public Integer getSize()`; `public void setSize(Integer)` | Shared pagination state for `BookSearchCriteria`, `MemberSearchCriteria`, and `LoanSearchCriteria`. The concrete getters/setters clamp the page index and page size so every subclass inherits the same bounds. |

`RowMapper<T>` is a one-method **interface**, not an abstract class; it is described in Section VI. `DataAccessException` is a concrete class and is therefore listed in Table 2, not here.

**Visibility and modifier summary**

| Modifier | Where used | Why |
|---|---|---|
| `private` fields | All model classes, criteria, `Page`, `AbstractNamedEntityDAO` metadata, `JdbcDashboardDAO.loanDao` | Encapsulation: callers use getters/setters or constructor arguments, so invariants stay inside the class. |
| `public` methods | Model accessors, DAO interface methods, `DatabaseConnection.getConnection()` | Cross-package API used by other layers. |
| `protected` methods | `AbstractNamedEntityDAO.mapRow/setId/getId/getName` | Visible to subclasses only; they are implementation hooks, not public API. |
| package-private classes | `AbstractNamedEntityDAO`, `JdbcSupport` | Hidden inside `com.library.dao.jdbc`; service/controller code must depend on `com.library.dao` interfaces. |
| package-private methods/constructors | `JdbcSupport` static helpers, `AbstractNamedEntityDAO` constructor, `JdbcDashboardDAO(LoanDAO)` | Visible only inside `com.library.dao.jdbc`; keeps helper mechanics and the test seam out of the public API. |
| `final` classes | `AppConfig`, `DatabaseConnection`, `JdbcSupport` | Utility classes are not designed for inheritance. |
| `final` fields | `Page` metadata, `DataAccessException.sqlState`, DAO metadata | Immutable after construction; safe to share and reason about. |
| `static` / `static final` | `JdbcSupport` methods, `DatabaseConnection.getConnection`, `AppConfig` constants, SQL strings | Stateless behavior and shared constants; SQL text is compiled once per class. |
| `abstract` | `PageCriteria`, `AbstractNamedEntityDAO` | Prevent direct instantiation and force subclasses to supply the missing behavior. |

### 2. Some OOP Techniques

#### 2.1 Overloading

Overloading means several methods or constructors share a name but differ in parameter list. The project uses overloading in three places.

**(a) Entity constructors — no-arg constructor plus full constructor**

```java
public class Book {
    public Book() {
    }

    public Book(Integer bookId, String isbn, String title,
                Integer publisherId, Integer categoryId, Integer publicationYear) {
        this.bookId = bookId;
        this.isbn = isbn;
        this.title = title;
        this.publisherId = publisherId;
        this.categoryId = categoryId;
        this.publicationYear = publicationYear;
    }
}
```

`Book()`, `Loan()`, `Member()`, `BookCopy()`, `Author()`, `Category()`, `Publisher()`, and `DashboardStats()` support JavaBean-style creation by JDBC mappers; the full constructor is convenient for tests and service code.

**(b) `JdbcSupport.fillParams` — varargs overload and `List` overload**

```java
static void fillParams(PreparedStatement ps, Object... params) throws SQLException {
    for (int i = 0; i < params.length; i++) {
        ps.setObject(i + 1, params[i]);
    }
}

static void fillParams(PreparedStatement ps, List<Object> params) throws SQLException {
    for (int i = 0; i < params.size(); i++) {
        ps.setObject(i + 1, params.get(i));
    }
}
```

The varargs form is used by fixed-parameter queries (`queryOne`, `queryList`, `insert`, `update`); the `List<Object>` form is used by dynamic search queries, where the number of filter parameters is not known at compile time. The compiler selects the correct overload from the argument type.

**(c) Constructors in support/exception classes**

```java
public DataAccessException(String message, SQLException cause) { ... }
public DataAccessException(String message, String sqlState, Throwable cause) { ... }
public DataAccessException(String message, Throwable cause) { ... }
public DataAccessException(String message) { ... }
```

`JdbcDashboardDAO` also has two constructors: a public no-arg constructor that creates `new JdbcLoanDAO()` and a package-private constructor that accepts a `LoanDAO` for tests. `DashboardStats` has a no-arg constructor and a six-argument constructor. Overloading keeps call sites readable while preserving a single class name.

#### 2.2 Overriding

Overriding means a subclass or implementation class replaces an inherited method with its own behavior. The project uses overriding for interface methods, abstract hooks, and `Object` methods.

**(a) DAO interface implementation**

```java
public interface BookDAO {
    Optional<Book> findById(Connection c, int bookId);
    Page<Book> search(Connection c, BookSearchCriteria criteria);
    int insert(Connection c, Book book);
    void update(Connection c, Book book);
    void delete(Connection c, int bookId);
    boolean isbnExists(Connection c, String isbn, Integer excludeBookId);
}

public class JdbcBookDAO implements BookDAO {
    @Override
    public Optional<Book> findById(Connection c, int bookId) {
        return JdbcSupport.queryOne(c, FIND_BY_ID,
                "Failed to find book by id: " + bookId, rs -> mapBook(rs), bookId);
    }

    @Override
    public int insert(Connection c, Book book) {
        String isbn = trimIsbn(book.getIsbn());
        int id = JdbcSupport.insert(c, INSERT, "Failed to insert book: " + isbn,
                isbn, book.getTitle(), book.getPublisherId(), book.getCategoryId(),
                book.getPublicationYear());
        book.setBookId(id);
        return 1;
    }
}
```

The six direct implementation classes use `@Override` on every DAO method they implement. The three reference DAOs inherit the `findById`, `search`, `insert`, `update`, `delete`, and `nameExists` implementations from `AbstractNamedEntityDAO` and use `@Override` on the protected abstract hooks they fill in. The caller sees only `BookDAO`; the JVM dispatches to `JdbcBookDAO` at runtime.

**(b) Abstract hook overriding in the reference DAOs**

```java
public class JdbcAuthorDAO extends AbstractNamedEntityDAO<Author> implements AuthorDAO {

    @Override
    protected Author mapRow(ResultSet rs) throws SQLException {
        Author author = new Author();
        author.setAuthorId(rs.getInt("author_id"));
        author.setName(rs.getString("name"));
        author.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return author;
    }

    @Override
    protected void setId(Author author, int id) {
        author.setAuthorId(id);
    }

    @Override
    protected int getId(Author author) {
        return author.getAuthorId();
    }

    @Override
    protected String getName(Author author) {
        return author.getName();
    }
}
```

`AbstractNamedEntityDAO.findById` calls `mapRow(rs)`, `insert` calls `getName(...)` and `setId(...)`, `update` calls `getName(...)` and `getId(...)`, and `delete` uses the supplied id. Because these methods are abstract, the base class can run one generic algorithm while the subclass decides how to read/write the concrete entity. This is the **template method** pattern.

**(c) Overriding `Object` methods**

```java
@Override
public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Book)) return false;
    Book book = (Book) o;
    return Objects.equals(bookId, book.bookId);
}

@Override
public int hashCode() {
    return Objects.hash(bookId);
}

@Override
public String toString() {
    return "Book{bookId=" + bookId + ", isbn='" + isbn + "', title='" + title + "'}";
}
```

`Book`, `BookCopy`, `Loan`, `Member`, `Author`, `Category`, `Publisher`, and `Page<T>` override `equals`, `hashCode`, and `toString`. Saved entities compare by primary key; unsaved entities (`id == null`) use identity equality and `System.identityHashCode`, so two distinct unsaved instances are never equal. `DataAccessException` overrides `getMessage()` to append `SQLState`. `@Override` makes the compiler verify the signature; a typo becomes a compile error instead of a silently overloaded method.

### 3. Inheritance

The project uses inheritance sparingly: one abstract JDBC base class, one abstract criteria base class, and interface realization. Composition is preferred for the rest.

| Inheritance form | Example | Purpose |
|---|---|---|
| Abstract class inheritance | `JdbcAuthorDAO`, `JdbcCategoryDAO`, `JdbcPublisherDAO` extend `AbstractNamedEntityDAO<T>` | Reuse CRUD, search, pagination, and duplicate-name SQL for the three `(id, name, created_at)` tables. Subclasses provide only `mapRow`, `setId`, `getId`, and `getName`. |
| Abstract criteria inheritance | `BookSearchCriteria`, `MemberSearchCriteria`, `LoanSearchCriteria` extend `PageCriteria` | Share `page`/`size` state and clamping rules; subclasses add only their own filters. |
| Interface realization | `JdbcBookDAO implements BookDAO`; the same pattern for 9 DAO pairs | Separate the contract in `com.library.dao` from the JDBC implementation in `com.library.dao.jdbc`, so the service layer depends on interfaces. |
| Exception inheritance | `DataAccessException extends RuntimeException` | DAO interfaces do not declare checked `SQLException`; callers can handle or propagate one project exception. |
| Implicit enum inheritance | `CopyStatus`, `LoanStatus`, `MemberStatus` extend `java.lang.Enum` | Type-safe constants with compiler-checked values; no custom subclassing. |
| Composition (not inheritance) | `JdbcDashboardDAO` has a `LoanDAO`; `Book` has a `List<Author>`; `Page<T>` has a `List<T>` | Avoids fragile deep hierarchies and keeps responsibilities separate. |

**Representative inheritance code**

```java
abstract class AbstractNamedEntityDAO<T> {

    private final String table;
    private final String idColumn;
    private final String entityLabel;
    private final boolean caseInsensitiveName;

    AbstractNamedEntityDAO(String table, String idColumn,
                           String entityLabel, boolean caseInsensitiveName) {
        this.table = table;
        this.idColumn = idColumn;
        this.entityLabel = entityLabel;
        this.caseInsensitiveName = caseInsensitiveName;
    }

    public Optional<T> findById(Connection c, int id) {
        String sql = "SELECT " + idColumn + ", name, created_at FROM " + table
                + " WHERE " + idColumn + " = ?";
        return JdbcSupport.queryOne(c, sql,
                "Failed to find " + entityLabel + " by id: " + id, rs -> mapRow(rs), id);
    }

    protected abstract T mapRow(ResultSet rs) throws SQLException;
    protected abstract void setId(T entity, int id);
    protected abstract int getId(T entity);
    protected abstract String getName(T entity);
}

public class JdbcCategoryDAO
        extends AbstractNamedEntityDAO<Category>
        implements CategoryDAO {

    public JdbcCategoryDAO() {
        super("categories", "category_id", "category", true);
    }

    @Override
    protected Category mapRow(ResultSet rs) throws SQLException {
        Category category = new Category();
        category.setCategoryId(rs.getInt("category_id"));
        category.setName(rs.getString("name"));
        category.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return category;
    }

    // setId, getId, getName omitted for brevity
}
```

`JdbcCategoryDAO` reuses `findById`, `search`, `insert`, `update`, `delete`, and `nameExists` from the base class. It is also a `CategoryDAO`, so it can be injected wherever the interface is required.

### 4. Access Control

Java access control is applied at four levels in this project: data (fields), methods, classes, and packages. Tables 4 and 5 (the guideline's Table X1 and X2) give the field- and method-level detail required by the report template; Section V explains the package boundaries. In this report, **package-private** means Java's default access (no modifier).

#### Table 4. Data Access Control

| No | Data | Class | Modifier | Description |
|---:|---|---|---|---|
| 1 | `bookId`, `isbn`, `title`, `publisherId`, `categoryId`, `publicationYear`, `createdAt`; display projections `publisherName`, `categoryName`, `authors`, `availableCopies` | `Book` | `private` | Only `Book` methods touch the fields. Other packages use public getters/setters; JDBC mappers populate the object through those setters. |
| 2 | `content`, `totalElements`, `totalPages`, `page`, `size` | `Page<T>` | `private final` | Page metadata is immutable after construction. The constructor copies the content into an unmodifiable list, so callers cannot change the page through the returned `List`. |
| 3 | `page`, `size` | `PageCriteria` | `private` | Subclasses inherit the pagination behavior, not direct field access. Public setters clamp the values before storing them. |
| 4 | `table`, `idColumn`, `entityLabel`, `caseInsensitiveName` | `AbstractNamedEntityDAO<T>` | `private final` | SQL metadata is fixed by the subclass constructor through `super(...)` and cannot be changed later. |
| 5 | `loanDao` | `JdbcDashboardDAO` | `private final` | Composition detail used by `getStats`; there is no setter, so the dependency cannot be swapped after construction. |
| 6 | `sqlState` | `DataAccessException` | `private final` | Diagnostic state is exposed only through `getSqlState()`; it cannot be reassigned. |
| 7 | `DEFAULT_URL`, `DEFAULT_USER`, `ENV_URL`, `ENV_USER`, `ENV_PASSWORD`, `ENV_CONFIG` | `DatabaseConnection` | `private static final` | Connection defaults and environment-variable names are internal. No password constant exists; the password is loaded at runtime from outside the workspace. |
| 8 | `SQLSTATE_UNIQUE_VIOLATION`, `SQLSTATE_FOREIGN_KEY_VIOLATION`, `SQLSTATE_CHECK_VIOLATION`, `LOAN_PERIOD_DAYS`, `DEFAULT_PAGE_SIZE`, `MAX_PAGE_SIZE`, `DEFAULT_PAGE` | `AppConfig` | `public static final` | Shared immutable constants. They are public because criteria and DAO code in other packages need the same limits and SQLState values; `final` prevents reassignment. |
| 9 | `AVAILABLE`, `BORROWED`, `MAINTENANCE`, `ACTIVE`, `RETURNED`, `INACTIVE` | `CopyStatus`, `LoanStatus`, `MemberStatus` | `public static final` (implicit) | Enum constants are the only instances of each enum, and every enum constructor is private. |

Fields are private unless they are immutable shared constants. `AppConfig` is the deliberate exception: its `public static final` constants are read by `PageCriteria` and DAOs in other packages, and `final` means exposing them does not allow reassignment. `Page` is the strongest data-encapsulation example because its metadata is `final` and its content list is copied into an unmodifiable list.

Access control at class, package, and interface level follows the same boundary:

- **Class level:** model classes, DAO interfaces, JDBC DAOs, `AppConfig`, `DatabaseConnection`, and `DataAccessException` are `public`; `AbstractNamedEntityDAO` and `JdbcSupport` are package-private implementation classes.
- **Package level:** `com.library.dao` exposes contracts, while `com.library.dao.jdbc` hides SQL and JDBC mechanics. The service layer depends on `com.library.dao` without importing `java.sql` implementation classes.
- **Interface level:** the nine DAO interfaces are public and their methods are implicitly `public abstract` because the service/controller layers use them; the nested `RowMapper<T>` is package-private because it is only a helper for `JdbcSupport`.

#### Table 5. Method Access Control

| No | Method | Class | Modifier | Description |
|---:|---|---|---|---|
| 1 | `getTitle`, `setTitle`, `getBookId`, `setBookId`, and the other model accessors | `Book`, `BookCopy`, `Loan`, `Member`, `Author`, `Category`, `Publisher`, `DashboardStats` | `public` | Cross-package API for JDBC mappers, JSP/EL, the Controller, and tests. The fields themselves remain private. |
| 2 | `getContent`, `getTotalElements`, `getTotalPages`, `getPage`, `getSize`, `isFirst`, `isLast`, `hasNext`, `hasPrevious` | `Page<T>` | `public` | Read-only pagination accessors. There are no setters, so a page cannot be modified after construction. |
| 3 | `getPage`, `setPage`, `getSize`, `setSize` | `PageCriteria` | `public` | Search-criteria API. The setters clamp negative pages and oversized page sizes before storing the value. |
| 4 | `findById`, `search`, `insert`, `update`, `delete`, `nameExists` | `AbstractNamedEntityDAO<T>` | `public` | Inherited by the public `JdbcAuthorDAO`, `JdbcCategoryDAO`, and `JdbcPublisherDAO`; callers use them through `AuthorDAO`, `CategoryDAO`, and `PublisherDAO`. |
| 5 | `mapRow`, `setId`, `getId`, `getName` | `AbstractNamedEntityDAO<T>` | `protected abstract` | Hooks that only subclasses implement. They are not part of the public DAO contract. |
| 6 | `likePattern`, `fillParams`, `queryOne`, `queryList`, `queryLong`, `exists`, `update`, `updateExpectingRow`, `insert`, `search` | `JdbcSupport` | package-private `static` | Shared JDBC mechanics. Only `com.library.dao.jdbc` can call them, so the service layer cannot bypass the DAO interfaces. |
| 7 | `getConnection` | `DatabaseConnection` | `public static` | Connection factory entry point. The caller owns closing and transaction boundaries. |
| 8 | `loadExternalPassword` | `DatabaseConnection` | `private static` | Password-resolution detail; it is not callable outside the class and its value is never logged. |
| 9 | `JdbcDashboardDAO(LoanDAO)` | `JdbcDashboardDAO` | package-private constructor | Test seam for supplying a fake `LoanDAO`; production code uses the public no-arg constructor. |
| 10 | `appendSearchFilters`, `appendFilters`, `mapBook`, `mapLoan`, `mapMember`, and the other row/filter helpers | `JdbcBookDAO`, `JdbcLoanDAO`, `JdbcMemberDAO`, and the other JDBC DAOs | `private` | SQL composition and row-mapping details; they are invisible outside each DAO class. |
| 11 | `getSqlState` | `DataAccessException` | `public` | Exposes the SQLState for diagnostics while the field stays private and final. |
| 12 | `map(ResultSet)` | `RowMapper<T>` | package-private interface | The nested interface is package-private, so its `map` method is not reachable outside `com.library.dao.jdbc`; it is implemented by lambdas such as `rs -> mapBook(rs)` and called only by `JdbcSupport`. |
| 13 | `getStats` | `JdbcDashboardDAO` | `public` | Dashboard read operation exposed through the public `DashboardDAO` interface. |

Public methods form the API used by the Controller/Service and the JSP views. Protected methods exist only as subclass hooks. Package-private methods are limited to `com.library.dao.jdbc`, and private methods are class-internal details. This layered access control prevents callers from bypassing the DAO contract or depending on JDBC mechanics.

### 5. Encapsulation, Inheritance, and Polymorphism

The project applies the three core OOP features directly; each subsection below uses a sample from the current source and explains why it belongs to that feature.

#### 5.1 Encapsulation

Encapsulation hides object state behind methods so callers cannot put an object into an invalid state. `Book` keeps every field private and exposes public accessors:

```java
public class Book {
    private String title;
    // other fields omitted

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
```

`Page` goes further: its metadata fields are `final`, and the constructor makes a defensive copy of the content list:

```java
private final List<T> content;

public Page(List<T> content, long totalElements, int page, int size) {
    this.content = content != null
            ? Collections.unmodifiableList(new ArrayList<>(content))
            : Collections.emptyList();
    this.totalElements = totalElements;
    this.totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    this.page = Math.max(0, page);
    this.size = Math.max(1, size);
}
```

`PageCriteria` enforces its own bounds instead of trusting callers:

```java
public void setSize(Integer size) {
    this.size = size != null
            ? Math.min(Math.max(1, size), AppConfig.MAX_PAGE_SIZE)
            : AppConfig.DEFAULT_PAGE_SIZE;
}
```

These samples show encapsulation because the data is private, the public API is small, and validation or copying happens inside the class rather than in the caller.

#### 5.2 Inheritance

Inheritance expresses an "is-a" relationship and lets a subclass reuse behavior from a superclass. The clearest example is the reference-DAO hierarchy:

```java
public class JdbcAuthorDAO
        extends AbstractNamedEntityDAO<Author>
        implements AuthorDAO {

    public JdbcAuthorDAO() {
        super("authors", "author_id", "author", false);
    }

    @Override
    protected Author mapRow(ResultSet rs) throws SQLException {
        Author author = new Author();
        author.setAuthorId(rs.getInt("author_id"));
        author.setName(rs.getString("name"));
        author.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return author;
    }
}
```

`JdbcAuthorDAO` inherits `findById`, `search`, `insert`, `update`, `delete`, and `nameExists` from `AbstractNamedEntityDAO<Author>` and supplies only the four abstract hooks. The same pattern is used by `JdbcCategoryDAO` and `JdbcPublisherDAO`. Two other inheritance relationships are `BookSearchCriteria` / `MemberSearchCriteria` / `LoanSearchCriteria` extending `PageCriteria`, and `DataAccessException` extending `RuntimeException`.

The project also shows where inheritance is **not** appropriate. `JdbcDashboardDAO` has a `LoanDAO` field instead of extending a loan class, and `Book` has a `List<Author>` instead of extending `Author`. These are composition relationships because a dashboard is not a loan and a book is not an author.

#### 5.3 Polymorphism

Polymorphism lets one reference type work with different concrete implementations. The DAO layer uses runtime polymorphism through interfaces:

```java
BookDAO dao = new JdbcBookDAO();
Optional<Book> book = dao.findById(connection, bookId);
```

The variable type is `BookDAO`, but the JVM dispatches `findById` to `JdbcBookDAO` at runtime. The service layer can substitute another implementation without changing its own code.

Overloading provides compile-time polymorphism. `JdbcSupport.fillParams` has two signatures:

```java
JdbcSupport.fillParams(ps, 1, "Clean Code");
JdbcSupport.fillParams(ps, List.of(1, "Clean Code"));
```

The compiler selects the varargs version for the first call and the `List<Object>` version for the second. `DataAccessException` uses the same idea with four constructors.

Finally, `RowMapper<T>` is a functional interface used polymorphically by the JDBC helpers:

```java
return JdbcSupport.queryOne(c, FIND_BY_ID,
        "Failed to find book by id: " + bookId,
        rs -> mapBook(rs), bookId);
```

`JdbcSupport` knows only that it received a `RowMapper<Book>`; it calls `map(rs)` without knowing which method implements the mapping. The lambda `rs -> mapBook(rs)` is the concrete implementation. Overridden `toString()`, `equals()`, and `hashCode()` methods in the model classes are further examples of runtime polymorphism.

The three features are complementary rather than alternatives:

| Feature | Mechanism used | Project example | Benefit |
|---|---|---|---|
| Encapsulation | Private fields, public accessors, `final` metadata, defensive copies, package-private helpers | `Book` private fields + getters/setters; `Page` unmodifiable content; `PageCriteria` clamping | Keeps invariants inside the class and hides representation |
| Inheritance | `extends` for true is-a reuse; interfaces for contracts | `JdbcAuthorDAO extends AbstractNamedEntityDAO<Author>`; `BookSearchCriteria extends PageCriteria`; `DataAccessException extends RuntimeException` | Reuses shared algorithms and models specialization |
| Polymorphism | Interface references with runtime dispatch; overloaded methods; functional interfaces | `BookDAO` → `JdbcBookDAO`; `fillParams` overloads; `RowMapper` lambda | Lets callers depend on abstractions and swap implementations |

Inheritance and interfaces enable polymorphism, while encapsulation protects the state that polymorphic code manipulates. The project therefore uses inheritance only where the is-a relationship is real, and relies on composition for the rest.

---

## IV. 3-TIER MODEL

The project follows a three-tier MVC design. Both the Person 1 persistence/UI layers and the Person 2 Controller/Service layers are implemented and integrated.

| Tier | Actual artifacts | Responsibility | Status |
|---|---|---|---|
| Presentation | `src/main/webapp/WEB-INF/views/**` — 15 JSPs (`books/*`, `members/*`, `loans/*`, `dashboard.jsp`, `errors/*`, `common/*`), `WEB-INF/tags/pagination.tag`, `assets/css/app.css`, `assets/js/app.js` | Server-rendered HTML, shared pagination tag, form layout, confirm dialogs, status styling. JSPs use JSTL/EL only; no Java scriptlets. | Implemented; reachable through the Servlet controllers. |
| Controller / service | `com.library.controller` (13 servlets plus `BaseServlet`/`RequestParams`), `com.library.service` (4 interfaces), `com.library.service.impl` (4 implementations), `com.library.service.policy` (`LoanPolicy`), `com.library.filter` (CSRF, flash, encoding), `com.library.util` (`Flash`, `SqlStateMapper`, `TransactionManager`) | Request parsing, validation, PRG redirects, error-status mapping, business rules, overdue calculation, explicit JDBC transactions, CSRF protection. | Implemented and verified over HTTP. |
| Data access | `com.library.dao` (9 interfaces), `com.library.dao.jdbc` (9 JDBC DAOs + `JdbcSupport` + `AbstractNamedEntityDAO`), `com.library.model`, `com.library.model.criteria`, `com.library.exception` | DAO contracts, handwritten SQL, row mapping, pagination, search filters, generated keys, transaction-participating reads/writes. | Implemented and tested. |
| Data | PostgreSQL 16.15; `src/main/resources/db/schema.sql`, `seed.sql`; 8 application tables, foreign keys, CHECK constraints, unique/partial indexes, `unaccent` extension | Persistent storage and database-enforced invariants (unique ISBN/copy code/member code, loan date rules, status values, delete restrictions). | Implemented and applied to `library_db` and `library_test`. |

**Request flow**

```text
Browser
  │
  ▼
JSP view (presentation tier)
  │
  ▼
Controller / Servlet (BaseServlet + concrete servlets)
  │
  ▼
Service / business rules (interfaces + implementations + LoanPolicy)
  │  owns Connection, setAutoCommit, commit, rollback, close
  ▼
DAO interface (com.library.dao)
  │
  ▼
JDBC implementation (com.library.dao.jdbc)
  │
  ▼
JdbcSupport → JDBC Driver → PostgreSQL (data tier)
```

**Executable test flow**

```text
JUnit DAO/service tests (psql for the manual SQL scripts)
  │  tests create Connection via DatabaseConnection or an injected ConnectionFactory
  ▼
DAO interface → Jdbc*DAO → JdbcSupport → PostgreSQL
  │  the service/test caller commits or rolls back; DAO never commits
  ▼
Assertions / result sets
```

Key boundary rules:

- DAO methods receive the caller's `java.sql.Connection`; they never call `commit`, `rollback`, or `close`.
- The service layer owns transaction boundaries; this is why `JdbcLoanDAO.findByIdForUpdate` and `JdbcBookCopyDAO.findByIdForUpdate` use `SELECT ... FOR UPDATE`.
- The presentation tier never imports JDBC classes; it receives models from the controller.
- The data tier enforces the same rules as the DAO where possible (unique constraints, CHECK constraints, foreign keys) so invalid states are rejected even if application code is bypassed.

---

## V. PACKAGE DESIGN

```text
com.library
├── config
│   ├── AppConfig.java
│   ├── AppStartupListener.java
│   ├── ConnectionFactory.java
│   ├── DatabaseConnection.java
│   └── DatabaseConnectionFactory.java
├── controller
│   ├── BaseServlet.java
│   ├── Book{List,View,Create,Edit,Delete}Servlet.java
│   ├── DashboardServlet.java
│   ├── Loan{Borrow,Return,History,Overdue}Servlet.java
│   ├── Member{List,Create,Edit}Servlet.java
│   └── RequestParams.java
├── dao
│   ├── AuthorDAO.java
│   ├── BookAuthorDAO.java
│   ├── BookCopyDAO.java
│   ├── BookDAO.java
│   ├── CategoryDAO.java
│   ├── DashboardDAO.java
│   ├── LoanDAO.java
│   ├── MemberDAO.java
│   ├── PublisherDAO.java
│   └── jdbc
│       ├── AbstractNamedEntityDAO.java
│       ├── JdbcAuthorDAO.java
│       ├── JdbcBookAuthorDAO.java
│       ├── JdbcBookCopyDAO.java
│       ├── JdbcBookDAO.java
│       ├── JdbcCategoryDAO.java
│       ├── JdbcDashboardDAO.java
│       ├── JdbcLoanDAO.java
│       ├── JdbcMemberDAO.java
│       ├── JdbcPublisherDAO.java
│       └── JdbcSupport.java
├── exception
│   ├── BusinessRuleException.java
│   ├── DataAccessException.java
│   ├── LibraryException.java
│   ├── NotFoundException.java
│   └── ValidationException.java
├── filter
│   ├── CsrfFilter.java
│   ├── EncodingFilter.java
│   └── FlashFilter.java
├── model
│   ├── Author.java
│   ├── Book.java
│   ├── BookCopy.java
│   ├── Category.java
│   ├── DashboardStats.java
│   ├── Loan.java
│   ├── Member.java
│   ├── Page.java
│   ├── Publisher.java
│   ├── criteria
│   │   ├── BookSearchCriteria.java
│   │   ├── LoanSearchCriteria.java
│   │   ├── MemberSearchCriteria.java
│   │   └── PageCriteria.java
│   └── enums
│       ├── CopyStatus.java
│       ├── LoanStatus.java
│       └── MemberStatus.java
├── service
│   ├── BookService.java
│   ├── DashboardService.java
│   ├── LoanService.java
│   ├── MemberService.java
│   ├── impl
│   │   ├── BookServiceImpl.java
│   │   ├── DashboardServiceImpl.java
│   │   ├── LoanServiceImpl.java
│   │   └── MemberServiceImpl.java
│   └── policy
│       └── LoanPolicy.java
└── util
    ├── Flash.java
    ├── SqlStateMapper.java
    └── TransactionManager.java
```

| Package | Classes | Responsibility | Allowed dependencies |
|---|---|---|---|
| `com.library.config` | `AppConfig`, `AppStartupListener`, `ConnectionFactory`, `DatabaseConnection`, `DatabaseConnectionFactory` | Shared constants, startup check, and the PostgreSQL connection factory. | `java.sql`, `java.io`, `java.util`, Jakarta Servlet; no dependency on DAO or model classes. |
| `com.library.model` | `Book`, `BookCopy`, `Loan`, `Member`, `Author`, `Category`, `Publisher`, `Page<T>`, `DashboardStats` | Domain entities and the generic pagination wrapper. | `com.library.model.enums`, `java.time`, `java.util`; **no dependency on DAO or JDBC**. |
| `com.library.model.criteria` | `PageCriteria` (abstract), `BookSearchCriteria`, `MemberSearchCriteria`, `LoanSearchCriteria` | Search filter beans and shared pagination state. | `com.library.config.AppConfig`, `com.library.model.enums`, `java.time`. |
| `com.library.model.enums` | `CopyStatus`, `LoanStatus`, `MemberStatus` | Type-safe status values that mirror database `CHECK` constraints. | No project-internal dependency. |
| `com.library.dao` | 9 DAO interfaces | Contracts for persistence operations, expressed in model types. | `com.library.model`, `com.library.model.criteria`, `com.library.model.enums`, `java.sql`, `java.time`, `java.util`. |
| `com.library.dao.jdbc` | 9 JDBC DAOs, `AbstractNamedEntityDAO<T>`, `JdbcSupport` | Handwritten SQL, JDBC mechanics, row mapping, pagination. | `com.library.dao`, `com.library.model`, `com.library.exception`, `java.sql`, `java.time`, `java.util`. |
| `com.library.exception` | `DataAccessException`, `LibraryException`, `ValidationException`, `BusinessRuleException`, `NotFoundException` | Database failures and user-safe business failures. | `java.sql`; no dependency on DAO or model classes. |
| `com.library.service` | `BookService`, `MemberService`, `LoanService`, `DashboardService` | Business-operation contracts and transaction boundaries. | `com.library.model`, `java.time`, `java.util`. |
| `com.library.service.impl` | `BookServiceImpl`, `MemberServiceImpl`, `LoanServiceImpl`, `DashboardServiceImpl` | Validation, SQLState translation, explicit JDBC transactions, overdue enrichment. | `com.library.service`, `com.library.dao`, `com.library.dao.jdbc`, `com.library.config`, `com.library.model`, `com.library.exception`, `com.library.util`, `java.sql`. |
| `com.library.service.policy` | `LoanPolicy` | Due-date, overdue, and consistency rules shared by loan services. | `com.library.config`, `com.library.model`, `java.time`. |
| `com.library.controller` | `BaseServlet`, 13 servlets, `RequestParams` | Request parsing, validation feedback, PRG redirects, and HTTP error mapping. | `com.library.service`, `com.library.model`, `com.library.exception`, `com.library.util`, Jakarta Servlet. |
| `com.library.filter` | `CsrfFilter`, `FlashFilter`, `EncodingFilter` | Security token, flash messages, and UTF-8 encoding. | `com.library.util`, Jakarta Servlet. |
| `com.library.util` | `Flash`, `SqlStateMapper`, `TransactionManager` | Session messages, SQLState predicates, and JDBC transaction helpers. | `com.library.config`, `com.library.exception`, Jakarta Servlet, `java.sql`. |

**Dependency rules**

1. `model` is the center of the package graph. It depends on enums and standard library only, so it can be reused by the service/controller layers without dragging JDBC along.
2. `dao` depends on `model` (method parameters and return types), never on `dao.jdbc`. Callers program to interfaces.
3. `dao.jdbc` depends on `dao` (implements the contracts), `model` (mapping), and `exception` (wrapping SQL errors). It is the only package that imports `java.sql` besides `config`, `service.impl`, and `util`.
4. `config` is deliberately small. `AppConfig` is used by criteria for pagination defaults; `DatabaseConnection` is used by the production connection factory; DAOs receive a `Connection`.
5. `exception` has no project-internal dependency, so any layer can catch or translate `DataAccessException`.
6. `service.impl` depends on DAO interfaces and JDBC implementations, owns transactions, and is the only place that maps SQLState to user-facing errors.
7. `controller` depends on service interfaces and models, never on JDBC or DAOs.
8. `filter` and `util` provide web/security/transaction helpers without owning business rules.

**Encapsulation at package level**

- `JdbcSupport` and `AbstractNamedEntityDAO` are **package-private**. Other packages cannot instantiate them; they are implementation details of `com.library.dao.jdbc`.
- The public surface of the persistence layer is `com.library.dao.*` plus the model classes. This keeps the service layer free of JDBC mapping details.
- `TransactionManager` exposes only static begin/commit/rollback/close methods; it does not expose a connection field or hide the service's transaction decisions.
- The controller package exposes only servlet classes and package-private `RequestParams`; JSPs are isolated under `WEB-INF`.

---

## VI. INTERFACE DESIGN

Java interfaces separate **what** an operation does from **how** it is implemented. The project has 9 public DAO interfaces, 4 public service interfaces, 1 nested row-mapper interface, and a `ConnectionFactory` interface.

### 1. DAO interfaces

| No | Interface | Implementation | Main methods | Purpose |
|---:|---|---|---|---|
| 1 | `AuthorDAO` | `JdbcAuthorDAO` | `findById`, `search`, `insert`, `update`, `delete`, `nameExists` | Author CRUD and name-duplicate check. |
| 2 | `CategoryDAO` | `JdbcCategoryDAO` | `findById`, `search`, `insert`, `update`, `delete`, `nameExists` | Category CRUD; names are compared case-insensitively. |
| 3 | `PublisherDAO` | `JdbcPublisherDAO` | `findById`, `search`, `insert`, `update`, `delete`, `nameExists` | Publisher CRUD and name-duplicate check. |
| 4 | `BookDAO` | `JdbcBookDAO` | `findById`, `search`, `insert`, `update`, `delete`, `isbnExists` | Book catalog; search includes keyword, publisher, category, author, availability. |
| 5 | `BookCopyDAO` | `JdbcBookCopyDAO` | `findByBookId`, `findByIdForUpdate`, `insert`, `updateStatus`, `deleteByBookId`, `findAvailableWithBook` | Physical copies, status changes, and locking for borrow/return. |
| 6 | `BookAuthorDAO` | `JdbcBookAuthorDAO` | `findByBookId`, `replaceForBook`, `deleteByBookId` | Many-to-many book–author links. |
| 7 | `MemberDAO` | `JdbcMemberDAO` | `findById`, `search`, `findAllActive`, `insert`, `update`, `memberCodeExists`, `emailExists` | Member CRUD, active members, unique code/email checks. |
| 8 | `LoanDAO` | `JdbcLoanDAO` | `insert`, `findByIdForUpdate`, `findActiveByCopyId`, `markReturned`, `search`, `findActive`, `existsByBookId`, `countActive`, `countOverdue` | Borrow/return persistence, history search, overdue counts. |
| 9 | `DashboardDAO` | `JdbcDashboardDAO` | `getStats(Connection, LocalDate)` | Six dashboard metrics in one read-only call. |

### 2. Internal interface: `RowMapper<T>`

`RowMapper<T>` is a package-private nested interface inside `JdbcSupport`. It is not part of the public API; it exists so the shared query helpers can accept a mapping function without duplicating result-set loops.

```java
interface RowMapper<T> {
    T map(ResultSet rs) throws SQLException;
}
```

Usage example:

```java
return JdbcSupport.queryOne(c, FIND_BY_ID,
        "Failed to find book by id: " + bookId,
        rs -> mapBook(rs), bookId);
```

`rs -> mapBook(rs)` is a lambda implementation of `RowMapper<Book>`. There are 15 such lambdas in production code and no method references.

### 3. Interface design rules used in the project

| Rule | Example | Reason |
|---|---|---|
| Put contracts in `com.library.dao`, implementations in `com.library.dao.jdbc` | `BookDAO` / `JdbcBookDAO` | The service layer depends on the interface; JDBC can be replaced without changing callers. |
| Pass `Connection` as the first parameter | `findById(Connection c, int bookId)` | The caller owns the transaction; a DAO must not hide connection creation or commit/rollback. |
| Return `Optional<T>` for zero-or-one reads | `Optional<Book> findById(...)` | Makes "not found" explicit and avoids returning `null`. |
| Return `Page<T>` for paginated searches | `Page<Book> search(...)` | Carries content, total elements, total pages, page index, and size in one object. |
| Return `List<T>` for multi-row reads | `List<BookCopy> findByBookId(...)` | Simple, typed collections; the caller decides how to render them. |
| Return `int` for inserts/status updates | `int insert(...)`, `int updateStatus(...)`, `int markReturned(...)` | Communicates affected-row count; insert methods also write the generated ID back into the model. |
| Return `void` when the row count is not needed | `void update(...)`, `void delete(...)`, `void deleteByBookId(...)` | Single-entity `update`/`delete` call `updateExpectingRow` and throw `DataAccessException` if nothing changed. `deleteByBookId` calls `update` and treats zero rows as a valid no-op. |
| Return `boolean` for existence checks | `isbnExists`, `emailExists`, `existsByBookId` | Clear predicate semantics for service validation. |
| Do not declare checked `SQLException` | All DAO methods | `DataAccessException` (unchecked) keeps the service layer free of JDBC exception handling. |

### 4. Service, controller, and connection interfaces (Person 2)

The following interfaces/classes are implemented and integrated:

- `com.library.service.BookService`, `MemberService`, `LoanService`, `DashboardService` — business rules, transaction boundaries, overdue computation, copy-status synchronization. Implemented by `service.impl.*`.
- `com.library.controller.*` — 14 servlet classes extending `BaseServlet`, which extends `HttpServlet`; controllers read request parameters, call services, set request attributes, forward to JSPs, and redirect after POST.
- `com.library.filter.*` — `EncodingFilter`, `FlashFilter`, and `CsrfFilter` implement the Jakarta `Filter` contract.
- `com.library.config.ConnectionFactory` — small interface with `DatabaseConnectionFactory` as the production implementation; service tests inject a `library_test` factory.

The DAO contracts remained stable throughout Person 2 integration; the service layer adapts validation and error handling without changing DAO signatures.

---

## Source files referenced

- Model: `src/main/java/com/library/model/{Book,BookCopy,Loan,Member,Author,Category,Publisher,Page,DashboardStats}.java`
- Criteria: `src/main/java/com/library/model/criteria/{PageCriteria,BookSearchCriteria,MemberSearchCriteria,LoanSearchCriteria}.java`
- Enums: `src/main/java/com/library/model/enums/{CopyStatus,LoanStatus,MemberStatus}.java`
- DAO interfaces: `src/main/java/com/library/dao/*.java`
- JDBC implementations: `src/main/java/com/library/dao/jdbc/*.java`
- Services: `src/main/java/com/library/service/{BookService,MemberService,LoanService,DashboardService}.java` and `service/impl/*.java`
- Policy: `src/main/java/com/library/service/policy/LoanPolicy.java`
- Controllers: `src/main/java/com/library/controller/*.java`
- Filters/utilities: `src/main/java/com/library/filter/*.java`, `src/main/java/com/library/util/*.java`
- Exception/config: `src/main/java/com/library/exception/*.java`, `src/main/java/com/library/config/*.java`
- Presentation: `src/main/webapp/WEB-INF/views/**`, `src/main/webapp/WEB-INF/tags/pagination.tag`
- Database: `src/main/resources/db/schema.sql`, `src/main/resources/db/seed.sql`
