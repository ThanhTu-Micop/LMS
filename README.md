# Library-Management-System

Library Management System — đồ án phân chia làm 2 người:

- **Person 1:** PostgreSQL database, SQL, DAO/JDBC, DAO tests, JSP/UI, CSS/JS, docs.
- **Person 2:** Service, business logic, Controller/Servlet, build (`pom.xml`), WAR, deployment, HTTP integration.

> Trạng thái hiện tại (cập nhật 2026-11-14): **Hoàn thiện cho phạm vi MVP đã thống nhất.** Person 1 hoàn thành database/DAO/UI; Person 2 hoàn thành Service/Controller, transaction, filter, Maven WAR và tích hợp HTTP. `mvn clean package` chạy **89/89 test pass** trên PostgreSQL 16.15 và tạo `target/library-management-system.war`; WAR đã deploy thành công trên Tomcat 10.1.61; các luồng dashboard, sách, thành viên, mượn/trả, lịch sử, quá hạn, CSRF 403 và lỗi 400/404/409/500 đã được kiểm chứng thực tế. Code Person 2 đã được rút gọn theo mức Java năm 3: transaction JDBC viết tay bằng `Connection` + `try/catch/finally`, không còn functional interface/lambda ngoài 15 `RowMapper` ở tầng DAO. Chi tiết trong `docs/person2-controller-todo.md` và `docs/java-concepts-mapping.md`.

## 1. Cấu trúc dự án

```
src/main/java/com/library/{model,dao,dao.jdbc,config,controller,service,filter,util,exception}
src/main/java/com/library/model/{criteria,enums}
src/main/resources/db/{schema.sql,seed.sql}
src/main/webapp/WEB-INF/views/{books,members,loans,common,errors}
src/main/webapp/WEB-INF/tags/pagination.tag
src/main/webapp/assets/{css,js}
src/test/java/com/library/{dao,dao/support,model,service}
scripts/{run-tests.ps1,run-tests.sh,with-postgres.ps1}
docs/{class-design,database-design,implementation-plan,java-concepts-mapping,runtime-toolchain-audit,person1-implementation-plan,person2-controller-todo,test-suite-report}.md
docs/diagrams/{figure-2a-domain-model,figure-2b-dao-layer}.{mmd,png,svg}
```

## 2. Cơ sở dữ liệu (Person 1)

PostgreSQL 16.15, chạy trên `127.0.0.1:5432`, vai trò ứng dụng `library_app`.

### 2.1 Áp dụng schema và seed

```powershell
$env:PGPASSWORD = Get-Content '<secrets-path>\library_app.password' -Raw
$env:PGCLIENTENCODING = 'UTF8'

# library_db (dữ liệu mẫu đầy đủ)
psql -h 127.0.0.1 -p 5432 -U library_app -d library_db -v ON_ERROR_STOP=1 -f src/main/resources/db/schema.sql
psql -h 127.0.0.1 -p 5432 -U library_app -d library_db -v ON_ERROR_STOP=1 -f src/main/resources/db/seed.sql

# library_test (dùng cho kiểm thử DAO, có thể reset an toàn)
psql -h 127.0.0.1 -p 5432 -U library_app -d library_test -v ON_ERROR_STOP=1 -f src/main/resources/db/schema.sql
psql -h 127.0.0.1 -p 5432 -U library_app -d library_test -v ON_ERROR_STOP=1 -f src/main/resources/db/seed.sql
```

Mật khẩu thực không được lưu trong kho lưu chính, chỉ ở bên ngoài workspace (`<external-secrets>\library_app.password`).

`schema.sql` tự chạy `CREATE EXTENSION IF NOT EXISTS unaccent;`. Extension này đi kèm PostgreSQL (`postgresql-contrib`) và đã được kiểm tra là cài được bằng vai trò `library_app`. Nếu áp dụng lên database đã tồn tại mà không chạy lại toàn bộ schema, hãy chạy riêng:

