# Java Project Defense Code Reference — Library Management System

Tài liệu tham chiếu kỹ thuật tiếng Việt giúp thành viên nhóm trả lời câu hỏi của giảng viên trong buổi bảo vệ đồ án Java. Mỗi khái niệm được trình bày theo cấu trúc: **đây là gì → vì sao dự án dùng → chính xác ở đâu trong mã nguồn**.

- **Repository:** https://github.com/ThanhTu-Micop/LMS
- **Phiên bản được phân tích:** mã nguồn hiện tại trên nhánh `main`; các tham chiếu `file:line` đã được rà soát lại sau lần tinh chỉnh gần nhất.
- **Ngôn ngữ tài liệu:** Tiếng Việt — định danh Java giữ nguyên tiếng Anh.
- **Quy ước đường dẫn:** mọi đường dẫn là repository-relative (ví dụ `src/main/java/com/library/model/Book.java:16`).

> **Lưu ý quan trọng về kiểm thử:** toàn bộ mã nguồn test đã bị xoá ở commit `ae84ec0` (18 file, 3076 dòng); dependency JUnit và plugin Surefire đã bị gỡ ở commit `ec09dc1`. Repo hiện tại **không có test tự động**. Mọi khẳng định "test pass" trong tài liệu này đều được đánh dấu rõ là **dữ liệu lịch sử, đã bị xoá**. Xem Part H để biết chi tiết.

---

## Mục lục

