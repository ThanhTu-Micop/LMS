# Tài liệu tham chiếu bảo vệ đồ án Java — Library Management System

Tài liệu này tổng hợp các khái niệm cốt lõi, mapping mã nguồn và ngân hàng câu hỏi thường gặp khi bảo vệ đồ án môn **Software Project / Java Web**. Mục đích: giúp sinh viên tự tin trả lời, trỏ chính xác file:line khi được hỏi.

---

## 1. Kiến trúc dự án (Architecture Overview)

| Layer | Package | Trách nhiệm chính | File điển hình |
|-------|---------|-------------------|----------------|
| Presentation | `com.library.controller`, `src/main/webapp` | JSP/JSTL render, Servlet điều phối request/response | `BookListServlet.java:36`, `list.jsp` |
| Business Logic | `com.library.service`, `com.library.service.impl` | Validation, transaction, business rule, policy | `BookServiceImpl.java:100`, `LoanPolicy.java` |
| Data Access | `com.library.dao`, `com.library.dao.jdbc` | SQL, PreparedStatement, ResultSet mapping | `JdbcBookDAO.java:70`, `BookDAO.java` |
| Database | `src/main/resources/db` | Schema, seed, constraints, indexes | `schema.sql`, `seed.sql` |

**Luồng request điển hình:**
```
Browser → EncodingFilter/CsrfFilter/FlashFilter → Servlet → Service (TransactionManager) → DAO → PostgreSQL
```

**Tại sao tách Service ra khỏi Servlet?**
- Servlet chỉ làm controller: nhận request, validate đầu vào, forward/redirect.
- Service chứa nghiệp vụ, quản lý transaction, có thể test độc lập, tái sử dụng.

---

## 2. Bốn trụ cột OOP trong codebase

| Trụ cột | Thể hiện trong code | File:line |
|---------|---------------------|-----------|
| **Encapsulation** | Model private fields + getter/setter; validation trong setter/service | `Book.java:18-30`, `BookServiceImpl.java:150` |
| **Abstraction** | DAO interface (`BookDAO`) tách biệt contract khỏi implement (`JdbcBookDAO`) | `BookDAO.java:22`, `JdbcBookDAO.java:58` |
| **Inheritance** | `PageCriteria` (abstract) → `BookSearchCriteria`, `MemberSearchCriteria`, `LoanSearchCriteria` | `PageCriteria.java:11`, `BookSearchCriteria.java:8` |
| **Polymorphism** | Service dùng DAO interface; runtime inject `JdbcBookDAO` | `BookServiceImpl.java:45`, `BookServiceImpl.java:50` |

**Ví dụ Polymorphism thực tế:**
```java
// Service không biết concrete class
private final BookDAO bookDAO = new JdbcBookDAO(); // có thể thay JdbcBookDAO khác

// Criteria hierarchy
PageCriteria criteria = new BookSearchCriteria(); // dùng chung getPage(), getSize()
```

---

## 3. Khái niệm Java cốt lõi (Core Java Concepts)

| Khái niệm | Áp dụng trong dự án | File:line |
|-----------|---------------------|-----------|
| **Generics** | `Page<T>` tái sử dụng cho Book/Member/Loan | `Page.java:14`, `BookDAO.java:26` |
| **Collections** | `List<Author>` trong Book, `List<BookCopy>`, `List<Loan>` | `Book.java:30`, `JdbcBookDAO.java:150` |
| **Optional** | Tránh null pointer khi findById | `BookDAO.java:24`, `JdbcBookDAO.java:63` |
| **Enum** | `CopyStatus`, `LoanStatus`, `MemberStatus` type-safe | `CopyStatus.java`, `LoanStatus.java` |
| **Exception Hierarchy** | `LibraryException` → `ValidationException`/`NotFoundException`/`BusinessRuleException`/`DataAccessException` | `LibraryException.java`, `ValidationException.java` |
| **Try-with-resources** | Connection, PreparedStatement, ResultSet tự đóng | `JdbcBookDAO.java:70`, `TransactionManager.java:30` |
| **Functional Interface** | `TransactionManager.executeInTransaction(conn -> ...)` | `TransactionManager.java:45` |
| **LocalDate/LocalDateTime** | Java 8 Time API cho loan_date, due_date, created_at | `Loan.java:24`, `LoanPolicy.java:30` |
| **Var / Diamond Operator** | Java 10+ local variable type inference | `JdbcBookDAO.java:100` |

---

## 4. JDBC & Database