```sql
CREATE EXTENSION IF NOT EXISTS unaccent;
```

### 2.2 Biến môi trường mà DAO đọc

| Biến | Ý nghĩa | Mặc định |
|---|---|---|
| `DB_URL` | JDBC URL | `jdbc:postgresql://127.0.0.1:5432/library_db` |
| `DB_USER` | Tên tài khoản database | `library_app` |
| `DB_PASSWORD` | Mật khẩu (bắt buộc) | — |
| `DB_CONFIG` | Đường dẫn file chứa mật khẩu (dòng đầu tiên) | tùy chọn |

`DatabaseConnection` đọc từ biến môi trường và (tuỳ chọn) file mật khẩu bên ngoài; không giữ hằng mật khẩu trong mã nguồn.

Riêng test DAO dùng `TestDatabase`, đọc `TEST_DB_URL` trước rồi mới đến `DB_URL`; URL phải chứa `_test` để tránh xoá nhầm database phát triển.

### 2.3 Các ràng buộc quan trọng (database enforcement)

- `books.isbn`: unique, 13–20 ký tự sau khi cắt khoảng trắng (`CHECK char_length(btrim(isbn)) BETWEEN 13 AND 20`).
- `loans.due_date = loan_date + 14` (khoảng thời gian mượn cố định 14 ngày).
- Một bản sao chỉ có tối đa một phiếu mượn đang hoạt động (`idx_loans_active_partial_unique`).
- Trạng thái `loans.status` (`ACTIVE`/`RETURNED`) nhất quán với `return_date`.
- 7 khóa ngoại: `ON DELETE RESTRICT` cho người xuất bản, thể loại, bản sao, thành viên, tác giả; `ON DELETE CASCADE` từ sách sang liên kết tác giả.
- Tìm kiếm sách/thành viên không phân biệt dấu tiếng Việt: `unaccent(title) ILIKE unaccent(?)`, nên `Chí Phèo`, `Chi Pheo`, `CHÍ PHÈO` đều khớp.
- Không có dòng mồ côi sau các bài kiểm tra ràng buộc (xem mục kiểm tra bên dưới).

## 3. Xây dựng và kiểm thử

### 3.1 Maven (cách chính)

```powershell
# PostgreSQL phải đang chạy trên 127.0.0.1:5432
.\scripts\with-postgres.ps1 { .\mvnw.cmd clean package }

# Chỉ chạy test
.\scripts\with-postgres.ps1 { .\mvnw.cmd clean test }
```

Kết quả lần kiểm chứng gần nhất (2026-11-14): Maven biên dịch **76 file main** và **18 file test** với `maven.compiler.release=17`; Surefire chạy **89/89 test pass**, 0 failures, 0 errors, 0 skipped trên 16 class test; `maven-war-plugin` tạo `target/library-management-system.war` (khoảng 4.9 MB). Bộ test gồm 75 test DAO, 1 test criteria, 1 test entity identity, 4 test `LoanPolicy`, và 8 test `ServiceIntegrationTest`; các test tích hợp dùng `library_test`, không chạm `library_db`.

Các mục 3.2–3.10 dưới đây ghi lại bằng chứng standalone trước khi Person 2 hoàn tất Maven; chúng được giữ làm lịch sử, không phải kết quả hiện tại.

### 3.2 Biên dịch standalone (lịch sử)

```powershell
javac --release 17 -encoding UTF-8 -d <main-out> -cp postgresql-42.7.14.jar (src/main/java/**/*.java)
javac --release 17 -encoding UTF-8 -d <test-out> -cp "<main-out>;postgresql-42.7.14.jar;junit-platform-console-standalone-1.14.4.jar" (src/test/java/**/*.java)
```

Kết quả lần kiểm chứng ngày 2026-11-01: **39/39 main** (40 class file, gồm nested `JdbcSupport$RowMapper`), **14/14 test** file biên dịch thành công (12 class test + `TestDatabase` + `TestFixtures`).

