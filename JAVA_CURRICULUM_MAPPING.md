# JAVA_CURRICULUM_MAPPING

## Đối chiếu LMS với 9 chương môn Java

| Thông tin | Giá trị |
|---|---|
| Repository | `ThanhTu-Micop/LMS` |
| Commit audit | `66a575a` (latest — fix seed copy status); audit gốc ở `22543a8`; defense bổ sung ở `d89c608`; seed mở rộng ở `2d46646` |
| Ngày audit | 2026-12-02 |
| Phạm vi | `pom.xml`, `src/main/java`, `src/main/webapp`, `src/main/resources/db` |
| Cách kiểm tra | Đọc trực tiếp source, đối chiếu khai báo class/method, thống kê bằng `Select-String` |
| Kết quả tổng quan | 7 chương đáp ứng, 2 chương đáp ứng một phần, 0 chương chưa xác minh |

> Tài liệu này chỉ ghi nhận những gì **thực sự có trong source code**. Các nhận định chưa có bằng chứng được đưa vào mục "Khoảng trống", không được tính là đáp ứng.

### Quy ước mức độ

- **Đáp ứng**: có thành phần source code tương ứng, có thể chỉ ra file, class, method và đoạn code minh chứng.
- **Một phần**: có một phần kiến thức nhưng thiếu thành phần quan trọng của chương.
- **Chưa xác minh**: chưa tìm thấy bằng chứng trong source code.

### Kết luận nhanh

| Chương | Nội dung | Mức độ | Bằng chứng cốt lõi |
|---:|---|---|---|
| 1 | Java Overview | Đáp ứng | Java 17, Maven WAR, 74 file Java, 13 package, Tomcat |
| 2 | Basic I/O, Variables, Data Types, Operators | Đáp ứng theo hướng Web | `RequestParams`, model, `LoanPolicy`, HTTP request/JSP |
| 3 | Control Statements, Array, Debug | Một phần | `if`, `for`, `while`, `String[]`, `break`, `continue`; không có `switch` |
| 4 | Object, Class, Method | Đáp ứng | 9 model, constructor, getter/setter, `static`, `this`, đóng gói |
| 5 | Inheritance, Package, Interface | Đáp ứng | `BaseServlet`, 13 servlet con, 9 DAO interface, 4 service interface |
| 6 | Exception Handling, Enumerations, IO-Files | Đáp ứng | 5 lớp exception, 3 enum, `try/catch/finally`, `FileReader` |
| 7 | Generic, ArrayList, Lambda Expression | Một phần | `Page<T>`, `ArrayList`; không có lambda/stream |
| 8 | GUI | Đáp ứng dạng Web | 17 JSP, 8 form, 5 bảng, JavaScript thuần, CSS responsive, skip link/ARIA |
| 9 | JDBC | Đáp ứng | 9 JDBC DAO, `PreparedStatement`, `ResultSet`, transaction, `FOR UPDATE`, CHECK/FK, audit trigger, index |

---

## Chương 1 - Java Overview

**Mức độ: Đáp ứng.**

### 1.1 Bảng đối chiếu

| Kiến thức | Thành phần trong LMS | Vị trí |
|---|---|---|
| Java Platform | Java 17 | `pom.xml:18` |
| Build tool | Maven Wrapper | `mvnw`, `mvnw.cmd`, `pom.xml` |
| Maven | Quản lý dependency và build WAR | `pom.xml` |
| Đóng gói ứng dụng | `<packaging>war</packaging>` | `pom.xml:10` |
| Java Web | Jakarta Servlet 6.0, JSP 3.1, JSTL 3.0.1 | `pom.xml:20-55` |
| Package | 13 package nghiệp vụ | `src/main/java/com/library/*` |
| Runtime | Tomcat 10.1 | `web.xml`, WAR |
| JVM | Chạy bytecode Java trên JVM của Tomcat | Runtime |
| Compile/Deploy | `mvnw.cmd clean package`, copy WAR vào Tomcat | `pom.xml`, `start-local.cmd` |

### 1.2 Mã minh chứng

`pom.xml:10-18`:

```xml
<packaging>war</packaging>
...
<properties>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <project.reporting.outputEncoding>UTF-8</project.reporting.outputEncoding>
    <maven.compiler.release>17</maven.compiler.release>
</properties>
```

`pom.xml:67-88`:

```xml
<build>
    <finalName>library-management-system</finalName>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-war-plugin</artifactId>
            <version>${maven.war.plugin.version}</version>
            <configuration>
                <failOnMissingWebXml>false</failOnMissingWebXml>
            </configuration>
        </plugin>
    </plugins>
</build>
```

### 1.3 Giải thích

- `maven.compiler.release=17` buộc Maven biên dịch theo Java 17.
- `packaging=war` tạo file WAR để deploy lên Tomcat.
- Các package như `controller`, `service`, `dao`, `model` tách trách nhiệm theo kiến trúc nhiều tầng.
- `web.xml` khai báo 13 servlet mapping; không dùng `@WebServlet` trong source.
- Ứng dụng không có `main()` vì đây là web application; entry point là Servlet container.

### 1.4 Câu hỏi giảng viên có thể hỏi

**Hỏi: Dự án dùng Java phiên bản nào?**

Trả lời: Java 17, được khai báo bằng `maven.compiler.release` trong `pom.xml`.

**Hỏi: Maven dùng để làm gì?**

Trả lời: Quản lý dependency, biên dịch source, đóng gói WAR và chạy các plugin build.

**Hỏi: JVM là gì?**

Trả lời: JVM là môi trường thực thi bytecode Java. Tomcat khởi động JVM và nạp ứng dụng WAR vào đó.

**Hỏi: Vì sao dùng Tomcat?**

Trả lời: Tomcat là Servlet container, cung cấp môi trường chạy Jakarta Servlet/JSP và triển khai file WAR.

**Hỏi: Ứng dụng có `main()` không?**

Trả lời: Không. Đây là web application; request đi vào Servlet thông qua Tomcat.

---

## Chương 2 - Basic I/O, Variables, Data Types, Operators

**Mức độ: Đáp ứng theo hướng ứng dụng web.**

### 2.1 Bảng đối chiếu

| Kiến thức | Ví dụ trong LMS | Vị trí |
|---|---|---|
| Variables | `memberId`, `copyId`, `loanDate`, `bookId` | Servlet, Service, Model |
| Primitive types | `int`, `long`, `boolean` | Service, `Page`, `DashboardStats` |
| Reference types | `String`, `Integer`, `LocalDate`, `LocalDateTime` | Model, Criteria |
| Constants | `LOAN_PERIOD_DAYS = 14` | `AppConfig.java:21` |
| Arithmetic operators | Cộng 14 ngày, chia để tính số trang | `LoanPolicy`, `Page` |
| Comparison operators | So sánh ngày, trạng thái, id | `LoanServiceImpl` |
| Logical operators | Kết hợp điều kiện `&&`, `||` | `LoanPolicy`, Service |
| Basic Input | Đọc HTTP request parameter | `RequestParams` |
| Basic Output | Render HTML bằng JSP/EL/JSTL | `src/main/webapp/WEB-INF/views` |
| Console I/O | Không dùng `Scanner` hoặc `System.out` trong production | Không có |

### 2.2 Mã minh chứng

`LoanPolicy.java:22-43`:

```java
public static LocalDate dueDate(LocalDate loanDate) {
    if (loanDate == null) {
        throw new IllegalArgumentException("loanDate must not be null");
    }
    return loanDate.plusDays(AppConfig.LOAN_PERIOD_DAYS);
}

public static boolean isOverdue(Loan loan, LocalDate today) {
    return loan != null
            && loan.getReturnDate() == null
            && loan.getDueDate() != null
            && loan.getDueDate().isBefore(today);
}

public static long daysOverdue(Loan loan, LocalDate today) {
    if (!isOverdue(loan, today)) {
        return 0L;
    }
    return ChronoUnit.DAYS.between(loan.getDueDate(), today);
}
```

`RequestParams.java:19-26`:

```java
static String text(HttpServletRequest request, String name) {
    String value = request.getParameter(name);
    if (value == null) {
        return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
}
```

`LoanServiceImpl.java:119-131`:

```java
public Loan borrowBook(int memberId, int copyId, LocalDate loanDate) {
    if (memberId <= 0) {
        throw new ValidationException("memberId", "Select an active member.");
    }
    if (copyId <= 0) {
        throw new ValidationException("copyId", "Select an available copy.");
    }

    LocalDate today = LocalDate.now();
    LocalDate effectiveLoanDate = loanDate != null ? loanDate : today;
    if (effectiveLoanDate.isAfter(today)) {
        throw new ValidationException("loanDate", "Loan date cannot be in the future.");
    }
    ...
}
```