| Chủ đề | Chi tiết | File:line |
|--------|----------|-----------|
| **Connection Pool** | Không dùng pool (demo), `DatabaseConnection.getConnection()` tạo mới | `DatabaseConnection.java:25` |
| **PreparedStatement** | 100% parameterized query, chống SQL Injection | `JdbcBookDAO.java:80` |
| **Generated Keys** | `RETURN_GENERATED_KEYS` lấy book_id, copy_id, loan_id | `JdbcBookDAO.java:110`, `JdbcBookCopyDAO.java:70` |
| **Transaction** | `TransactionManager` tắt auto-commit, commit/rollback | `TransactionManager.java:20`, `BookServiceImpl.java:120` |
| **Row Locking** | `SELECT ... FOR UPDATE` khi mượn/trả sách | `JdbcLoanDAO.java:52`, `LoanServiceImpl.java:85` |
| **Partial Index** | `idx_loans_active_partial_unique` đảm bảo 1 copy chỉ 1 loan active | `schema.sql:85` |
| **CHECK Constraint** | `due_date = loan_date + 14`, status enum, year range | `schema.sql:45`, `schema.sql:60` |
| **Case-insensitive Unique** | `ux_members_email_lower` dùng `LOWER(email)` | `schema.sql:70` |
| **Date Math** | `ChronoUnit.DAYS.between(dueDate, today)` tính quá hạn | `Loan.java:147`, `LoanPolicy.java:40` |

---

## 5. Design Pattern

| Pattern | Áp dụng | File:line |
|---------|---------|-----------|
| **DAO** | 9 interface + 9 JdbcDAO tách data access | `BookDAO.java`, `JdbcBookDAO.java` |
| **Service Layer** | Business logic, transaction boundary | `BookServiceImpl.java` |
| **Factory** | `DatabaseConnectionFactory` implements `ConnectionFactory` | `DatabaseConnectionFactory.java:12` |
| **Template Method** | `BaseServlet` cung cấp `forward()`, `redirect()`, `handleUnexpected()` | `BaseServlet.java:30` |
| **Filter Chain** | `EncodingFilter` → `CsrfFilter` → `FlashFilter` | `web.xml:20` |
| **DTO / View Model** | `Page<T>`, `DashboardStats`, criteria classes | `Page.java`, `DashboardStats.java` |
| **Strategy** | `LoanPolicy` đóng gói quy tắc 14 ngày, quá hạn | `LoanPolicy.java` |
| **Builder (implicit)** | Criteria setter chaining: `criteria.setKeyword(k).setPage(p)` | `BookSearchCriteria.java:20` |

---

## 6. Business Logic Highlights

| Tính năng | Xử lý ở đâu | File:line |
|-----------|-------------|-----------|
| **ISBN unique + format** | DB CHECK + Service validation | `schema.sql:30`, `BookServiceImpl.java:200` |
| **14-day loan period** | `LoanPolicy.calculateDueDate()`, DB CHECK | `LoanPolicy.java:30`, `schema.sql:55` |
| **Copy status sync** | Mượn: AVAILABLE→BORROWED; Trả: BORROWED→AVAILABLE | `LoanServiceImpl.java:90`, `LoanServiceImpl.java:130` |
| **Active loan count** | Subquery trong SELECT, dùng cho member list | `JdbcMemberDAO.java:32`, `Member.java:82` |
| **Overdue derived** | Không lưu DB, tính runtime `due_date < today` | `Loan.java:138`, `LoanServiceImpl.java:180` |
| **Delete book blocked** | `LoanDAO.existsByBookId()` check trước khi xóa | `BookServiceImpl.java:250` |
| **Member deactivate blocked** | `activeLoanCount > 0` check với `FOR UPDATE` | `MemberServiceImpl.java:119` |

---

## 7. Bảo mật (Security)

| Biện pháp | Triển khai | File:line |
|-----------|------------|-----------|
| **CSRF** | UUID token trong session, check trên POST/PUT/DELETE | `CsrfFilter.java:35`, `BaseServlet.java:80` |
| **SQL Injection** | 100% PreparedStatement, không concat string | `JdbcBookDAO.java:80` |
| **XSS** | JSTL `<c:out>` escape HTML, validate ở Service | `list.jsp:45`, `BookServiceImpl.java:180` |
| **Encoding** | `EncodingFilter` set UTF-8 request/response | `EncodingFilter.java:25` |
| **Session** | `HttpOnly`, timeout 30 phút, `Secure` khi HTTPS | `web.xml:40` |
| **Error Mapping** | 400/403/404/409/500 → JSP riêng | `web.xml:50`, `BaseServlet.java:90` |
| **DB Credentials** | Env var `DB_PASSWORD` hoặc file `DB_CONFIG` | `DatabaseConnection.java:30` |