### 3.3 Kiểm thử DAO standalone (lịch sử)

```powershell
java -jar junit-platform-console-standalone-1.14.4.jar execute -cp "<main-out>;<test-out>;postgresql-42.7.14.jar" --scan-classpath <test-out> --disable-banner
```

Kết quả chạy lại ngày **2026-11-07**: **74/74 test thành công** trên **12 class test**, 0 thất bại, 0 skipped, 15/15 container OK. Bộ test đã được tái tổ hợp từ 124 test cũ: mỗi rule có một class sở hữu, các boundary cùng rule gộp bằng `assertAll`, không mất assertion nào. Đây là kết quả standalone JUnit, không phải Maven/Surefire. Chi tiết ma trận test nằm trong `docs/test-suite-report.md`.

### 3.4 Kiểm tra thủ công PK/FK/quan hệ (48 probe)

Bộ kiểm tra thủ công tại `src/test/resources/db/manual-relation-test.sql` chạy trong một transaction và **rollback** sau khi xong. Nó bao gồm:

- 10 probe khóa chính (trùng ID, null thành phần)
- 5 probe ràng buộc duy nhất (ISBN, mã bản sao, mã thành viên, email không phân biệt hoa thường, tên thể loại)
- 7 probe khóa ngoại khi INSERT, 2 probe khi UPDATE
- 6 probe `ON DELETE RESTRICT`, 2 probe `ON DELETE CASCADE`
- 4 probe chỉ một phiếu mượn đang hoạt động cho mỗi bản sao
- 11 probe `CHECK` (ISBN độ dài, năm xuất bản, trạng thái, hạn trả, ngày trả, email trống)
- 1 probe không có dòng mồ khoá sau tất cả

```powershell
psql -h 127.0.0.1 -p 5432 -U library_app -d library_test -v ON_ERROR_STOP=1 -f src/test/resources/db/manual-relation-test.sql
```

Kết quả: **48/48 PASS**, `PSQL_EXIT=0`; `library_test` quay lại trạng thái trước kiểm tra (không còn dòng `MANUAL-*`, không còn bảng tạm).

### 3.5 Chạy toàn bộ kiểm thử (script tiện ích)

Trong repo có sẵn `scripts/run-tests.sh` (Linux/macOS) và `scripts/run-tests.ps1` (Windows) để chạy liên tiếp:
1. Tải JUnit Platform Console `1.14.4` và pgJDBC `42.7.14` vào `lib/` (chỉ lần đầu; `lib/` đã nằm trong `.gitignore`).
2. Biên dịch main + test với `javac --release 17 -encoding UTF-8`.
3. Chạy JUnit Platform Console (`--scan-classpath build/test`).
4. Script không chạy manual SQL probe; chạy riêng lệnh `psql` ở mục 3.4.

Bộ lọc `-TestClassFilter` / tham số đầu tiên nhận glob, ví dụ `*TransactionIsolation*`; script tự chuyển sang regex cho JUnit. Script tự quét classpath, không cần khai báo từng class test.

### 3.6 Tự động bật/tắt PostgreSQL khi chạy dự án

Dùng `scripts/with-postgres.ps1` để PostgreSQL chỉ sống trong thời gian lệnh chạy:

```powershell
# Hiện tại: chạy test với database tự bật/tắt
.\scripts\with-postgres.ps1 { .\scripts\run-tests.ps1 }

# Sau khi Person 2 hoàn tất Tomcat deployment
.\scripts\with-postgres.ps1 { & "$env:CATALINA_HOME\bin\catalina.bat" run }
```

Cách hoạt động:
1. Nếu PostgreSQL đã chạy sẵn, script dùng lại và **không tắt** khi lệnh kết thúc.
2. Nếu chưa chạy, script bật `postgres.exe` nền, chờ `pg_isready`, rồi chạy lệnh.
3. Khi lệnh kết thúc (kể cả lỗi), script gọi `pg_ctl stop -m fast` nếu chính nó đã bật database.
4. Log bật database nằm ở `build/logs/postgres.out.log` và `build/logs/postgres.err.log`.