### 2.3 Giải thích

- Dữ liệu đầu vào không đến từ bàn phím mà từ HTTP request: `request.getParameter(...)`, `getParameterValues(...)`.
- Dữ liệu đầu ra không dùng `System.out.println()` mà được đưa vào request attribute rồi render qua JSP.
- `int` dùng cho các id bắt buộc; `Integer` dùng cho id có thể null từ database hoặc form.
- `LocalDate` phù hợp với ngày mượn, ngày trả, hạn trả vì chỉ cần ngày, không cần giờ.
- `LoanPolicy` minh họa toán tử số học, so sánh và logic trong nghiệp vụ thật.

### 2.4 Câu hỏi giảng viên có thể hỏi

**Hỏi: Vì sao dùng `Integer` thay vì `int`?**

Trả lời: `Integer` cho phép biểu diễn giá trị chưa có hoặc null, phù hợp với các cột nullable và dữ liệu form chưa nhập. Các tham số bắt buộc như `memberId`, `copyId` dùng `int`.

**Hỏi: Vì sao dùng `LocalDate`?**

Trả lời: Ngày mượn và hạn trả chỉ cần ngày; `LocalDate` tránh phụ thuộc múi giờ và hỗ trợ tính `plusDays`, `isBefore` rõ ràng.

**Hỏi: Basic I/O của dự án ở đâu?**

Trả lời: Input là HTTP request qua `RequestParams`; output là JSP/HTML. Dự án không dùng console I/O làm giao diện.

**Hỏi: 14 ngày được tính ở đâu?**

Trả lời: Hằng số `AppConfig.LOAN_PERIOD_DAYS = 14`; `LoanPolicy.dueDate()` cộng 14 ngày; database cũng có check constraint `due_date = loan_date + 14`.

---

## Chương 3 - Control Statements, Array, Debug

**Mức độ: Một phần.**

### 3.1 Bảng đối chiếu

| Kiến thức | Bằng chứng | Đánh giá |
|---|---|---|
| `if/else` | Kiểm tra trạng thái copy, member, ngày | Có |
| `for` | Tạo bản sao sách, duyệt danh sách | Có |
| Enhanced `for` | Duyệt `String[]` và `List` | Có |
| `while` | Duyệt `ResultSet` | Có |
| `break` | Dừng vòng lặp khi phát hiện author không còn tồn tại | Có |
| `continue` | Bỏ qua phần tử author rỗng | Có |
| Array | `String[] values = request.getParameterValues("authorIds")` | Có, phạm vi hẹp |
| `switch` | Không tìm thấy trong source Java | Không có |
| Debug | Log qua `ServletContext`, error page; không có JUnit | Một phần |

### 3.2 Mã minh chứng

Array và enhanced for, `BookCreateServlet.java:108-124`:

```java
static List<Integer> readAuthorIds(HttpServletRequest request, Map<String, String> errors) {
    String[] values = request.getParameterValues("authorIds");
    if (values == null || values.length == 0) {
        return Collections.emptyList();
    }
    List<Integer> authorIds = new ArrayList<>();
    for (String value : values) {
        if (value == null || value.trim().isEmpty()) {
            continue;
        }
        try {
            authorIds.add(Integer.valueOf(value.trim()));
        } catch (NumberFormatException e) {
            errors.put("authorIds", "Select valid authors.");
        }
    }
    return authorIds;
}
```

Vòng lặp `for`, `BookServiceImpl.java:335-343`:

```java
private void createInitialCopies(Connection connection, int bookId, int count) {
    for (int index = 1; index <= count; index++) {
        BookCopy copy = new BookCopy();
        copy.setBookId(bookId);
        copy.setCopyCode("B" + bookId + "-C" + index);
        copy.setStatus(CopyStatus.AVAILABLE);
        bookCopyDAO.insert(connection, copy);
    }
}
```

Vòng lặp `while` duyệt `ResultSet`, `JdbcBookDAO.java:101-105`:

```java
try (ResultSet rs = ps.executeQuery()) {
    while (rs.next()) {
        books.add(mapBook(rs));
    }
}
```

Điều kiện `if`, `LoanServiceImpl.java:141-144`:

```java
if (copy.getStatus() != CopyStatus.AVAILABLE) {
    throw new BusinessRuleException(
            "This copy is not available for borrowing (status: " + copy.getStatus() + ").");
}
```

`break` trong vòng lặp kiểm tra author, `BookServiceImpl.java:312-317`:

```java
for (Integer authorId : uniqueIds) {
    if (!authorDAO.findById(connection, authorId).isPresent()) {
        errors.put("authorIds", "One or more selected authors no longer exist.");
        break;
    }
}
```

### 3.3 Giải thích

- `String[]` xuất hiện thật trong xử lý multi-select `authorIds`, không phải chỉ khai báo minh họa.
- `for` cổ điển dùng khi cần index; enhanced `for` dùng khi duyệt collection/array.
- `while` dùng để duyệt `ResultSet` vì số dòng chưa biết trước.
- `break` và `continue` đều có ví dụ thực tế.
- Không có `switch`; dự án dùng `if/else` và enum.
- Không có mã debug dạng `System.out.println`; log ứng dụng dùng `ServletContext.log`.
- Không có thư mục `src/test`, nên không thể chứng minh unit test/JUnit.

### 3.4 Câu hỏi giảng viên có thể hỏi

**Hỏi: Array được dùng ở đâu?**

Trả lời: Trong `BookCreateServlet.readAuthorIds`, `getParameterValues("authorIds")` trả về `String[]`; sau đó được chuyển thành `List<Integer>`.

**Hỏi: Vì sao dùng `while` thay vì `for` khi đọc database?**

Trả lời: `ResultSet` là con trỏ từng dòng; `while (rs.next())` là cách duyệt chuẩn khi chưa biết số dòng.

**Hỏi: Dự án có dùng `switch` không?**

Trả lời: Không. Source Java không có `switch`; các nhánh trạng thái dùng `if/else` hoặc enum. Không nên trả lời là có nếu chưa bổ sung.

**Hỏi: Debug trong dự án thực hiện thế nào?**

Trả lời: Có thể dùng breakpoint trong IDE, log qua `ServletContext.log`, và các trang lỗi 403/404/409/500. Repository không có test tự động.

---

## Chương 4 - Object, Class, Method

**Mức độ: Đáp ứng.**

### 4.1 Bảng đối chiếu

| Kiến thức | Thành phần trong LMS | Vị trí |
|---|---|---|
| Class | `Book`, `BookCopy`, `Member`, `Loan` | `model/` |
| Object | `new Book()`, `new Loan()`, `new Member()` | Servlet, Service |
| Attribute | `bookId`, `isbn`, `title`, `memberCode` | Model |
| Constructor | Constructor không tham số và có tham số | `Book`, `Member`, `Loan` |
| Method | `getBookById`, `borrowBook`, `returnLoan` | Service |
| Encapsulation | Field `private`, truy cập qua getter/setter | Model |
| Getter/Setter | `getTitle`, `setTitle`, ... | Model |
| Static | `AppConfig.LOAN_PERIOD_DAYS`, `LoanPolicy.dueDate` | Config, Policy |
| `this` | Gán field trong constructor/setter | Model |
| Override | `equals`, `hashCode`, `toString` | Model |

### 4.2 Mã minh chứng

`Book.java:16-41`:

```java
public class Book {

    private Integer bookId;
    private String isbn;
    private String title;
    private Integer publisherId;
    private Integer categoryId;
    private Integer publicationYear;
    private LocalDateTime createdAt;

    private String publisherName;
    private String categoryName;
    private List<Author> authors = new ArrayList<>();
    private Integer availableCopies;

    public Book() {
    }

    public Book(Integer bookId, String isbn, String title, Integer publisherId,
                Integer categoryId, Integer publicationYear) {
        this.bookId = bookId;
        this.isbn = isbn;
        this.title = title;
        this.publisherId = publisherId;
        this.categoryId = categoryId;
        this.publicationYear = publicationYear;
    }
}
```

`Book.java:43-49`:

```java
public Integer getBookId() {
    return bookId;
}

public void setBookId(Integer bookId) {
    this.bookId = bookId;
}
```

Tạo object trong controller, `BookCreateServlet.java:97-105`:

```java
static Book readBook(HttpServletRequest request, Integer bookId, Map<String, String> errors) {
    Book book = new Book();
    book.setBookId(bookId);
    book.setIsbn(RequestParams.text(request, "isbn"));
    book.setTitle(RequestParams.text(request, "title"));
    book.setPublisherId(RequestParams.integer(request, "publisherId", errors));
    book.setCategoryId(RequestParams.integer(request, "categoryId", errors));
    book.setPublicationYear(RequestParams.integer(request, "publicationYear", errors));
    return book;
}
```

### 4.3 Giải thích

- `Book` là class mô tả thuộc tính của sách.
- `new Book()` tạo một object cụ thể trong lúc xử lý form.
- Field là `private`, thể hiện đóng gói; bên ngoài truy cập qua getter/setter.
- Constructor có tham số dùng `this.field = field` để phân biệt field với parameter.
- `static` dùng cho hằng số và hàm tiện ích không phụ thuộc instance.
- `equals`, `hashCode`, `toString` được override để so sánh và log đối tượng.

### 4.4 Câu hỏi giảng viên có thể hỏi

**Hỏi: Class và object khác nhau thế nào?**

Trả lời: Class là khuôn mẫu mô tả thuộc tính/hành vi; object là instance cụ thể được tạo bằng `new`.

**Hỏi: Đóng gói thể hiện ở đâu?**

Trả lời: Các field trong `Book`, `Member`, `Loan` là `private`; truy cập qua public getter/setter.

**Hỏi: `static` khác gì instance?**

Trả lời: `static` thuộc class và dùng chung; instance thuộc từng object. Ví dụ `AppConfig.LOAN_PERIOD_DAYS` là hằng số dùng chung.

**Hỏi: `this` dùng để làm gì?**

Trả lời: Tham chiếu đến object hiện tại, thường dùng trong constructor/setter khi parameter trùng tên field.

**Hỏi: Vì sao có constructor rỗng và constructor có tham số?**

Trả lời: Constructor rỗng thuận tiện cho framework/DAO tạo object rồi set từng field; constructor có tham số dùng khi đã có đủ dữ liệu.

---

## Chương 5 - Inheritance, Package, Interface

**Mức độ: Đáp ứng.**

### 5.1 Bảng đối chiếu

| Kiến thức | Thành phần trong LMS | Vị trí |
|---|---|---|
| Inheritance | `BaseServlet extends HttpServlet` | `controller/BaseServlet.java:16` |
| Subclass | 13 servlet kế thừa `BaseServlet` | `controller/*Servlet.java` |
| Abstract class | `BaseServlet`, `PageCriteria` | `controller`, `model/criteria` |
| Package | 13 package | `com.library.*` |
| Interface | 9 DAO + 4 service + `ConnectionFactory` | `dao/`, `service/`, `config/` |
| Implementation | 9 JDBC DAO, 4 service impl, connection factory | `dao/jdbc/`, `service/impl/` |
| Polymorphism | Field khai báo interface, gán implementation | `BookServiceImpl`, Servlet |
| Abstraction | Controller không gọi JDBC trực tiếp | Controller → Service → DAO |
| Method Overriding | `@Override doGet`, `@Override doPost`, DAO methods | Servlet, JDBC DAO |

### 5.2 Mã minh chứng

`BaseServlet.java:16-32`:

```java
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    protected void forward(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.getRequestDispatcher(VIEW_PREFIX + view).forward(request, response);
    }

    protected void redirect(HttpServletRequest request, HttpServletResponse response, String path)
            throws IOException {
        response.sendRedirect(response.encodeRedirectURL(request.getContextPath() + path));
    }
}
```

`BookCreateServlet.java:28`:

```java
public class BookCreateServlet extends BaseServlet {
```

`BookDAO.java:22-40`:

```java
public interface BookDAO {
    Optional<Book> findById(Connection c, int bookId);
    Page<Book> search(Connection c, BookSearchCriteria criteria);
    int insert(Connection c, Book book);
    void update(Connection c, Book book);
    void delete(Connection c, int bookId);
    boolean isbnExists(Connection c, String isbn, Integer excludeBookId);
}
```

`JdbcBookDAO.java:27`:

```java
public class JdbcBookDAO implements BookDAO {
```

Polymorphism trong service, `BookServiceImpl.java:57-79`:

```java
private final BookDAO bookDAO;
...
public BookServiceImpl(ConnectionFactory connectionFactory) {
    this.bookDAO = new JdbcBookDAO();
    ...
}
```

### 5.3 Giải thích

- `BaseServlet` gom logic forward, redirect, xử lý lỗi dùng chung; các servlet con kế thừa để tránh lặp code.
- `PageCriteria` là abstract class cho phân trang; `BookSearchCriteria`, `MemberSearchCriteria`, `LoanSearchCriteria` kế thừa.
- `BookDAO` định nghĩa contract; `JdbcBookDAO` cài đặt bằng JDBC.
- Service giữ field kiểu interface (`BookDAO`) nhưng khởi tạo implementation (`JdbcBookDAO`), thể hiện polymorphism.
- Controller giữ `BookService` và gọi qua interface, không phụ thuộc trực tiếp vào JDBC.
- Có 9 DAO interface, 9 JDBC DAO; 4 service interface, 4 service implementation; thêm `ConnectionFactory` và `DatabaseConnectionFactory`.

### 5.4 Câu hỏi giảng viên có thể hỏi

**Hỏi: Vì sao cần `BaseServlet`?**

Trả lời: Gom các hành vi chung như forward, redirect, map lỗi validation/not-found/business-rule, tránh lặp trong 13 servlet.

**Hỏi: Interface khác abstract class thế nào?**

Trả lời: Interface chủ yếu là contract, không giữ state; abstract class có thể vừa có method chung vừa có state. `BookDAO` là interface; `BaseServlet` là abstract class.

**Hỏi: Polymorphism thể hiện ở đâu?**

Trả lời: Field `BookDAO bookDAO` được gán `new JdbcBookDAO()`; lời gọi `bookDAO.search(...)` chạy implementation JDBC. Tương tự, servlet gọi `BookService` thay vì `BookServiceImpl`.

**Hỏi: Vì sao Controller không gọi JDBC trực tiếp?**

Trả lời: Để tách presentation khỏi data access, dễ thay đổi/test và tránh lặp xử lý SQL.

**Hỏi: Java có đa kế thừa class không?**

Trả lời: Không. Java hỗ trợ đơn kế thừa class và đa implementation interface.

---

## Chương 6 - Exception Handling, Enumerations, IO-Files

**Mức độ: Đáp ứng.**

**Lưu ý:** File I/O có thật nhưng chỉ dùng để đọc mật khẩu cấu hình từ `DB_CONFIG`; không có chức năng ghi file nghiệp vụ.

### 6.1 Bảng đối chiếu

| Kiến thức | Thành phần trong LMS | Vị trí |
|---|---|---|
| `try/catch` | Bắt `SQLException`, `DataAccessException`, `NumberFormatException` | DAO, Servlet, `RequestParams` |
| `try-with-resources` | Tự đóng `Connection`, `PreparedStatement`, `ResultSet` | Service (`Connection`), JDBC DAO (`PreparedStatement`/`ResultSet`) |
| `finally` | Đóng connection sau transaction | `LoanServiceImpl`, `BookServiceImpl` |
| `throw` | Ném lỗi validation/nghiệp vụ | Service, Servlet |
| `throws` | Khai báo `SQLException`, `IOException`, `ServletException` | `ConnectionFactory`, `BaseServlet`, DAO |
| Custom Exception | `ValidationException`, `NotFoundException`, `BusinessRuleException` | `exception/` |
| Custom Exception | `DataAccessException` | `exception/` |
| Base Exception | `LibraryException` | `exception/` |
| Enum | `CopyStatus`, `LoanStatus`, `MemberStatus` | `model/enums/` |
| File I/O | `File`, `FileReader`, `BufferedReader`, `IOException` | `DatabaseConnection.java` |
| File write | Không có `FileWriter`, `BufferedWriter`, `Files.write` | Không có |

### 6.2 Mã minh chứng

Exception hierarchy, `LibraryException.java:11` và `ValidationException.java:16`:

```java
public class LibraryException extends RuntimeException {
    ...
}
```

```java
public class ValidationException extends LibraryException {
    ...
}
```

`DataAccessException.java:15-24`:

```java
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String sqlState;

    public DataAccessException(String message, SQLException cause) {
        super(message, cause);
        this.sqlState = cause != null ? cause.getSQLState() : null;
    }
}
```