---

## 8. Kiểm thử & Build

| Khía cạnh | Chi tiết |
|-----------|----------|
| **Build** | `mvn clean package` → WAR ~4.9MB |
| **Test Structure** | DAO integration (PostgreSQL test DB), Model, Policy, Service integration |
| **Test DB** | `library_test` database, `TestDatabase` helper tạo schema per test run |
| **Surefire** | JUnit 5, parallel execution config |

---

## 9. Maven & Deployment

| File | Vai trò |
|------|---------|
| `pom.xml` | Dependencies: Servlet 6.0, JSP 3.1, JSTL 3.0.1, PostgreSQL 42.7.14. Plugins: compiler, war. |
| `mvnw/mvnw.cmd` | Maven Wrapper, không cần cài Maven global. |
| `web.xml` | Servlet mapping, welcome file, error-page, session-config, filter chain. |
| `context.xml` | ResourceRef (nếu dùng JNDI), hiện tại dùng env var. |
| `target/*.war` | Deploy vào Tomcat 10.1 `webapps/`. |

---

## 10. Ngân hàng 62 câu hỏi bảo vệ (Question Bank)

### 10.1 Kiến trúc & Tổng quan (10 câu)
1. Mô tả luồng request từ browser đến database.
2. Tại sao tách Service khỏi Servlet?
3. 3-tier vs 4-tier trong dự án này khác nhau như thế nào?
4. DAO interface có gì lợi ích so với viết thẳng JDBC trong Servlet?
5. `TransactionManager` quản lý transaction như thế nào?
6. Khi nào dùng `SELECT ... FOR UPDATE`?
6. Cơ chế CSRF token hoạt động ra sao?
7. Mapping error code 400/403/404/409/500 đến JSP nào?
8. Tại sao không dùng ORM (Hibernate/JPA)?
9. Maven Wrapper giải quyết vấn đề gì?

### 10.2 OOP & Java Core (12 câu)
10. Encapsulation thể hiện ở đâu trong model `Book`?
11. Abstraction: `BookDAO` vs `JdbcBookDAO` mối quan hệ gì?
12. Inheritance: `PageCriteria` abstract class có method nào abstract?
13. Polymorphism: Service dùng `BookDAO` interface, runtime là class nào?
14. `Optional<T>` dùng cho gì? Tránh lỗi gì?
14. Enum `CopyStatus` so với `String` có ưu điểm gì?
15. Exception hierarchy: `ValidationException` extend class nào?
16. Try-with-resources đảm bảo gì cho JDBC resources?
17. `LocalDate` vs `Date` (java.util) khác nhau ra sao?
18. Functional interface `TransactionCallback` dùng lambda như thế nào?
19. Generics `Page<T>` tái sử dụng như thế nào cho Book/Member/Loan?
20. Diamond operator `<>` dùng ở đâu?

### 10.3 JDBC & Database (12 câu)
21. PreparedStatement chống SQL Injection như thế nào?
22. `RETURN_GENERATED_KEYS` lấy ID sau INSERT?
23. Transaction boundary nằm ở layer nào? Tại sao?
24. `FOR UPDATE` lock mode nào? Phòng tránh race condition gì?
25. Partial unique index `idx_loans_active_partial_unique` đảm bảo gì?
26. CHECK constraint `due_date = loan_date + 14` enforce ở đâu?
27. Unique email case-insensitive dùng kỹ thuật nào?
28. Tính quá hạn (overdue) không lưu DB mà tính runtime như thế nào?
29. `ChronoUnit.DAYS.between` vs `Duration` khác gì?
30. Connection leak phòng tránh bằng cách nào?
31. Tại sao không dùng connection pool (HikariCP)?
32. `TestDatabase` helper setup/teardown test DB như thế nào?

### 10.4 Business Logic (10 câu)
33. Quy trình mượn sách step-by-step.
34. Quy trình trả sách step-by-step.
35. Khi nào rollback transaction trong mượn/trả?
36. Xóa sách bị chặn khi nào? Check như thế nào?
37. Member chuyển INACTIVE bị chặn khi nào? Race condition giải quyết ra sao?
38. `activeLoanCount` tính như thế nào? Dùng subquery hay join?
39. Overdue derived field: ưu/nhược điểm so với stored column?
40. ISBN validation: DB CHECK + Service validate, tại sao cần cả 2?
41. `LoanPolicy` tách riêng khỏi Service có lợi ích gì?
42. Seed data `CURRENT_DATE` đảm bảo gì cho demo?

