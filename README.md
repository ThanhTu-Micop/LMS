# Library Management System

Ứng dụng web quản lý thư viện dành cho thủ thư, xây dựng bằng **Java 17**, **Jakarta Servlet 6.0**, **JSP/JSTL**, **PostgreSQL 16** và **JDBC thuần**. Hệ thống số hoá các nghiệp vụ quản lý sách, bản sao, thành viên, mượn/trả, lịch sử mượn và báo cáo sách quá hạn trên một giao diện web thống nhất.

## 1. Tổng quan

### 1.1 Bài toán

Một thư viện cần quản lý tập trung:

- Danh mục sách, ISBN, nhà xuất bản, thể loại và tác giả.
- Các bản sao vật lý của từng sách và trạng thái của từng bản sao.
- Thành viên, mã thành viên, email và trạng thái hoạt động.
- Phiếu mượn, hạn trả, ngày trả và tình trạng quá hạn.
- Tra cứu, lọc, phân trang và báo cáo phục vụ công việc hằng ngày.

Ứng dụng giải quyết các nghiệp vụ đó với **12 chức năng bắt buộc**, kèm một màn hình dashboard tổng hợp.

### 1.2 Điểm chính

- **12/12 chức năng** quản lý sách, thành viên và mượn/trả đã hoàn thiện end-to-end.
- **Kiến trúc 3 tầng** rõ ràng: JSP → Servlet → Service → DAO → PostgreSQL.
- **JDBC thuần, không ORM**: 9 DAO interface và 9 JDBC DAO tự viết SQL, dùng `PreparedStatement`, `ResultSet` và `Optional<T>`.
- **Giao dịch nhất quán**: mượn/trả khóa bản ghi bằng `SELECT ... FOR UPDATE`; thêm/sửa/xóa sách và thành viên chạy trong một transaction.
- **Ràng buộc ở cả database và service**: ISBN, mã bản sao, mã thành viên, email, trạng thái, hạn trả 14 ngày.
- **Bảo mật cơ bản**: CSRF token, `PreparedStatement` cho truy vấn, UTF-8, session `HttpOnly`.
- **Giao diện responsive** bằng JSP/JSTL, CSS thuần và JavaScript thuần.
- **79/79 test pass** trên PostgreSQL 16.15.

### 1.3 Phạm vi

Phiên bản hiện tại tập trung vào nghiệp vụ thư viện cho thủ thư. Ứng dụng chưa gồm đăng nhập, phân quyền người dùng, mượn trực tuyến hoặc thanh toán. Dữ liệu tác giả, thể loại và nhà xuất bản được nạp từ seed và sử dụng trong form sách.

## 2. Công nghệ sử dụng

| Thành phần | Công nghệ / phiên bản | Vai trò |
|---|---|---|
| Ngôn ngữ | Java 17 | Toàn bộ mã nguồn production và test |
| Web API | Jakarta Servlet 6.0 | Controller, filter, session |
| View | JSP 3.1, JSTL 3.0.1, EL | Render giao diện phía server |
| Database | PostgreSQL 16.15 | Lưu trữ, ràng buộc, index, transaction |
| Truy cập dữ liệu | JDBC, PostgreSQL JDBC Driver 42.7.14 | SQL thuần, `PreparedStatement`, `ResultSet` |
| Build | Maven 3.9+, Maven Wrapper | Biên dịch, test, đóng gói WAR |
| Runtime | Tomcat 10.1 | Servlet container |
| Test | JUnit 5.14.4, Surefire 3.5.4 | Unit test và integration test |
| Giao diện | HTML5, CSS3, JavaScript thuần | Layout, responsive, tương tác form |

## 3. Kiến trúc hệ thống

### 3.1 Mô hình 3 tầng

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

- **Presentation**: JSP, JSTL, EL, CSS và JavaScript. Không chứa logic nghiệp vụ.
- **Business**: Servlet nhận request, Service kiểm tra dữ liệu, điều phối transaction và gọi DAO.
- **Data**: DAO interface che giấu JDBC; JDBC DAO viết SQL, ánh xạ `ResultSet` và ném `DataAccessException`.

### 3.2 Luồng xử lý một request