Transaction với `catch` và `finally`, `LoanServiceImpl.java:175-186`:

```java
} catch (DataAccessException e) {
    TransactionManager.rollback(connection);
    throw translateBorrowFailure(e);
} catch (SQLException e) {
    TransactionManager.rollback(connection);
    throw new DataAccessException("Could not borrow book", e);
} catch (RuntimeException e) {
    TransactionManager.rollback(connection);
    throw e;
} finally {
    TransactionManager.close(connection);
}
```

File I/O, `DatabaseConnection.java:79-94`:

```java
private static String loadExternalPassword() {
    String configPath = System.getenv(ENV_CONFIG);
    if (configPath == null || configPath.trim().isEmpty()) {
        return null;
    }
    File file = new File(configPath);
    if (!file.canRead()) {
        return null;
    }
    try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
        String line = reader.readLine();
        return line != null ? line.trim() : null;
    } catch (IOException e) {
        return null;
    }
}
```

### 6.3 Giải thích

- `IOException`, `SQLException` là checked exception nên phải khai báo `throws` hoặc bắt.
- `LibraryException` là runtime exception dùng cho lỗi nghiệp vụ an toàn để hiển thị.
- `DataAccessException` bọc `SQLException`, giữ `SQLState` để `SqlStateMapper` phân loại unique/foreign-key/check violation.
- `BaseServlet` map `ValidationException` → HTTP 400, `NotFoundException` → 404, `BusinessRuleException` → 409, lỗi khác → 500.
- Enum giới hạn trạng thái hợp lệ; database cũng có `CHECK` constraint tương ứng.
- `FileReader`/`BufferedReader` đọc dòng đầu tiên của file mật khẩu; đây là File I/O thật.
- Không có ghi file; nếu giảng viên yêu cầu `FileWriter`, cần bổ sung bài tập riêng, không nên nói dự án đã có.

### 6.4 Câu hỏi giảng viên có thể hỏi

**Hỏi: Checked và unchecked exception khác gì?**

Trả lời: Checked exception phải khai báo/bắt ở compile time, ví dụ `IOException`, `SQLException`. Unchecked là `RuntimeException`, ví dụ `ValidationException`, `BusinessRuleException`.

**Hỏi: Vì sao tạo `DataAccessException` thay vì ném `SQLException`?**

Trả lời: Để tầng service/controller không phụ thuộc trực tiếp JDBC, đồng thời giữ `SQLState` và nguyên nhân gốc để xử lý.

**Hỏi: Enum có lợi gì so với String?**

Trả lời: Chỉ cho phép tập giá trị hợp lệ, tránh lỗi chính tả và hỗ trợ kiểm tra compile-time.

**Hỏi: File I/O của dự án ở đâu?**

Trả lời: `DatabaseConnection.loadExternalPassword()` đọc file `DB_CONFIG` bằng `FileReader`/`BufferedReader`. Không có ghi file.

**Hỏi: `finally` dùng để làm gì?**

Trả lời: Đảm bảo connection được đóng dù transaction commit, rollback hay ném exception.

---

## Chương 7 - Generic, ArrayList, Lambda Expression

**Mức độ: Một phần.**

### 7.1 Bảng đối chiếu

| Kiến thức | Thành phần trong LMS | Đánh giá |
|---|---|---|
| Generic class | `Page<T>` | Có |
| Generic type | `T`, `List<T>` | Có |
| Generic method | `RequestParams.enumValue(...)` với `<E extends Enum<E>>` | Có |
| `List<T>` | Service/DAO trả danh sách | Có |
| `ArrayList` | Tạo danh sách trong DAO và `Page` | Có |
| Lambda `->` | Không có trong source Java | Không có |
| Stream API | Không có `.stream()` | Không có |
| `forEach` | Không có trong source Java | Không có |

### 7.2 Mã minh chứng

`Page.java:14-27`:

```java
public class Page<T> {

    private final List<T> content;
    private final long totalElements;
    private final int totalPages;
    private final int page;
    private final int size;

    public Page(List<T> content, long totalElements, int page, int size) {
        this.content = content != null
                ? Collections.unmodifiableList(new ArrayList<>(content))
                : Collections.emptyList();
        this.totalElements = totalElements;
        this.page = Math.max(0, page);
        this.size = Math.max(1, size);
        this.totalPages = this.size <= 0 ? 0 : (int) Math.ceil((double) totalElements / this.size);
    }
}
```

Generic method, `RequestParams.java:57-58`:

```java
static <E extends Enum<E>> E enumValue(HttpServletRequest request, String name,
                                       Class<E> type, Map<String, String> errors) {
```

`ArrayList` trong DAO, `JdbcBookCopyDAO.java:53-54`:

```java
public List<BookCopy> findByBookId(Connection c, int bookId) {
    List<BookCopy> copies = new ArrayList<>();
```

### 7.3 Giải thích

- `Page<T>` dùng chung cho `Page<Book>`, `Page<Member>`, `Page<Loan>`.
- Generic method `enumValue` nhận class enum và trả về đúng kiểu enum, tránh ép kiểu thủ công.
- `List` là interface; `ArrayList` là implementation được dùng khi khởi tạo.
- `Collections.unmodifiableList(new ArrayList<>(content))` tạo bản sao và ngăn sửa list từ bên ngoài.
- Không có lambda/stream trong source Java. Đây là khoảng trống thật, không nên đánh dấu đáp ứng.

### 7.4 Câu hỏi giảng viên có thể hỏi

**Hỏi: Generic giúp gì?**

Trả lời: Cho phép tái sử dụng `Page<T>` cho nhiều kiểu dữ liệu mà vẫn kiểm tra kiểu lúc compile.

**Hỏi: `Page<Book>` khác `Page<Member>` thế nào?**

Trả lời: Cùng cấu trúc phân trang nhưng `content` chứa kiểu phần tử khác nhau; không cần tạo class phân trang riêng.

**Hỏi: Vì sao dùng `List` thay vì `ArrayList` ở field/return type?**

Trả lời: Lập trình theo interface giúp dễ thay implementation; `ArrayList` chỉ là implementation cụ thể khi khởi tạo.

**Hỏi: Dự án có dùng lambda không?**

Trả lời: Không. Source Java không có `->`, `.stream()` hoặc `.forEach()`. Nếu cần, có thể bổ sung bài tập riêng, nhưng hiện tại chưa đáp ứng.

**Hỏi: Type erasure là gì?**

Trả lời: Thông tin generic bị xóa khi biên dịch; kiểm tra kiểu chủ yếu ở compile time. Dự án không có code phụ thuộc runtime generic.

---

## Chương 8 - GUI

**Mức độ: Đáp ứng dạng Web.**

### 8.1 Bảng đối chiếu

| Kiến thức | Thành phần trong LMS | Vị trí |
|---|---|---|
| GUI | Giao diện web quản lý thư viện, render phía server | `src/main/webapp` |
| Form input | Form sách, thành viên, mượn/trả | 8 form JSP |
| Button | Thêm, sửa, xóa, mượn, trả, tìm kiếm | JSP |
| Table | Danh sách sách, thành viên, lịch sử, quá hạn | 5 bảng JSP |
| Event/Interaction | JavaScript thuần, không framework | `assets/js/app.js` |
| Validation | HTML5 constraint + JS hỗ trợ + server-side validation | JSP, `app.js`, Service |
| Accessibility | Skip link, label, ARIA, focus lỗi đầu tiên, reduced motion | `head.jsp`, `app.js`, `app.css` |
| An toàn form/hiển thị | CSRF token, `<c:out>` escape, không render HTML người dùng | form JSP, list JSP |
| Navigation | Header, breadcrumb, menu, mobile toggle | `common/head.jsp` |
| Display | JSP + JSTL + EL | 17 JSP |
| Responsive | CSS media queries, dark mode, print | `assets/css/app.css` |
| Java Swing/JavaFX | Không có import `javax.swing`, `java.awt`, `javafx` | Không có |

### 8.2 Mã minh chứng

Form JSP, `books/form.jsp:28-29`:

```jsp
<form accept-charset="UTF-8" method="post" action="${formAction}" data-guard>
    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}' />" />
```

Bảng và JSTL, `books/list.jsp:57-58` và `84`:

```jsp
<table class="data-table">
    <caption class="visually-hidden">Book titles with ISBN, publisher, category, year, availability, and actions</caption>
...
<c:forEach var="b" items="${bookPage.content}">
```