Mặc định script dùng `%USERPROFILE%\dev\pgsql-16.15\bin` và `%USERPROFILE%\dev\pgdata-library`; có thể ghi đè bằng biến môi trường `PG_BIN` và `PGDATA`.

Lưu ý: phải giữ cửa sổ terminal trong lúc chạy. Nếu đóng terminal bằng nút X, PowerShell có thể không kịp chạy khối `finally`; lần chạy sau script sẽ nhận ra database đang chạy và dùng lại.

### 3.7 Mã dùng chung sau refactor

Các phần lặp lại đã được gom về một nơi, hành vi DAO/UI không đổi:

| Thành phần | Vai trò |
|---|---|
| `dao/jdbc/JdbcSupport.java` | Gắn tham số, escape LIKE, query một/nhiều dòng, đếm, insert lấy khóa tự sinh, update/delete và chạy cặp count + data cho phân trang |
| `dao/jdbc/AbstractNamedEntityDAO.java` | CRUD/tìm kiếm/kiểm tra trùng tên dùng chung cho Author, Category, Publisher; mỗi DAO con chỉ khai báo metadata và map dòng |
| `model/criteria/PageCriteria.java` | Trạng thái phân trang dùng chung (`page`, `size`) và giới hạn theo `AppConfig`; ba criteria kế thừa thay vì lặp field/getter/setter |
| `test/dao/support/TestFixtures.java` | Tạo dữ liệu test chuẩn (sách, bản sao, thành viên, phiếu mượn) cho toàn bộ suite |
| `WEB-INF/tags/pagination.tag` | Điều khiển Previous/Next dùng chung cho 4 màn hình danh sách, giữ nguyên query parameter hiện tại trừ `page` |

Ngoài ra, `JdbcDashboardDAO` lấy số liệu mượn đang hoạt động/quá hạn từ `JdbcLoanDAO` để predicate chỉ tồn tại một chỗ; các hàm JavaScript không còn được gọi (`showFieldError`, `clearFieldErrors`, `initTogglePassword`) đã được xóa khỏi `app.js`. Kiểm tra SHA-256 xác nhận không có file nào trùng byte trong repo chính. Thư mục `Library-Management-System-tests` bên ngoài repo là bản bàn giao riêng, không bị sửa.

### 3.8 Dọn dead code và gom hằng số (2026-11-01)

- Xóa `model/enums/LoanState.java` — enum không được dùng ở bất kỳ file Java nào; trạng thái overdue là giá trị dẫn xuất, không phải enum lưu DB.
- Xóa `DatabaseConnection.closeQuietly(Connection)` — không có caller; connection được quản lý bằng try-with-resources.
- Thay toàn bộ chuỗi SQLState hardcode trong 9 file test bằng `AppConfig.SQLSTATE_UNIQUE_VIOLATION`, `SQLSTATE_FOREIGN_KEY_VIOLATION`, `SQLSTATE_CHECK_VIOLATION`.
- Thay `loanDate.plusDays(14)` trong `TestFixtures` bằng `AppConfig.LOAN_PERIOD_DAYS`.
- Sửa lỗi BOM UTF-8 và ký tự bị double-encode (`â€”`, `Â§`, `â†’`) ở 3 file test phát sinh trong lúc refactor; tại thời điểm đó chạy lại toàn bộ suite: 39/39 main, 14/14 test, **124/124 pass**.

Các commit tương ứng: `1929e66` (dọn dead code + hằng số) và `b499748` (thêm checklist Person 2).

### 3.9 Tái tổ hợp bộ test theo ownership (2026-11-01)