1. Filter xử lý encoding, CSRF và flash message.
2. Servlet đọc tham số, gọi Service.
3. Service mở connection, kiểm tra nghiệp vụ, gọi một hoặc nhiều DAO.
4. DAO thực thi SQL trên PostgreSQL và trả model/`Page<T>`.
5. Service commit hoặc rollback transaction.
6. Servlet forward sang JSP hoặc redirect sau POST.

### 3.3 Trách nhiệm các package

| Package | Thành phần | Trách nhiệm |
|---|---|---|
| `com.library.config` | `DatabaseConnection`, `AppConfig`, `ConnectionFactory`, `AppStartupListener` | Cấu hình kết nối, hằng số dùng chung, khởi động ứng dụng |
| `com.library.controller` | 13 Servlet, `BaseServlet`, `RequestParams` | Nhận request, validation đầu vào, forward/redirect, mã lỗi HTTP |
| `com.library.service` | 4 interface + 4 implementation, `LoanPolicy` | Nghiệp vụ, transaction, tính quá hạn, đồng bộ trạng thái |
| `com.library.dao` | 9 interface | Contract truy cập dữ liệu |
| `com.library.dao.jdbc` | 9 JDBC DAO | SQL, `PreparedStatement`, `ResultSet`, khóa `FOR UPDATE` |
| `com.library.model` | 9 model, 4 criteria, 3 enum | Dữ liệu miền, bộ lọc, trạng thái type-safe |
| `com.library.filter` | `EncodingFilter`, `CsrfFilter`, `FlashFilter` | UTF-8, CSRF, flash message |
| `com.library.exception` | `ValidationException`, `NotFoundException`, `BusinessRuleException`, `DataAccessException` | Phân loại lỗi nghiệp vụ và lỗi dữ liệu |
| `com.library.util` | `TransactionManager`, `SqlStateMapper`, `Flash` | Hỗ trợ transaction, ánh xạ SQLState, flash message |

## 4. Chức năng

### 4.1 Mười hai chức năng bắt buộc

| # | Nhóm | Chức năng | Đường dẫn | Mô tả |
|---:|---|---|---|---|
| 1 | Sách | Thêm sách | `GET/POST /books/new` | Nhập ISBN, tiêu đề, nhà xuất bản, thể loại, năm, tác giả và số bản sao ban đầu |
| 2 | Sách | Cập nhật sách | `GET/POST /books/edit` | Sửa thông tin sách và thay danh sách tác giả |
| 3 | Sách | Xóa sách | `GET/POST /books/delete` | Xóa sách khi chưa có lịch sử mượn; xóa kèm liên kết tác giả và bản sao |
| 4 | Sách | Tìm kiếm sách | `GET /books` | Lọc theo từ khóa, nhà xuất bản, thể loại, tác giả, tình trạng còn bản sao |
| 5 | Sách | Xem chi tiết sách | `GET /books/view` | Hiển thị thông tin sách, tác giả và danh sách bản sao |
| 6 | Thành viên | Thêm thành viên | `GET/POST /members/new` | Nhập mã, họ tên, email, trạng thái |
| 7 | Thành viên | Cập nhật thành viên | `GET/POST /members/edit` | Sửa thông tin và trạng thái thành viên |
| 8 | Thành viên | Tìm kiếm thành viên | `GET /members` | Lọc theo từ khóa và trạng thái, hiển thị số phiếu đang mượn |
| 9 | Mượn/trả | Mượn sách | `GET/POST /loans/borrow` | Chọn thành viên, bản sao, ngày mượn; tính hạn trả 14 ngày |
| 10 | Mượn/trả | Trả sách | `GET/POST /loans/return` | Chọn phiếu đang hoạt động, nhập ngày trả, cập nhật trạng thái bản sao |
| 11 | Mượn/trả | Lịch sử mượn | `GET /loans/history` | Tra cứu phiếu mượn theo thành viên, bản sao, sách, trạng thái, khoảng ngày |
| 12 | Mượn/trả | Sách quá hạn | `GET /loans/overdue` | Danh sách phiếu chưa trả và đã quá hạn, kèm số ngày quá hạn |

Ngoài 12 chức năng, `GET /dashboard` hiển thị số liệu tổng hợp: tổng sách, thành viên, bản sao, phiếu đang mượn, phiếu quá hạn và bản sao còn sẵn.

### 4.2 Quản lý sách