JavaScript event và submit guard, `assets/js/app.js:8-17`:

```js
function initFormGuard() {
    document.querySelectorAll('form[data-guard]').forEach(function (form) {
        form.addEventListener('submit', function () {
            var btns = form.querySelectorAll('button[type="submit"]');
            btns.forEach(function (btn) {
                btn.disabled = true;
            });
        });
    });
}
```

Validation phía client, `books/form.jsp:33-38` và `assets/js/app.js:41-53`:

```jsp
<input type="text" id="isbn" name="isbn"
       minlength="13" maxlength="20" pattern=".{13,20}" required
       autocomplete="off" spellcheck="false"
       <c:if test="${not empty fieldErrors.isbn}">aria-invalid="true" aria-describedby="isbn-error"</c:if>>
```

```js
form.addEventListener('invalid', function (event) {
    event.target.setAttribute('aria-invalid', 'true');
}, true);
form.addEventListener('input', function (event) {
    var field = event.target;
    if (field.willValidate && field.validity.valid) {
        field.removeAttribute('aria-invalid');
    }
});
```

Kiểm tra chéo ngày mượn/ngày trả, `assets/js/app.js:56-73`:

```js
if (fromDate.value && toDate.value && fromDate.value > toDate.value) {
    toDate.setCustomValidity('To date must be on or after the from date.');
}
```

Accessibility, `common/head.jsp:19,77` và `assets/js/app.js:76-85`:

```jsp
<a class="skip-link" href="#main-content">Skip to main content</a>
...
<main class="app-main" id="main-content">
```

```js
var firstError = document.querySelector('.flash-error, [aria-invalid="true"]');
if (firstError) {
    firstError.setAttribute('tabindex', '-1');
    firstError.focus();
}
```

CSS responsive, `assets/css/app.css:900, 906, 920, 939`:

```css
@media (min-width: 768px) { ... }
@media (max-width: 1024px) { ... }
@media (max-width: 900px) { ... }
@media (max-width: 768px) { ... }
```

CSS accessibility, `assets/css/app.css:93-108` và `1182-1191`:

```css
.skip-link { ... }
.skip-link:focus { top: 1rem; }

@media (prefers-reduced-motion: reduce) {
    *, *::before, *::after {
        animation-duration: 0.01ms !important;
        transition-duration: 0.01ms !important;
    }
}
```

### 8.3 Giải thích

- GUI là web GUI server-rendered: JSP/JSTL/EL tạo HTML, CSS trình bày, JavaScript thuần xử lý tương tác; không phải desktop app.
- 17 JSP gồm dashboard, sách, thành viên, mượn/trả, lịch sử, quá hạn và các trang lỗi.
- `web.xml` khai báo 13 servlet mapping cho các màn hình.
- 5 form POST chính (sách, thành viên, mượn, trả, xóa) có `data-guard` để chống submit lặp, có CSRF hidden field và dùng `<c:out>` để escape dữ liệu; 3 form GET còn lại dùng để tìm kiếm/lọc.
- Validation phía ứng dụng có 3 lớp: HTML5 (`required`, `minlength`, `max`, `pattern`, `type=email`) → JS hỗ trợ (trim, `aria-invalid`, kiểm tra khoảng ngày) → Service kiểm tra lại. JS chỉ là UX, không phải security boundary; request vẫn có thể bỏ qua JS. Database CHECK là lớp cuối ở Chương 9.
- CSS `:user-invalid` tô viền đỏ sau khi người dùng đã tương tác với field, bổ sung cho class `error` do server render.
- `initialCopyCount` giới hạn 0–100 ở HTML (`min`/`max`) và Service (`MAX_INITIAL_COPIES`), nên giới hạn client có kiểm tra server tương ứng.
- `initSubmitReenable` bật lại nút submit khi trình duyệt khôi phục trang từ back/forward cache, tránh nút bị kẹt disabled.
- Accessibility: skip link tới `#main-content`, label cho input, `aria-invalid`/`aria-describedby` khi lỗi, `role="alert"` cho thông báo, focus vào lỗi đầu tiên, `prefers-reduced-motion`, nav toggle có `aria-expanded`/`aria-controls` và đóng bằng Escape. Chưa có audit WCAG/Lighthouse đầy đủ.
- `autocomplete="off"`/`spellcheck="false"` cho ISBN và mã thành viên; `autocomplete="name"`/`"email"` cho thông tin cá nhân; ô tìm kiếm có `maxlength="255"`.
- Không có Swing/JavaFX. Nếu môn học yêu cầu desktop GUI, chương này chưa đáp ứng.

### 8.4 Câu hỏi giảng viên có thể hỏi

**Hỏi: GUI của dự án là gì?**

Trả lời: Web GUI dùng JSP/JSTL/EL, HTML, CSS và JavaScript thuần, chạy trên trình duyệt.

**Hỏi: Event handling ở đâu?**

Trả lời: `assets/js/app.js` xử lý submit guard, bật lại nút sau khi back/forward, trim input, đồng bộ `aria-invalid`, kiểm tra khoảng ngày, due-date preview, flash date formatting, confirm delete, focus lỗi đầu tiên và mobile navigation.

**Hỏi: Validation nằm ở đâu?**

Trả lời: Form có HTML5 validation; server kiểm tra lại trong Service và trả `fieldErrors`/`globalErrors` cho JSP. Database có CHECK constraint làm lớp cuối.

**Hỏi: Validation phía client có thay thế server không?**

Trả lời: Không. HTML5/JS chỉ giúp phản hồi nhanh và cải thiện accessibility; người dùng có thể tắt JS hoặc gửi request trực tiếp, nên Service vẫn là nơi quyết định và database vẫn kiểm tra lại.

**Hỏi: Vì sao tắt `autocomplete` ở ISBN và mã thành viên?**

Trả lời: Đây là mã định danh, không phải thông tin cá nhân; tắt gợi ý giảm việc chọn nhầm giá trị cũ trên máy dùng chung. Các trường tên/email vẫn bật `autocomplete` đúng ngữ nghĩa để dùng được tính năng điền tự động của trình duyệt. Đây không phải biện pháp bảo mật.

**Hỏi: Accessibility đã làm gì?**

Trả lời: Có skip link, label cho input, `aria-invalid` + `aria-describedby` khi lỗi, `role="alert"`/`aria-live` cho flash, focus vào lỗi đầu tiên, nav toggle có trạng thái `aria-expanded`, hỗ trợ Escape và `prefers-reduced-motion`. Chưa có báo cáo audit WCAG đầy đủ, nên chỉ nên nói là "cải thiện accessibility", không nên nói "đạt WCAG".

**Hỏi: JavaScript có bắt buộc để dùng form không?**

Trả lời: Không. Form vẫn submit và server vẫn validate khi JavaScript bị tắt; JS chỉ thêm trim, thông báo lỗi sớm và tương tác.

**Hỏi: Vì sao không dùng Swing/JavaFX?**

Trả lời: LMS là ứng dụng web nhiều người dùng; JSP phù hợp với kiến trúc Servlet. Source không có Swing/JavaFX.

**Hỏi: Nếu giảng viên bắt buộc Java Swing thì sao?**

Trả lời: Phải thừa nhận chương GUI chưa đáp ứng theo nghĩa desktop; không nên nói JSP thay thế Swing nếu đề bài yêu cầu cụ thể.

---

## Chương 9 - JDBC

**Mức độ: Đáp ứng.**

### 9.1 Bảng đối chiếu