- [PART A — Kiến trúc dự án](#part-a--kiến-trúc-dự-án)
- [PART B — Bốn trụ cột OOP](#part-b--bốn-trụ-cột-oop)
- [PART C — Khái niệm Java cốt lõi](#part-c--khái-niệm-java-cốt-lõi)
- [PART D — Cơ sở dữ liệu và JDBC](#part-d--cơ-sở-dữ-liệu-và-jdbc)
- [PART E — Design Pattern](#part-e--design-pattern)
- [PART F — Business Logic](#part-f--business-logic)
- [PART G — Bảo mật](#part-g--bảo-mật)
- [PART H — Kiểm thử](#part-h--kiểm-thử)
- [PART I — Công nghệ Java và Maven](#part-i--công-nghệ-java-và-maven)
- [PART J — Ngân hàng câu hỏi bảo vệ](#part-j--ngân-hàng-câu-hỏi-bảo-vệ)
- [PART K — Bảng tra mã nguồn nhanh](#part-k--bảng-tra-mã-nguồn-nhanh)

---

## PART A — Kiến trúc dự án

### A.1 Tổng quan kiến trúc

LMS tuân theo kiến trúc **3 tầng (3-tier)** rõ ràng: **Presentation (JSP) → Business (Servlet + Service) → Data (DAO + PostgreSQL)**. Không có ORM; toàn bộ truy xuất dữ liệu dùng JDBC thuần.

```mermaid
flowchart LR
    B[Trình duyệt] --> F[Filter<br/>Encoding · CSRF · Flash]
    F --> C[Servlet Controller]
    C --> S[Service<br/>nghiệp vụ + transaction]
    S --> D[DAO / JDBC]
    D --> P[(PostgreSQL 16)]
    S --> M[Model / Page]
    C --> V[JSP / JSTL]
    M --> V
```

- **Presentation:** JSP, JSTL, EL, CSS, JavaScript thuần — không chứa logic nghiệp vụ.
- **Business:** Servlet nhận request, Service kiểm tra dữ liệu, điều phối transaction, gọi DAO.
- **Data:** DAO interface che giấu JDBC; JDBC DAO viết SQL, ánh xạ `ResultSet`, ném `DataAccessException`.

### A.2 Vòng đời request (Browser → Filter → Servlet → Service → DAO → DB)

Trace thực một request `POST /loans/borrow` (mượn sách):

| Bước | Lớp | File:line | Hành động |
|------|-----|-----------|-----------|
| 1 | Browser | — | Submit form `POST /loans/borrow` với `_csrf`, `memberId`, `copyId`, `loanDate` |
| 2 | EncodingFilter | `src/main/java/com/library/filter/EncodingFilter.java:28-35` | `request.setCharacterEncoding("UTF-8")` (:31), `response.setCharacterEncoding("UTF-8")` (:33), `chain.doFilter` (:34) |
| 3 | CsrfFilter | `src/main/java/com/library/filter/CsrfFilter.java:27-48` | `getOrCreateToken` (:32) — UUID tại :56; `isUnsafeMethod("POST")` true (:35); đọc `_csrf` param (:36) → khớp → `chain.doFilter` (:47). Sai → `SC_FORBIDDEN` (:41) |
| 4 | FlashFilter | `src/main/java/com/library/filter/FlashFilter.java:29-44` | `Flash.takeSuccess`/`takeError` (:34-35) chuyển flash từ session sang request attribute (:37-41) |
| 5 | LoanBorrowServlet.doPost | `src/main/java/com/library/controller/LoanBorrowServlet.java:61-96` | `RequestParams.integer("memberId"/"copyId")` (:64-65), `RequestParams.date("loanDate")` (:66); validation (:67-72); gọi `loanService.borrowBook(...)` (:79) |
| 6 | LoanServiceImpl.borrowBook | `src/main/java/com/library/service/impl/LoanServiceImpl.java:118-187` | Kiểm tra đầu vào (:120-131); `TransactionManager.begin(connectionFactory)` (:135) |
| 7 | TransactionManager.begin | `src/main/java/com/library/util/TransactionManager.java:19-28` | `connectionFactory.open()` (:20) → `DatabaseConnectionFactory.open()` (`config/DatabaseConnectionFactory.java:12-14`) → `DatabaseConnection.getConnection()` (`config/DatabaseConnection.java:50-72`) → `DriverManager.getConnection` (:71); `setAutoCommit(false)` (:22) |
| 8 | bookCopyDAO.findByIdForUpdate | `src/main/java/com/library/dao/jdbc/JdbcBookCopyDAO.java:68-78` | SQL `SELECT ... FROM book_copies WHERE copy_id = ? FOR UPDATE` (hằng số :32-34) |
| 9 | loanDAO.findActiveByCopyId | `src/main/java/com/library/dao/jdbc/JdbcLoanDAO.java:121-131` | SQL `... WHERE l.copy_id = ? AND l.return_date IS NULL FOR UPDATE` (hằng số :55-57) |
| 10 | memberDAO.findById | `src/main/java/com/library/dao/jdbc/JdbcMemberDAO.java:61-71` | Kiểm tra member tồn tại + ACTIVE |
| 11 | loanDAO.insert | `src/main/java/com/library/dao/jdbc/JdbcLoanDAO.java:83-107` | `INSERT INTO loans (...) VALUES (?, ?, ?, ?, ?, ?)` (hằng số :35-37), `RETURN_GENERATED_KEYS` |
| 12 | bookCopyDAO.updateStatus | `src/main/java/com/library/dao/jdbc/JdbcBookCopyDAO.java:104-113` | `UPDATE book_copies SET status = ? WHERE copy_id = ?` (hằng số :47-48) → `BORROWED` |
| 13 | TransactionManager.commit | `src/main/java/com/library/service/impl/LoanServiceImpl.java:173` | `connection.commit()` (`TransactionManager.java:30-34`); `finally` → `close` (`LoanServiceImpl.java:185`) |
| 14 | Flash.success | `src/main/java/com/library/controller/LoanBorrowServlet.java:80` | Lưu flash message vào session |
| 15 | BaseServlet.redirect | `src/main/java/com/library/controller/BaseServlet.java:29-32` | `response.sendRedirect(...)` → `/loans/history` (PRG pattern) |

### A.3 Vòng đời response

| Bước | Lớp | Hành động |
|------|-----|-----------|
| 1 | Servlet | `forward(request, response, view)` (`BaseServlet.java:24-27`) → `RequestDispatcher.forward` đến `/WEB-INF/views/<view>` |
| 2 | JSP | Dùng JSTL `<c:out>` render model attribute, không chứa logic Java |
| 3 | Container | Gửi HTML về browser |
| 4 | (POST thành công) | `redirect` thay vì `forward` → PRG (Post/Redirect/Get) tránh submit lại |

### A.4 Trách nhiệm từng lớp

| Lớp | Thư mục | Lớp chính | Trách nhiệm |
|-----|---------|-----------|-------------|
| **Filter** | `src/main/java/com/library/filter/` | `EncodingFilter`, `CsrfFilter`, `FlashFilter` | UTF-8, CSRF, flash message. Map `/*` trong `web.xml:143-154` |
| **Controller** | `src/main/java/com/library/controller/` | `BaseServlet` (abstract) + 13 Servlet + `RequestParams` | Parse request, validation đầu vào, forward/redirect, ánh xạ lỗi HTTP |
| **Service** | `src/main/java/com/library/service/` + `service/impl/` + `service/policy/` | 4 interface + 4 impl + `LoanPolicy` | Nghiệp vụ, transaction, tính quá hạn, đồng bộ trạng thái |
| **DAO** | `src/main/java/com/library/dao/` + `dao/jdbc/` | 9 interface + 9 JDBC impl | Contract truy cập dữ liệu, SQL, `PreparedStatement`, `ResultSet`, `FOR UPDATE` |
| **Model** | `src/main/java/com/library/model/` + `criteria/` + `enums/` | 9 model + 4 criteria + 3 enum | Dữ liệu miền, bộ lọc, trạng thái type-safe |
| **Config** | `src/main/java/com/library/config/` | `DatabaseConnection`, `DatabaseConnectionFactory`, `ConnectionFactory`, `AppConfig`, `AppStartupListener` | Kết nối, hằng số, khởi động |
| **Exception** | `src/main/java/com/library/exception/` | `LibraryException`, `ValidationException`, `NotFoundException`, `BusinessRuleException`, `DataAccessException` | Phân loại lỗi |
| **Util** | `src/main/java/com/library/util/` | `TransactionManager`, `SqlStateMapper`, `Flash` | Hỗ trợ transaction, ánh xạ SQLState, flash message |
| **View** | `src/main/webapp/WEB-INF/views/` | 17 JSP + `pagination.tag` | Render giao diện |
| **Database** | `src/main/resources/db/` | `schema.sql`, `seed.sql` | 8 bảng, 9 CHECK, 7 FK, 14 index/unique |

### A.5 Hướng phụ thuộc

```
Filter → Controller → Service → DAO → JDBC → PostgreSQL
                ↓           ↓        ↓
              JSP ←───  Model ←────┘
```

- Controller phụ thuộc Service **interface** (không phải impl).
- Service phụ thuộc DAO **interface** + `ConnectionFactory` interface.
- DAO phụ thuộc `java.sql.*` (không phụ thuộc PostgreSQL-specific).
- JSP phụ thuộc Model attribute (qua EL), không gọi Java logic.
- **Không có phụ thuộc ngược:** DAO không biết Service, Service không biết Servlet.

### A.6 Separation of Concerns

- **JSP** chỉ render — không có scriptlet, không JDBC.
- **Servlet** chỉ parse + gọi service + forward/redirect — không chứa SQL.
- **Service** chỉ orchestrate transaction + business rule — không viết SQL.
- **DAO** chỉ truy cập dữ liệu — không commit/rollback (connection do caller quản).
- **Model** chỉ mang dữ liệu — không có logic nghiệp vụ.

---

## PART B — Bốn trụ cột OOP

### B.1 Đóng gói (Encapsulation)

**Định nghĩa:** Gói dữ liệu (private fields) cùng các phương thức thao tác lên nó (public getters/setters), để code bên ngoài chỉ đọc/ghi qua accessor được kiểm soát.

**Vì sao dự án cần:** LMS có nhiều model bean (`Book`, `Loan`, `Member`...) được JSP, Controller, DAO, Service cùng truy xuất. Nếu field public, JSP có thể ghi trực tiếp `book.isbn = "..."` phá vỡ invariant (trim ISBN, kẹp page size). Private field + public accessor cho một điểm kiểm soát duy nhất.

**Vị trí:** `src/main/java/com/library/model/Book.java:18-129`

**Code minh họa** (`Book.java:18-49`):
```java
private Integer bookId;            // :18 — private field
private String isbn;               // :19
private String title;              // :20
private Integer publisherId;       // :21
private Integer categoryId;        // :22
private Integer publicationYear;   // :23
private LocalDateTime createdAt;   // :24
private String publisherName;      // :26 — projection, không phải cột DB
private String categoryName;       // :27
private List<Author> authors = new ArrayList<>(); // :28
private Integer availableCopies;   // :29

public Integer getBookId() { return bookId; }          // :43
public void setBookId(Integer bookId) { this.bookId = bookId; } // :47
public String getIsbn() { return isbn; }               // :51
public void setIsbn(String isbn) { this.isbn = isbn; } // :55
```

**Giải thích:** Mọi state variable đều `private` — không class nào đọc/ghi trực tiếp `bookId`, `isbn`. Truy cập qua getter/setter. `setAuthors` (`:119-121`) còn áp dụng defensive default (`authors != null ? authors : new ArrayList<>()`) — chứng tỏ accessor encapsulate *hành vi*, không chỉ lưu trữ.

**Câu hỏi bảo vệ:** *"Vì sao `publisherName`, `categoryName`, `availableCopies` là field của `Book` dù không phải cột DB?"*

**Trả lời mẫu:** Đây là display-only projection. Javadoc `Book.java:8-15` nói rõ các field này do `JdbcBookDAO` query JOIN `publishers`/`categories` + subquery `book_copies` populate. Vẫn encapsulate sau getter/setter để JSP đọc qua `book.publisherName`, nhưng `insert`/`update` bỏ qua chúng.

**Follow-up:** Vì sao dùng `Integer` (wrapper) thay `int` (primitive) cho `bookId`?

---

### B.2 Kế thừa (Inheritance)

**Định nghĩa:** Lớp con thừa hưởng field/method của lớp cha qua `extends`, cho phép tái sử dụng mã và tạo hệ thống kiểu phân cấp.

**Vì sao dự án cần:** 13 servlet đều cần các helper forward/redirect/error-handling. Nhân bản ~70 dòng × 13 file là lặp code. Đặt một lần trong `BaseServlet` rồi mỗi servlet `extends` nó loại bỏ trùng lặp. Pattern tương tự cho `PageCriteria` (abstract) + 3 criteria con thừa hưởng page/size clamping.

**Vị trí:**
- Cha: `src/main/java/com/library/controller/BaseServlet.java:16` — `public abstract class BaseServlet extends HttpServlet`
- Con: `src/main/java/com/library/controller/BookListServlet.java:19` — `extends BaseServlet` (13 servlet con, grep-verified)
- Cha (criteria): `src/main/java/com/library/model/criteria/PageCriteria.java:11` — `abstract class`
- Con: `src/main/java/com/library/model/criteria/BookSearchCriteria.java:8` — `extends PageCriteria`

**Code minh họa** (`BaseServlet.java:16, 20-27` + `BookListServlet.java:34, 54`):
```java
// BaseServlet.java
public abstract class BaseServlet extends HttpServlet {           // :16
    private static final String VIEW_PREFIX = "/WEB-INF/views/";  // :20

    protected void forward(HttpServletRequest request,
                           HttpServletResponse response, String view)   // :24
            throws ServletException, IOException {
        request.getRequestDispatcher(VIEW_PREFIX + view).forward(request, response); // :26
    }
}

// BookListServlet.java
public class BookListServlet extends BaseServlet {                // :19
    @Override
    protected void doGet(...) {
        ...
        forward(request, response, VIEW);   // :54 — kế thừa từ BaseServlet
    }
}
```

**Giải thích:** `BookListServlet` không khai báo `forward`, `redirect`, `applyValidationErrors`, `handleNotFound`, `handleBusinessRule`, `handleUnexpected` — nhưng gọi `forward(...)` ở `:54` và `applyValidationErrors(...)` ở `:41`. Các method này kế thừa từ `BaseServlet`. Mỗi `BookListServlet` IS-A `BaseServlet` IS-A `HttpServlet`.

**Câu hỏi bảo vệ:** *"Vì sao `BaseServlet` khai báo `abstract` khi không có method abstract?"*

**Trả lời mẫu:** `abstract` ngăn `new BaseServlet()` trực tiếp, ép developer phải subclass. Đảm bảo helper chỉ dùng qua servlet con có request-mapping thực. Thể hiện ý định: `BaseServlet` là khối xây dựng, không phải controller hoàn chỉnh.

**Follow-up:** Composition (field `ServletHelper`) có thay thế được inheritance ở đây không? Đánh đổi?

---

### B.3 Trừu tượng (Abstraction)

**Định nghĩa:** Chỉ lộ contract thiết yếu (làm gì) và ẩn implementation (làm thế nào), qua `interface` hoặc `abstract class`.

**Vì sao dự án cần:** Controller không được phụ thuộc JDBC vì Person 1 (DAO) và Person 2 (Controller) làm song song, chiến lược truy cập dữ liệu có thể đổi. Abstraction qua interface để Controller gọi `BookService.searchBooks(...)` và `BookDAO.findById(...)` mà không biết impl là JDBC, JPA, hay mock. Dự án khai báo **9 DAO interface** + **4 Service interface**.

**Vị trí:**
- `src/main/java/com/library/dao/BookDAO.java:22-40` — interface + 6 method abstract
- `src/main/java/com/library/service/BookService.java:21-68` — interface + 8 method abstract
- `src/main/java/com/library/controller/BaseServlet.java:16` — abstract class

**Code minh họa** (`BookDAO.java:22-40`):
```java
public interface BookDAO {                                    // :22

    Optional<Book> findById(Connection c, int bookId);        // :24

    Page<Book> search(Connection c, BookSearchCriteria criteria); // :26

    /** Inserts a book and sets its generated ID on {@code book}.
     * @return affected rows */
    int insert(Connection c, Book book);                      // :33

    void update(Connection c, Book book);                     // :35

    void delete(Connection c, int bookId);                    // :37

    boolean isbnExists(Connection c, String isbn, Integer excludeBookId); // :39
}
```

**Giải thích:** Mỗi method signature là pure contract — không body, không SQL, không import JDBC ngoài `Connection`. Impl `JdbcBookDAO` (`dao/jdbc/JdbcBookDAO.java:27` `implements BookDAO`) cung cấp SQL string + `PreparedStatement`. Layer khác code chống interface, nên swap `JdbcBookDAO` cho mock chỉ đổi 1 dòng `new`.

**Câu hỏi bảo vệ:** *"Khác biệt giữa interface và abstract class? Vì sao dự án dùng cả hai?"*

**Trả lời mẫu:** Interface (`BookDAO`) định nghĩa pure contract, không state, không method body (Java 8+ cho `default` method nhưng dự án không dùng). Abstract class (`BaseServlet`) có thể giữ state (`VIEW_PREFIX`) và concrete helper mà subclass thừa hưởng. Dùng interface cho DAO/Service contract (nhiều impl, không shared state), abstract class cho servlet helper (một shared impl với hằng số private).

**Follow-up:** Vì sao DAO interface nhận `Connection c` làm tham số thay vì lưu làm field?

---

### B.4 Đa hình (Polymorphism)

**Định nghĩa:** Một biến tham chiếu kiểu supertype (interface/parent) dispatch method call sang impl của subtype thực tế **lúc runtime**.

> **Quan trọng:** Không claim polymorphism chỉ vì có interface. Phải chỉ ra **site substitution** và **polymorphic call** thực sự.

**Vì sao dự án cần:** `BookServiceImpl` cần connection DB ở các read method. Hardcode `new DatabaseConnectionFactory()` trong service sẽ làm nó untestable mà không có PostgreSQL thực. Khai báo field kiểu **interface** `ConnectionFactory` và inject concrete `DatabaseConnectionFactory` qua constructor → service đa hình: production inject `DatabaseConnectionFactory`, test inject mock. Polymorphic dispatch xảy ra tại `connectionFactory.open()`.

**Vị trí:**
- Interface: `src/main/java/com/library/config/ConnectionFactory.java:10-13`
- Impl: `src/main/java/com/library/config/DatabaseConnectionFactory.java:9-15`
- Substitution + call site: `src/main/java/com/library/service/impl/BookServiceImpl.java:64-89`

**Code minh họa** (`ConnectionFactory.java:10-13` + `DatabaseConnectionFactory.java:9-15` + `BookServiceImpl.java:64-89`):
```java
// ConnectionFactory.java — interface (supertype)
public interface ConnectionFactory {                    // :10
    Connection open() throws SQLException;              // :12
}

// DatabaseConnectionFactory.java — concrete subtype
public class DatabaseConnectionFactory implements ConnectionFactory { // :9
    @Override
    public Connection open() throws SQLException {      // :11-14
        return DatabaseConnection.getConnection();      // :13
    }
}

// BookServiceImpl.java — substitution + polymorphic call
public class BookServiceImpl implements BookService {
    private final ConnectionFactory connectionFactory;  // :64 — field kiểu interface

    public BookServiceImpl() {                           // :66 — default ctor
        this(new DatabaseConnectionFactory());           // :67 — runtime substitution
    }

    public BookServiceImpl(ConnectionFactory connectionFactory) { // :70
        ...
        this.connectionFactory = connectionFactory;     // :78
    }

    @Override
    public Page<Book> searchBooks(BookSearchCriteria criteria) {
        ...
        try (Connection connection = connectionFactory.open()) { // :84 — POLYMORPHIC CALL
            return bookDAO.search(connection, effective);
        }
    }
}
```

**Giải thích:** Compile-time type của `connectionFactory` là **interface** `ConnectionFactory`, nhưng runtime (khi no-arg ctor `BookServiceImpl()` dùng bởi servlet) nó tham chiếu instance `DatabaseConnectionFactory`. Khi `connectionFactory.open()` gọi ở `:84`, JVM dùng **dynamic method dispatch** để gọi `DatabaseConnectionFactory.open()` (`:12`), vốn gọi `DatabaseConnection.getConnection()`. Đây là runtime polymorphism thật — không chỉ sự tồn tại của interface.

**Câu hỏi bảo vệ:** *"Vì sao field khai báo `ConnectionFactory` chứ không `DatabaseConnectionFactory`? Mất gì nếu dùng concrete type?"*

**Trả lời mẫu:** Khai báo concrete type sẽ couple `BookServiceImpl` vĩnh viễn với `DatabaseConnectionFactory` — mọi method mở connection không thể test mà không DB thật, chuyển sang pooled factory (HikariCP) phải sửa service. Với interface type, parameterized ctor `BookServiceImpl(ConnectionFactory)` nhận mọi impl — production dùng `DatabaseConnectionFactory`, test inject fake. Đây là Liskov substitution / dependency inversion.

**Follow-up:** Ví dụ thứ hai: `DashboardServiceImpl` có `private final DashboardDAO dashboardDAO = new JdbcDashboardDAO();` rồi gọi `dashboardDAO.getStats(...)`. Walk through substitution + runtime dispatch?

---

## PART C — Khái niệm Java cốt lõi

| # | Khái niệm | Trạng thái | Bằng chứng chính |
|---|-----------|-----------|------------------|
| C.1 | Lớp và đối tượng | ✅ Implemented | `Book.java:16`; `JdbcBookDAO.java:252` |
| C.2 | Constructor | ✅ Implemented | `BookServiceImpl.java:66-79`; `Book.java:31-41`; `Page.java:22-28` |
| C.3 | Access modifier | ✅ Implemented | `Book.java:18` (private), `BaseServlet.java:24` (protected), `AppConfig.java:12` (public) |
| C.4 | static & final | ✅ Implemented | `AppConfig.java:12-30`; `JdbcBookDAO.java:29-59`; `BookServiceImpl.java:64` |
| C.5 | Abstract class | ✅ Implemented | `PageCriteria.java:11`; `BaseServlet.java:16` |
| C.6 | Interface | ✅ Implemented | 9 DAO + 4 Service + `ConnectionFactory.java:10` |
| C.7 | Overloading | ✅ Implemented | `LoanService.java:34, 37`; `ValidationException.java:24, 30, 36` |
| C.8 | Overriding | ✅ Implemented | `DatabaseConnectionFactory.java:11`; `BookListServlet.java:34` |
| C.9 | `this` & `super` | ✅ Implemented | `BookServiceImpl.java:67`; `LibraryException.java:16`; `DataAccessException.java:52` |
| C.10 | Collection (List/Set/Map) | ✅ Implemented | List: `Book.java:28`; Set: `BookServiceImpl.java:301`; Map: `ValidationException.java:20` |
| C.11 | Generics | ✅ Implemented | `Page.java:14`; `BookDAO.java:24`; `RequestParams.java:57` |
| C.12 | Enum | ✅ Implemented | `CopyStatus.java:9`; `LoanStatus.java:8`; `MemberStatus.java:6` |
| C.13 | Exception handling | ✅ Implemented | try-with-resources `JdbcBookDAO.java:62-70`; try/catch/finally `BookServiceImpl.java:120-145` |
| C.14 | Custom exception | ✅ Implemented | 5 class: `LibraryException.java:11` + 4 subclass |
| C.15 | Lambda & Stream | ❌ NOT IMPLEMENTED | grep `->` và `.stream()` trả về 0 trong `src/main/java` |
| C.16 | Date/Time API | ✅ Implemented | `LoanPolicy.java:26, 34, 42` |
| C.17 | Optional | ✅ Implemented | Producer `JdbcBookDAO.java:66`; Consumer `BookServiceImpl.java:94` |
| C.18 | File handling | ✅ Implemented (limited) | `DatabaseConnection.java:79-94` (`java.io.File`/`BufferedReader`) |

### C.1 Lớp và đối tượng
- **Trạng thái:** ✅ Implemented
- **Vị trí:** `model/Book.java:16` `public class Book`. Instantiation: `dao/jdbc/JdbcBookDAO.java:252` `Book book = new Book();`.
- **Code:** `Book book = new Book(); book.setBookId(rs.getInt("book_id"));` (`JdbcBookDAO.java:252-253`)
- **Mục đích:** Mỗi domain concept là một class; row-mapper/servlet instantiate thành object.
- **Q:** *"`Book` là class hay object?"* **A:** Class (blueprint `Book.java:16`). `new Book()` tạo object instance.

### C.2 Constructor
- **Trạng thái:** ✅ Implemented
- **Vị trí:** `BookServiceImpl.java:66-79` (no-arg + parameterized); `Book.java:31-41`; `Page.java:22-28`.
- **Code:**
```java
public BookServiceImpl() { this(new DatabaseConnectionFactory()); }       // :66-68 — chaining
public BookServiceImpl(ConnectionFactory connectionFactory) { ... this.connectionFactory = connectionFactory; } // :70-78
```
- **Mục đích:** No-arg cho production; parameterized cho test inject mock.
- **Q:** *"Vì sao hai constructor?"* **A:** Default wire production; parameterized cho DI test. `this(...)` delegate.

### C.3 Access modifier
- **Trạng thái:** ✅ Implemented — cả 4 mức.
- **Vị trí:** `public` (`Book.java:16`), `private` (`Book.java:18`), `protected` (`BaseServlet.java:24`), package-private (`RequestParams.java:19`).
- **Mục đích:** `private` cho hằng số nội bộ; `protected` cho subclass; package-private cho helper dùng trong package `controller`.
- **Q:** *"Vì sao `forward` là `protected`?"* **A:** Helper cho subclass; `public` cho class ngoài bypass convention.

### C.4 static & final
- **Trạng thái:** ✅ Implemented
- **Vị trí:** `AppConfig.java:9-30` (8 hằng số); `JdbcBookDAO.java:29-59` (SQL constant); `BookServiceImpl.java:64` (`private final` field).
- **Code:**
```java
public final class AppConfig {                              // :9 — class final
    public static final int LOAN_PERIOD_DAYS = 14;          // :21
    public static final String SQLSTATE_UNIQUE_VIOLATION = "23505"; // :12
    private AppConfig() { }                                  // :32 — không instance
}
```
- **Q:** *"Vì sao `AppConfig` khai báo `final`?"* **A:** Ngăn subclassing; kết hợp `private ctor` → uninstantiable, chỉ là namespace cho hằng số.

### C.5 Abstract class
- **Trạng thái:** ✅ Implemented
- **Vị trí:** `model/criteria/PageCriteria.java:11`; `controller/BaseServlet.java:16`.
- **Subclass:** `BookSearchCriteria`, `MemberSearchCriteria`, `LoanSearchCriteria` đều `extends PageCriteria`.
- **Q:** *"Abstract class có constructor không? Instantiate được không?"* **A:** Có constructor (gọi `super()`), nhưng không `new` trực tiếp.

### C.6 Interface
- **Trạng thái:** ✅ Implemented — 9 DAO + 4 Service + 1 config = 14 interface.
- **Vị trí:** `dao/BookDAO.java:22`; `service/BookService.java:21`; `config/ConnectionFactory.java:10`.
- **Q:** *"Class có implement nhiều interface không?"* **A:** Có. LMS không có class nào implement >1, nhưng Java cho phép.

### C.7 Overloading
- **Trạng thái:** ✅ Implemented
- **Vị trí:** `LoanService.java:34, 37` (`getActiveLoans()` và `getActiveLoans(LocalDate)`); `ValidationException.java:24, 30, 36` (3 constructor).
- **Code:**
```java
List<Loan> getActiveLoans();                    // overload 1
List<Loan> getActiveLoans(LocalDate today);     // overload 2
```
- **Q:** *"Compiler chọn overload thế nào?"* **A:** Theo static type argument, most-specific match, resolve compile-time.

### C.8 Overriding
- **Trạng thái:** ✅ Implemented
- **Vị trí:** `DatabaseConnectionFactory.java:11` (`@Override open()`); `BookListServlet.java:34` (`@Override doGet`); `DataAccessException.java:50` (`@Override getMessage`).
- **Q:** *"Khác biệt overloading và overriding?"* **A:** Overloading cùng tên khác tham số, compile-time. Overriding cùng signature, runtime, `@Override`.

### C.9 `this` & `super`
- **Trạng thái:** ✅ Implemented
- **Vị trí:** `this(...)` tại `BookServiceImpl.java:67`; `this.field` tại `BookServiceImpl.java:71-78`; `super(message)` tại `LibraryException.java:16`; `super.getMessage()` tại `DataAccessException.java:52`.
- **Q:** *"Bỏ `super(message)` trong `LibraryException` thì sao?"* **A:** Parent no-arg ctor implicit, `getMessage()` trả `null`.

### C.10 Collection (List/Set/Map)
- **Trạng thái:** ✅ Implemented
- **Vị trí:** List: `Book.java:28` `List<Author> authors = new ArrayList<>()`; Set: `BookServiceImpl.java:301` `Set<Integer> uniqueIds = new LinkedHashSet<>()`; Map: `ValidationException.java:20` `Map<String, String> fieldErrors = new LinkedHashMap<>()`.
- **Q:** *"Vì sao `LinkedHashMap`?"* **A:** Giữ insertion order, predictable UI render.

### C.11 Generics
- **Trạng thái:** ✅ Implemented
- **Vị trí:** `Page.java:14` `public class Page<T>`; `BookDAO.java:24` `Optional<Book>`; `RequestParams.java:57` `<E extends Enum<E>>`.
- **Code:**
```java
public class Page<T> {                          // :14
    private final List<T> content;              // :15
    public Page(List<T> content, ...) { ... }
}
```
- **Q:** *"Type erasure là gì?"* **A:** Runtime `Page<Book>` và `Page<Member>` đều là `Page`; compiler chèn cast. Generics là compile-time safety.

### C.12 Enum
- **Trạng thái:** ✅ Implemented — 3 enum.
- **Vị trí:** `CopyStatus.java:9` (`AVAILABLE, BORROWED, MAINTENANCE`); `LoanStatus.java:8` (`ACTIVE, RETURNED`); `MemberStatus.java:6` (`ACTIVE, INACTIVE`).
- **Code:** `ps.setString(3, status.name())` (`JdbcBookDAO.java:87`) — enum→String; `CopyStatus.valueOf(status)` (`JdbcBookCopyDAO.java:145`) — String→enum.
- **Q:** *"Vì sao enum chứ không `String` constant?"* **A:** Compile-time exhaustiveness, type safety, method `.name()`/`.valueOf()` miễn phí.

### C.13 Exception handling
- **Trạng thái:** ✅ Implemented
- **Vị trí:** try-with-resources `JdbcBookDAO.java:62-70`; try/catch/finally `BookServiceImpl.java:120-145`.
- **Code:**
```java
try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID)) {   // auto-close
    ps.setInt(1, bookId);
    try (ResultSet rs = ps.executeQuery()) {                    // auto-close
        return rs.next() ? Optional.of(mapBook(rs)) : Optional.empty();
    }
} catch (SQLException e) {
    throw new DataAccessException("Failed to find book by id: " + bookId, e);
}
```
- **Q:** *"Khác biệt try-with-resources và `finally`?"* **A:** try-with-resources là sugar cho `finally { resource.close(); }` nhưng tự handle null, suppressed exception, nhiều resource theo thứ tự ngược.

### C.14 Custom exception
- **Trạng thái:** ✅ Implemented — 5 class.
- **Vị trí:** `LibraryException.java:11` (base `extends RuntimeException`); `ValidationException.java:16`, `NotFoundException.java:9`, `BusinessRuleException.java:9` (cả 3 `extends LibraryException`); `DataAccessException.java:15` (`extends RuntimeException` — nhánh riêng).
- **Throw site:** `BookServiceImpl.java:96` `throw new NotFoundException(...)`; `:195` `throw new BusinessRuleException(...)`.
- **Q:** *"Vì sao `DataAccessException` không extend `LibraryException`?"* **A:** DB error mang SQL detail, không bao giờ reach user; tách nhánh ngăn `catch (LibraryException)` vô tình surface SQL error.

### C.15 Lambda & Stream
- **Trạng thái:** ❌ NOT IMPLEMENTED
- **Bằng chứng:** grep `->` và `.stream()` trong `src/main/java` → 0 match.
- **Code thay thế:** `for (Loan loan : loans) { LoanPolicy.applyOverdue(loan, referenceDate); }` (`LoanServiceImpl.java:91-93`).
- **Q (challenging):** *"Viết lại loop bằng stream."* **A:** `loans.forEach(loan -> LoanPolicy.applyOverdue(loan, today));`
- **Implication:** Trả lời thẳng không dùng; offer refactor tương đương để chứng tỏ hiểu concept.

### C.16 Date/Time API
- **Trạng thái:** ✅ Implemented
- **Vị trí:** `LoanPolicy.java:26, 34, 42`.
- **Code:**
```java
return loanDate.plusDays(AppConfig.LOAN_PERIOD_DAYS);          // :26 — +14 ngày
loan.getDueDate().isBefore(today);                              // :34 — check overdue
return ChronoUnit.DAYS.between(loan.getDueDate(), today);     // :42 — số ngày quá hạn
```
- **Q:** *"Vì sao `LocalDate` chứ không `java.util.Date`?"* **A:** `Date` mutable, trộn date+time+timezone, tháng 0-indexed. `LocalDate` immutable, date-only, method rõ ràng.

### C.17 Optional
- **Trạng thái:** ✅ Implemented
- **Vị trí:** Producer `JdbcBookDAO.java:66` `Optional.of(mapBook(rs))` / `Optional.empty()`; Consumer `BookServiceImpl.java:94` `.orElse(null)`.
- **Q:** *"`Optional` thay thế `null` được không?"* **A:** Không — signaling mechanism cho return type; không nên dùng làm field/parameter.

### C.18 File handling
- **Trạng thái:** ✅ Implemented (limited)
- **Vị trí:** `DatabaseConnection.java:79-94` `loadExternalPassword()` — `java.io.File`/`BufferedReader`/`FileReader`. **`java.nio.file` không dùng.**
- **Mục đích:** Đọc password file ngoài (path trong `DB_CONFIG` env) khi `DB_PASSWORD` chưa set.
- **Q:** *"Vì sao `BufferedReader` chứ không `Files.readAllLines`?"* **A:** Team chọn API legacy; NIO tương đương `Files.readString(Path.of(configPath)).trim()`.

---

## PART D — Cơ sở dữ liệu và JDBC

### D.1 Quản lý kết nối JDBC

`DatabaseConnection.getConnection()` (`config/DatabaseConnection.java:50-72`) — static method đọc env var và tạo connection:

```java
public static Connection getConnection() throws SQLException {
    String url = System.getenv(ENV_URL);                          // :51 — "DB_URL"
    String user = System.getenv(ENV_USER);                        // :52 — "DB_USER"
    String password = System.getenv(ENV_PASSWORD);                // :53 — "DB_PASSWORD"
    // ... fallback default url/user (:55-60)
    String externalPassword = loadExternalPassword();             // :62 — DB_CONFIG file
    // ... build Properties (:65-69)
    return DriverManager.getConnection(url, props);               // :71
}
```

- Default: `jdbc:postgresql://127.0.0.1:5432/library_db`, user `library_app` (`DatabaseConnection.java:31-32`).
- Password fallback: đọc dòng đầu file ngoài qua `loadExternalPassword()` (`:79-94`).
- **Không lưu password trong source.**

### D.2 DriverManager vs DataSource

**Dùng `DriverManager` only. Không có `DataSource`, không connection pool.**

- `DriverManager.getConnection(url, props)` — `DatabaseConnection.java:71`.
- grep `DataSource` trong `src/main/java` → 0 match.
- `context.xml` (`webapp/META-INF/context.xml`) không khai báo JNDI `<Resource>` — chỉ `<WatchedResource>WEB-INF/web.xml</WatchedResource>`.
- Mỗi request mở connection mới (không pool) — chấp nhận được cho app規模 nhỏ, sẽ là bottleneck khi scale.

### D.3 PreparedStatement

Mọi query dùng `PreparedStatement` với `?` placeholder. Ví dụ `JdbcBookDAO.findById` (`JdbcBookDAO.java:61-71`):

```java
try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID)) {     // :63
    ps.setInt(1, bookId);                                          // :64 — bind tham số
    try (ResultSet rs = ps.executeQuery()) {                       // :65
        return rs.next() ? Optional.of(mapBook(rs)) : Optional.empty();
    }
}
```

SQL constant `FIND_BY_ID = SELECT_COLUMNS + "WHERE b.book_id = ?"` (`JdbcBookDAO.java:41`).

### D.4 ResultSet

`mapBook(ResultSet rs)` (`JdbcBookDAO.java:251-265`) trích cột:

```java
private static Book mapBook(ResultSet rs) throws SQLException {
    Book book = new Book();
    book.setBookId(rs.getInt("book_id"));                          // :253
    book.setIsbn(rs.getString("isbn"));                            // :254
    book.setTitle(rs.getString("title"));                          // :255
    int year = rs.getInt("publication_year");                      // :258
    book.setPublicationYear(rs.wasNull() ? null : year);           // :259 — handle NULL
    book.setCreatedAt(rs.getObject("created_at", LocalDateTime.class)); // :260
    book.setPublisherName(rs.getString("publisher_name"));         // :261 — JOIN alias
    book.setAvailableCopies(rs.getInt("available_copies"));        // :263 — subquery alias
    return book;
}
```

### D.5 SQL queries đại diện

| Op | Constant | File:line | SQL |
|----|----------|-----------|-----|
| SELECT | `SELECT_COLUMNS` | `JdbcBookDAO.java:31-39` | `SELECT b.book_id, ... p.name AS publisher_name, ... (subquery available_copies) FROM books b JOIN publishers p JOIN categories c` |
| INSERT | `INSERT` | `JdbcBookDAO.java:48-50` | `INSERT INTO books (isbn, title, publisher_id, category_id, publication_year) VALUES (?, ?, ?, ?, ?)` |
| UPDATE | `UPDATE` | `JdbcBookDAO.java:52-54` | `UPDATE books SET isbn=?, title=?, publisher_id=?, category_id=?, publication_year=? WHERE book_id=?` |
| DELETE | `DELETE` | `JdbcBookDAO.java:56` | `DELETE FROM books WHERE book_id = ?` |
| INSERT loan | `INSERT` | `JdbcLoanDAO.java:35-37` | `INSERT INTO loans (copy_id, member_id, loan_date, due_date, return_date, status) VALUES (?, ?, ?, ?, ?, ?)` |
| UPDATE loan | `MARK_RETURNED` | `JdbcLoanDAO.java:59-60` | `UPDATE loans SET return_date=?, status='RETURNED' WHERE loan_id=? AND return_date IS NULL` |

### D.6 CRUD operations

| Op | Method | File:line |
|----|--------|-----------|
| Create | `JdbcBookDAO.insert` | `JdbcBookDAO.java:113-137` (dùng `RETURN_GENERATED_KEYS`) |
| Read | `JdbcBookDAO.findById` | `JdbcBookDAO.java:61-71` |
| Update | `JdbcLoanDAO.markReturned` | `JdbcLoanDAO.java:133-142` |
| Delete | `JdbcBookDAO.delete` | `JdbcBookDAO.java:159-172` |

Note: `JdbcMemberDAO` không có `delete` (member deactivate chứ không xoá). `JdbcLoanDAO` không hard-delete (loan là history bất biến).

### D.7 DAO pattern

9 cặp interface + impl:

| Interface | Impl | Implements line |
|-----------|------|-----------------|
| `BookDAO` | `JdbcBookDAO` | `JdbcBookDAO.java:27` |
| `BookCopyDAO` | `JdbcBookCopyDAO` | `JdbcBookCopyDAO.java:24` |
| `LoanDAO` | `JdbcLoanDAO` | `JdbcLoanDAO.java:30` |
| `MemberDAO` | `JdbcMemberDAO` | `JdbcMemberDAO.java:27` |
| `BookAuthorDAO` | `JdbcBookAuthorDAO` | `JdbcBookAuthorDAO.java:23` |
| `DashboardDAO` | `JdbcDashboardDAO` | `JdbcDashboardDAO.java:22` |
| `AuthorDAO` | `JdbcAuthorDAO` | `JdbcAuthorDAO.java:25` |
| `CategoryDAO` | `JdbcCategoryDAO` | `JdbcCategoryDAO.java:26` |
| `PublisherDAO` | `JdbcPublisherDAO` | `JdbcPublisherDAO.java:25` |

Interface contract (`BookDAO.java:13-14`): "All methods receive the caller's `Connection`; DAOs never commit, roll back, or close it."

### D.8 Database constraints (9 CHECK)

File: `src/main/resources/db/schema.sql`

| # | Constraint | Line | SQL |
|---|-----------|------|-----|
| 1 | publication_year range | `schema.sql:44` | `CHECK (publication_year >= 1000 AND publication_year <= 2100)` |
| 2 | ISBN length 13-20 | `schema.sql:47` | `CONSTRAINT books_isbn_length CHECK (char_length(btrim(isbn)) BETWEEN 13 AND 20)` |
| 3 | book_copies status enum | `schema.sql:54` | `CHECK (status IN ('AVAILABLE', 'BORROWED', 'MAINTENANCE'))` |
| 4 | members status enum | `schema.sql:63` | `CHECK (status IN ('ACTIVE', 'INACTIVE'))` |
| 5 | email not blank | `schema.sql:66` | `CONSTRAINT members_email_not_blank CHECK (email IS NULL OR btrim(email) <> '')` |
| 6 | loans status enum | `schema.sql:76` | `CHECK (status IN ('ACTIVE', 'RETURNED'))` |
| 7 | due_date = loan_date + 14 | `schema.sql:79` | `CONSTRAINT loans_due_date_14_days CHECK (due_date = loan_date + 14)` |
| 8 | return_date >= loan_date | `schema.sql:80` | `CONSTRAINT loans_return_date_check CHECK (return_date IS NULL OR return_date >= loan_date)` |
| 9 | status ↔ return_date consistency | `schema.sql:81-84` | `CONSTRAINT loans_status_return_date_consistency CHECK ((status='ACTIVE' AND return_date IS NULL) OR (status='RETURNED' AND return_date IS NOT NULL))` |

### D.9 Foreign keys (7: 6 RESTRICT + 1 CASCADE)

| # | Child column | Parent | Line | ON DELETE |
|---|-------------|--------|------|-----------|
| 1 | `books.publisher_id` | `publishers` | `schema.sql:42` | RESTRICT |
| 2 | `books.category_id` | `categories` | `schema.sql:43` | RESTRICT |
| 3 | `book_copies.book_id` | `books` | `schema.sql:52` | RESTRICT |
| 4 | `loans.copy_id` | `book_copies` | `schema.sql:71` | RESTRICT |
| 5 | `loans.member_id` | `members` | `schema.sql:72` | RESTRICT |
| 6 | `book_authors.book_id` | `books` | `schema.sql:88` | **CASCADE** |
| 7 | `book_authors.author_id` | `authors` | `schema.sql:89` | RESTRICT |

CASCADE trên `book_authors.book_id` để xoá sách tự động xoá link tác giả; mọi entity FK RESTRICT ngăn orphan.

### D.10 Indexes (11 named + 3 inline UNIQUE)

**3 inline UNIQUE:**
| Column | Line | Mục đích |
|--------|------|----------|
| `books.isbn` | `schema.sql:40` | ISBN duy nhất |
| `book_copies.copy_code` | `schema.sql:53` | Mã bản sao duy nhất |
| `members.member_code` | `schema.sql:60` | Mã thành viên duy nhất |

**11 named index:**
| # | Name | Line | Loại | Mục đích |
|---|------|------|------|----------|
| 1 | `idx_books_title_lower` | `schema.sql:94` | btree | Tìm sách không phân biệt hoa/thường (`LOWER(title)`) |
| 2 | `idx_books_publisher_id` | `schema.sql:95` | btree | Filter theo publisher |
| 3 | `idx_books_category_id` | `schema.sql:96` | btree | Filter theo category |
| 4 | `idx_book_copies_book_id_status` | `schema.sql:98` | composite | Tìm bản sao available nhanh |
| 5 | `idx_members_full_name_lower` | `schema.sql:100` | btree | Tìm member không phân biệt hoa/thường |
| 6 | `ux_members_email_lower` | `schema.sql:101-103` | UNIQUE partial | Email duy nhất không phân biệt hoa/thường, bỏ qua NULL |
| 7 | `ux_categories_name_lower` | `schema.sql:105` | UNIQUE | Tên category duy nhất không phân biệt hoa/thường |
| 8 | `idx_loans_copy_id` | `schema.sql:107` | btree | Lookup loan theo copy |
| 9 | `idx_loans_member_id_loan_date` | `schema.sql:108` | composite DESC | Lịch sử member theo ngày mượn |
| 10 | `idx_loans_active_partial_unique` | `schema.sql:109` | UNIQUE partial | **Mỗi copy tối đa 1 active loan** (`WHERE return_date IS NULL`) |
| 11 | `idx_loans_active_due_partial` | `schema.sql:110` | partial | Scan overdue nhanh (`WHERE return_date IS NULL`) |

### D.11 Transactions — TransactionManager

`util/TransactionManager.java`:

| Method | Line | Hành động |
|--------|------|-----------|
| `begin` | `:19-28` | `connectionFactory.open()` (:20) → `setAutoCommit(false)` (:22); fail → `close` (:25) |
| `commit` | `:30-34` | `connection.commit()` |
| `rollback` | `:36-44` | `connection.rollback()`; swallow rollback error để giữ nguyên cause |
| `close` | `:46-54` | `connection.close()`; swallow close error |

Usage trong `LoanServiceImpl.borrowBook` (`LoanServiceImpl.java:118-187`):
```java
Connection connection = null;
try {
    connection = TransactionManager.begin(connectionFactory);   // :135
    // ... lock copy, check, insert loan, update copy status ...
    TransactionManager.commit(connection);                      // :173
} catch (DataAccessException e) {
    TransactionManager.rollback(connection);                    // :176
    throw translateBorrowFailure(e);                            // :177
} catch (RuntimeException e) {
    TransactionManager.rollback(connection);                    // :182
    throw e;
} finally {
    TransactionManager.close(connection);                       // :185
}
```

### D.12 Commit & rollback

- **Commit success:** `LoanServiceImpl.java:173` — sau `loanDAO.insert` (:165) + `bookCopyDAO.updateStatus(BORROWED)` (:167) + rows-affected guard (:168-171).
- **Rollback catch:** 3 catch block đều gọi `rollback` — `:176` (DataAccessException), `:179` (SQLException), `:182` (RuntimeException).
- **Close finally:** `:185` — luôn chạy.
- Pattern tương tự `returnLoan` (`:190-255`): commit `:242`, rollback `:244/247/250`, close `:253`.

### D.13 Connection closing

- **try-with-resources** (read method): `LoanServiceImpl.java:60` `try (Connection connection = connectionFactory.open())` — auto-close.
- **TransactionManager.close** (write method): `LoanServiceImpl.java:185` finally.
- **Statement/ResultSet:** mọi DAO dùng nested try-with-resources — `JdbcBookDAO.java:63-67`.

### D.14 SQL injection prevention

1. **PreparedStatement everywhere** — mọi user input qua `ps.setInt/setString/setObject`. Không `Statement` concat user input.
2. **Dynamic filter vẫn dùng `?`** — `JdbcBookDAO.appendSearchFilters` (`:192-228`) build SQL text với `StringBuilder` nhưng chỉ append static clause có `?`, bind qua `bindAll(ps, filterParams)`.
3. **LIKE wildcard escaping** — `JdbcBookDAO.likePattern` (`:236-245`):
```java
String escaped = value.trim()
        .replace("\\", "\\\\")   // :241
        .replace("%", "\\%")     // :242
        .replace("_", "\\_");    // :243
return "%" + escaped + "%";      // :244
```
4. **Enum constant interpolation an toàn** — `STATUS_AVAILABLE = CopyStatus.AVAILABLE.name()` (`JdbcBookDAO.java:29`) là compile-time enum name, không phải user input.

### D.15 Concurrent borrowing & stock consistency

**Pessimistic row lock (`SELECT ... FOR UPDATE`):**

| SQL | File:line |
|-----|-----------|
| `SELECT ... FROM book_copies WHERE copy_id = ? FOR UPDATE` | `JdbcBookCopyDAO.java:32-34` |
| `SELECT ... FROM loans WHERE copy_id = ? AND return_date IS NULL FOR UPDATE` | `JdbcLoanDAO.java:55-57` |
| `SELECT ... FROM loans WHERE loan_id = ? FOR UPDATE` | `JdbcLoanDAO.java:52-53` |
| `SELECT ... FROM members WHERE member_id = ? FOR UPDATE` | `JdbcMemberDAO.java:39` |

**Lock order trong `borrowBook` (`LoanServiceImpl.java:135-173`):**

| Step | Line | Lock/action |
|------|------|-------------|
| Begin tx | `:135` | `setAutoCommit(false)` |
| Lock copy | `:137` | `bookCopyDAO.findByIdForUpdate` |
| Validate status | `:141-144` | reject nếu không AVAILABLE |
| Lock loans row | `:145` | `loanDAO.findActiveByCopyId` |
| Read member | `:150` | read-only check |
| Insert loan | `:165` | new loans row |
| Update copy | `:167` | status → BORROWED |
| Commit | `:173` | release all locks |

**Consistency guarantee:** 2 borrower concurrent cùng copy đều `FOR UPDATE` trên `book_copies` → PostgreSQL serialize. Thứ 2 đợi, thấy `status=BORROWED` (do thứ 1 commit) → reject. Partial unique index `idx_loans_active_partial_unique` (`schema.sql:109`) là **second line of defense**: nếu race slip app check, DB reject insert thứ 2 với SQLState 23505.

---

## PART E — Design Pattern

| Pattern | Trạng thái | Bằng chứng chính |
|---------|-----------|------------------|
| DAO | ✅ Implemented | 9 cặp interface+impl; `BookDAO.java:22` ↔ `JdbcBookDAO.java:27` |
| Service Layer | ✅ Implemented | 4 interface+impl; `BookService.java:21` ↔ `BookServiceImpl.java:48` |
| MVC | ✅ Implemented | model/ + views/ (17 JSP) + controller/ (`BaseServlet.java:16`) |
| Front Controller | ⚠️ Partial (shared base only) | 13 servlet mapping riêng; `BaseServlet` là helper base, không phải dispatcher |
| Dependency Injection | ✅ Implemented (manual) | `BookServiceImpl.java:64-78`; constructor inject `ConnectionFactory` |
| Factory (Simple) | ✅ Implemented | `ConnectionFactory.java:10` + `DatabaseConnectionFactory.java:9` |
| Singleton | ❌ NOT IMPLEMENTED | 0 static `INSTANCE` field; 7 private-ctor class là static utility |
| Template Method | ❌ NOT IMPLEMENTED | 0 abstract method; 0 `final` skeleton method |

### E.1 DAO (Data Access Object)
- **Mục đích:** Decouple SQL/JDBC khỏi Service layer.
- **Class tham gia:** `BookDAO` (interface `dao/BookDAO.java:22`) + `JdbcBookDAO` (impl `dao/jdbc/JdbcBookDAO.java:27`). 9 cặp tương tự.
- **Execution path:** `BookServiceImpl.getBookById` (`BookServiceImpl.java:92-103`) → `bookDAO.findById(connection, bookId)` (:94) → `JdbcBookDAO.findById` (`JdbcBookDAO.java:62-71`) → SQL `FIND_BY_ID` + `mapBook(rs)`.
- **Vì sao chọn:** Interface fully decouple; DAO không commit/rollback/close connection caller.
- **Hạn chế:** Không shared JDBC helper/base — mỗi `JdbcXxxDAO` re-implement `bindAll`, `mapX`, generated-key handling (~50 dòng boilerplate lặp).

### E.2 Service Layer
- **Mục đích:** Service owns transaction boundary + business validation; controller không touch JDBC.
- **Class tham gia:** `BookService` (`service/BookService.java:21`) + `BookServiceImpl` (`service/impl/BookServiceImpl.java:48`); `LoanService` + `LoanServiceImpl`; `MemberService` + `MemberServiceImpl`; `DashboardService` + `DashboardServiceImpl`.
- **Execution path:** `LoanBorrowServlet.doPost` (`LoanBorrowServlet.java:79`) → `LoanServiceImpl.borrowBook` (`LoanServiceImpl.java:119`) → orchestrate `TransactionManager.begin` + 4 DAO call + business check + `commit`.
- **Vì sao chọn:** Centralize transaction + business rule; `LoanPolicy` (`service/policy/LoanPolicy.java:16`) tập trung domain rule.
- **Hạn chế:** Service impl `new`-instantiate DAO trong constructor (`BookServiceImpl.java:71-77`) — DAO không inject, chỉ `ConnectionFactory` inject.

### E.3 MVC (Model-View-Controller)
- **Model:** `src/main/java/com/library/model/` — `Book`, `Loan`, `Member`, `BookCopy`, `Author`, `Category`, `Publisher`, `Page<T>`, `DashboardStats`, criteria, enum.
- **View:** `src/main/webapp/WEB-INF/views/` — 17 JSP, dùng JSTL `<c:out>`, đọc request attribute.
- **Controller:** `src/main/java/com/library/controller/` — `BaseServlet` + 13 servlet; `forward()` (`BaseServlet.java:24-27`) dispatch đến `/WEB-INF/views/`.
- **Execution path:** `DashboardServlet.doGet` (`DashboardServlet.java:35-44`) → set `dashboardStats` model attr → `forward("dashboard.jsp")` → JSP render.
- **Vì sao chọn:** JSP không chứa Java logic; controller thin (parse → call service → forward/redirect).
- **Hạn chế:** Model là anemic data carrier (chỉ getter/setter); business logic ở service, không ở model.

### E.4 Front Controller — PARTIAL
- **Bằng chứng:** `web.xml` khai báo **13 servlet riêng** với `<servlet-mapping>` khác nhau (`web.xml:77-128`) — không có single dispatcher. `BaseServlet` (`controller/BaseServlet.java:16`) cung cấp shared helper (`forward`, `redirect`, `applyValidationErrors`, `handleNotFound`, `handleBusinessRule`, `handleUnexpected`) nhưng **không** dispatch command hay map URL.
- **Vì sao "partial":** Mỗi servlet bind URL riêng bởi container. `BaseServlet` là **shared controller base / Template-ish helper**, không phải Front Controller.
- **Hạn chế:** Không centralized dispatch; cross-cutting concern handle bằng Filter (Encoding/Csrf/Flash).

### E.5 Dependency Injection (constructor injection)
- **BookServiceImpl:** `BookServiceImpl.java:64` field `private final ConnectionFactory connectionFactory`; ctor `BookServiceImpl(ConnectionFactory)` (`:70-78`); no-arg ctor `:66-68` delegate `this(new DatabaseConnectionFactory())`.
- **DashboardServiceImpl:** `DashboardServiceImpl.java:21` field; ctor `:27-29`; no-arg `:23-25`.
- **LoanServiceImpl/MemberServiceImpl:** pattern tương tự.
- **Servlet-side DI:** `DashboardServlet(DashboardService)` (`DashboardServlet.java:30-32`); `LoanBorrowServlet(LoanService)` (`LoanBorrowServlet.java:38-40`).
- **Execution path:** `new BookServiceImpl(new DatabaseConnectionFactory())` → `connectionFactory.open()` (`BookServiceImpl.java:84`).
- **Vì sao chọn:** Constructor injection của `ConnectionFactory` abstraction cho phép swap data source (test DB) không sửa service code; field `final`.
- **Hạn chế:** Manual/poor-man's DI (không DI container); DAO `new`-instantiate trong service ctor chứ không inject.

### E.6 Factory (Simple Factory)
- **Interface (product abstraction):** `config/ConnectionFactory.java:10` `Connection open()`.
- **Concrete factory:** `config/DatabaseConnectionFactory.java:9` `implements ConnectionFactory`; `open()` (`:12-14`) delegate `DatabaseConnection.getConnection()`.
- **Static factory method:** `DatabaseConnection.getConnection()` (`config/DatabaseConnection.java:50`) — static method trả `Connection`.
- **Execution path:** `TransactionManager.begin(connectionFactory)` (`TransactionManager.java:19-20`) → `connectionFactory.open()` → `DatabaseConnectionFactory.open()` → `DatabaseConnection.getConnection()` → `DriverManager.getConnection`.
- **Vì sao chọn:** Decouple connection creation khỏi service layer; service depend on interface.
- **Hạn chế:** Chỉ 1 production factory impl; effectively Simple Factory chứ không GoF Factory Method.

### E.7 Singleton — NOT IMPLEMENTED
- **Bằng chứng:** grep `private\s+static\s+\w+\s+INSTANCE` → 0 match.
- **Class private-ctor (static utility, KHÔNG phải Singleton):** `AppConfig` (`config/AppConfig.java:32`), `DatabaseConnection` (`:38`), `TransactionManager` (`util/TransactionManager.java:16`), `SqlStateMapper` (`:11`), `Flash` (`:18`), `RequestParams` (`controller/RequestParams.java:15`), `LoanPolicy` (`service/policy/LoanPolicy.java:18`).
- **Kết luận:** Đây là **static utility class** (không instance, không static instance field) — idiom khác với Singleton pattern.

### E.8 Template Method — NOT IMPLEMENTED
- **Bằng chứng:** grep `abstract\s+(void|Page|List|int|boolean|long)\s+\w+` → 0 match (không abstract method nào).
- **Abstract class tìm được (2):** `BaseServlet` (`controller/BaseServlet.java:16`) — chỉ có concrete `protected` helper, không abstract method, không `final` skeleton. `PageCriteria` (`model/criteria/PageCriteria.java:11`) — chỉ có concrete getter/setter, không abstract method.
- **Kết luận:** Không class nào định nghĩa template method (`final` method outline algorithm + delegate abstract hook). Pattern KHÔNG implement.

---

## PART F — Business Logic

> **Lưu ý:** Mỗi workflow có 9 thuộc tính. Thuộc tính "Related tests" — toàn bộ test đã bị xoá (commit `ae84ec0`), chỉ còn xác minh thủ công.

### F.1 Book Management

#### F.1.a Thêm sách (Add book)
| # | Thuộc tính | Giá trị |
|---|-----------|---------|
| 1 | User action | Thủ thư điền ISBN/title/publisher/category/year/authors/initialCopyCount, submit `POST /books/new` |
| 2 | URL mapping | `web.xml:93-96` → `/books/new` |
| 3 | Controller | `BookCreateServlet.doPost` (`BookCreateServlet.java:55-85`) — gọi `bookService.createBook(book, authorIds, initialCopyCount)` (:68) |
| 4 | Service | `BookServiceImpl.createBook` (`BookServiceImpl.java:114-146`) — begin tx (:122), validate (:124-126), commit (:132) |
| 5 | DAO | `BookDAO.insert` → `JdbcBookDAO.insert` (`JdbcBookDAO.java:113-137`); `BookAuthorDAO.replaceForBook` → `JdbcBookAuthorDAO.replaceForBook` (`:54-79`); `BookCopyDAO.insert` → `JdbcBookCopyDAO.insert` (`:80-102`) |
| 6 | SQL | `INSERT INTO books (...) VALUES (?, ?, ?, ?, ?)` (`JdbcBookDAO.java:48-50`); `INSERT INTO book_authors (book_id, author_id) VALUES (?, ?)` (`JdbcBookAuthorDAO.java:35-36`); `INSERT INTO book_copies (book_id, copy_code, status) VALUES (?, ?, ?)` (`JdbcBookCopyDAO.java:44-45`) |
| 7 | Tables | `books`, `book_authors`, `book_copies` |
| 8 | Validation/exception | ISBN 13-20 (`BookServiceImpl.java:260`), ISBN unique (:262), title ≤255 (:272), publisher/category FK tồn tại (:279, :285), year 1000-2100 (:290), ≥1 author (:309), copyCount 0-100 (:325-333). Rollback trên mọi catch (:135, :138, :141) |
| 9 | Tests | **Test đã xoá** (commit `ae84ec0`); xác minh thủ công |

#### F.1.b Sửa sách (Edit book)
| # | Thuộc tính | Giá trị |
|---|-----------|---------|
| 1 | User action | Click Edit → `GET /books/edit?id=` → sửa form → `POST /books/edit?id=` |
| 2 | URL mapping | `web.xml:93-96` → `/books/edit` |
| 3 | Controller | `BookEditServlet.doPost` (`BookEditServlet.java:62-98`) — gọi `bookService.updateBook(book, authorIds)` (:79) |
| 4 | Service | `BookServiceImpl.updateBook` (`BookServiceImpl.java:148-183`) — begin (:159), existence check (:161-163), update (:167), replace authors (:168), commit (:170) |
| 5 | DAO | `BookDAO.update` → `JdbcBookDAO.update` (`JdbcBookDAO.java:139-157`); `BookAuthorDAO.replaceForBook` |
| 6 | SQL | `UPDATE books SET isbn=?, title=?, publisher_id=?, category_id=?, publication_year=? WHERE book_id=?` (`JdbcBookDAO.java:52-54`) |
| 7 | Tables | `books`, `book_authors` |
| 8 | Validation/exception | `positiveId` 404 nếu id sai; `NotFoundException` (:161-163); `ValidationException` → 400; `BusinessRuleException` → 409. Rollback (:172, :175, :178) |
| 9 | Tests | **Test đã xoá**; xác minh thủ công |

#### F.1.c Xoá sách (Delete book)
| # | Thuộc tính | Giá trị |
|---|-----------|---------|
| 1 | User action | Click Delete → `GET /books/delete?id=` (confirm) → `POST /books/delete` |
| 2 | URL mapping | `web.xml:97-100` → `/books/delete` |
| 3 | Controller | `BookDeleteServlet.doPost` (`BookDeleteServlet.java:56-75`) — gọi `bookService.deleteBook(bookId)` (:65) |
| 4 | Service | `BookServiceImpl.deleteBook` (`BookServiceImpl.java:185-216`) — **loan-history guard** `loanDAO.existsByBookId` (:194) → `BusinessRuleException` (:195-197) nếu có history |
| 5 | DAO | `LoanDAO.existsByBookId` → `JdbcLoanDAO.existsByBookId` (`JdbcLoanDAO.java:198-208`); `BookAuthorDAO.deleteByBookId`; `BookCopyDAO.deleteByBookId`; `BookDAO.delete` |
| 6 | SQL | `SELECT COUNT(*) FROM loans l JOIN book_copies bc ON bc.copy_id = l.copy_id WHERE bc.book_id = ?` (`JdbcLoanDAO.java:72-75`); `DELETE FROM book_authors/book_copies/books WHERE book_id = ?` |
| 7 | Tables | `loans` (read), `book_authors`, `book_copies`, `books` |
| 8 | Validation/exception | `BusinessRuleException` "cannot be deleted because it has loan history" (:195) → HTTP 409 |
| 9 | Tests | **Test đã xoá**; xác minh thủ công |

#### F.1.d Tìm kiếm sách — xem F.9 (Search & Pagination)

#### F.1.e Xem chi tiết sách (View book)
| # | Thuộc tính | Giá trị |
|---|-----------|---------|
| 1 | User action | Click View → `GET /books/view?id=` |
| 2 | URL mapping | `web.xml:85-88` → `/books/view` |
| 3 | Controller | `BookViewServlet.doGet` (`BookViewServlet.java:32-51`) — `bookService.getBookById` (:41), `bookService.getCopies` (:42) |
| 4 | Service | `BookServiceImpl.getBookById` (`BookServiceImpl.java:91-103`) — findById (:94), null → `NotFoundException` (:96), **attach authors** `bookAuthorDAO.findByBookId` (:98) |
| 5 | DAO | `BookDAO.findById`; `BookAuthorDAO.findByBookId` (`JdbcBookAuthorDAO.java:38-52`); `BookCopyDAO.findByBookId` (`JdbcBookCopyDAO.java:52-66`) |
| 6 | SQL | `SELECT ... FROM books b JOIN publishers p JOIN categories c WHERE b.book_id = ?` (`JdbcBookDAO.java:31-41`); `SELECT a.author_id, a.name FROM authors a JOIN book_authors ba WHERE ba.book_id = ?` (`JdbcBookAuthorDAO.java:25-30`) |
| 7 | Tables | `books`, `publishers`, `categories`, `authors`, `book_authors`, `book_copies` |
| 8 | Validation/exception | `positiveId` 404; `NotFoundException` → 404; `DataAccessException` → 500 |
| 9 | Tests | **Test đã xoá**; xác minh thủ công |

### F.2 Member Management

#### F.2.a Thêm thành viên
| # | Thuộc tính | Giá trị |
|---|-----------|---------|
| 1 | User action | Nhập memberCode/fullName/email/status, submit `POST /members/new` |
| 2 | URL mapping | `web.xml:105-108` → `/members/new` |
| 3 | Controller | `MemberCreateServlet.doPost` (`MemberCreateServlet.java:47-68`) — `memberService.createMember(member)` (:56) |
| 4 | Service | `MemberServiceImpl.createMember` (`MemberServiceImpl.java:72-99`) — begin (:80), validate (:82), insert (:83), commit (:85) |
| 5 | DAO | `MemberDAO.insert` → `JdbcMemberDAO.insert` (`JdbcMemberDAO.java:139-161`) — email normalized (:145), status default ACTIVE (:146) |
| 6 | SQL | `INSERT INTO members (member_code, full_name, email, status) VALUES (?, ?, ?, ?)` (`JdbcMemberDAO.java:49-50`) |
| 7 | Tables | `members` |
| 8 | Validation/exception | memberCode required/≤50/unique (`MemberServiceImpl.java:154-162`); fullName required/≤255 (:166-170); email ≤255/regex/case-insensitive unique (:178-182); status required (:187). `translateWriteFailure` (:196-208) |
| 9 | Tests | **Test đã xoá**; xác minh thủ công |

#### F.2.b Sửa thành viên
| # | Thuộc tính | Giá trị |
|---|-----------|---------|
| 1 | User action | `GET /members/edit?id=` → sửa → `POST /members/edit?id=` |
| 2 | URL mapping | `web.xml:109-112` → `/members/edit` |
| 3 | Controller | `MemberEditServlet.doPost` (`MemberEditServlet.java:59-88`) — `memberService.updateMember(member)` (:74) |
| 4 | Service | `MemberServiceImpl.updateMember` (`MemberServiceImpl.java:101-139`) — begin (:112), **pessimistic lock** `findByIdForUpdate` (:114), validate (:118), **INACTIVE + activeLoan guard** (:119-122), update (:124), commit (:126) |
| 5 | DAO | `MemberDAO.findByIdForUpdate` → `JdbcMemberDAO.findByIdForUpdate` (`JdbcMemberDAO.java:73-83`) — SQL `... WHERE m.member_id = ? FOR UPDATE` (:39); `MemberDAO.update` (`:163-180`) |
| 6 | SQL | `UPDATE members SET member_code=?, full_name=?, email=?, status=? WHERE member_id=?` (`JdbcMemberDAO.java:52-53`) |
| 7 | Tables | `members` (locked+updated); `loans` (read via subquery `active_loan_count`) |
| 8 | Validation/exception | Status→INACTIVE khi `existing.getActiveLoanCount() > 0` → `BusinessRuleException` (:120-122) → HTTP 409 |
| 9 | Tests | **Test đã xoá**; xác minh thủ công |

### F.3 Borrowing (Mượn sách) — full 7-step trace

| Step | Evidence |
|------|----------|
| 1 | Form load: `LoanBorrowServlet.doGet` (`LoanBorrowServlet.java:42-58`) — `LocalDate loanDate = LocalDate.now()` (:45); `prepareForm` (:52) set `activeMembers`, `availableCopies`, `loanDate`, `today`, **dueDate preview `LoanPolicy.dueDate(loanDate)`** (:103) |
| 2 | POST submit: `doPost` (`:60-96`) — parse memberId/copyId/loanDate (:64-66); validation (:67-72); `loanService.borrowBook(...)` (:79) |
| 3 | Service validation: `LoanServiceImpl.borrowBook` (`:118-187`) — memberId/copyId > 0 (:120-125); **future-date guard** `effectiveLoanDate.isAfter(today)` (:129) → `ValidationException` |
| 4 | Begin tx + lock copy: `TransactionManager.begin` (:135); `bookCopyDAO.findByIdForUpdate` (:137) — SQL `... WHERE copy_id = ? FOR UPDATE` |
| 5 | Status/active-loan/member checks: copy AVAILABLE (:141-144); `loanDAO.findActiveByCopyId` (:145) — SQL `... WHERE copy_id = ? AND return_date IS NULL FOR UPDATE`; member tồn tại + ACTIVE (:150-156) |
| 6 | Insert loan + update copy: due date = `LoanPolicy.dueDate(loanDate)` (:162); `loanDAO.insert` (:165); `bookCopyDAO.updateStatus(BORROWED)` (:167); rows-affected guard (:168-171) |
| 7 | Commit/rollback: `TransactionManager.commit` (:173); rollback trên catch (:176, :179, :182); `finally` close (:185); PRG redirect `/loans/history` (`LoanBorrowServlet.java:81`); Flash success (:80) |

### F.4 Returning (Trả sách) — full 6-step trace

| Step | Evidence |
|------|----------|
| 1 | Form load: `LoanReturnServlet.doGet` (`LoanReturnServlet.java:37-47`) — `prepareForm` (:41) set `activeLoans`, `returnDate`, `today` |
| 2 | POST submit: `doPost` (`:49-81`) — parse loanId/returnDate (:53-54); default `LocalDate.now()` (:59); `loanService.returnLoan(...)` (:64) |
| 3 | Service validation: `LoanServiceImpl.returnLoan` (`:189-255`) — loanId > 0 (:191-193); **future-date guard** (:197) |
| 4 | Begin tx + lock loan: `TransactionManager.begin` (:203); `loanDAO.findByIdForUpdate` (:205) — SQL `... WHERE loan_id = ? FOR UPDATE` |
| 5 | Status/consistency/copy checks: loan ACTIVE + returnDate null (:209-211); `LoanPolicy.isConsistent(loan)` (:212-215); returnDate ≥ loanDate (:216-219); `bookCopyDAO.findByIdForUpdate` (:221) — lock copy; copy status BORROWED (:226-229) |
| 6 | Mark returned + restore copy: `loanDAO.markReturned` (:231) — SQL `UPDATE loans SET return_date=?, status='RETURNED' WHERE loan_id=? AND return_date IS NULL`; rows guard (:232-235); `bookCopyDAO.updateStatus(AVAILABLE)` (:236); commit (:242); rollback (:244/247/250); close (:253) |

### F.5 Due Dates (Quy tắc 14 ngày)
- **Nguồn sự thật:** `AppConfig.LOAN_PERIOD_DAYS = 14` (`config/AppConfig.java:21`).
- **Tính:** `LoanPolicy.dueDate(loanDate)` (`LoanPolicy.java:22-27`) → `loanDate.plusDays(14)`.
- **DB enforce:** `CONSTRAINT loans_due_date_14_days CHECK (due_date = loan_date + 14)` (`schema.sql:79`).
- **Service ghi:** `loan.setDueDate(LoanPolicy.dueDate(effectiveLoanDate))` (`LoanServiceImpl.java:162`).
- **Due date không nhận từ client** (Javadoc `LoanBorrowServlet.java:25-26`).

### F.6 Overdue Handling
- **Trạng thái dẫn xuất:** không lưu `OVERDUE` trong DB.
- **Controller:** `LoanOverdueServlet.doGet` (`LoanOverdueServlet.java:32-44`) — `loanService.getOverdueLoans(criteria)` (:38).
- **Service:** `LoanServiceImpl.getOverdueLoans` (`:67-79`) — `setOverdueOnly(true)` (:71), `setToday(LocalDate.now())` (:70, :72), `loanDAO.search` (:75), `enrichPage` (:76) apply `LoanPolicy.applyOverdue`.
- **DAO:** `JdbcLoanDAO.search` (`:144-182`) + `appendFilters` (`:227-277`) — clause `AND l.return_date IS NULL AND l.due_date < ?` (:272); throw `IllegalStateException` nếu today null (:269-271).
- **Policy:** `LoanPolicy.isOverdue` (`:30-35`) — `returnDate == null && dueDate.isBefore(today)`; `daysOverdue` (`:38-43`) — `ChronoUnit.DAYS.between(dueDate, today)`; `applyOverdue` (`:48-54`) set cả `overdue` flag + `daysOverdue`.
- **Dashboard** dùng cùng path: `DashboardServiceImpl.getStats` → `JdbcDashboardDAO.getStats` (`:39-49`) → `loanDao.countOverdue(c, today)` (`:45`).

### F.7 Availability Checks
- **Borrow form:** `LoanBorrowServlet.prepareForm` (`:98-104`) → `loanService.getAvailableCopies()` (`:100`).
- **Service:** `LoanServiceImpl.getAvailableCopies` (`:100-107`) → `bookCopyDAO.findAvailableWithBook(connection)`.
- **DAO:** `JdbcBookCopyDAO.findAvailableWithBook` (`:125-137`) — SQL `... WHERE bc.status = 'AVAILABLE' ORDER BY b.title, bc.copy_code` (:36-42).
- **Book list filter:** `JdbcBookDAO.appendSearchFilters` (`:222-227`) — clause `AND EXISTS (SELECT 1 FROM book_copies bc WHERE bc.book_id = b.book_id AND bc.status = 'AVAILABLE')`.
- **During borrow:** `copy.getStatus() != CopyStatus.AVAILABLE` → `BusinessRuleException` 409 (`LoanServiceImpl.java:141-144`).
- **DB backstop:** partial unique index `idx_loans_active_partial_unique` (`schema.sql:109`).

### F.8 Loan History
- **URL:** `/loans/history` (`web.xml:121-124`).
- **Controller:** `LoanHistoryServlet.doGet` (`LoanHistoryServlet.java:36-64`) — `applyFilters` (:41) memberId/status/fromDate/toDate/page; **fromDate > toDate guard** (:46-53) → `ValidationException` + forward; `loanService.getBorrowingHistory(criteria)` (:58).
- **Service:** `LoanServiceImpl.getBorrowingHistory` (`:54-65`) — `setToday(LocalDate.now())` (:57-58), `loanDAO.search` (:61), `enrichPage` (:61).
- **DAO:** `JdbcLoanDAO.search` (`:144-182`) — dynamic WHERE memberId/copyId/bookId/status/fromDate/toDate; JOIN `book_copies`/`books`/`members`; `ORDER BY l.loan_date DESC, l.loan_id LIMIT ? OFFSET ?` (:166).

### F.9 Search and Pagination
- **Pagination component:** `PageCriteria` (abstract, `model/criteria/PageCriteria.java:11`) — `getPage` clamp ≥0 (:16-18), `getSize` clamp 1..100 (:24-27); `Page<T>` (`model/Page.java:14`) — `totalPages = ceil(totalElements / size)` (:27), `isFirst`/`isLast` (:50-56).
- **DAO pattern:** mỗi `search` build 2 query (count + data) sharing `filterParams`; count first, skip data khi total=0, else append `ORDER BY ... LIMIT ? OFFSET ?`.
  - Book: `JdbcBookDAO.java:95` `ORDER BY b.book_id LIMIT ? OFFSET ?`; offset `(long) page * size` (:98).
  - Member: `JdbcMemberDAO.java:107, 110`.
  - Loan: `JdbcLoanDAO.java:166, 169`.
- **Controller parse:** `RequestParams.page` (`RequestParams.java:75-85`) — malformed/negative → 0.
- **Tag:** `WEB-INF/tags/pagination.tag` — render Previous/Next, giữ query param trừ `page`.

---

## PART G — Bảo mật

| # | Topic | Trạng thái | Bằng chứng |
|---|-------|-----------|------------|
| G.1 | SQL injection | ✅ Implemented | `PreparedStatement` + `likePattern` escape (`JdbcBookDAO.java:236-245`) |
| G.2 | XSS | ✅ Implemented | JSP dùng `<c:out>` (`books/list.jsp:66`, `loans/borrow.jsp:21`) |
| G.3 | CSRF | ✅ Implemented | `CsrfFilter.java:27-48` — UUID token, session, validate POST/PUT/PATCH/DELETE, 403 |
| G.4 | Input validation | ✅ Implemented | `RequestParams` parse + Service `ValidationException` (`BookServiceImpl.java:252-297`) |
| G.5 | Session management | ✅ Implemented | `web.xml:16-22` — timeout 30, HttpOnly, COOKIE tracking |
| G.6 | Authorization | ❌ NOT IMPLEMENTED | Không security-constraint, không role check |
| G.7 | Authentication | ❌ NOT IMPLEMENTED | Không LoginServlet, không user table |
| G.8 | Password handling | ✅ (DB credential only) | `DatabaseConnection.java:50-72` — env/file, không trong source; **không user password** (vì không auth) |
| G.9 | Sensitive config | ✅ Implemented | `.gitignore:33-41` — `.env`, `secrets/`, `*.key`, `*.pem` |
| G.10 | Error handling | ✅ Implemented | `BaseServlet.java:37-70` — 400/403/404/409/500; `web.xml:160-175` error-page |

### G.1 SQL injection
- `PreparedStatement` với `?` bound everywhere — `JdbcBookDAO.findById` (`:63-64`), `insert` (`:118-122`).
- LIKE escaping — `JdbcBookDAO.likePattern` (`:236-245`): escape `\`, `%`, `_`.
- Dynamic filter `appendSearchFilters` (`:192-228`) chỉ append static clause có `?`, bind qua `bindAll`.
- Enum constant interpolation (`STATUS_AVAILABLE`) an toàn — compile-time enum name, không user input.

### G.2 XSS
- Mọi JSP dùng `<c:out value="${...}" />` escape HTML:
  - `books/form.jsp:32` `value="<c:out value='${book.isbn}' default='' />"`
  - `books/list.jsp:66` `<c:out value="${b.isbn}" />`
  - `loans/borrow.jsp:21` `<c:out value="${m.memberCode}" />`
  - `loans/history.jsp:59-65`, `loans/overdue.jsp:34-40`
  - `common/head.jsp:35, 40, 45` flash message
  - `errors/403.jsp:14` `<c:out value="${globalError}" />`

### G.3 CSRF
`CsrfFilter` (`filter/CsrfFilter.java`), map `/*` (`web.xml:147-150`):
- **Token gen:** `UUID.randomUUID().toString()` (`:56`).
- **Session storage:** `session.setAttribute("csrf.sessionToken", token)` (`:57`).
- **Expose to view:** `request.setAttribute("csrfToken", token)` (`:33`) → JSP đọc `${csrfToken}`.
- **Validate unsafe method:** `isUnsafeMethod` (`:61-66`) — POST/PUT/PATCH/DELETE.
- **Token source:** `_csrf` param (`:36`) → fallback `X-CSRF-Token` header (`:38`).
- **403 on mismatch:** `sendError(SC_FORBIDDEN)` (`:41-44`) → `errors/403.jsp` (`web.xml:160-163`).
- **JSP hidden field:** `books/form.jsp:26`, `books/delete.jsp:33`, `loans/borrow.jsp:14`, `loans/return.jsp:18`; `<meta name="_csrf">` trong `common/head.jsp:14-16`.

### G.4 Input validation
- **Controller parse:** `RequestParams` (`controller/RequestParams.java`):
  - `text` (:19-26) trim + null blank.
  - `integer` (:29-40) catch `NumberFormatException`.
  - `date` (:43-54) `LocalDate.parse` + catch `DateTimeParseException`.
  - `enumValue` (:57-69) case-insensitive `Enum.valueOf`.
  - `positiveId` (:88-99) reject absent/non-positive.
- **Service validation:** `BookServiceImpl.validateBook` (`:252-297`):
  - ISBN required/13-20/unique (`:256-263`).
  - title ≤255 (`:272`).
  - publisher/category FK tồn tại (`:279, :285`).
  - year 1000-2100 (`:290`).
  - `throw new ValidationException(errors)` (`:294-296`).
- Tương tự `MemberServiceImpl.validateMember` (`:150-194`) — memberCode/email regex/case-insensitive unique.

### G.5 Session management
`web.xml:16-22`:
```xml
<session-config>
    <session-timeout>30</session-timeout>     <!-- :17 -->
    <cookie-config>
        <http-only>true</http-only>           <!-- :19 -->
    </cookie-config>
    <tracking-mode>COOKIE</tracking-mode>     <!-- :21 -->
</session-config>
```
- Timeout 30 phút, HttpOnly cookie (không JS access), COOKIE tracking (không URL rewriting).
- **Note:** `<secure>true</secure>` KHÔNG set — chỉ HttpOnly.

### G.6 Authorization — NOT IMPLEMENTED
- grep `security-constraint|security-role|login-config|isUserInRole|getUserPrincipal` trong `web.xml` + `src/main` → 0 match.
- Mọi endpoint reachable bởi client pass CSRF check. Gate duy nhất là `CsrfFilter` (authentic *request* không *user*).

### G.7 Authentication — NOT IMPLEMENTED
- Không `LoginServlet`, không `LoginFilter`, không credential form.
- 13 servlet trong `controller/` — không servlet nào authenticate.
- Không user/credential table trong `schema.sql` (chỉ `publishers`/`categories`/`authors`/`books`/`book_copies`/`members`/`loans`/`book_authors`). `members` là patron registry, không phải app-user table.

### G.8 Password handling
- **DB credential:** `DatabaseConnection.getConnection` (`:50-72`) — đọc `DB_URL`/`DB_USER`/`DB_PASSWORD` env; fallback `DB_CONFIG` file (`:62, :79-94`).
- **Không user password:** vì không auth subsystem, không gì để hash. Không BCrypt/argon2 code/dependency.
- `AppConfig.java:6-8` Javadoc: "This class holds no database password."

### G.9 Sensitive configuration
`.gitignore` (`:33-41`):
```
.env            # :34
.env.*          # :35
*.local         # :36
secrets/        # :37
*.pem           # :38
*.key           # :39
*.p12           # :40
*.jks           # :41
```
- Password file ngoài repo (env `DB_CONFIG` → absolute path).
- Build artifact (`target/`, `*.class`), IDE file, log cũng git-ignore.

### G.10 Error handling
`BaseServlet` exception → HTTP status:

| Method | Line | HTTP | Trigger |
|--------|------|------|---------|
| `applyValidationErrors` | `:37-47` | 400 | `ValidationException` |
| `handleNotFound` | `:49-53` | 404 | `NotFoundException` |
| `handleBusinessRule` | `:55-59` | 409 | `BusinessRuleException` |
| `handleUnexpected` | `:65-70` | 500 | `DataAccessException`/uncaught |

- Generic message `"An unexpected error occurred. Please try again later."` (`:21-22`) — exception detail **không** expose user; log server-side `getServletContext().log(...)` (`:67`).
- `web.xml:160-175` error-page: 403→`errors/403.jsp`, 404→`404.jsp`, 409→`409.jsp`, 500→`500.jsp`.
- Không 400 error-page — `ValidationException` handle in-process forward lại form + `SC_BAD_REQUEST`.
- DAO wrap `SQLException` → `DataAccessException` (e.g. `JdbcBookDAO.java:68-70`).
- Service `translateWriteFailure` (`BookServiceImpl.java:345-357`) map SQLState (`23505`/`23503`/`23514` qua `SqlStateMapper`) → domain exception.

---

## PART H — Kiểm thử

> **KHÔNG CÓ TEST NÀO TRONG REPO HIỆN TẠI.** Commit `ae84ec0` đã xoá toàn bộ `src/test/` (18 file, 3076 dòng). Commit `ec09dc1` đã gỡ JUnit dependency và surefire plugin khỏi `pom.xml`, đồng thời xoá `scripts/run-tests.{sh,ps1}`.

### H.1 Trạng thái hiện tại

| Khía cạnh | Trạng thái |
|-----------|-----------|
| Test source dir | `src/test/` **không tồn tại** (`ls src/test` → No such file or directory) |
| Test framework | **KHÔNG CÓ** — JUnit 5.14.4 đã gỡ khỏi `pom.xml` (commit `ec09dc1`) |
| Surefire plugin | **KHÔNG CÓ** — `<maven-surefire-plugin>` đã gỡ khỏi `pom.xml` |
| Test runner script | `scripts/run-tests.sh` và `run-tests.ps1` đã xoá (commit `ec09dc1`); chỉ còn `scripts/with-postgres.ps1` |
| `mvn test` phase | **No-op** — chạy 0 test |

### H.2 18 file test đã xoá (commit `ae84ec0`)

| # | File đã xoá | Dòng |
|---|------------|-----|
| 1 | `src/test/java/com/library/dao/CrossTableSynchronizationTest.java` | 215 |
| 2 | `src/test/java/com/library/dao/DataConsistencyTest.java` | 180 |
| 3 | `src/test/java/com/library/dao/JdbcBookAuthorDAOTest.java` | 102 |
| 4 | `src/test/java/com/library/dao/JdbcBookCopyDAOTest.java` | 122 |
| 5 | `src/test/java/com/library/dao/JdbcBookDAOTest.java` | 354 |
| 6 | `src/test/java/com/library/dao/JdbcDashboardDAOTest.java` | 160 |
| 7 | `src/test/java/com/library/dao/JdbcLoanDAOTest.java` | 139 |
| 8 | `src/test/java/com/library/dao/JdbcMemberDAOTest.java` | 219 |
| 9 | `src/test/java/com/library/dao/JdbcReferenceDAOTest.java` | 83 |
| 10 | `src/test/java/com/library/dao/LoanBusinessLogicTest.java` | 454 |
| 11 | `src/test/java/com/library/dao/TransactionIsolationTest.java` | 109 |
| 12 | `src/test/java/com/library/dao/support/TestDatabase.java` | 110 |
| 13 | `src/test/java/com/library/dao/support/TestFixtures.java` | 93 |
| 14 | `src/test/java/com/library/model/EntityIdentityTest.java` | 83 |
| 15 | `src/test/java/com/library/model/criteria/LoanSearchCriteriaTest.java` | 23 |
| 16 | `src/test/java/com/library/service/ServiceIntegrationTest.java` | 248 |
| 17 | `src/test/java/com/library/service/policy/LoanPolicyTest.java` | 66 |
| 18 | `src/test/resources/db/manual-relation-test.sql` | 316 |
| | **Tổng** | **3076** |

### H.3 Ánh xạ requirement → test (tất cả ĐÃ XOÁ)

| Business requirement | Test đã xoá | Trạng thái |
|---------------------|-------------|-----------|
| Loan policy 14 ngày | `LoanPolicyTest` (66) | **REMOVED** — xác minh thủ công |
| 14-day boundary, leap year | `LoanBusinessLogicTest` (454) | **REMOVED** — xác minh thủ công |
| Member ↔ loan referential integrity | `JdbcMemberDAOTest` (219) | **REMOVED** — xác minh thủ công |
| Book ↔ copy ↔ loan cross-table sync | `CrossTableSynchronizationTest` (215), `DataConsistencyTest` (180) | **REMOVED** — xác minh thủ công |
| Transaction isolation | `TransactionIsolationTest` (109) | **REMOVED** — xác minh thủ công |
| End-to-end service flow | `ServiceIntegrationTest` (248) | **REMOVED** — xác minh thủ công |
| Entity identity / equals/hashCode | `EntityIdentityTest` (83) | **REMOVED** — xác minh thủ công |
| Loan search criteria | `LoanSearchCriteriaTest` (23) | **REMOVED** — xác minh thủ công |
| 48 manual SQL probe | `manual-relation-test.sql` (316) | **REMOVED** — xác minh thủ công |

### H.4 Cách xác minh hiện tại (thủ công)

```powershell
# 1. Build WAR
.\mvnw.cmd clean package

# 2. Deploy vào Tomcat + chạy PostgreSQL
.\scripts\with-postgres.ps1 { & "$env:CATALINA_HOME\bin\catalina.bat" run }

# 3. Verify flows qua browser tại http://localhost:8080/library-management-system/
```

**Kết luận trung thực:** Repo hiện không có test tự động. Mọi claim "test pass" là **sai** nếu không có database `library_db` chạy thực để verify thủ công.

---

## PART I — Công nghệ Java và Maven

### I.1 Java version
- **Java 17 (LTS).** `pom.xml:18`: `<maven.compiler.release>17</maven.compiler.release>`.

### I.2 Maven lifecycle

| Phase | Hành động | Thực tế |
|-------|-----------|---------|
| `clean` | Xoá `target/` | Works |
| `compile` | `maven-compiler-plugin` 3.14.0 (`pom.xml:70-78`) compile `src/main/java` với `--release 17` | Works |
| `test` | Would compile/run `src/test/` via surefire | **0 test** — surefire + `src/test/` đã gỡ. Phase là no-op |
| `package` | `maven-war-plugin` 3.4.0 (`pom.xml:79-86`) build `target/library-management-system.war` | Works |
| `install` | Install WAR vào `~/.m2/repository` | Works (không dùng cho WAR app) |

### I.3 pom.xml dependencies (5 dependency, không có JUnit)

| # | groupId | artifactId | version | scope | pom.xml line |
|---|---------|-----------|---------|-------|--------------|
| 1 | `jakarta.servlet` | `jakarta.servlet-api` | 6.0.0 | `provided` | `:33-37` |
| 2 | `jakarta.servlet.jsp` | `jakarta.servlet.jsp-api` | 3.1.0 | `provided` | `:39-43` |
| 3 | `jakarta.servlet.jsp.jstl` | `jakarta.servlet.jsp.jstl-api` | 3.0.0 | *(compile)* | `:47-50` |
| 4 | `org.glassfish.web` | `jakarta.servlet.jsp.jstl` | 3.0.1 | `runtime` | `:52-56` |
| 5 | `org.postgresql` | `postgresql` | 42.7.14 | `runtime` | `:60-64` |

### I.4 Servlet API
- Jakarta Servlet API **6.0.0**, scope `provided` (`pom.xml:36`).
- Comment `pom.xml:31`: "Tomcat 10.1 supplies the Servlet and JSP APIs at runtime."
- `web.xml:5` declares `version="6.0"` + Jakarta EE 6.0 schema (`web-app_6_0.xsd`).
- **Vì sao `provided`:** Tomcat 10.1 ship Servlet API trong lib riêng; bundle vào WAR sẽ classloader conflict.

### I.5 JSP và JSTL
- **JSP API 3.1.0**, `provided` (`pom.xml:42`).
- **JSTL API 3.0.0**, compile scope (`pom.xml:47-50`).
- **JSTL impl 3.0.1** (Glassfish), `runtime` (`pom.xml:55`).
- Comment `pom.xml:45`: "JSTL is not bundled with Tomcat, so the API and implementation go into the WAR."
- **Vì sao bundle impl:** Tomcat cung cấp Servlet + JSP API nhưng **không** JSTL → Glassfish impl phải ship trong `WEB-INF/lib`.

### I.6 PostgreSQL driver
- `org.postgresql:postgresql:42.7.14`, scope `runtime` (`pom.xml:63`).
- Comment `pom.xml:58`: "Runtime JDBC driver; no application class imports PostgreSQL-specific types."
- **Ý nghĩa:** App code chỉ dùng `java.sql.*` (`Connection`, `PreparedStatement`, `ResultSet`); không import `org.postgresql.*` → driver chỉ cần runtime, không cần compile-time. Code portable sang JDBC driver khác.

### I.7 WAR packaging
- `<packaging>war</packaging>` (`pom.xml:10`).
- `finalName`: `library-management-system` (`pom.xml:68`).
- `maven-war-plugin` 3.4.0 (`pom.xml:79-86`), `<failOnMissingWebXml>false</failOnMissingWebXml>` (`:84`).
- Project coords: `com.library:library-management-system:1.0.0-SNAPSHOT` (`pom.xml:7-9`).

### I.8 Tomcat deployment (README §11.5)
1. Set env `DB_URL`/`DB_USER`/`DB_PASSWORD` (hoặc `DB_CONFIG`) cho tiến trình Tomcat.
2. Copy `target/library-management-system.war` vào `%CATALINA_HOME%\webapps\`.
3. Start Tomcat.
4. Mở `http://localhost:8080/library-management-system/`.

Welcome file: `<welcome-file>dashboard</welcome-file>` (`web.xml:156-158`) → map `dashboardServlet` (`web.xml:77-80`). Error page: `web.xml:160-175` (403/404/409/500).

### I.9 Build and run
- `.\mvnw.cmd clean package` → `target/library-management-system.war` (README §11.4).
- Prerequisites (README §11.1): JDK 17, PostgreSQL 16, Tomcat 10.1, Maven 3.9+ hoặc Maven Wrapper.

### I.10 Maven Wrapper
- `mvnw` (Unix) và `mvnw.cmd` (Windows) tồn tại.
- Thư mục `.mvn/wrapper/` chứa `maven-wrapper.properties` với `distributionUrl` trỏ tới Maven 3.9.9; wrapper tự tải Maven distribution ở lần chạy đầu tiên.

### I.11 context.xml
`src/main/webapp/META-INF/context.xml` — tối giản:
```xml
<Context>
    <WatchedResource>WEB-INF/web.xml</WatchedResource>
</Context>
```
Không khai báo JNDI `<Resource>` → DB connection không qua Tomcat JNDI; app tự quản lý qua `DatabaseConnectionFactory` + env var.

### I.12 AppStartupListener
`config/AppStartupListener.java` — `implements ServletContextListener`, register `web.xml:9-11`.
- **Startup** (`contextInitialized` `:24-38`): `Class.forName("org.postgresql.Driver")` (:28) — fail-fast nếu thiếu driver, throw `IllegalStateException` (:30-31); log config source (:34-37) — **không in password**.
- **Shutdown** (`contextDestroyed` `:40-45` + `deregisterApplicationDrivers` `:60-74`): deregister JDBC driver loaded bởi webapp classloader → ngăn memory leak Tomcat hot-redeploy.
- **Không mở connection lúc startup** (Javadoc `:15-19`) — DB unavailable không block deploy, 500 page vẫn render.

---

## PART J — Ngân hàng câu hỏi bảo vệ

Tổng cộng **62 câu hỏi** chia 10 nhóm. Mỗi câu có: câu hỏi, trả lời ngắn, đường dẫn source, follow-up.

### J.1 Basic Java (6 câu)

**Q1.** Java version dự án dùng? Vì sao?
- **A:** Java 17 LTS. `pom.xml:18` `<maven.compiler.release>17</maven.compiler.release>`. LTS ổn định, có record/switch expression/sealed class cho code hiện đại.
- **Source:** `pom.xml:18`
- **Follow-up:** Vì sao không dùng Java 21?

**Q2.** Khác biệt `final` cho class, method, field?
- **A:** Class final (`AppConfig.java:9`) — không subclass. Method final — không override. Field final (`BookServiceImpl.java:64`) — gán 1 lần trong ctor, immutable sau đó.
- **Source:** `config/AppConfig.java:9`, `service/impl/BookServiceImpl.java:64`
- **Follow-up:** Field `final` mà chưa gán trong ctor thì sao?

**Q3.** Vì sao `Integer` (wrapper) thay `int` (primitive) cho `bookId`?
- **A:** Wrapper cho phép `null` — entity chưa persist có `bookId = null`; `int` mặc định `0` gây nhầm với id thật. `Book.java:18` `private Integer bookId`.
- **Source:** `model/Book.java:18`
- **Follow-up:** Trade-off performance của wrapper?

**Q4.** `static` method khi nào dùng?
- **A:** Khi method không cần instance state. `DatabaseConnection.getConnection()` (`:50`) — đọc env var + tạo connection, không cần instance.
- **Source:** `config/DatabaseConnection.java:50`
- **Follow-up:** `static` method có override được không?

**Q5.** Package-private (default) access khi nào dùng?
- **A:** Chỉ class cùng package truy cập. `RequestParams.text(...)` là package-private (`RequestParams.java:19`) — chỉ các servlet trong package `controller` dùng trực tiếp.
- **Source:** `controller/RequestParams.java:19`
- **Follow-up:** Vì sao không `public`?

**Q6.** Vì sao `AppConfig` có `private constructor`?
- **A:** Ngăn `new AppConfig()` — class chỉ chứa hằng số, không cần instance. Pattern utility class. `AppConfig.java:32` `private AppConfig() { }`.
- **Source:** `config/AppConfig.java:32`
- **Follow-up:** Đây có phải Singleton không? (A: Không — không static instance field)

### J.2 Bốn trụ cột OOP (6 câu)

**Q7.** Encapsulation thể hiện ở đâu?
- **A:** `Book.java:18-49` — mọi field `private`, truy cập qua getter/setter. `setAuthors` (`:119`) còn defensive default.
- **Source:** `model/Book.java:18-49`
- **Follow-up:** Vì sao `publisherName` là field dù không phải cột DB?

**Q8.** Inheritance ở đâu trong dự án?
- **A:** `BaseServlet` (abstract, `BaseServlet.java:16`) + 13 servlet `extends BaseServlet` (e.g. `BookListServlet.java:19`). Cũng có `PageCriteria` (abstract) + 3 criteria con `extends PageCriteria`.
- **Source:** `controller/BaseServlet.java:16`, `model/criteria/PageCriteria.java:11`
- **Follow-up:** `BaseServlet` abstract mà không có abstract method — vì sao?

**Q9.** Abstraction thể hiện qua interface hay abstract class?
- **A:** Cả hai. Interface: 9 DAO + 4 Service + `ConnectionFactory` (contract thuần, không state). Abstract class: `BaseServlet` (helper có state `VIEW_PREFIX`), `PageCriteria` (shared pagination).
- **Source:** `dao/BookDAO.java:22`, `controller/BaseServlet.java:16`
- **Follow-up:** Khác biệt interface vs abstract class?

**Q10.** **Polymorphism xảy ra runtime ở đâu?** (challenging)
- **A:** `BookServiceImpl.java:64` field kiểu interface `ConnectionFactory`; no-arg ctor `:67` substitute `new DatabaseConnectionFactory()`. Polymorphic call `connectionFactory.open()` (`:84`) — JVM dynamic dispatch sang `DatabaseConnectionFactory.open()` (`DatabaseConnectionFactory.java:12`).
- **Source:** `service/impl/BookServiceImpl.java:64, 67, 84`
- **Follow-up:** Nếu field kiểu `DatabaseConnectionFactory` thì mất gì?

**Q11.** Vì sao dùng interface cho DAO chứ không abstract class?
- **A:** DAO không cần shared state hay default method; mỗi impl tự chứa SQL. Interface cho phép một class implement nhiều interface, và decouple hoàn toàn. `BookDAO.java:22`.
- **Source:** `dao/BookDAO.java:22`
- **Follow-up:** Khi nào nên dùng abstract class thay interface?

**Q12.** `@Override` có bắt buộc không? Vì sao dùng?
- **A:** Không bắt buộc compiler, nhưng nên dùng — bắt compiler verify signature khớp parent, tránh typo vô tình shadow thay override. `DatabaseConnectionFactory.java:11` `@Override public Connection open()`.
- **Source:** `config/DatabaseConnectionFactory.java:11`
- **Follow-up:** Override khác overload thế nào?

### J.3 Collections và Generics (6 câu)

**Q13.** List vs Set vs Map — khi nào dùng cái nào?
- **A:** List (có thứ tự, cho duplicate): `Book.java:28` `List<Author> authors`. Set (không duplicate): `BookServiceImpl.java:301` `Set<Integer> uniqueIds` de-dup author ID. Map (key→value): `ValidationException.java:20` `Map<String,String> fieldErrors`.
- **Source:** `model/Book.java:28`, `service/impl/BookServiceImpl.java:301`, `exception/ValidationException.java:20`
- **Follow-up:** Vì sao `LinkedHashMap` chứ không `HashMap`?

**Q14.** `Page<T>` generic phục vụ gì?
- **A:** Một wrapper tái sử dụng cho mọi entity — `Page<Book>`, `Page<Member>`, `Page<Loan>`. Không generics thì cần 6 class trùng lặp. `Page.java:14`.
- **Source:** `model/Page.java:14`
- **Follow-up:** Type erasure là gì?

**Q15.** Bounded type parameter `<E extends Enum<E>>` làm gì?
- **A:** `RequestParams.enumValue` (`:57`) parse bất kỳ enum nào type-safe. Compiler đảm bảo chỉ truyền enum, không truyền class khác.
- **Source:** `controller/RequestParams.java:57`
- **Follow-up:** Vì sao không dùng `Class<?>`?

**Q16.** `Optional<Book>` hơn `Book` (có thể null) ở điểm nào?
- **A:** Compiler ép caller xử lý "không tìm thấy" — phải `.orElse()`/`.isPresent()`/`.orElseThrow()`. Loại bỏ NPE từ missing row. `BookDAO.java:24` `Optional<Book> findById(...)`.
- **Source:** `dao/BookDAO.java:24`, `dao/jdbc/JdbcBookDAO.java:66`
- **Follow-up:** `Optional` nên dùng làm field type không?

**Q17.** `Collections.unmodifiableList` làm gì?
- **A:** Trả về view read-only của List — caller không add/remove. `Page.java:23` `Collections.unmodifiableList(new ArrayList<>(content))` — defensive copy rồi wrap immutable.
- **Source:** `model/Page.java:23`
- **Follow-up:** Unmodifiable vs immutable?

**Q18.** Vì sao `ArrayList` chứ không `LinkedList`?
- **A:** Random access O(1), ít overhead memory, phù hợp kết quả query (read nhiều, insert/xoá cuối). `JdbcBookDAO.java:93` `List<Book> books = new ArrayList<>()`.
- **Source:** `dao/jdbc/JdbcBookDAO.java:93`
- **Follow-up:** Khi nào `LinkedList` tốt hơn?

### J.4 Exception Handling (6 câu)

**Q19.** Hierarchy exception trong dự án?
- **A:** `LibraryException` (base `extends RuntimeException`) → `ValidationException`/`NotFoundException`/`BusinessRuleException`. `DataAccessException` nhánh riêng `extends RuntimeException`. `exception/LibraryException.java:11`.
- **Source:** `exception/LibraryException.java:11`, `exception/DataAccessException.java:15`
- **Follow-up:** Vì sao `DataAccessException` không extend `LibraryException`?

**Q20.** Checked vs unchecked exception? Dự án dùng loại nào?
- **A:** Toàn bộ unchecked (`extends RuntimeException`) — DAO interface không cần `throws`. `DataAccessException.java:15` `extends RuntimeException`.
- **Source:** `exception/DataAccessException.java:15`
- **Follow-up:** Lợi/hại của checked exception?

**Q21.** try-with-resources đảm bảo gì?
- **A:** Auto-close resource (implement `AutoCloseable`) kể cả khi exception. `JdbcBookDAO.java:63-67` đóng `PreparedStatement` + `ResultSet` tự động.
- **Source:** `dao/jdbc/JdbcBookDAO.java:62-70`
- **Follow-up:** Try-with-resources khác `finally { close() }` thế nào?

**Q22.** DAO ném exception gì khi SQL fail?
- **A:** Wrap `SQLException` → `DataAccessException` preserve SQLState. `JdbcBookDAO.java:68-70` `throw new DataAccessException("Failed to find book by id: " + bookId, e)`.
- **Source:** `dao/jdbc/JdbcBookDAO.java:68-70`
- **Follow-up:** Vì sao wrap thay vì throw `SQLException` trực tiếp?

**Q23.** `DataAccessException.getMessage()` override làm gì?
- **A:** Append `[SQLState=...]` cho diagnostics. `DataAccessException.java:50-57` `return base + " [SQLState=" + sqlState + "]"`.
- **Source:** `exception/DataAccessException.java:50-57`
- **Follow-up:** SQLState có expose user không? (A: Không — `BaseServlet.handleUnexpected` dùng generic message)

**Q24.** Multi-catch ở đâu? Vì sao?
- **A:** `LoanBorrowServlet.java:82-95` catch `ValidationException`, `BusinessRuleException`, `DataAccessException` riêng từng block — vì mỗi loại map HTTP status khác (400/409/500).
- **Source:** `controller/LoanBorrowServlet.java:82-95`
- **Follow-up:** Khi nào dùng `catch (A | B e)` multi-catch?

### J.5 JDBC và SQL (8 câu)

**Q25.** **Vì sao JDBC thay Hibernate?** (challenging)
- **A:** Đồ án môn học Java — JDBC dạy SQL thuần, `PreparedStatement`, `ResultSet`, transaction manual. Hibernate che chi tiết, không học được nền tảng. JDBC cũng không cần dependency nặng. `JdbcBookDAO.java:27` `implements BookDAO` viết SQL trực tiếp.
- **Source:** `dao/jdbc/JdbcBookDAO.java:27`
- **Follow-up:** Khi scale lên, Hibernate có lợi gì?

**Q26.** `PreparedStatement` chống SQL injection thế nào?
- **A:** SQL và tham số tách biệt — `?` là placeholder, driver escape tham số khi bind. `JdbcBookDAO.java:64` `ps.setInt(1, bookId)` — không concat string.
- **Source:** `dao/jdbc/JdbcBookDAO.java:63-64`
- **Follow-up:** LIKE query có an toàn không?

**Q27.** LIKE wildcard escaping ở đâu?
- **A:** `JdbcBookDAO.likePattern` (`:236-245`) escape `\`, `%`, `_` trước khi bind. `replace("\\", "\\\\")` (:241), `replace("%", "\\%")` (:242), `replace("_", "\\_")` (:243).
- **Source:** `dao/jdbc/JdbcBookDAO.java:236-245`
- **Follow-up:** Nếu không escape thì injection vector nào?

**Q28.** **Transaction consistency đảm bảo thế nào?** (challenging)
- **A:** `TransactionManager.begin/commit/rollback/close` (`TransactionManager.java:19-54`) + try/catch/finally trong service. `LoanServiceImpl.borrowBook` (`:135` begin, `:173` commit, `:176/179/182` rollback catch, `:185` close finally). `setAutoCommit(false)` đảm bảo tất cả hoặc không có gì.
- **Source:** `util/TransactionManager.java:19-54`, `service/impl/LoanServiceImpl.java:135-185`
- **Follow-up:** Nếu DB crash giữa transaction thì sao?

**Q29.** **DB operation fail nửa chừng thì sao?** (challenging)
- **A:** Rollback trong catch block → all change undo. `LoanServiceImpl.java:176` `TransactionManager.rollback(connection)`. Connection close trong finally (`:185`). Nếu rollback cũng fail, `TransactionManager.rollback` swallow `SQLException` (`TransactionManager.java:40-42`) giữ nguyên original cause.
- **Source:** `service/impl/LoanServiceImpl.java:176`, `util/TransactionManager.java:36-44`
- **Follow-up:** Connection leak khi nào xảy ra?

**Q30.** **Hai user mượn cùng bản sao cuối cùng — xảy ra gì?** (challenging)
- **A:** Cả 2 `SELECT ... FOR UPDATE` trên `book_copies` (`JdbcBookCopyDAO.java:32-34`) → PostgreSQL serialize. User 2 đợi, thấy `status=BORROWED` (do user 1 commit) → `BusinessRuleException` 409 (`LoanServiceImpl.java:141-144`). DB backstop: partial unique index `idx_loans_active_partial_unique` (`schema.sql:109`) reject insert thứ 2 với SQLState 23505.
- **Source:** `dao/jdbc/JdbcBookCopyDAO.java:32-34`, `service/impl/LoanServiceImpl.java:137-144`, `src/main/resources/db/schema.sql:109`
- **Follow-up:** Deadlock có thể xảy ra không?

**Q31.** `ResultSet.wasNull()` dùng khi nào?
- **A:** Sau `rs.getInt()` cho cột nullable — `wasNull()` trả true nếu giá trị SQL NULL. `JdbcBookDAO.java:258-259` `int year = rs.getInt(...); book.setPublicationYear(rs.wasNull() ? null : year)`.
- **Source:** `dao/jdbc/JdbcBookDAO.java:258-259`
- **Follow-up:** `getInt()` trả gì khi NULL?

**Q32.** `RETURN_GENERATED_KEYS` làm gì?
- **A:** Lấy ID tự sinh (SERIAL) sau INSERT. `JdbcBookDAO.java:117` `c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)`, `:127` `ps.getGeneratedKeys()`, `:129` `keys.getInt(1)` → set `book.setBookId`.
- **Source:** `dao/jdbc/JdbcBookDAO.java:117-130`
- **Follow-up:** Vì sao không lấy ID bằng `SELECT MAX(book_id)`?

### J.6 Architecture và Design Pattern (7 câu)

**Q33.** **Vì sao tách DAO và Service?** (challenging)
- **A:** DAO = truy cập dữ liệu (SQL, ResultSet). Service = business logic + transaction orchestration. Tách vì: (1) Service không biết JDBC; (2) DAO reuse được cho nhiều service; (3) Transaction boundary thuộc Service, không DAO. `LoanServiceImpl.java:119` orchestrate 4 DAO trong 1 transaction.
- **Source:** `service/impl/LoanServiceImpl.java:119-187`, `dao/LoanDAO.java:23`
- **Follow-up:** Nếu gộp DAO+Service thì mất gì?

**Q34.** **Vì sao dùng interface?** (challenging)
- **A:** Decouple. Service depend on `ConnectionFactory` interface (`BookServiceImpl.java:64`) — swap impl (test/prod) không sửa service. DAO interface (`BookDAO.java:22`) — swap JDBC→JPA chỉ đổi `new`. Servlet depend on `LoanService` interface (`LoanBorrowServlet.java:38`).
- **Source:** `service/impl/BookServiceImpl.java:64`, `dao/BookDAO.java:22`
- **Follow-up:** Interface có overhead performance không?

**Q35.** MVC ở đâu?
- **A:** Model (`model/` — Book, Loan, Member...). View (`webapp/views/` — 17 JSP). Controller (`controller/` — 13 servlet + `BaseServlet`). `DashboardServlet.java:35-44` set model attr → `forward("dashboard.jsp")`.
- **Source:** `controller/DashboardServlet.java:35-44`
- **Follow-up:** Model có chứa logic không? (A: Không — anemic)

**Q36.** Dependency Injection ở đâu? Manual hay container?
- **A:** Manual (poor-man's) DI — constructor inject. `BookServiceImpl(ConnectionFactory)` (`BookServiceImpl.java:70-78`); no-arg ctor `:66-68` delegate `this(new DatabaseConnectionFactory())`. Servlet cũng inject service qua constructor: `DashboardServlet(DashboardService)` (`DashboardServlet.java:30-32`).
- **Source:** `service/impl/BookServiceImpl.java:64-78`, `controller/DashboardServlet.java:30-32`
- **Follow-up:** Lợi ích của DI container (Spring)?

**Q37.** Front Controller pattern có dùng không?
- **A:** **Không** — 13 servlet riêng với mapping khác nhau (`web.xml:77-128`). `BaseServlet` là shared base (helper forward/redirect/error) nhưng không dispatch command.
- **Source:** `web.xml:77-128`, `controller/BaseServlet.java:16`
- **Follow-up:** Lợi ích của Front Controller thực sự?

**Q38.** Singleton pattern có dùng không?
- **A:** **Không.** 7 class có private constructor (`AppConfig`, `DatabaseConnection`, `TransactionManager`, `SqlStateMapper`, `Flash`, `RequestParams`, `LoanPolicy`) nhưng là **static utility class** (không static instance field), không phải Singleton.
- **Source:** `config/AppConfig.java:32` (private ctor, no INSTANCE field)
- **Follow-up:** Static utility vs Singleton khác gì?

**Q39.** Template Method pattern có dùng không?
- **A:** **Không.** Không có abstract method (`BaseServlet` chỉ concrete helper; `PageCriteria` chỉ concrete getter/setter). Không có `final` skeleton method.
- **Source:** `controller/BaseServlet.java:16` (no abstract method), `model/criteria/PageCriteria.java:11`
- **Follow-up:** Template Method phù hợp trường hợp nào?

### J.7 Servlet và JSP (6 câu)

**Q40.** Servlet lifecycle?
- **A:** Container instantiate → `init()` → `service()` dispatch `doGet`/`doPost` → `destroy()`. `BookListServlet` override `doGet` (`BookListServlet.java:34`). Không override `init`/`destroy`.
- **Source:** `controller/BookListServlet.java:34`
- **Follow-up:** `init()` chạy bao nhiêu lần?

**Q41.** `forward` vs `redirect`?
- **A:** Forward (`BaseServlet.java:24-27`): server-side, cùng request, URL không đổi, dùng cho render JSP. Redirect (`:29-32`): client-side, mới request, URL đổi, dùng cho PRG sau POST. `LoanBorrowServlet.java:81` redirect sau borrow thành công.
- **Source:** `controller/BaseServlet.java:24-32`, `controller/LoanBorrowServlet.java:81`
- **Follow-up:** PRG pattern giải quyết vấn đề gì?

**Q42.** JSTL `<c:out>` chống XSS thế nào?
- **A:** Escape HTML char (`<`→`&lt;`, `>`→`&gt;`, `&`→`&amp;`, `"`→`&#34;`). `books/list.jsp:66` `<c:out value="${b.isbn}" />`.
- **Source:** `src/main/webapp/WEB-INF/views/books/list.jsp:66`
- **Follow-up:** `<c:out>` vs `<%= ... %>`?

**Q43.** JSP dùng EL hay scriptlet?
- **A:** EL + JSTL, **không scriptlet**. `${book.title}` (EL) + `<c:forEach>` (JSTL). `books/view.jsp:30` `${book.title}`. grep `<%` trong JSP → 0 (chỉ `<%@` directive).
- **Source:** `src/main/webapp/WEB-INF/views/books/view.jsp`
- **Follow-up:** Vì sao tránh scriptlet?

**Q44.** Filter chạy trước hay sau Servlet?
- **A:** Trước. `web.xml:143-154` map 3 filter `/*` — `EncodingFilter` → `CsrfFilter` → `FlashFilter` → Servlet. `chain.doFilter` chuyển tiếp.
- **Source:** `web.xml:143-154`, `filter/EncodingFilter.java:34`
- **Follow-up:** Thứ tự filter có quan trọng không?

**Q45.** Session timeout bao lâu? Vì sao?
- **A:** 30 phút (`web.xml:17` `<session-timeout>30</session-timeout>`). Cân bằng giữa security (timeout ngắn) và UX (timeout dài). Cookie `HttpOnly` (`:19`) — JS không đọc được.
- **Source:** `src/main/webapp/WEB-INF/web.xml:16-22`
- **Follow-up:** Vì sao `HttpOnly` quan trọng?

### J.8 Security (6 câu)

**Q46.** **Cách chống SQL injection?** (challenging)
- **A:** (1) `PreparedStatement` + `?` bound everywhere (`JdbcBookDAO.java:64`). (2) LIKE escaping `likePattern` (`:236-245`). (3) Dynamic filter chỉ append static clause có `?` (`appendSearchFilters :192-228`). (4) Enum constant interpolation an toàn (`STATUS_AVAILABLE` compile-time).
- **Source:** `dao/jdbc/JdbcBookDAO.java:63-64, 236-245`
- **Follow-up:** Prepared statement có đủ không?

**Q47.** CSRF token sinh thế nào? Validate ở đâu?
- **A:** Sinh `UUID.randomUUID().toString()` (`CsrfFilter.java:56`); lưu session `csrf.sessionToken` (`:57`); validate POST/PUT/PATCH/DELETE (`:35, :61-66`); mismatch → 403 (`:41-44`). JSP hidden `_csrf` field (`books/form.jsp:26`).
- **Source:** `filter/CsrfFilter.java:27-48`
- **Follow-up:** Token có rotate không?

**Q48.** Authentication/Authorization có không? (challenging)
- **A:** **KHÔNG.** Không LoginServlet, không user table, không `security-constraint` trong `web.xml`. Mọi endpoint reachable nếu pass CSRF. Đây là **known limitation** — README §1.3 nói "chưa gồm đăng nhập, phân quyền".
- **Source:** grep `security-constraint|login-config` trong `web.xml` → 0 match
- **Follow-up:** Nếu thêm auth, implement ở đâu?

**Q49.** DB password lưu đâu?
- **A:** **Không trong source.** Đọc env `DB_PASSWORD` (`DatabaseConnection.java:53`) hoặc fallback file ngoài qua `DB_CONFIG` (`:62, :79-94`). `.gitignore:34-35` exclude `.env`.
- **Source:** `config/DatabaseConnection.java:50-72, 79-94`, `.gitignore:34-41`
- **Follow-up:** Vì sao không hardcode trong `context.xml`?

**Q50.** Error detail có expose user không?
- **A:** **Không.** `BaseServlet.handleUnexpected` (`:65-70`) dùng generic message `"An unexpected error occurred..."` (`:21-22`); exception detail log server-side `getServletContext().log(...)` (`:67`). SQLState trong `getMessage()` chỉ cho log, không reach user.
- **Source:** `controller/BaseServlet.java:21-22, 65-70`
- **Follow-up:** Stack trace có leak không?

**Q51.** `HttpOnly` cookie chống gì?
- **A:** Chống JS đọc cookie qua `document.cookie` → giảm XSS token theft. `web.xml:19` `<http-only>true</http-only>`.
- **Source:** `src/main/webapp/WEB-INF/web.xml:19`
- **Follow-up:** `Secure` flag có cần không? (A: Có nếu HTTPS, dự án chưa set)

### J.9 Testing (5 câu)

**Q52.** Test framework dùng gì? Bao nhiêu test?
- **A:** **Không có test hiện tại.** Từng có JUnit 5.14.4 + 79 test, đã xoá commit `ae84ec0` (18 file, 3076 dòng). JUnit/surefire gỡ khỏi `pom.xml` commit `ec09dc1`.
- **Source:** `git log` commit `ae84ec0`, `ec09dc1`; `ls src/test` → not exist
- **Follow-up:** Vì sao xoá test? (A: Decision của team — xem README §13 note)

**Q53.** Test integration hay unit?
- **A:** **Đã xoá cả hai.** Từng có: unit test (`EntityIdentityTest`, `LoanPolicyTest`, `LoanSearchCriteriaTest`), integration test (`ServiceIntegrationTest` 248 dòng end-to-end trên `library_test`), DB test (`manual-relation-test.sql` 48 probe).
- **Source:** `git show ae84ec0 --stat`
- **Follow-up:** Mocking có dùng không? (A: Không — test dùng PostgreSQL thực)

**Q54.** Transaction test có không?
- **A:** **Đã xoá.** Từng có `TransactionIsolationTest` (109 dòng, test `FOR UPDATE` lock + concurrent unique constraint). Hiện verify thủ công.
- **Source:** `git show ae84ec0 --stat` — `TransactionIsolationTest.java` deleted
- **Follow-up:** Test isolation level nào? (A: READ COMMITTED — PostgreSQL default)

**Q55.** `mvn test` chạy gì?
- **A:** **0 test** — surefire plugin đã gỡ (`pom.xml` không còn `<maven-surefire-plugin>`), `src/test/` không tồn tại. Phase là no-op.
- **Source:** `pom.xml` (grep `surefire` → 0 match), `ls src/test` → not exist
- **Follow-up:** Làm sao verify correctness? (A: Manual qua browser + DB)

**Q56.** Edge case nào khó test nhất?
- **A:** Concurrent borrowing (race condition) — từng có `TransactionIsolationTest` test 2 thread mượn cùng copy. Hiện không có test tự động; verify thủ công khó.
- **Source:** `git show ae84ec0 --stat` — `TransactionIsolationTest.java` deleted (109 dòng)
- **Follow-up:** Làm sao verify concurrency mà không test? (A: Đọc code + lý luận `FOR UPDATE` serialize)

### J.10 Business Logic (7 câu)

**Q57.** **Phân trang implement thế nào?** (challenging)
- **A:** `PageCriteria` (`PageCriteria.java:11`) kẹp page ≥0, size 1-100. DAO build 2 query: `COUNT(*)` (total) + `SELECT ... LIMIT ? OFFSET ?` (data). `JdbcBookDAO.java:95` `ORDER BY b.book_id LIMIT ? OFFSET ?`; offset `(long) page * size` (`:98`). `Page<T>` (`Page.java:14`) tính `totalPages = ceil(total/size)` (`:27`).
- **Source:** `model/criteria/PageCriteria.java:11`, `dao/jdbc/JdbcBookDAO.java:95-98`, `model/Page.java:27`
- **Follow-up:** Offset lớn có chậm không? (A: Có — PostgreSQL phải skip row; keyset pagination tốt hơn)

**Q58.** Hạn trả 14 ngày enforce ở đâu?
- **A:** 3 lớp: (1) `LoanPolicy.dueDate(loanDate)` (`LoanPolicy.java:26`) `loanDate.plusDays(14)`. (2) DB CHECK `loans_due_date_14_days` (`schema.sql:79`). (3) `AppConfig.LOAN_PERIOD_DAYS = 14` (`AppConfig.java:21`) — nguồn sự thật. Service ghi `loan.setDueDate(LoanPolicy.dueDate(...))` (`LoanServiceImpl.java:162`).
- **Source:** `service/policy/LoanPolicy.java:26`, `src/main/resources/db/schema.sql:79`, `config/AppConfig.java:21`
- **Follow-up:** Nếu đổi 14→21 ngày, sửa mấy chỗ?

**Q59.** Quá hạn tính thế nào?
- **A:** Trạng thái dẫn xuất (không lưu DB). `LoanPolicy.isOverdue` (`:30-35`): `returnDate == null && dueDate.isBefore(today)`. `daysOverdue` (`:38-43`): `ChronoUnit.DAYS.between(dueDate, today)`. `applyOverdue` (`:48-54`) set flag + day count trên Loan. Service `LoanServiceImpl.getOverdueLoans` (`:67-79`) enrich mỗi loan.
- **Source:** `service/policy/LoanPolicy.java:30-54`, `service/impl/LoanServiceImpl.java:67-79`
- **Follow-up:** `today` lấy từ đâu? (A: `LocalDate.now()` trong service, deterministic)

**Q60.** Xoá sách khi nào bị chặn?
- **A:** Khi sách có bất kỳ loan history (kể cả đã trả). `BookServiceImpl.deleteBook` (`:194`) gọi `loanDAO.existsByBookId`; SQL `SELECT COUNT(*) FROM loans l JOIN book_copies bc ON bc.copy_id = l.copy_id WHERE bc.book_id = ?` (`JdbcLoanDAO.java:72-75`). Count > 0 → `BusinessRuleException` 409 (`:195-197`).
- **Source:** `service/impl/BookServiceImpl.java:194-197`, `dao/jdbc/JdbcLoanDAO.java:72-75`
- **Follow-up:** Vì sao không xoá soft-delete?

**Q61.** Member INACTIVE khi nào bị chặn?
- **A:** Khi còn active loan. `MemberServiceImpl.updateMember` (`:119-122`) check `existing.getActiveLoanCount() > 0` → `BusinessRuleException` 409. `activeLoanCount` từ subquery trong `JdbcMemberDAO.SELECT_COLUMNS` (`:33-34`). Có `findByIdForUpdate` lock member row (`:114`).
- **Source:** `service/impl/MemberServiceImpl.java:114-122`, `dao/jdbc/JdbcMemberDAO.java:33-34`
- **Follow-up:** Race condition nếu borrow concurrent? (A: FOR UPDATE trên member giúp serialize)

**Q62.** **Design decision nào đổi nếu scale?** (challenging)
- **A:** (1) Connection pool (HikariCP) thay `DriverManager.getConnection` mỗi request (`DatabaseConnection.java:71`). (2) Keyset pagination thay OFFSET (`JdbcBookDAO.java:98`). (3) DI container (Spring) thay manual `new`. (4) Auth/authorization (`web.xml` không có security-constraint). (5) Caching layer (Redis) cho dashboard stats. (6) Async cho overdue notification.
- **Source:** `config/DatabaseConnection.java:71` (no pool), `dao/jdbc/JdbcBookDAO.java:98` (offset), `web.xml` (no security-constraint)
- **Follow-up:** Đâu là bottleneck đầu tiên? (A: Connection — mỗi request mở connection mới)

---

## PART K — Bảng tra mã nguồn nhanh

Bảng tra nhanh: giảng viên hỏi về khái niệm → tìm ngay file/class/method/line.

### K.1 OOP & Core Java

| Giảng viên hỏi về | Source file | Class | Method / Field | Line |
|--------------------|-------------|-------|----------------|------|
| Encapsulation | `src/main/java/com/library/model/Book.java` | `Book` | `private Integer bookId` + `getBookId()` | `:18, :43` |
| Inheritance | `src/main/java/com/library/controller/BaseServlet.java` | `BaseServlet` (abstract) | class decl `extends HttpServlet` | `:16` |
| Inheritance (subclass) | `src/main/java/com/library/controller/BookListServlet.java` | `BookListServlet` | `extends BaseServlet` | `:19` |
| Abstraction (interface) | `src/main/java/com/library/dao/BookDAO.java` | `BookDAO` (interface) | `findById`, `search`, `insert` | `:22-40` |
| Abstraction (abstract class) | `src/main/java/com/library/model/criteria/PageCriteria.java` | `PageCriteria` (abstract) | `getPage`, `getSize` | `:11, :16-32` |
| Polymorphism | `src/main/java/com/library/service/impl/BookServiceImpl.java` | `BookServiceImpl` | `connectionFactory.open()` | `:64, :67, :84` |
| Class & Object | `src/main/java/com/library/model/Book.java` | `Book` | `public class Book` | `:16` |
| Constructor | `src/main/java/com/library/service/impl/BookServiceImpl.java` | `BookServiceImpl` | ctor no-arg + parameterized | `:66-79` |
| `private` modifier | `src/main/java/com/library/model/Book.java` | `Book` | `private Integer bookId` | `:18` |
| `protected` modifier | `src/main/java/com/library/controller/BaseServlet.java` | `BaseServlet` | `protected void forward(...)` | `:24` |
| `public` modifier | `src/main/java/com/library/config/AppConfig.java` | `AppConfig` | `public final class AppConfig` | `:9` |
| `static final` | `src/main/java/com/library/config/AppConfig.java` | `AppConfig` | `LOAN_PERIOD_DAYS = 14` | `:21` |
| `final` field | `src/main/java/com/library/service/impl/BookServiceImpl.java` | `BookServiceImpl` | `private final ConnectionFactory connectionFactory` | `:64` |
| Interface | `src/main/java/com/library/config/ConnectionFactory.java` | `ConnectionFactory` | `Connection open()` | `:10-13` |
| Method overloading | `src/main/java/com/library/service/LoanService.java` | `LoanService` | `getActiveLoans()` + `getActiveLoans(LocalDate)` | `:34, :37` |
| Method overriding | `src/main/java/com/library/config/DatabaseConnectionFactory.java` | `DatabaseConnectionFactory` | `@Override open()` | `:11-14` |
| `this(...)` | `src/main/java/com/library/service/impl/BookServiceImpl.java` | `BookServiceImpl` | `this(new DatabaseConnectionFactory())` | `:67` |
| `super(message)` | `src/main/java/com/library/exception/LibraryException.java` | `LibraryException` | `super(message)` | `:16` |
| `super.getMessage()` | `src/main/java/com/library/exception/DataAccessException.java` | `DataAccessException` | `String base = super.getMessage()` | `:52` |
| List | `src/main/java/com/library/model/Book.java` | `Book` | `List<Author> authors = new ArrayList<>()` | `:28` |
| Set | `src/main/java/com/library/service/impl/BookServiceImpl.java` | `BookServiceImpl` | `Set<Integer> uniqueIds = new LinkedHashSet<>()` | `:301` |
| Map | `src/main/java/com/library/exception/ValidationException.java` | `ValidationException` | `Map<String, String> fieldErrors` | `:20` |
| Generics | `src/main/java/com/library/model/Page.java` | `Page<T>` | `public class Page<T>` | `:14` |
| Bounded generics | `src/main/java/com/library/controller/RequestParams.java` | `RequestParams` | `<E extends Enum<E>> E enumValue(...)` | `:57` |
| Enum | `src/main/java/com/library/model/enums/CopyStatus.java` | `CopyStatus` | `AVAILABLE, BORROWED, MAINTENANCE` | `:9-13` |
| Enum `.name()` | `src/main/java/com/library/dao/jdbc/JdbcBookCopyDAO.java` | `JdbcBookCopyDAO` | `ps.setString(3, status.name())` | `:87` |
| try-with-resources | `src/main/java/com/library/dao/jdbc/JdbcBookDAO.java` | `JdbcBookDAO` | `try (PreparedStatement ps = ...)` | `:63` |
| try/catch/finally | `src/main/java/com/library/service/impl/BookServiceImpl.java` | `BookServiceImpl` | `createBook` tx block | `:120-145` |
| Custom exception (base) | `src/main/java/com/library/exception/LibraryException.java` | `LibraryException` | `extends RuntimeException` | `:11` |
| Custom exception (sub) | `src/main/java/com/library/exception/NotFoundException.java` | `NotFoundException` | `extends LibraryException` | `:9` |
| Date/Time API | `src/main/java/com/library/service/policy/LoanPolicy.java` | `LoanPolicy` | `loanDate.plusDays(14)`, `ChronoUnit.DAYS.between` | `:26, :42` |
| Optional | `src/main/java/com/library/dao/BookDAO.java` | `BookDAO` | `Optional<Book> findById(...)` | `:24` |
| File handling | `src/main/java/com/library/config/DatabaseConnection.java` | `DatabaseConnection` | `loadExternalPassword()` | `:79-94` |

### K.2 JDBC & Database

| Topic | Source file | Class | Method / Field | Line |
|-------|-------------|-------|----------------|------|
| Connection management | `src/main/java/com/library/config/DatabaseConnection.java` | `DatabaseConnection` | `getConnection()` | `:50-72` |
| DriverManager | `src/main/java/com/library/config/DatabaseConnection.java` | `DatabaseConnection` | `DriverManager.getConnection(url, props)` | `:71` |
| PreparedStatement | `src/main/java/com/library/dao/jdbc/JdbcBookDAO.java` | `JdbcBookDAO` | `findById` | `:61-71` |
| ResultSet mapping | `src/main/java/com/library/dao/jdbc/JdbcBookDAO.java` | `JdbcBookDAO` | `mapBook(ResultSet)` | `:251-265` |
| CRUD Create | `src/main/java/com/library/dao/jdbc/JdbcBookDAO.java` | `JdbcBookDAO` | `insert` | `:113-137` |
| CRUD Read | `src/main/java/com/library/dao/jdbc/JdbcBookDAO.java` | `JdbcBookDAO` | `findById` | `:61-71` |
| CRUD Update | `src/main/java/com/library/dao/jdbc/JdbcLoanDAO.java` | `JdbcLoanDAO` | `markReturned` | `:133-142` |
| CRUD Delete | `src/main/java/com/library/dao/jdbc/JdbcBookDAO.java` | `JdbcBookDAO` | `delete` | `:159-172` |
| Generated key | `src/main/java/com/library/dao/jdbc/JdbcBookDAO.java` | `JdbcBookDAO` | `RETURN_GENERATED_KEYS` + `getGeneratedKeys()` | `:117, :127` |
| Transaction begin | `src/main/java/com/library/util/TransactionManager.java` | `TransactionManager` | `begin()` | `:19-28` |
| Transaction commit | `src/main/java/com/library/util/TransactionManager.java` | `TransactionManager` | `commit()` | `:30-34` |
| Transaction rollback | `src/main/java/com/library/util/TransactionManager.java` | `TransactionManager` | `rollback()` | `:36-44` |
| FOR UPDATE (copy) | `src/main/java/com/library/dao/jdbc/JdbcBookCopyDAO.java` | `JdbcBookCopyDAO` | `FIND_BY_ID_FOR_UPDATE` SQL | `:32-34` |
| FOR UPDATE (loan) | `src/main/java/com/library/dao/jdbc/JdbcLoanDAO.java` | `JdbcLoanDAO` | `FIND_BY_ID_FOR_UPDATE` SQL | `:52-53` |
| LIKE escaping | `src/main/java/com/library/dao/jdbc/JdbcBookDAO.java` | `JdbcBookDAO` | `likePattern()` | `:236-245` |
| CHECK: ISBN 13-20 | `src/main/resources/db/schema.sql` | — | `CONSTRAINT books_isbn_length` | `:47` |
| CHECK: due_date +14 | `src/main/resources/db/schema.sql` | — | `CONSTRAINT loans_due_date_14_days` | `:79` |
| CHECK: status consistency | `src/main/resources/db/schema.sql` | — | `CONSTRAINT loans_status_return_date_consistency` | `:81-84` |
| Partial unique index | `src/main/resources/db/schema.sql` | — | `idx_loans_active_partial_unique` | `:109` |
| FK CASCADE | `src/main/resources/db/schema.sql` | — | `book_authors.book_id → books` | `:88` |

### K.3 Architecture & Pattern

| Pattern | Source file | Class | Method / Field | Line |
|---------|-------------|-------|----------------|------|
| DAO interface | `src/main/java/com/library/dao/BookDAO.java` | `BookDAO` | interface decl | `:22` |
| DAO impl | `src/main/java/com/library/dao/jdbc/JdbcBookDAO.java` | `JdbcBookDAO` | `implements BookDAO` | `:27` |
| Service interface | `src/main/java/com/library/service/BookService.java` | `BookService` | interface decl | `:21` |
| Service impl | `src/main/java/com/library/service/impl/BookServiceImpl.java` | `BookServiceImpl` | `implements BookService` | `:48` |
| MVC Controller | `src/main/java/com/library/controller/BaseServlet.java` | `BaseServlet` | `forward()` | `:24-27` |
| MVC View | `src/main/webapp/WEB-INF/views/dashboard.jsp` | — | JSP | — |
| DI (constructor) | `src/main/java/com/library/service/impl/BookServiceImpl.java` | `BookServiceImpl` | ctor `BookServiceImpl(ConnectionFactory)` | `:70-78` |
| Factory interface | `src/main/java/com/library/config/ConnectionFactory.java` | `ConnectionFactory` | `open()` | `:10-13` |
| Factory impl | `src/main/java/com/library/config/DatabaseConnectionFactory.java` | `DatabaseConnectionFactory` | `implements ConnectionFactory` | `:9` |

### K.4 Business Logic

| Workflow | Servlet | Service | DAO | SQL line |
|----------|---------|---------|-----|----------|
| Add book | `BookCreateServlet.java:55-85` | `BookServiceImpl.createBook :114-146` | `JdbcBookDAO.insert :113-137` | `JdbcBookDAO.java:48-50` |
| Edit book | `BookEditServlet.java:62-98` | `BookServiceImpl.updateBook :148-183` | `JdbcBookDAO.update :139-157` | `JdbcBookDAO.java:52-54` |
| Delete book | `BookDeleteServlet.java:56-75` | `BookServiceImpl.deleteBook :185-216` | `JdbcLoanDAO.existsByBookId :198-208` | `JdbcLoanDAO.java:72-75` |
| View book | `BookViewServlet.java:32-51` | `BookServiceImpl.getBookById :91-103` | `JdbcBookDAO.findById :61-71` | `JdbcBookDAO.java:41` |
| Search books | `BookListServlet.java:34-55` | `BookServiceImpl.searchBooks :81-89` | `JdbcBookDAO.search :73-111` | `JdbcBookDAO.java:95` (LIMIT/OFFSET) |
| Add member | `MemberCreateServlet.java:47-68` | `MemberServiceImpl.createMember :72-99` | `JdbcMemberDAO.insert :139-161` | `JdbcMemberDAO.java:49-50` |
| Edit member | `MemberEditServlet.java:59-88` | `MemberServiceImpl.updateMember :101-139` | `JdbcMemberDAO.update :163-180` | `JdbcMemberDAO.java:52-53` |
| Borrow | `LoanBorrowServlet.java:61-96` | `LoanServiceImpl.borrowBook :118-187` | `JdbcLoanDAO.insert :83-107` + `JdbcBookCopyDAO.updateStatus :104-113` | `JdbcLoanDAO.java:35-37` |
| Return | `LoanReturnServlet.java:49-81` | `LoanServiceImpl.returnLoan :189-255` | `JdbcLoanDAO.markReturned :133-142` + `JdbcBookCopyDAO.updateStatus` | `JdbcLoanDAO.java:59-60` |
| Loan history | `LoanHistoryServlet.java:36-64` | `LoanServiceImpl.getBorrowingHistory :54-65` | `JdbcLoanDAO.search :144-182` | `JdbcLoanDAO.java:166` (LIMIT/OFFSET) |
| Overdue | `LoanOverdueServlet.java:32-44` | `LoanServiceImpl.getOverdueLoans :67-79` | `JdbcLoanDAO.search` + `appendFilters :272` | `JdbcLoanDAO.java:272` |
| Dashboard | `DashboardServlet.java:35-44` | `DashboardServiceImpl.getStats :32` | `JdbcDashboardDAO.getStats :39-49` | `JdbcDashboardDAO.java:30` |

### K.5 Security

| Topic | Source file | Class | Method / Field | Line |
|-------|-------------|-------|----------------|------|
| CSRF filter | `src/main/java/com/library/filter/CsrfFilter.java` | `CsrfFilter` | `doFilter` | `:27-48` |
| CSRF token gen | `src/main/java/com/library/filter/CsrfFilter.java` | `CsrfFilter` | `UUID.randomUUID().toString()` | `:56` |
| CSRF validate | `src/main/java/com/library/filter/CsrfFilter.java` | `CsrfFilter` | `sendError(SC_FORBIDDEN)` | `:41-44` |
| XSS escape | `src/main/webapp/WEB-INF/views/books/list.jsp` | — | `<c:out value="${b.isbn}" />` | `:66` |
| Session config | `src/main/webapp/WEB-INF/web.xml` | — | `<session-timeout>30</session-timeout>` | `:17` |
| HttpOnly | `src/main/webapp/WEB-INF/web.xml` | — | `<http-only>true</http-only>` | `:19` |
| Error 400 | `src/main/java/com/library/controller/BaseServlet.java` | `BaseServlet` | `applyValidationErrors` | `:37-47` |
| Error 404 | `src/main/java/com/library/controller/BaseServlet.java` | `BaseServlet` | `handleNotFound` | `:49-53` |
| Error 409 | `src/main/java/com/library/controller/BaseServlet.java` | `BaseServlet` | `handleBusinessRule` | `:55-59` |
| Error 500 | `src/main/java/com/library/controller/BaseServlet.java` | `BaseServlet` | `handleUnexpected` | `:65-70` |

### K.6 Maven & Config

| Topic | Source file | Element | Line |
|-------|-------------|---------|------|
| Java 17 | `pom.xml` | `<maven.compiler.release>17</maven.compiler.release>` | `:18` |
| WAR packaging | `pom.xml` | `<packaging>war</packaging>` | `:10` |
| Servlet API | `pom.xml` | `jakarta.servlet-api:6.0.0:provided` | `:33-37` |
| JSTL impl | `pom.xml` | `org.glassfish.web:jakarta.servlet.jsp.jstl:3.0.1:runtime` | `:52-56` |
| PostgreSQL driver | `pom.xml` | `org.postgresql:postgresql:42.7.14:runtime` | `:60-64` |
| Welcome file | `src/main/webapp/WEB-INF/web.xml` | `<welcome-file>dashboard</welcome-file>` | `:156-158` |
| Error page 403 | `src/main/webapp/WEB-INF/web.xml` | `<error-page>` | `:160-163` |
| Startup listener | `src/main/java/com/library/config/AppStartupListener.java` | `AppStartupListener` | `contextInitialized` | `:24-38` |

---

## Phụ lục: Bằng chứng kiểm tra cuối

- **Số file Java inspect:** 74 file main (`src/main/java`) + 4 SQL/JSP/tag tham chiếu.
- **Số khái niệm map:** 18 core Java + 4 OOP pillar + 8 design pattern + 15 JDBC topic + 10 security topic + 9 business workflow = ~64 concept.
- **Số câu hỏi bảo vệ:** 62 câu (Part J) chia 10 nhóm.
- **Số source link verify:** ~200 file:line reference — tất cả được verify bằng đọc file trực tiếp.
- **Concept không implement:**
  - Lambda & Stream API (C.15) — grep 0 match.
  - Singleton pattern (E.7) — chỉ có static utility class.
  - Template Method pattern (E.8) — không abstract method.
  - Authentication (G.7) — không LoginServlet.
  - Authorization (G.6) — không security-constraint.
  - Automated testing (Part H) — toàn bộ test đã xoá.
- **Hạn chế còn lại:**
  - Không có test tự động → mọi verification là thủ công.
  - Không có connection pool → mỗi request mở connection mới.
  - Không có auth → mọi endpoint reachable nếu pass CSRF.
  - Maven Wrapper cần Internet ở lần chạy đầu tiên để tải Maven distribution.
  - `context.xml` không khai báo JNDI resource.

*Tài liệu này phản ánh trạng thái mã nguồn hiện tại trên nhánh `main`. Các tham chiếu `file:line` đã được rà soát lại sau lần tinh chỉnh gần nhất.*