- Form sách gồm `isbn`, `title`, `publisherId`, `categoryId`, `publicationYear`, `authorIds` và `initialCopyCount` (chỉ khi thêm mới).
- Sách có quan hệ nhiều-nhiều với tác giả qua bảng `book_authors`.
- Khi thêm sách, hệ thống tạo các bản sao ban đầu với mã `B<bookId>-C<index>` và trạng thái `AVAILABLE`.
- Tìm kiếm sách hỗ trợ:
  - Từ khóa trên tiêu đề hoặc ISBN.
  - Lọc theo nhà xuất bản, thể loại.
  - Lọc theo tên tác giả.
  - Chỉ hiển thị sách còn ít nhất một bản sao `AVAILABLE`.
- Tìm kiếm không phân biệt hoa/thường bằng `LOWER(cột) LIKE LOWER(?)`; ký tự `%`, `_`, `\` trong từ khóa được escape. Tìm kiếm **phân biệt dấu** tiếng Việt.
- Xóa sách bị chặn nếu sách đã có bất kỳ lịch sử mượn nào, kể cả phiếu đã trả.

### 4.3 Quản lý thành viên

- Form thành viên gồm `memberCode`, `fullName`, `email`, `status`.
- Mã thành viên là duy nhất; email là duy nhất theo kiểu không phân biệt hoa/thường và được chuẩn hóa về `NULL` nếu để trống.
- Danh sách thành viên hiển thị số phiếu đang mượn (`activeLoanCount`).
- Không thể chuyển thành viên sang `INACTIVE` khi còn phiếu mượn đang hoạt động.

### 4.4 Mượn và trả sách

**Mượn sách**

1. Khóa bản sao bằng `SELECT ... FOR UPDATE`.
2. Kiểm tra bản sao tồn tại và đang `AVAILABLE`.
3. Kiểm tra bản sao chưa có phiếu mượn đang hoạt động.
4. Kiểm tra thành viên tồn tại và đang `ACTIVE`.
5. Tạo phiếu `ACTIVE`, hạn trả = ngày mượn + 14 ngày.
6. Chuyển bản sao sang `BORROWED`.
7. Commit; nếu bất kỳ bước nào lỗi thì rollback.

**Trả sách**

1. Khóa phiếu mượn và bản sao.
2. Kiểm tra phiếu đang `ACTIVE`, chưa có ngày trả.
3. Kiểm tra ngày trả không ở tương lai và không trước ngày mượn.
4. Cập nhật phiếu sang `RETURNED`, ghi `return_date`.
5. Chuyển bản sao về `AVAILABLE`.
6. Commit hoặc rollback.

**Quá hạn**

- Quá hạn là trạng thái dẫn xuất: phiếu chưa trả và `due_date < today`.
- Hệ thống không lưu trạng thái `OVERDUE` trong database.
- Số ngày quá hạn được tính bằng `ChronoUnit.DAYS.between(dueDate, today)`.

### 4.5 Tra cứu và báo cáo

- **Lịch sử mượn**: lọc theo thành viên, bản sao, sách, trạng thái, khoảng ngày; phân trang.
- **Sách quá hạn**: chỉ lấy phiếu chưa trả và đã quá hạn; hiển thị số ngày quá hạn.
- **Dashboard**: tổng hợp số liệu toàn hệ thống, dùng cùng predicate với màn hình quá hạn.

## 5. Quy tắc nghiệp vụ

| Quy tắc | Cách thực thi |
|---|---|
| ISBN dài 13–20 ký tự, duy nhất | `CHECK` + `UNIQUE` trong `books`; Service kiểm tra trước khi ghi |
| Năm xuất bản từ 1000 đến 2100 | `CHECK` trong `books`; Service validation |
| Thời hạn mượn đúng 14 ngày | `CHECK (due_date = loan_date + 14)`; `LoanPolicy` tính hạn trả |
| Mỗi bản sao chỉ có tối đa một phiếu đang hoạt động | Partial unique index `idx_loans_active_partial_unique` |
| Trạng thái bản sao | `AVAILABLE`, `BORROWED`, `MAINTENANCE`; đồng bộ khi mượn/trả |
| Trạng thái phiếu mượn | `ACTIVE`, `RETURNED`; nhất quán với `return_date` |
| Trạng thái thành viên | `ACTIVE`, `INACTIVE`; không cho mượn nếu `INACTIVE` |
| Không xóa sách đã có lịch sử mượn | Service kiểm tra `LoanDAO.existsByBookId` |
| Không vô hiệu hóa thành viên còn phiếu mượn | Service kiểm tra `activeLoanCount` |
| Ngày mượn/trả không ở tương lai | Service validation |
| Ngày trả không trước ngày mượn | `CHECK` + Service validation |
| Giao dịch nhất quán | `TransactionManager` + `commit`/`rollback` + `FOR UPDATE` |

## 6. Cơ sở dữ liệu

### 6.1 Các bảng

| Bảng | Khóa chính | Nội dung chính |
|---|---|---|
| `publishers` | `publisher_id` | Nhà xuất bản |
| `categories` | `category_id` | Thể loại |
| `authors` | `author_id` | Tác giả |
| `books` | `book_id` | ISBN, tiêu đề, nhà xuất bản, thể loại, năm xuất bản |
| `book_copies` | `copy_id` | Bản sao vật lý, mã bản sao, trạng thái |
| `members` | `member_id` | Mã thành viên, họ tên, email, trạng thái |
| `loans` | `loan_id` | Phiếu mượn, ngày mượn, hạn trả, ngày trả, trạng thái |
| `book_authors` | `(book_id, author_id)` | Liên kết nhiều-nhiều sách–tác giả |

### 6.2 Ràng buộc và index

- 7 khóa ngoại; `ON DELETE RESTRICT` cho nhà xuất bản, thể loại, bản sao, thành viên, tác giả; `ON DELETE CASCADE` từ sách sang `book_authors`.
- 3 `UNIQUE` inline: ISBN, mã bản sao, mã thành viên.
- 11 index đặt tên, gồm:
  - `idx_books_title_lower`, `idx_members_full_name_lower` cho tìm kiếm không phân biệt hoa/thường.
  - `idx_books_publisher_id`, `idx_books_category_id`, `idx_book_copies_book_id_status`.
  - `ux_members_email_lower` (unique, bỏ qua `NULL`).
  - `ux_categories_name_lower` (unique theo tên không phân biệt hoa/thường).
  - `idx_loans_copy_id`, `idx_loans_member_id_loan_date`.
  - `idx_loans_active_partial_unique`, `idx_loans_active_due_partial` cho phiếu đang hoạt động và quá hạn.

### 6.3 Mô hình miền

![Mô hình miền và criteria](docs/diagrams/figure-2a-domain-model.png)

Sơ đồ đầy đủ: [`docs/diagrams/figure-2a-domain-model.svg`](docs/diagrams/figure-2a-domain-model.svg) (SVG có thể click vào từng lớp để mở source).

### 6.4 Dữ liệu mẫu

`seed.sql` nạp:

- 3 nhà xuất bản, 4 thể loại, 4 tác giả.
- 4 sách, 8 bản sao.
- 3 thành viên.
- 3 phiếu mượn: một phiếu quá hạn, một phiếu đang hoạt động, một phiếu đã trả.

Ngày mượn trong seed được tính tương đối theo `CURRENT_DATE`, nên dữ liệu demo luôn có đủ các trạng thái cần trình bày.

## 7. Thiết kế lớp

### 7.1 Model, criteria và enum

- **Model**: `Book`, `BookCopy`, `Loan`, `Member`, `Author`, `Category`, `Publisher`, `Page<T>`, `DashboardStats`.
- **Criteria**: `PageCriteria` (abstract), `BookSearchCriteria`, `MemberSearchCriteria`, `LoanSearchCriteria`.
- **Enum**: `CopyStatus`, `LoanStatus`, `MemberStatus`.

`Page<T>` giữ `content`, `totalElements`, `totalPages`, `page`, `size` và các getter `isFirst`, `isLast`. Nội dung được sao chép phòng thủ và không thể sửa từ bên ngoài.

### 7.2 Tầng DAO

- **9 interface**: `BookDAO`, `MemberDAO`, `LoanDAO`, `BookCopyDAO`, `BookAuthorDAO`, `DashboardDAO`, `AuthorDAO`, `CategoryDAO`, `PublisherDAO`.
- **50 method** contract, được implement đầy đủ bởi 9 JDBC DAO.
- Mỗi JDBC DAO tự chứa SQL, `PreparedStatement`, `ResultSet`, xử lý generated key và phân trang; không có lớp helper JDBC dùng chung.
- DAO không commit, rollback hoặc đóng connection của caller; transaction thuộc về Service.
- Các thao tác khóa dùng `SELECT ... FOR UPDATE` cho mượn/trả.

![Tầng DAO và các JDBC implementation](docs/diagrams/figure-2b-dao-layer.png)

Sơ đồ đầy đủ: [`docs/diagrams/figure-2b-dao-layer.svg`](docs/diagrams/figure-2b-dao-layer.svg).

### 7.3 Tầng Service

| Service | Nghiệp vụ chính |
|---|---|
| `BookService` | Tìm kiếm, xem chi tiết, thêm/sửa/xóa sách, quản lý tác giả và bản sao |
| `MemberService` | Tìm kiếm, xem chi tiết, thêm/sửa thành viên, danh sách thành viên hoạt động |
| `LoanService` | Mượn, trả, lịch sử, quá hạn, danh sách bản sao/thành viên khả dụng |
| `DashboardService` | Thống kê tổng hợp |

`LoanPolicy` tập trung các quy tắc ngày mượn, hạn trả, quá hạn và tính nhất quán của phiếu. `TransactionManager` mở connection, tắt auto-commit, commit/rollback và đóng connection.

### 7.4 Tầng Controller và Filter

- 13 Servlet kế thừa `BaseServlet`, dùng chung các helper forward, redirect, validation 400, not-found 404, business-rule 409 và lỗi 500.
- `RequestParams` chuẩn hóa việc đọc chuỗi, số, enum và ngày từ request.
- `EncodingFilter` đặt UTF-8 cho request/response.
- `CsrfFilter` tạo token trong session và kiểm tra token trên `POST`, `PUT`, `PATCH`, `DELETE`.
- `FlashFilter` chuyển flash message từ session sang request đúng một lần.

## 8. Giao diện

- **17 JSP** dùng JSTL 3.0.1 (`jakarta.tags.*`) và EL, không dùng Java GUI.
- Layout dùng chung `common/head.jsp` và `common/foot.jsp`.
- Phân trang dùng tag `WEB-INF/tags/pagination.tag`, giữ nguyên các query parameter hiện tại trừ `page`.
- Các màn hình:
  - Dashboard.
  - Danh sách, chi tiết, thêm, sửa, xóa sách.
  - Danh sách, thêm, sửa thành viên.
  - Mượn sách, trả sách, lịch sử mượn, sách quá hạn.
  - Trang lỗi 403, 404, 409, 500.
- CSS thuần hỗ trợ layout responsive, bảng dữ liệu, form, nút, flash message và trạng thái lỗi.
- JavaScript thuần hỗ trợ:
  - Chặn submit lặp bằng cách disable nút sau khi gửi form.
  - Xác nhận trước thao tác xóa.
  - Cập nhật trước hạn trả khi thay đổi ngày mượn.

## 9. Bảo mật và xử lý lỗi

### 9.1 Bảo mật

- **CSRF**: token sinh bằng `UUID`, lưu trong session, gửi qua hidden field `_csrf` hoặc header `X-CSRF-Token`; request không hợp lệ trả `403`.
- **SQL injection**: mọi giá trị truyền vào SQL đều dùng `PreparedStatement`; không nối chuỗi giá trị người dùng vào câu SQL.
- **XSS**: JSP dùng JSTL `<c:out>` để escape HTML cho dữ liệu hiển thị; dữ liệu nhập được kiểm tra ở tầng Service trước khi ghi.
- **Encoding**: request/response UTF-8; session cookie `HttpOnly`, timeout 30 phút.
- **Bí mật**: mật khẩu database đọc từ biến môi trường hoặc file ngoài repository; không lưu trong mã nguồn.

### 9.2 Ánh xạ lỗi HTTP

| Tình huống | HTTP status | Trang |
|---|---:|---|
| Validation form thất bại | `400` | Form hiện tại + thông báo lỗi từng trường |
| Thiếu/sai CSRF token | `403` | `errors/403.jsp` |
| Không tìm thấy sách/thành viên/phiếu | `404` | `errors/404.jsp` |
| Vi phạm nghiệp vụ (xóa sách có lịch sử, thành viên còn phiếu, bản sao không sẵn sàng) | `409` | `errors/409.jsp` |
| Lỗi không mong đợi | `500` | `errors/500.jsp` |

## 10. Cấu trúc thư mục

```text
library-management-system/
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/
├── src/main/java/com/library/
│   ├── config/          # DatabaseConnection, AppConfig, ConnectionFactory
│   ├── controller/      # 13 Servlet, BaseServlet, RequestParams
│   ├── dao/             # 9 DAO interface
│   ├── dao/jdbc/        # 9 JDBC DAO
│   ├── exception/       # Validation, NotFound, BusinessRule, DataAccess
│   ├── filter/          # Encoding, CSRF, Flash
│   ├── model/           # 9 model
│   ├── model/criteria/  # 4 criteria
│   ├── model/enums/     # 3 enum
│   ├── service/         # 4 interface + 4 implementation
│   ├── service/policy/  # LoanPolicy
│   └── util/            # TransactionManager, SqlStateMapper, Flash
├── src/main/resources/db/
│   ├── schema.sql
│   └── seed.sql
├── src/main/webapp/
│   ├── WEB-INF/views/   # 17 JSP
│   ├── WEB-INF/tags/    # pagination.tag
│   ├── WEB-INF/web.xml
│   └── assets/          # css, js
├── src/test/java/com/library/
│   ├── dao/             # DAO/DB integration tests
│   ├── dao/support/     # TestDatabase, TestFixtures
│   ├── model/           # model/criteria tests
│   └── service/         # service integration tests
├── scripts/             # with-postgres, run-tests
└── docs/                # thiết kế, database, test, diagram
```

## 11. Cài đặt và chạy

### 11.1 Yêu cầu

- JDK 17.
- PostgreSQL 16 (hoặc tương thích).
- Tomcat 10.1 (Jakarta EE 9+).
- Maven 3.9+ hoặc dùng Maven Wrapper đi kèm.

### 11.2 Tạo database

```sql
CREATE ROLE library_app LOGIN PASSWORD '<password>';
CREATE DATABASE library_db OWNER library_app;
CREATE DATABASE library_test OWNER library_app;
```

Áp dụng schema và seed:

```powershell
$env:PGPASSWORD = '<password>'
$env:PGCLIENTENCODING = 'UTF8'