| Kiến thức | Thành phần trong LMS | Vị trí |
|---|---|---|
| JDBC Driver | PostgreSQL JDBC 42.7.14 | `pom.xml:59-64` |
| Driver load | `Class.forName("org.postgresql.Driver")` | `AppStartupListener.java:22-32` |
| Connection | `DriverManager.getConnection` | `DatabaseConnection.java:50-72` |
| Connection factory | `ConnectionFactory` / `DatabaseConnectionFactory` | `config/` |
| PreparedStatement | 72 lượt xuất hiện trong 9 JDBC DAO | `dao/jdbc/` |
| ResultSet | 62 lượt xuất hiện; map sang model | `dao/jdbc/` |
| SELECT | Tìm kiếm, xem chi tiết, dashboard, lịch sử | JDBC DAO |
| INSERT | Sách, bản sao, thành viên, phiếu mượn | JDBC DAO |
| UPDATE | Sách, thành viên, trạng thái bản sao, trả sách | JDBC DAO |
| DELETE | Xóa sách và liên kết | JDBC DAO |
| JOIN | Sách + publisher/category; loan + copy/book/member | `JdbcBookDAO`, `JdbcLoanDAO` |
| Transaction | `TransactionManager.begin/commit/rollback` | `util/TransactionManager.java` |
| Lock | `SELECT ... FOR UPDATE` | `JdbcLoanDAO`, `JdbcBookCopyDAO`, `JdbcMemberDAO` |
| Ràng buộc dữ liệu | 18 CHECK, 7 FK, NOT NULL cho trường bắt buộc | `schema.sql:22-104` |
| Audit trigger | `loan_audit` + `log_loan_change()` + `trg_loans_audit` | `schema.sql:106-146` |
| Index | 17 index `CREATE INDEX`: `LOWER(...)`, FK, partial unique active loan, audit | `schema.sql:148-172` |
| Migration | `defense-upgrade.sql` idempotent, giữ dữ liệu cũ | `resources/db/defense-upgrade.sql` |
| SQL Exception | `DataAccessException` + `SqlStateMapper` | `exception/`, `util/` |
| ORM | Không dùng Hibernate/JPA | `pom.xml` |

### 9.2 Mã minh chứng

PreparedStatement và ResultSet, `JdbcBookDAO.java:61-71`:

```java
@Override
public Optional<Book> findById(Connection c, int bookId) {
    try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID)) {
        ps.setInt(1, bookId);
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapBook(rs)) : Optional.empty();
        }
    } catch (SQLException e) {
        throw new DataAccessException("Failed to find book by id: " + bookId, e);
    }
}
```

INSERT và generated key, `JdbcBookDAO.java:114-137`:

```java
@Override
public int insert(Connection c, Book book) {
    String isbn = trimIsbn(book.getIsbn());
    String message = "Failed to insert book: " + isbn;
    try (PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
        ps.setString(1, isbn);
        ps.setString(2, book.getTitle());
        ps.setInt(3, book.getPublisherId());
        ps.setInt(4, book.getCategoryId());
        ps.setObject(5, book.getPublicationYear());
        int affected = ps.executeUpdate();
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new DataAccessException(message + ": no generated key");
            }
            book.setBookId(keys.getInt(1));
        }
    } catch (SQLException e) {
        throw new DataAccessException(message, e);
    }
    return 1;
}
```

JOIN, `JdbcLoanDAO.java:46-50`:

```java
private static final String DISPLAY_JOINS =
        " FROM loans l " +
        "JOIN book_copies bc ON bc.copy_id = l.copy_id " +
        "JOIN books b ON b.book_id = bc.book_id " +
        "JOIN members m ON m.member_id = l.member_id ";
```

Transaction, `TransactionManager.java:19-44`:

```java
public static Connection begin(ConnectionFactory connectionFactory) throws SQLException {
    Connection connection = connectionFactory.open();
    try {
        connection.setAutoCommit(false);
        return connection;
    } catch (SQLException e) {
        close(connection);
        throw e;
    }
}

public static void commit(Connection connection) throws SQLException {
    if (connection != null) {
        connection.commit();
    }
}

public static void rollback(Connection connection) {
    if (connection != null) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            // Keep the original exception; the rollback error is not useful to the user.
        }
    }
}
```

Ràng buộc database, `schema.sql:82-98`:

```sql
CREATE TABLE loans (
    loan_id SERIAL PRIMARY KEY,
    copy_id INTEGER NOT NULL REFERENCES book_copies(copy_id) ON DELETE RESTRICT,
    member_id INTEGER NOT NULL REFERENCES members(member_id) ON DELETE RESTRICT,
    loan_date DATE NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'RETURNED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT loans_due_date_14_days CHECK (due_date = loan_date + 14),
    CONSTRAINT loans_return_date_check CHECK (return_date IS NULL OR return_date >= loan_date),
    CONSTRAINT loans_status_return_date_consistency CHECK (
        (status = 'ACTIVE' AND return_date IS NULL) OR
        (status = 'RETURNED' AND return_date IS NOT NULL)
    )
);
```

Ví dụ ràng buộc dữ liệu bổ sung, `schema.sql:22-80` (đầy đủ trong file):

```sql
CREATE TABLE publishers (
    publisher_id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT publishers_name_not_blank CHECK (btrim(name) <> '')
);

CREATE TABLE members (
    member_id SERIAL PRIMARY KEY,
    member_code VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT members_code_not_blank CHECK (btrim(member_code) <> ''),
    CONSTRAINT members_full_name_not_blank CHECK (btrim(full_name) <> ''),
    CONSTRAINT members_email_not_blank CHECK (email IS NULL OR btrim(email) <> ''),
    CONSTRAINT members_email_format CHECK (
        email IS NULL OR email ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'
    )
);
```

Audit trigger, `schema.sql:106-146`:

```sql
CREATE TABLE loan_audit (
    audit_id BIGSERIAL PRIMARY KEY,
    loan_id INTEGER NOT NULL,
    action VARCHAR(10) NOT NULL CHECK (action IN ('INSERT', 'UPDATE', 'DELETE')),
    old_status VARCHAR(20),
    new_status VARCHAR(20),
    old_return_date DATE,
    new_return_date DATE,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    changed_by TEXT NOT NULL DEFAULT current_user
);

CREATE OR REPLACE FUNCTION log_loan_change()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        INSERT INTO loan_audit (loan_id, action, old_status, new_status, old_return_date, new_return_date)
        VALUES (NEW.loan_id, 'INSERT', NULL, NEW.status, NULL, NEW.return_date);
        RETURN NEW;
    ELSIF TG_OP = 'UPDATE' THEN
        IF OLD.status IS DISTINCT FROM NEW.status
                OR OLD.return_date IS DISTINCT FROM NEW.return_date THEN
            INSERT INTO loan_audit (loan_id, action, old_status, new_status, old_return_date, new_return_date)
            VALUES (NEW.loan_id, 'UPDATE', OLD.status, NEW.status, OLD.return_date, NEW.return_date);
        END IF;
        RETURN NEW;
    ELSE
        INSERT INTO loan_audit (loan_id, action, old_status, new_status, old_return_date, new_return_date)
        VALUES (OLD.loan_id, 'DELETE', OLD.status, NULL, OLD.return_date, NULL);
        RETURN OLD;
    END IF;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_loans_audit
    AFTER INSERT OR UPDATE OR DELETE ON loans
    FOR EACH ROW EXECUTE FUNCTION log_loan_change();
```

Index tối ưu, `schema.sql:148-172`:

```sql
CREATE INDEX idx_books_isbn_lower ON books(LOWER(isbn));
CREATE INDEX idx_members_code_lower ON members(LOWER(member_code));
CREATE UNIQUE INDEX idx_loans_active_partial_unique ON loans(copy_id) WHERE return_date IS NULL;
CREATE INDEX idx_loan_audit_loan_id_changed_at ON loan_audit(loan_id, changed_at DESC);
```

Migration cho database đang có dữ liệu, `defense-upgrade.sql:1-142`:

```powershell
psql -h 127.0.0.1 -p 5432 -U library_app -d library_db `
  -v ON_ERROR_STOP=1 -f src/main/resources/db/defense-upgrade.sql
```

Script dùng `BEGIN`, `CREATE TABLE IF NOT EXISTS`, `DROP TRIGGER IF EXISTS`, `DO $$ ... $$` để kiểm tra constraint trước khi `ADD`, và `CREATE INDEX IF NOT EXISTS`; chạy lại không tạo trùng. Nếu dữ liệu cũ vi phạm constraint, transaction rollback và psql báo lỗi.

### 9.3 Luồng JDBC trong LMS

```text
Browser
  -> Servlet Controller
  -> Service (validation + transaction)
  -> DAO interface
  -> JDBC DAO (PreparedStatement, ResultSet)
  -> PostgreSQL 16 (CHECK/FK, trigger audit, index)