- Chuyển assertion về đúng class sở hữu rule: DAO behavior ở `Jdbc*DAOTest`, cross-table ở `CrossTableSynchronizationTest`, raw-SQL schema invariant ở `DataConsistencyTest`.
- Gộp insert/update của cùng natural key và các boundary cùng rule bằng `assertAll`; giữ nguyên mọi assertion.
- Kết quả: **124 → 74 test method** trên 12 class test; **145 lambda** và **34 `assertAll`** trong test source.
- Chạy lại thực tế: **39/39 main + 14/14 test biên dịch, 74/74 test pass, 0 skipped, 15/15 container OK**.
- Thay đổi tái tổ hợp đã được commit tại `e39da9b`.

### 3.10 Rà soát mức kiến thức Java (2026-11-07)

- Bỏ `IntConsumer` + lambda setter trong `JdbcSupport.insert`; helper trả về generated ID, DAO tự gán ID và trả `1`.
- Chuyển 19 method reference thành 15 lambda `rs -> mapX(rs)`; bỏ `@FunctionalInterface`.
- `List<?>` → `List<Object>`; `java.nio.file` → `java.io.File`; `String.isBlank()` → `String.trim().isEmpty()`.
- Giữ `Page<T>`, `AbstractNamedEntityDAO<T>`, `Optional<T>`, `Page<?>` vì thuộc topic generics hoặc là design choice; chi tiết ở `docs/java-concepts-mapping.md`.
- Chạy lại: **39/39 main, 14/14 test, 74/74 test pass, 15/15 container**.

### 3.11 Rà soát code Person 2 theo mức Java năm 3 (2026-11-14)

- Bỏ `TransactionManager.inTransaction(...)` callback và nested functional interface `Transactio`; service dùng trực tiếp `Connection`, `try/catch/finally`, rồi gọi `begin`/`commit`/`rollback`/`close`.
- Bỏ `Objects.requireNonNull`, `Optional.orElseThrow(...)`, các constructor service thừa, và các helper không còn caller (`SqlStateMapper.friendlyMessage`, `ValidationException.hasFieldErrors/addFieldError/addGlobalError`, `RequestParams.raw`).
- CSRF token rút gọn còn `UUID.randomUUID().toString()`; bỏ `SecureRandom`, `MessageDigest`, `Base64`.
- Production còn đúng **15 lambda `RowMapper`** ở tầng DAO; service/controller không dùng lambda, không dùng method reference, không dùng stream.
- Chạy lại: **76 main + 18 test biên dịch, 89/89 test pass, WAR build thành công**.

## 4. Giao diện (Person 1)

15 JSP sử dụng JSTL 3.0.1 (`jakarta.tags.*`) + EL, CSS và JavaScript thuần (`app.js`). Không có Java GUI (Swing/AWT/JavaFX). Pagination được tách thành tag dùng chung `WEB-INF/tags/pagination.tag`.

Màn hình: dashboard, danh sách/tìm sách, chi tiết sách, thêm/sửa sách, xóa sách, danh sách/thêm/sửa thành viên, mượn/trả, lịch sử mượn, sách quá hạn, trang lỗi 404/500.

Tất cả JSP và tag dùng chung đã biên dịch bằng Tomcat `JspC` (16 file Java sinh ra từ 15 JSP + 1 tag, 0 lỗi) và qua kiểm tra tham chiếu thuộc tính EL (320 biểu thức, 214 thuộc tính mô hình).

## 5. Phạm vi hoàn thành và phân công