psql -h 127.0.0.1 -p 5432 -U library_app -d library_db -v ON_ERROR_STOP=1 -f src/main/resources/db/schema.sql
psql -h 127.0.0.1 -p 5432 -U library_app -d library_db -v ON_ERROR_STOP=1 -f src/main/resources/db/seed.sql
```

Làm tương tự với `library_test` nếu chạy test. `schema.sql` tạo lại toàn bộ bảng; `seed.sql` xóa và nạp lại dữ liệu mẫu, chỉ dùng cho database demo/test.

### 11.3 Biến môi trường

| Biến | Ý nghĩa | Mặc định |
|---|---|---|
| `DB_URL` | JDBC URL | `jdbc:postgresql://127.0.0.1:5432/library_db` |
| `DB_USER` | Tài khoản database | `library_app` |
| `DB_PASSWORD` | Mật khẩu database | — |
| `DB_CONFIG` | File chứa mật khẩu (dòng đầu tiên) | Tùy chọn |
| `TEST_DB_URL` | JDBC URL cho test; phải chứa `_test` | `jdbc:postgresql://127.0.0.1:5432/library_test` |

### 11.4 Build

```powershell
.\mvnw.cmd clean package
```

Kết quả: `target/library-management-system.war`.

### 11.5 Deploy Tomcat