```

- Controller không viết SQL.
- Service mở transaction, gọi một hoặc nhiều DAO.
- DAO nhận `Connection` từ service, không tự commit/rollback/close.
- 9 DAO: Author, BookAuthor, BookCopy, Book, Category, Dashboard, Loan, Member, Publisher.
- Mượn/trả dùng `SELECT ... FOR UPDATE` để khóa bản ghi trước khi kiểm tra trạng thái.
- Các giá trị người dùng được bind qua `?`; không ghép trực tiếp input vào SQL.
- CHECK/FK là lớp chặn cuối nếu Service bị bỏ qua hoặc có race condition; partial unique index `idx_loans_active_partial_unique` bảo đảm mỗi bản sao chỉ có tối đa một phiếu đang mượn.
- Trigger `trg_loans_audit` ghi INSERT/UPDATE/DELETE của `loans` vào `loan_audit`; UPDATE chỉ ghi khi `status` hoặc `return_date` thay đổi.
- `loan_audit.loan_id` cố ý không có FK tới `loans` để giữ lịch sử khi phiếu mượn bị xóa.
- `schema.sql` dùng cho database mới (drop/create); `seed.sql` nạp dữ liệu demo; `defense-upgrade.sql` dùng một lần cho database đang có dữ liệu và có thể chạy lại.
- Trigger và function viết bằng PL/pgSQL của PostgreSQL, không phải Java; Java chỉ gọi JDBC để đọc/ghi các bảng liên quan.

### 9.4 Câu hỏi giảng viên có thể hỏi

**Hỏi: Luồng JDBC của một request mượn sách diễn ra thế nào?**

Trả lời: Servlet đọc parameter → `LoanServiceImpl.borrowBook` mở transaction → khóa copy/loan bằng `FOR UPDATE` → kiểm tra trạng thái → insert loan và update copy → commit; lỗi thì rollback, cuối cùng đóng connection.

**Hỏi: Vì sao dùng `PreparedStatement`?**

Trả lời: Bind tham số an toàn, giảm SQL injection, tái sử dụng câu SQL và xử lý kiểu dữ liệu rõ ràng.

**Hỏi: Transaction nằm ở đâu?**

Trả lời: Ở service, qua `TransactionManager`. Service gọi `begin`, `commit`, `rollback`; DAO chỉ nhận connection.

**Hỏi: Vì sao dùng `FOR UPDATE`?**

Trả lời: Khóa dòng copy/loan trong transaction để tránh hai request đồng thời mượn cùng một bản sao hoặc trả cùng một phiếu.

**Hỏi: Connection có bị rò rỉ không?**

Trả lời: Trong luồng transaction (mượn/trả, tạo/sửa/xóa), Connection được đóng trong `finally`; các luồng đọc dùng try-with-resources (`try (Connection ...)`). JDBC DAO dùng try-with-resources cho `PreparedStatement`/`ResultSet`.

**Hỏi: Dự án có dùng ORM không?**

Trả lời: Không. Toàn bộ SQL viết tay bằng JDBC thuần; không có Hibernate/JPA.

**Hỏi: `SQLState` dùng để làm gì?**

Trả lời: `DataAccessException` giữ `SQLState`; `SqlStateMapper` phân biệt unique violation `23505`, foreign-key `23503`, check violation `23514` để trả thông báo phù hợp.

**Hỏi: Service đã validate rồi, vì sao còn CHECK constraint?**

Trả lời: Defense in depth. Service bảo vệ luồng ứng dụng; CHECK bảo vệ dữ liệu khi có script SQL, import, công cụ khác hoặc lỗi lập trình đi thẳng vào database. DB cũng là nơi kiểm tra cuối khi nhiều request chạy đồng thời.

**Hỏi: Audit trigger có phải Java không?**

Trả lời: Không. Đây là PL/pgSQL trong PostgreSQL (`log_loan_change`, `trg_loans_audit`). Java tương tác qua JDBC; không nên trình bày trigger như code Java.

**Hỏi: Vì sao `loan_audit` không có khóa ngoại tới `loans`?**

Trả lời: Để giữ lịch sử sau khi phiếu mượn bị xóa. Nếu có FK, xóa loan sẽ kéo theo hoặc chặn audit; bảng audit là append-only, không phụ thuộc sự tồn tại của loan hiện tại.

**Hỏi: Trigger ghi những gì và có làm chậm không?**

Trả lời: Ghi INSERT, UPDATE (chỉ khi `status`/`return_date` đổi), DELETE; mỗi thay đổi là một insert nhỏ vào `loan_audit`, có index cho truy vấn theo loan/thời gian. Đây là trade-off có chủ ý để có audit trail; với LMS quy mô nhỏ, chi phí chấp nhận được.

**Hỏi: Chạy `defense-upgrade.sql` có mất dữ liệu không?**

Trả lời: Không. Script chỉ thêm bảng/function/trigger/constraint/index, không drop bảng hay xóa dòng. Nếu dữ liệu cũ vi phạm constraint mới, transaction rollback và báo lỗi để xử lý trước; chạy lại an toàn.

**Hỏi: Index nào chống mượn trùng?**

Trả lời: `idx_loans_active_partial_unique` là unique index trên `loans(copy_id)` với điều kiện `return_date IS NULL`. Tầng ứng dụng vẫn dùng `FOR UPDATE`; index là lớp bảo vệ thứ hai nếu logic ứng dụng bị race.

---

## 10. Ma trận bằng chứng file → chương

| File/thư mục | Chương liên quan | Vai trò |
|---|---|---|
| `pom.xml` | 1, 9 | Java 17, Maven WAR, JDBC driver |
| `web.xml` | 1, 5, 8 | 13 servlet mapping, listener, filter |
| `config/AppConfig.java` | 2, 4 | Hằng số `14` ngày, SQLState, page size |
| `config/DatabaseConnection.java` | 6, 9 | Connection, đọc file mật khẩu |
| `config/AppStartupListener.java` | 1, 6, 9 | Load JDBC driver, log khởi động |
| `controller/BaseServlet.java` | 5, 6 | Inheritance, xử lý lỗi, forward/redirect |
| `controller/*Servlet.java` | 2, 5, 8 | HTTP input, điều phối service, view |
| `controller/RequestParams.java` | 2, 6, 7 | Parse input, generic enum method |
| `model/Book.java` | 4 | Class, object, encapsulation, `this` |
| `model/Page.java` | 7 | Generic, `ArrayList`, phân trang |
| `model/enums/*.java` | 6 | Enum trạng thái |
| `dao/*.java` | 5, 9 | 9 interface DAO |
| `dao/jdbc/*.java` | 5, 9 | 9 JDBC DAO, SQL, transaction resources |
| `exception/*.java` | 6 | Custom exception hierarchy |
| `service/*.java` | 5 | 4 service interface |
| `service/impl/*.java` | 5, 6, 9 | Nghiệp vụ, transaction |
| `service/policy/LoanPolicy.java` | 2, 3 | Tính hạn trả, quá hạn |
| `util/TransactionManager.java` | 6, 9 | Begin/commit/rollback/close |
| `util/SqlStateMapper.java` | 6, 9 | Phân loại SQLState |
| `resources/db/schema.sql` | 9 | Bảng, FK, 18 CHECK, audit trigger, 17 index (CREATE INDEX) |
| `resources/db/seed.sql` | 9 | Dữ liệu demo; truncate cả `loan_audit` |
| `resources/db/defense-upgrade.sql` | 9 | Migration idempotent cho database đang có dữ liệu |
| `WEB-INF/views/*.jsp` | 8 | 17 JSP, form, bảng, JSTL/EL, ARIA |
| `assets/js/app.js` | 8 | Event handling, validation, accessibility focus |
| `assets/css/app.css` | 8 | Responsive, dark mode, print, skip link, reduced motion |

---

## 11. Khoảng trống và rủi ro khi bảo vệ

| Nội dung | Thực tế trong source | Cách trả lời trung thực |
|---|---|---|
| `switch` | Không có | Dự án dùng `if/else` và enum; không nhận là có `switch` |
| Debug/JUnit | Không có `src/test`, không có JUnit | Có thể demo breakpoint IDE và log; không nhận là có test tự động |
| Lambda | 0 lần xuất hiện `->` | Chưa đáp ứng; có thể bổ sung bài tập riêng nếu được yêu cầu |
| Stream API | 0 lần `.stream()` | Chưa đáp ứng |
| File write (Java) | Không có `FileWriter`/`Files.write` | Chỉ có đọc file cấu hình; không nhận là có ghi file |
| Java Swing/JavaFX | Không có import | GUI là Web; nếu đề bắt buộc desktop thì chưa đáp ứng |
| Console I/O | Không có `Scanner`/`System.out` | Basic I/O là HTTP request/JSP; không nhận là console app |
| Unit test | Không có thư mục test | Đã chạy build và kiểm thử thủ công, nhưng không có JUnit trong repo |
| Audit trigger | PL/pgSQL trong PostgreSQL | Trình bày là kỹ thuật database; không nhận là code Java |
| Audit UI | Không có màn hình xem `loan_audit` | Chỉ kiểm tra bằng SQL; không nhận là có chức năng audit trên UI |
| Automated test | Không có JUnit/CI; SQL đã test thủ công trên PostgreSQL tạm | Không nhận là test tự động; có thể demo lệnh `psql` kiểm tra constraint/trigger |
| Accessibility audit | Có skip link/ARIA/focus; chưa có báo cáo axe/Lighthouse | Nói "cải thiện accessibility", không nói "đạt WCAG" |
| Migration tự động | `start-local.cmd` không tự chạy `defense-upgrade.sql` | Phải chạy script một lần; không nói database tự nâng cấp |

### Những câu không nên nói

- "Dự án đáp ứng 100% 9 chương." → Sai, vì còn Chương 3 và Chương 7 ở mức một phần.
- "Dự án dùng Java Swing/JavaFX." → Sai, không có import nào.
- "Dự án có Lambda/Stream." → Sai, source Java không có.
- "Dự án có ghi file." → Sai, chỉ đọc file cấu hình.
- "Dự án có `switch`." → Sai.
- "Dự án có JUnit." → Sai, không có `src/test`.
- "Audit trigger là code Java." → Sai, trigger/function là PL/pgSQL trong PostgreSQL.
- "Database tự nâng cấp khi chạy `start-local.cmd`." → Sai, phải chạy `defense-upgrade.sql` một lần.
- "Dự án đạt WCAG/accessibility đầy đủ." → Sai, mới có các cải tiến cơ bản và chưa audit bằng công cụ.

---

## 12. Kịch bản trình bày 5 phút

1. **Tổng quan**: LMS là web app Java 17, Maven WAR, Tomcat 10.1, PostgreSQL 16.
2. **Kiến trúc**: JSP → Servlet → Service → DAO → JDBC → PostgreSQL (constraints, audit trigger, index).
3. **OOP**: mở `Book`, `Member`, `Loan`; chỉ ra private field, constructor, getter/setter.
4. **Kế thừa/interface**: mở `BaseServlet`, `BookDAO`, `JdbcBookDAO`, `BookServiceImpl`; giải thích polymorphism.
5. **Exception/enum**: mở `ValidationException`, `BusinessRuleException`, `CopyStatus`; map lỗi sang HTTP 400/404/409/500.
6. **Generic**: mở `Page<T>`; giải thích `Page<Book>`, `Page<Member>`, `Page<Loan>`.
7. **GUI**: mở `books/list.jsp`, `books/form.jsp`, `app.js`, `app.css`; chỉ ra form, bảng, event, responsive, skip link/ARIA và validation nhiều lớp.
8. **JDBC**: mở `JdbcBookDAO`, `JdbcLoanDAO`, `TransactionManager`, `schema.sql`; giải thích `PreparedStatement`, `ResultSet`, transaction, `FOR UPDATE`, CHECK/FK, audit trigger và `defense-upgrade.sql`.
9. **Trung thực về khoảng trống**: nêu rõ không có `switch`, lambda, Swing/JavaFX, ghi file; audit trigger là PL/pgSQL, migration phải chạy tay, chưa có JUnit/WCAG audit. Đây là giới hạn phạm vi, không phải lỗi che giấu.

---

## 13. Phụ lục - Lệnh kiểm tra

Các lệnh dưới đây chạy trong PowerShell tại thư mục gốc dự án.

```powershell
# Đếm file Java
(Get-ChildItem 'src\main\java' -Recurse -Filter *.java).Count

# Đếm JSP
(Get-ChildItem 'src\main\webapp' -Recurse -Filter *.jsp).Count

# Tìm array declaration
Get-ChildItem 'src\main\java' -Recurse -Filter *.java |
    Select-String -Pattern '\b(String|int|long|double|boolean)\s*\[\]'

# Tìm switch
Get-ChildItem 'src\main\java' -Recurse -Filter *.java |
    Select-String -Pattern '\bswitch\s*\('

# Tìm lambda/stream
Get-ChildItem 'src\main\java' -Recurse -Filter *.java |
    Select-String -Pattern '->|\.stream\(|\.forEach\('

# Tìm ArrayList
Get-ChildItem 'src\main\java' -Recurse -Filter *.java |
    Select-String -Pattern 'ArrayList\s*<'

# Tìm File I/O
Get-ChildItem 'src\main\java' -Recurse -Filter *.java |
    Select-String -Pattern 'FileReader|FileWriter|BufferedReader|BufferedWriter|Files\.'

# Tìm Swing/JavaFX
Get-ChildItem 'src\main\java' -Recurse -Filter *.java |
    Select-String -Pattern 'javax\.swing|java\.awt|javafx'

# Tìm PreparedStatement
Get-ChildItem 'src\main\java\com\library\dao\jdbc' -Filter *.java |
    Select-String -Pattern 'PreparedStatement'

# Kiểm tra cú pháp JavaScript
node --check 'src\main\webapp\assets\js\app.js'

# Kiểm tra trigger audit (sau khi áp schema)
$env:PGPASSWORD = '<password>'
psql -h 127.0.0.1 -p 5432 -U library_app -d library_db `
    -c "SELECT tgname FROM pg_trigger WHERE tgrelid = 'loans'::regclass AND NOT tgisinternal;"

# Kiểm tra CHECK constraint của members/loans
psql -h 127.0.0.1 -p 5432 -U library_app -d library_db `
    -c "SELECT conname, conrelid::regclass AS table_name FROM pg_constraint WHERE conname LIKE 'members_%' OR conname LIKE 'loans_%' ORDER BY 1;"

# Kiểm tra index tìm kiếm/audit (15 idx_* + 2 ux_*)
psql -h 127.0.0.1 -p 5432 -U library_app -d library_db `
    -c "SELECT indexname FROM pg_indexes WHERE schemaname = 'public' AND (indexname LIKE 'idx_%' OR indexname LIKE 'ux_%') ORDER BY 1;"

# Nâng cấp database đang có dữ liệu (chạy một lần, có thể chạy lại)
psql -h 127.0.0.1 -p 5432 -U library_app -d library_db `
    -v ON_ERROR_STOP=1 -f src/main/resources/db/defense-upgrade.sql
```

### Thống kê tại thời điểm audit

| Chỉ số | Giá trị |
|---|---:|
| File Java | 74 |
| Package Java | 13 |
| JSP | 17 |
| Servlet mapping | 13 |
| DAO interface | 9 |
| JDBC DAO | 9 |
| Service interface | 4 |
| Service implementation | 4 |
| Enum | 3 |
| CHECK constraint trong `schema.sql` | 18 |
| Foreign key trong `schema.sql` | 7 |
| `CREATE INDEX` trong `schema.sql` | 17 |
| Trigger audit | 1 |
| `for` | 15 |
| `while` | 12 |
| `break` | 1 |
| `continue` | 2 |
| `switch` | 0 |
| Array declaration | 1 |
| `ArrayList<` | 31 |
| Lambda `->` | 0 |
| Stream `.stream(` | 0 |
| `PreparedStatement` | 72 |
| `ResultSet` | 62 |
| `try (` | 111 |
| `FOR UPDATE` | 6 |
| `.commit(` | 8 |
| `.rollback(` | 22 |

> Các con số trên là số lượt xuất hiện trong source, không phải số object runtime. Mục đích là định hướng kiểm chứng, không thay thế việc đọc code.

---

## 14. Kết luận

LMS có nền tảng tốt cho 9 chương:

- **Mạnh**: Java Overview, OOP, inheritance/interface, exception/enum, JDBC/transaction và lớp bảo vệ database (CHECK/FK, audit trigger, index).
- **Đáp ứng dạng Web**: GUI; chỉ đáp ứng nếu môn học chấp nhận JSP/HTML/CSS/JS thay cho Swing/JavaFX. UI có thêm validation, skip link, ARIA và focus management nhưng chưa audit WCAG đầy đủ.
- **Một phần**: Control Statements (thiếu `switch`, debug chưa có test) và Generic/Collection (có `Page<T>`, `ArrayList`, nhưng không có lambda/stream).
- **Không có**: Java desktop GUI, ghi file, console I/O, JUnit/CI. Audit trigger là PL/pgSQL, không phải Java.

Đây là bản đối chiếu trung thực để dùng khi ôn tập và bảo vệ. Không nên thêm code chỉ để "đủ chương"; nếu giảng viên yêu cầu phần còn thiếu, nên làm bài tập minh họa riêng hoặc bổ sung có kiểm soát, không ảnh hưởng nghiệp vụ LMS.