### 10.5 Design Pattern & Code Quality (8 câu)
43. DAO pattern tách biệt gì? Lợi ích test?
44. Service Layer pattern đặt business logic ở đâu?
45. Factory `DatabaseConnectionFactory` implement interface nào?
46. Template Method trong `BaseServlet` cung cấp method gì?
47. Filter Chain thứ tự: Encoding → CSRF → Flash, tại sao?
48. `Page<T>` là pattern nào? (DTO/View Model)
49. `LoanPolicy` là Strategy pattern không? Tại sao?
50. Criteria builder pattern (setter chaining) dùng ở đâu?

### 10.6 Security & Deployment (10 câu)
51. CSRF token sinh ra từ đâu? Lưu ở đâu? Check như thế nào?
52. XSS phòng tránh bằng JSTL tag nào? `<c:out>` escape gì?
53. SQL Injection: tại sao không bao giờ concat string vào SQL?
54. Session cookie: `HttpOnly`, `Secure`, `SameSite` config ở đâu?
55. Error page mapping 403/404/409/500 trong `web.xml`?
56. DB password đọc từ env var/file, không hardcode ở đâu?
57. Tomcat 10.1 dùng Jakarta EE 9+ namespace `jakarta.*`, khác Tomcat 9 như thế nào?
58. WAR deploy: copy vào `webapps/`, Tomcat auto-expand?
59. Maven Wrapper `mvnw` giúp CI/CD như thế nào?
60. Build profile dev vs prod khác nhau điểm nào?

### 10.7 Testing & Quality (5 câu)
61. Test integration dùng database nào? Cách isolate test data?
62. Code coverage target bao nhiêu? Tool đo lường gì?

---

## 11. Bảng tra mã nguồn nhanh (Source Map)

| Tìm... | File chính | Line bắt đầu |
|--------|------------|--------------|
| Servlet list sách | `BookListServlet.java` | 36 |
| Servlet mượn sách | `LoanBorrowServlet.java` | 40 |
| Service sách | `BookServiceImpl.java` | 100 |
| Service mượn/trả | `LoanServiceImpl.java` | 80 |
| DAO sách (interface) | `BookDAO.java` | 22 |
| DAO sách (JDBC) | `JdbcBookDAO.java` | 58 |
| DAO mượn (JDBC) | `JdbcLoanDAO.java` | 50 |
| TransactionManager | `TransactionManager.java` | 20 |
| LoanPolicy | `LoanPolicy.java` | 25 |
| Model Book | `Book.java` | 18 |
| Model Loan | `Loan.java` | 21 |
| Model Member | `Member.java` | 15 |
| Enum CopyStatus | `CopyStatus.java` | 9 |
| Enum LoanStatus | `LoanStatus.java` | 8 |
| Criteria Book | `BookSearchCriteria.java` | 8 |
| Criteria Loan | `LoanSearchCriteria.java` | 13 |
| Filter CSRF | `CsrfFilter.java` | 35 |
| Filter Encoding | `EncodingFilter.java` | 25 |
| Exception Validation | `ValidationException.java` | 10 |
| Exception BusinessRule | `BusinessRuleException.java` | 10 |
| Exception DataAccess | `DataAccessException.java` | 10 |
| Page generic | `Page.java` | 14 |
| DashboardStats | `DashboardStats.java` | 7 |
| Schema SQL | `schema.sql` | 1 |
| Seed SQL | `seed.sql` | 1 |
| web.xml | `web.xml` | 1 |
| pom.xml | `pom.xml` | 1 |

---

## 12. Checklist nhanh trước khi vào phòng bảo vệ

- [ ] Build `mvn clean package` thành công, WAR sinh ra.
- [ ] Chạy được trên Tomcat 10.1 + PostgreSQL 16 local.
- [ ] Biết trỏ file:line cho 4 trụ cột OOP.
- [ ] Giải thích được luồng mượn/trả + transaction + locking.
- [ ] Nêu được 3 pattern: DAO, Service Layer, Filter Chain.
- [ ] Biết CSRF, XSS, SQL Injection phòng ở đâu.
- [ ] Biết error mapping 400/403/404/409/500.
- [ ] Biết schema: partial index, CHECK constraint, FK.
- [ ] Biết `LoanPolicy` tách biệt quy tắc 14 ngày.
- [ ] Có demo scenario: thêm sách → thêm bản sao → thêm thành viên → mượn → trả → quá hạn.

---

*Tài liệu này được generate từ codebase thực tế. Mọi file:line đều có thể verify bằng `git grep` hoặc mở trực tiếp trong IDE.*