1. Set biến môi trường `DB_URL`, `DB_USER`, `DB_PASSWORD` (hoặc `DB_CONFIG`) cho tiến trình Tomcat.
2. Copy `target/library-management-system.war` vào `%CATALINA_HOME%\webapps\`.
3. Khởi động Tomcat.
4. Mở `http://localhost:8080/library-management-system/`.

`web.xml` đặt `dashboard` làm welcome file và ánh xạ các trang lỗi 403/404/409/500.

### 11.6 Chạy test

Cách thuận tiện trên Windows:

```powershell
.\scripts\with-postgres.ps1 { .\mvnw.cmd clean test }
```

Hoặc nếu PostgreSQL đang chạy sẵn:

```powershell
.\mvnw.cmd clean test
```

Yêu cầu:

- Database `library_test` đã được áp dụng `schema.sql`.
- `DB_USER`, `DB_PASSWORD` được set.
- `TEST_DB_URL` (hoặc `DB_URL`) trỏ đến database có tên chứa `_test`; `TestDatabase` từ chối chạy nếu URL không chứa `_test`.

## 12. Kiểm thử

### 12.1 Kết quả hiện tại

- **79/79 test pass**, 0 failures, 0 errors, 0 skipped.
- **15 class test**.
- Biên dịch **74 file main** và **17 file test** với Java 17.
- WAR: **4,943,124 bytes**.