| Thành phần | Person 1 | Person 2 |
|---|---|---|
| PostgreSQL schema, constraints, indexes, seed | ✅ Hoàn thành | — |
| DAO interfaces + JDBC implementations | ✅ Hoàn thành | — |
| DAO tests (JUnit standalone) | ✅ Hoàn thành | — |
| JSP / CSS / JS | ✅ Hoàn thành | — |
| Tài liệu database, thiết kế, audit runtime | ✅ Hoàn thành | — |
| Dọn dead code + gom hằng số (`AppConfig`) | ✅ Hoàn thành (2026-11-01) | — |
| Checklist lỗi ngầm cho Controller/Service | ✅ Đã tạo `docs/person2-controller-todo.md` | ✅ Đã xử lý và kiểm chứng |
| `pom.xml`, Maven Wrapper | — | ✅ Đã có |
| `web.xml`, `context.xml` | — | ✅ Đã có |
| Service, Controller/Servlet, Filter | — | ✅ Đã có |
| Transaction JDBC viết tay (`Connection` + `try/catch/finally`) | — | ✅ Đã có |
| Code style mức Java năm 3 (không functional interface/lambda ngoài `RowMapper`) | — | ✅ Đã rà soát 2026-11-14 |
| WAR, Tomcat deployment, HTTP flow | — | ✅ WAR deploy Tomcat 10.1.61; HTTP smoke test đạt |
| Surefire / `mvn test` | — | ✅ `mvn clean package`: 89/89 pass |

## 6. Known gaps / quyết định còn mở

- Maven/WAR/Tomcat/HTTP đã hoàn tất; `mvn clean package` pass 89/89 và WAR đã deploy trên Tomcat 10.1.61.
- Code Person 2 đã được rà soát lần cuối ngày 2026-11-14: transaction viết tay, không còn abstraction callback, không còn helper/constructor thừa; production chỉ còn 15 lambda `RowMapper` ở tầng DAO.
- Hai quyết định từng thuộc Person 1 đã được sửa và kiểm thử: entity chưa có id dùng identity trong `equals`/`hashCode`, còn `LoanSearchCriteria.today` mặc định `null` và DAO từ chối truy vấn quá hạn nếu thiếu ngày.
- Không còn lỗi triển khai đã biết trong phạm vi Person 2; `docs/person2-controller-todo.md` ghi trạng thái hoàn tất và bằng chứng kiểm chứng.
- E01/E02: Service đã đồng bộ `book_copies.status` và chặn member `INACTIVE` mượn sách trong cùng transaction; trigger/constraint phía database **chưa thêm** vì cần nhóm chốt cơ chế khóa.
- E09: unique cho tên tác giả/nhà xuất bản cần nhóm chốt quy tắc trùng tên trước khi đặt constraint.
- E11: Service đã chặn ngày mượn/trả ở tương lai; CHECK constraint phía database chưa thêm.
- E13/E14/E21: kiểu `TIMESTAMPTZ`, `updated_at` và soft-delete là quyết định thiết kế, chưa áp dụng.

## 7. Tài liệu liên quan

- `docs/class-design.md` - báo cáo mục III-VI: class diagram, bảng class/abstract class, overloading/overriding/inheritance, access control, encapsulation/inheritance/polymorphism, 3-tier, package và interface design.
- `docs/database-design.md` — ERD, bảng, ràng buộc, invariant, indexes, seed, SQLState mapping.
- `docs/runtime-toolchain-audit.md` — môi trường, công cụ, bằng chứng kiểm chứng độc lập.
- `docs/java-concepts-mapping.md` — ánh xạ khái niệm Java với mã nguồn (`file:dòng`) và chỉ dẫn trả lời khi dạy hỏi.
- `docs/implementation-plan.md` — hợp đồng DAO, quy tắc transaction, kế hoạch UI/UX, Definition of Done.
- `docs/phase1-plan.md` — kế hoạch Phase 1, ánh xạ 12 chức năng và trạng thái từng lớp.
- `docs/person1-implementation-plan.md` — kế hoạch chi tiết Person 1 (gốc).
- `docs/person2-controller-todo.md` — checklist 8 nhóm lỗi ngầm Person 2 phải xử lý khi làm Controller/Service.
- `docs/test-suite-report.md` — báo cáo bộ test mở rộng (logic nghiệp vụ, data consistency, cross-table, transaction) và kết quả chạy thực tế.