### 12.2 Phân bố test

| Nhóm | Số test | Nội dung |
|---|---:|---|
| DAO/DB Person 1 | 65 | CRUD, tìm kiếm, phân trang, khóa, ràng buộc, transaction |
| Model/criteria | 2 | `EntityIdentityTest`, `LoanSearchCriteriaTest` |
| Business policy | 4 | `LoanPolicy` |
| Service integration | 8 | Luồng service end-to-end trên `library_test` |

Các test DAO/DB tiêu biểu:

- `JdbcBookDAOTest`: 14 test cho CRUD, tìm kiếm, phân trang, ISBN, bản sao.
- `JdbcMemberDAOTest`: 6 test cho mã, email, trạng thái, tìm kiếm.
- `JdbcLoanDAOTest`: 4 test cho mượn/trả, khóa, tìm kiếm.
- `LoanBusinessLogicTest`: 17 test cho quy tắc 14 ngày, quá hạn, trạng thái.
- `CrossTableSynchronizationTest`: 5 test đồng bộ bảng.
- `DataConsistencyTest`: 5 test ràng buộc schema.
- `TransactionIsolationTest`: 2 test cô lập transaction.

### 12.3 Chạy test

```powershell
.\mvnw.cmd clean test
```

Test tích hợp dùng `library_test`, không chạm `library_db`.

## 13. Phân công

| Thành phần | Person 1 | Person 2 |
|---|---|---|
| PostgreSQL schema, constraints, indexes, seed | ✅ | — |
| Model, criteria, enum | ✅ | — |
| DAO interface + JDBC DAO | ✅ | — |
| DAO/DB tests | ✅ | — |
| JSP, CSS, JavaScript | ✅ | — |
| Tài liệu thiết kế, database, test | ✅ | — |
| Service, business logic | — | ✅ |
| Controller/Servlet, filter | — | ✅ |
| `pom.xml`, Maven Wrapper, WAR | — | ✅ |
| Transaction, CSRF, error mapping | — | ✅ |
| Tomcat deployment, HTTP integration | — | ✅ |

## 14. Tài liệu

- [`docs/class-design.md`](docs/class-design.md) — thiết kế lớp, quan hệ, OOP, kiến trúc package.
- [`docs/database-design.md`](docs/database-design.md) — ERD, bảng, ràng buộc, index, seed.
- [`docs/implementation-plan.md`](docs/implementation-plan.md) — hợp đồng DAO, transaction, UI/UX, Definition of Done.
- [`docs/java-concepts-mapping.md`](docs/java-concepts-mapping.md) — ánh xạ khái niệm Java với mã nguồn.
- [`docs/runtime-toolchain-audit.md`](docs/runtime-toolchain-audit.md) — môi trường và bằng chứng kiểm chứng.
- [`docs/test-suite-report.md`](docs/test-suite-report.md) — báo cáo bộ test.
- [`docs/person1-implementation-plan.md`](docs/person1-implementation-plan.md) — kế hoạch Person 1.
- [`docs/person2-controller-todo.md`](docs/person2-controller-todo.md) — checklist Controller/Service của Person 2.
- [`docs/person1-simplification-plan.md`](docs/person1-simplification-plan.md) — kế hoạch tối giản Person 1.

### Tài liệu tham khảo

- `docs/reference/JavaOOP - Report Content Guideline (2).docx` — guideline nội dung báo cáo của môn học. Thư mục `docs/reference/` chỉ dùng cục bộ và không đưa vào Git.
