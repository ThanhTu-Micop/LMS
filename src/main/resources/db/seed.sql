-- Seed data for the Library Management System (demo only).
-- Person 1: database / SQL.
-- WARNING: run only against library_db / library_test. Never run against real or production data.
-- Scale: 20 publishers, 12 categories, 30 authors, 85 books, 200 copies, 30 members, 150 loans.
-- Book titles and member names keep Vietnamese; publisher/category/author labels are ASCII or English.
-- Requires the current schema, including loan_audit (schema.sql or defense-upgrade.sql).
-- Loan dates are relative to CURRENT_DATE; copy status is derived from loan history.

BEGIN;
TRUNCATE book_authors, loans, book_copies, books, authors, publishers, categories, members, loan_audit RESTART IDENTITY CASCADE;

-- Publishers (ids 1-20)
INSERT INTO publishers (name) VALUES
  ('NXB Van Hoc'),
  ('NXB Kim Dong'),
  ('NXB Giao Duc Viet Nam'),
  ('NXB Khoa Hoc Ky Thuat'),
  ('NXB Tre'),
  ('NXB Phu Nu Viet Nam'),
  ('NXB Thong Tin va Truyen Thong'),
  ('NXB Tong hop TP.HCM'),
  ('NXB Lao Dong'),
  ('NXB Van hoa - Van nghe'),
  ('NXB Chinh tri Quoc gia Su that'),
  ('NXB Cong an Nhan dan'),
  ('O''Reilly Media'),
  ('Addison-Wesley Professional'),
  ('Pearson Education'),
  ('Manning Publications'),
  ('Springer'),
  ('Penguin Books'),
  ('HarperCollins'),
  ('Bloomsbury Publishing')
;

-- Categories (ids 1-12)
INSERT INTO categories (name) VALUES
  ('Tieu thuyet'),
  ('Khoa hoc'),
  ('Lich su'),
  ('Cong nghe thong tin'),
  ('Thieu nhi'),
  ('Tam ly hoc'),
  ('Kinh te'),
  ('Triet hoc'),
  ('Tho ca'),
  ('Khoa hoc vien tuong'),
  ('Hoi ky'),
  ('Nuoi day con')
;

-- Authors (ids 1-30)
INSERT INTO authors (name) VALUES
  ('Nguyen Nhat Anh'),
  ('Nam Cao'),
  ('Vu Trong Phung'),
  ('Nguyen Du'),
  ('Bao Ninh'),
  ('Duong Thu Huong'),
  ('Tran Dang Khoa'),
  ('To Hoai'),
  ('Nguyen Tuan'),
  ('Thach Lam'),
  ('Khai Hung'),
  ('Nhat Linh'),
  ('Vu Bang'),
  ('Nguyen Ngoc Tu'),
  ('Do Phan'),
  ('Isaac Asimov'),
  ('Robert C. Martin'),
  ('J.K. Rowling'),
  ('J.R.R. Tolkien'),
  ('George Orwell'),
  ('Ernest Hemingway'),
  ('Gabriel Garcia Marquez'),
  ('Stephen King'),
  ('Dan Brown'),
  ('Agatha Christie'),
  ('Jane Austen'),
  ('F. Scott Fitzgerald'),
  ('Martin Fowler'),
  ('Kent Beck'),
  ('Andrew Hunt')
;

-- Books (ids 1-85).
INSERT INTO books (isbn, title, publisher_id, category_id, publication_year) VALUES
  ('978-604-1-00001-8', 'Tôi thấy hoa vàng trên cỏ xanh', 1, 5, 2010),
  ('978-604-1-00002-5', 'Cho tôi xin một vé đi tuổi thơ', 5, 5, 2011),
  ('978-604-1-00003-2', 'Mắt biếc', 1, 1, 2006),
  ('978-604-1-00004-9', 'Cửa sổ ô màu hồng', 5, 5, 2012),
  ('978-604-1-00005-6', 'Kính voucher mùa nấm hương', 5, 5, 2013),
  ('978-604-1-00006-3', 'Đảo mộng', 1, 1, 2014),
  ('978-604-1-00007-0', 'Con chó nhỏ mang giẻ màu đỏ', 5, 5, 2015),
  ('978-604-1-00008-7', 'Chí Phèo', 1, 1, 1941),
  ('978-604-1-00009-4', 'Sống mòn', 1, 1, 1947),
  ('978-604-1-00010-0', 'Đời thừa', 1, 1, 1943),
  ('978-604-1-00011-7', 'Trăng sáng', 1, 10, 1943),
  ('978-604-1-00012-4', 'Số đỏ', 1, 1, 1936),
  ('978-604-1-00013-1', 'Làm đĩ', 1, 1, 1936),
  ('978-604-1-00014-8', 'Vỡ đê', 1, 1, 1936),
  ('978-604-1-00015-5', 'Giông tố', 1, 1, 1937),
  ('978-604-1-00016-2', 'Kỹ nghệ lấy Tây', 1, 1, 1937),
  ('978-604-1-00017-9', 'Truyện Kiều', 1, 10, 1813),
  ('978-604-1-00018-6', 'Văn chiêu hồn', 1, 10, 1792),
  ('978-604-1-00019-3', 'Nỗi buồn chiến tranh', 1, 11, 1991),
  ('978-604-1-00020-9', 'Thiên thần nhẹ bẫng', 1, 1, 1985),
  ('978-604-1-00021-6', 'Bên kia bờ ảo vọng', 1, 1, 1989),
  ('978-604-1-00022-3', 'Hương cây trong gió', 2, 10, 1968),
  ('978-604-1-00023-0', 'Góc sân và khoảng trời', 2, 10, 1966),
  ('978-604-1-00024-7', 'Dế mèn phiêu lưu ký', 2, 5, 1941),
  ('978-604-1-00025-4', 'O quê hương', 2, 1, 1948),
  ('978-604-1-00026-1', 'Nhà sách đầu ngõ', 5, 1, 2008),
  ('978-604-1-00027-8', 'Chữ người tử tù', 1, 1, 1938),
  ('978-604-1-00028-5', 'Vang bóng một thời', 1, 1, 1939),
  ('978-604-1-00029-2', 'Gió đầu mùa', 1, 5, 1937),
  ('978-604-1-00030-8', 'Hai đứa trẻ', 1, 1, 1937),
  ('978-604-1-00031-5', 'Những ngày mùa thu', 1, 1, 1937),
  ('978-604-1-00032-2', 'Nửa cánh xuân', 1, 1, 1934),
  ('978-604-1-00033-9', 'Đôi bạn tình', 1, 1, 1937),
  ('978-604-1-00034-6', 'Nắng thu', 1, 1, 1937),
  ('978-604-1-00035-3', 'Thương nhớ Mười Hai', 1, 11, 1952),
  ('978-604-1-00036-0', 'Cánh đồng bất tận', 5, 1, 2005),
  ('978-604-1-00037-7', 'Tạp văn Nguyễn Ngọc Tư', 5, 10, 2010),
  ('978-604-1-00038-4', 'Chuyện của đỡ', 5, 1, 2012),
  ('978-604-1-00039-1', 'Foundation', 18, 10, 1951),
  ('978-604-1-00040-7', 'Foundation and Empire', 18, 10, 1952),
  ('978-604-1-00041-4', 'Second Foundation', 18, 10, 1953),
  ('978-604-1-00042-1', 'I, Robot', 18, 10, 1950),
  ('978-604-1-00043-8', 'The Caves of Steel', 18, 10, 1954),
  ('978-604-1-00044-5', 'Clean Code', 14, 4, 2008),
  ('978-604-1-00045-2', 'Clean Architecture', 14, 4, 2017),
  ('978-604-1-00046-9', 'The Clean Coder', 14, 4, 2011),
  ('978-604-1-00047-6', 'Harry Potter and the Philosopher''s Stone', 20, 5, 1997),
  ('978-604-1-00048-3', 'Harry Potter and the Chamber of Secrets', 20, 5, 1998),
  ('978-604-1-00049-0', 'Harry Potter and the Prisoner of Azkaban', 20, 5, 1999),
  ('978-604-1-00050-6', 'Harry Potter and the Goblet of Fire', 20, 5, 2000),
  ('978-604-1-00051-3', 'Harry Potter and the Order of the Phoenix', 20, 5, 2003),
  ('978-604-1-00052-0', 'The Hobbit', 18, 10, 1937),
  ('978-604-1-00053-7', 'The Fellowship of the Ring', 18, 10, 1954),
  ('978-604-1-00054-4', 'The Two Towers', 18, 10, 1954),
  ('978-604-1-00055-1', 'The Return of the King', 18, 10, 1955),
  ('978-604-1-00056-8', 'The Silmarillion', 18, 10, 1977),
  ('978-604-1-00057-5', '1984', 18, 10, 1949),
  ('978-604-1-00058-2', 'Animal Farm', 18, 1, 1945),
  ('978-604-1-00059-9', 'The Old Man and the Sea', 18, 1, 1952),
  ('978-604-1-00060-5', 'A Farewell to Arms', 18, 1, 1929),
  ('978-604-1-00061-2', 'For Whom the Bell Tolls', 18, 1, 1940),
  ('978-604-1-00062-9', 'One Hundred Years of Solitude', 19, 1, 1967),
  ('978-604-1-00063-6', 'Love in the Time of Cholera', 19, 1, 1985),
  ('978-604-1-00064-3', 'The Shining', 19, 10, 1977),
  ('978-604-1-00065-0', 'IT', 19, 10, 1986),
  ('978-604-1-00066-7', 'Misery', 19, 10, 1987),
  ('978-604-1-00067-4', 'The Stand', 19, 10, 1978),
  ('978-604-1-00068-1', 'The Da Vinci Code', 19, 1, 2003),
  ('978-604-1-00069-8', 'Angels & Demons', 19, 1, 2000),
  ('978-604-1-00070-4', 'Inferno', 19, 1, 2013),
  ('978-604-1-00071-1', 'Murder on the Orient Express', 19, 1, 1934),
  ('978-604-1-00072-8', 'And Then There Were None', 19, 1, 1939),
  ('978-604-1-00073-5', 'Death on the Nile', 19, 1, 1937),
  ('978-604-1-00074-2', 'Pride and Prejudice', 19, 1, 1813),
  ('978-604-1-00075-9', 'Sense and Sensibility', 19, 1, 1811),
  ('978-604-1-00076-6', 'Emma', 19, 1, 1815),
  ('978-604-1-00077-3', 'The Great Gatsby', 19, 1, 1925),
  ('978-604-1-00078-0', 'Tender Is the Night', 19, 1, 1934),
  ('978-604-1-00079-7', 'Refactoring', 14, 4, 1999),
  ('978-604-1-00080-3', 'Patterns of Enterprise Application Architecture', 14, 4, 2002),
  ('978-604-1-00081-0', 'Analysis Patterns', 14, 4, 1996),
  ('978-604-1-00082-7', 'Test-Driven Development', 14, 4, 2002),
  ('978-604-1-00083-4', 'Extreme Programming Explained', 14, 4, 1999),
  ('978-604-1-00084-1', 'The Pragmatic Programmer', 14, 4, 1999),
  ('978-604-1-00085-8', 'Programming Ruby', 14, 4, 2000)
;

-- Book copies (ids 1-200). All start AVAILABLE; the final UPDATE derives
-- 30 BORROWED copies and 20 MAINTENANCE copies from the loan history.
INSERT INTO book_copies (book_id, copy_code, status) VALUES
  (1, 'CP0001', 'AVAILABLE'),
  (1, 'CP0002', 'AVAILABLE'),
  (1, 'CP0003', 'BORROWED'),
  (2, 'CP0004', 'BORROWED'),
  (2, 'CP0005', 'AVAILABLE'),
  (2, 'CP0006', 'BORROWED'),
  (3, 'CP0007', 'MAINTENANCE'),
  (3, 'CP0008', 'AVAILABLE'),
  (3, 'CP0009', 'AVAILABLE'),
  (4, 'CP0010', 'AVAILABLE'),
  (4, 'CP0011', 'AVAILABLE'),
  (4, 'CP0012', 'AVAILABLE'),
  (5, 'CP0013', 'AVAILABLE'),
  (5, 'CP0014', 'BORROWED'),
  (5, 'CP0015', 'AVAILABLE'),
  (6, 'CP0016', 'BORROWED'),
  (6, 'CP0017', 'AVAILABLE'),
  (6, 'CP0018', 'MAINTENANCE'),
  (7, 'CP0019', 'AVAILABLE'),
  (7, 'CP0020', 'AVAILABLE'),
  (7, 'CP0021', 'AVAILABLE'),
  (8, 'CP0022', 'AVAILABLE'),
  (8, 'CP0023', 'AVAILABLE'),
  (8, 'CP0024', 'AVAILABLE'),
  (9, 'CP0025', 'MAINTENANCE'),
  (9, 'CP0026', 'AVAILABLE'),
  (9, 'CP0027', 'AVAILABLE'),
  (10, 'CP0028', 'AVAILABLE'),
  (10, 'CP0029', 'MAINTENANCE'),
  (10, 'CP0030', 'AVAILABLE'),
  (11, 'CP0031', 'BORROWED'),
  (11, 'CP0032', 'MAINTENANCE'),
  (11, 'CP0033', 'AVAILABLE'),
  (12, 'CP0034', 'MAINTENANCE'),
  (12, 'CP0035', 'AVAILABLE'),
  (12, 'CP0036', 'AVAILABLE'),
  (13, 'CP0037', 'AVAILABLE'),
  (13, 'CP0038', 'AVAILABLE'),
  (13, 'CP0039', 'AVAILABLE'),
  (14, 'CP0040', 'AVAILABLE'),
  (14, 'CP0041', 'AVAILABLE'),
  (14, 'CP0042', 'AVAILABLE'),
  (15, 'CP0043', 'BORROWED'),
  (15, 'CP0044', 'AVAILABLE'),
  (15, 'CP0045', 'BORROWED'),
  (16, 'CP0046', 'BORROWED'),
  (16, 'CP0047', 'AVAILABLE'),
  (16, 'CP0048', 'BORROWED'),
  (17, 'CP0049', 'AVAILABLE'),
  (17, 'CP0050', 'AVAILABLE'),
  (17, 'CP0051', 'AVAILABLE'),
  (18, 'CP0052', 'AVAILABLE'),
  (18, 'CP0053', 'AVAILABLE'),
  (18, 'CP0054', 'AVAILABLE'),
  (19, 'CP0055', 'AVAILABLE'),
  (19, 'CP0056', 'AVAILABLE'),
  (19, 'CP0057', 'AVAILABLE'),
  (20, 'CP0058', 'AVAILABLE'),
  (20, 'CP0059', 'AVAILABLE'),
  (20, 'CP0060', 'MAINTENANCE'),
  (21, 'CP0061', 'AVAILABLE'),
  (21, 'CP0062', 'AVAILABLE'),
  (21, 'CP0063', 'AVAILABLE'),
  (22, 'CP0064', 'AVAILABLE'),
  (22, 'CP0065', 'BORROWED'),
  (22, 'CP0066', 'MAINTENANCE'),
  (23, 'CP0067', 'BORROWED'),
  (23, 'CP0068', 'AVAILABLE'),
  (23, 'CP0069', 'AVAILABLE'),
  (24, 'CP0070', 'AVAILABLE'),
  (24, 'CP0071', 'AVAILABLE'),
  (24, 'CP0072', 'AVAILABLE'),
  (25, 'CP0073', 'MAINTENANCE'),
  (25, 'CP0074', 'AVAILABLE'),
  (25, 'CP0075', 'AVAILABLE'),
  (26, 'CP0076', 'AVAILABLE'),
  (26, 'CP0077', 'BORROWED'),
  (26, 'CP0078', 'AVAILABLE'),
  (27, 'CP0079', 'AVAILABLE'),
  (27, 'CP0080', 'AVAILABLE'),
  (27, 'CP0081', 'MAINTENANCE'),
  (28, 'CP0082', 'AVAILABLE'),
  (28, 'CP0083', 'AVAILABLE'),
  (28, 'CP0084', 'AVAILABLE'),
  (29, 'CP0085', 'AVAILABLE'),
  (29, 'CP0086', 'AVAILABLE'),
  (29, 'CP0087', 'AVAILABLE'),
  (30, 'CP0088', 'AVAILABLE'),
  (30, 'CP0089', 'AVAILABLE'),
  (30, 'CP0090', 'AVAILABLE'),
  (31, 'CP0091', 'AVAILABLE'),
  (31, 'CP0092', 'AVAILABLE'),
  (32, 'CP0093', 'AVAILABLE'),
  (32, 'CP0094', 'AVAILABLE'),
  (33, 'CP0095', 'AVAILABLE'),
  (33, 'CP0096', 'AVAILABLE'),
  (34, 'CP0097', 'AVAILABLE'),
  (34, 'CP0098', 'AVAILABLE'),
  (35, 'CP0099', 'AVAILABLE'),
  (35, 'CP0100', 'AVAILABLE'),
  (36, 'CP0101', 'AVAILABLE'),
  (36, 'CP0102', 'BORROWED'),
  (37, 'CP0103', 'AVAILABLE'),
  (37, 'CP0104', 'AVAILABLE'),
  (38, 'CP0105', 'AVAILABLE'),
  (38, 'CP0106', 'AVAILABLE'),
  (39, 'CP0107', 'AVAILABLE'),
  (39, 'CP0108', 'AVAILABLE'),
  (40, 'CP0109', 'AVAILABLE'),
  (40, 'CP0110', 'AVAILABLE'),
  (41, 'CP0111', 'BORROWED'),
  (41, 'CP0112', 'BORROWED'),
  (42, 'CP0113', 'AVAILABLE'),
  (42, 'CP0114', 'AVAILABLE'),
  (43, 'CP0115', 'AVAILABLE'),
  (43, 'CP0116', 'AVAILABLE'),
  (44, 'CP0117', 'AVAILABLE'),
  (44, 'CP0118', 'AVAILABLE'),
  (45, 'CP0119', 'MAINTENANCE'),
  (45, 'CP0120', 'AVAILABLE'),
  (46, 'CP0121', 'AVAILABLE'),
  (46, 'CP0122', 'BORROWED'),
  (47, 'CP0123', 'AVAILABLE'),
  (47, 'CP0124', 'AVAILABLE'),
  (48, 'CP0125', 'AVAILABLE'),
  (48, 'CP0126', 'AVAILABLE'),
  (49, 'CP0127', 'BORROWED'),
  (49, 'CP0128', 'AVAILABLE'),
  (50, 'CP0129', 'BORROWED'),
  (50, 'CP0130', 'AVAILABLE'),
  (51, 'CP0131', 'BORROWED'),
  (51, 'CP0132', 'AVAILABLE'),
  (52, 'CP0133', 'AVAILABLE'),
  (52, 'CP0134', 'AVAILABLE'),
  (53, 'CP0135', 'MAINTENANCE'),
  (53, 'CP0136', 'AVAILABLE'),
  (54, 'CP0137', 'BORROWED'),
  (54, 'CP0138', 'AVAILABLE'),
  (55, 'CP0139', 'AVAILABLE'),
  (55, 'CP0140', 'MAINTENANCE'),
  (56, 'CP0141', 'AVAILABLE'),
  (56, 'CP0142', 'AVAILABLE'),
  (57, 'CP0143', 'AVAILABLE'),
  (57, 'CP0144', 'MAINTENANCE'),
  (58, 'CP0145', 'MAINTENANCE'),
  (58, 'CP0146', 'AVAILABLE'),
  (59, 'CP0147', 'AVAILABLE'),
  (59, 'CP0148', 'AVAILABLE'),
  (60, 'CP0149', 'AVAILABLE'),
  (60, 'CP0150', 'AVAILABLE'),
  (61, 'CP0151', 'AVAILABLE'),
  (61, 'CP0152', 'AVAILABLE'),
  (62, 'CP0153', 'AVAILABLE'),
  (62, 'CP0154', 'AVAILABLE'),
  (63, 'CP0155', 'AVAILABLE'),
  (63, 'CP0156', 'AVAILABLE'),
  (64, 'CP0157', 'AVAILABLE'),
  (64, 'CP0158', 'AVAILABLE'),
  (65, 'CP0159', 'BORROWED'),
  (65, 'CP0160', 'BORROWED'),
  (66, 'CP0161', 'MAINTENANCE'),
  (66, 'CP0162', 'AVAILABLE'),
  (67, 'CP0163', 'BORROWED'),
  (67, 'CP0164', 'AVAILABLE'),
  (68, 'CP0165', 'AVAILABLE'),
  (68, 'CP0166', 'AVAILABLE'),
  (69, 'CP0167', 'AVAILABLE'),
  (69, 'CP0168', 'BORROWED'),
  (70, 'CP0169', 'AVAILABLE'),
  (70, 'CP0170', 'AVAILABLE'),
  (71, 'CP0171', 'BORROWED'),
  (71, 'CP0172', 'AVAILABLE'),
  (72, 'CP0173', 'AVAILABLE'),
  (72, 'CP0174', 'AVAILABLE'),
  (73, 'CP0175', 'AVAILABLE'),
  (73, 'CP0176', 'AVAILABLE'),
  (74, 'CP0177', 'AVAILABLE'),
  (74, 'CP0178', 'AVAILABLE'),
  (75, 'CP0179', 'MAINTENANCE'),
  (75, 'CP0180', 'AVAILABLE'),
  (76, 'CP0181', 'AVAILABLE'),
  (76, 'CP0182', 'AVAILABLE'),
  (77, 'CP0183', 'AVAILABLE'),
  (77, 'CP0184', 'AVAILABLE'),
  (78, 'CP0185', 'AVAILABLE'),
  (78, 'CP0186', 'AVAILABLE'),
  (79, 'CP0187', 'BORROWED'),
  (79, 'CP0188', 'BORROWED'),
  (80, 'CP0189', 'AVAILABLE'),
  (80, 'CP0190', 'AVAILABLE'),
  (81, 'CP0191', 'AVAILABLE'),
  (81, 'CP0192', 'AVAILABLE'),
  (82, 'CP0193', 'MAINTENANCE'),
  (82, 'CP0194', 'BORROWED'),
  (83, 'CP0195', 'BORROWED'),
  (83, 'CP0196', 'MAINTENANCE'),
  (84, 'CP0197', 'AVAILABLE'),
  (84, 'CP0198', 'MAINTENANCE'),
  (85, 'CP0199', 'AVAILABLE'),
  (85, 'CP0200', 'AVAILABLE')
;

-- Members (ids 1-30): 25 ACTIVE, 5 INACTIVE
INSERT INTO members (member_code, full_name, email, status) VALUES
  ('M001', 'Nguyễn An', 'an.nguyen1@example.com', 'ACTIVE'),
  ('M002', 'Trần Bình', 'binh.tran2@example.com', 'ACTIVE'),
  ('M003', 'Lê Châu', 'chau.le3@example.com', 'ACTIVE'),
  ('M004', 'Phạm Dũng', 'dung.pham4@example.com', 'ACTIVE'),
  ('M005', 'Hoàng Giang', 'giang.hoang5@example.com', 'ACTIVE'),
  ('M006', 'Phan Hà', 'ha.phan6@example.com', 'ACTIVE'),
  ('M007', 'Vũ Hùng', 'hung.vu7@example.com', 'ACTIVE'),
  ('M008', 'Võ Khanh', 'khanh.vo8@example.com', 'ACTIVE'),
  ('M009', 'Đặng Lan', 'lan.dang9@example.com', 'ACTIVE'),
  ('M010', 'Bùi Linh', 'linh.bui10@example.com', 'ACTIVE'),
  ('M011', 'Đỗ Minh', 'minh.do11@example.com', 'ACTIVE'),
  ('M012', 'Hồ Nam', 'nam.ho12@example.com', 'ACTIVE'),
  ('M013', 'Ngô Ngọc', 'ngoc.ngo13@example.com', 'ACTIVE'),
  ('M014', 'Dương Oanh', 'oanh.duong14@example.com', 'ACTIVE'),
  ('M015', 'Lý Phúc', 'phuc.ly15@example.com', 'ACTIVE'),
  ('M016', 'Nguyễn Quân', 'quan.nguyen16@example.com', 'ACTIVE'),
  ('M017', 'Trần Quỳnh', 'quynh.tran17@example.com', 'ACTIVE'),
  ('M018', 'Lê Sơn', 'son.le18@example.com', 'ACTIVE'),
  ('M019', 'Phạm Thảo', 'thao.pham19@example.com', 'ACTIVE'),
  ('M020', 'Hoàng Trang', 'trang.hoang20@example.com', 'ACTIVE'),
  ('M021', 'Phan Tú', 'tu.phan21@example.com', 'ACTIVE'),
  ('M022', 'Vũ Vy', 'vy.vu22@example.com', 'ACTIVE'),
  ('M023', 'Võ Xuân', 'xuan.vo23@example.com', 'ACTIVE'),
  ('M024', 'Đặng Yến', 'yen.dang24@example.com', 'ACTIVE'),
  ('M025', 'Bùi Alice', 'alice.bui25@example.com', 'ACTIVE'),
  ('M026', 'Đỗ Bob', 'bob.do26@example.com', 'INACTIVE'),
  ('M027', 'Hồ Charlie', 'charlie.ho27@example.com', 'INACTIVE'),
  ('M028', 'Ngô David', 'david.ngo28@example.com', 'INACTIVE'),
  ('M029', 'Dương Eve', 'eve.duong29@example.com', 'INACTIVE'),
  ('M030', 'Lý Frank', 'frank.ly30@example.com', 'INACTIVE')
;

-- Loans (150 total: 30 ACTIVE, 120 RETURNED)
-- All due_date = loan_date + 14 (CHECK constraint honoured).
-- INACTIVE members only appear in RETURNED history.
INSERT INTO loans (copy_id, member_id, loan_date, due_date, return_date, status) VALUES
  (131, 23, CURRENT_DATE - 24, CURRENT_DATE - 10, NULL, 'ACTIVE'),
  (45, 19, CURRENT_DATE - 19, CURRENT_DATE - 5, NULL, 'ACTIVE'),
  (6, 19, CURRENT_DATE - 18, CURRENT_DATE - 4, NULL, 'ACTIVE'),
  (188, 4, CURRENT_DATE - 27, CURRENT_DATE - 13, NULL, 'ACTIVE'),
  (65, 22, CURRENT_DATE - 19, CURRENT_DATE - 5, NULL, 'ACTIVE'),
  (159, 12, CURRENT_DATE - 33, CURRENT_DATE - 19, NULL, 'ACTIVE'),
  (16, 4, CURRENT_DATE - 24, CURRENT_DATE - 10, NULL, 'ACTIVE'),
  (102, 6, CURRENT_DATE - 25, CURRENT_DATE - 11, NULL, 'ACTIVE'),
  (46, 20, CURRENT_DATE - 38, CURRENT_DATE - 24, NULL, 'ACTIVE'),
  (187, 15, CURRENT_DATE - 32, CURRENT_DATE - 18, NULL, 'ACTIVE'),
  (3, 7, CURRENT_DATE - 23, CURRENT_DATE - 9, NULL, 'ACTIVE'),
  (31, 19, CURRENT_DATE - 34, CURRENT_DATE - 20, NULL, 'ACTIVE'),
  (4, 7, CURRENT_DATE - 21, CURRENT_DATE - 7, NULL, 'ACTIVE'),
  (194, 2, CURRENT_DATE - 40, CURRENT_DATE - 26, NULL, 'ACTIVE'),
  (112, 23, CURRENT_DATE - 35, CURRENT_DATE - 21, NULL, 'ACTIVE'),
  (14, 25, CURRENT_DATE - 11, CURRENT_DATE + 3, NULL, 'ACTIVE'),
  (129, 24, CURRENT_DATE - 9, CURRENT_DATE + 5, NULL, 'ACTIVE'),
  (122, 21, CURRENT_DATE - 5, CURRENT_DATE + 9, NULL, 'ACTIVE'),
  (111, 6, CURRENT_DATE - 14, CURRENT_DATE, NULL, 'ACTIVE'),
  (67, 2, CURRENT_DATE - 9, CURRENT_DATE + 5, NULL, 'ACTIVE'),
  (137, 8, CURRENT_DATE - 14, CURRENT_DATE, NULL, 'ACTIVE'),
  (77, 3, CURRENT_DATE - 8, CURRENT_DATE + 6, NULL, 'ACTIVE'),
  (48, 1, CURRENT_DATE - 5, CURRENT_DATE + 9, NULL, 'ACTIVE'),
  (171, 25, CURRENT_DATE - 3, CURRENT_DATE + 11, NULL, 'ACTIVE'),
  (195, 1, CURRENT_DATE - 3, CURRENT_DATE + 11, NULL, 'ACTIVE'),
  (160, 11, CURRENT_DATE - 12, CURRENT_DATE + 2, NULL, 'ACTIVE'),
  (163, 8, CURRENT_DATE - 8, CURRENT_DATE + 6, NULL, 'ACTIVE'),
  (168, 8, CURRENT_DATE - 7, CURRENT_DATE + 7, NULL, 'ACTIVE'),
  (127, 10, CURRENT_DATE - 8, CURRENT_DATE + 6, NULL, 'ACTIVE'),
  (43, 11, CURRENT_DATE - 8, CURRENT_DATE + 6, NULL, 'ACTIVE'),
  (55, 4, CURRENT_DATE - 156, CURRENT_DATE - 142, CURRENT_DATE - 155, 'RETURNED'),
  (169, 11, CURRENT_DATE - 111, CURRENT_DATE - 97, CURRENT_DATE - 93, 'RETURNED'),
  (20, 18, CURRENT_DATE - 158, CURRENT_DATE - 144, CURRENT_DATE - 154, 'RETURNED'),
  (186, 25, CURRENT_DATE - 127, CURRENT_DATE - 113, CURRENT_DATE - 123, 'RETURNED'),
  (142, 2, CURRENT_DATE - 27, CURRENT_DATE - 13, CURRENT_DATE - 18, 'RETURNED'),
  (150, 9, CURRENT_DATE - 110, CURRENT_DATE - 96, CURRENT_DATE - 82, 'RETURNED'),
  (17, 16, CURRENT_DATE - 27, CURRENT_DATE - 13, CURRENT_DATE, 'RETURNED'),
  (143, 23, CURRENT_DATE - 108, CURRENT_DATE - 94, CURRENT_DATE - 102, 'RETURNED'),
  (72, 30, CURRENT_DATE - 191, CURRENT_DATE - 177, CURRENT_DATE - 184, 'RETURNED'),
  (44, 7, CURRENT_DATE - 187, CURRENT_DATE - 173, CURRENT_DATE - 184, 'RETURNED'),
  (118, 14, CURRENT_DATE - 107, CURRENT_DATE - 93, CURRENT_DATE - 83, 'RETURNED'),
  (68, 21, CURRENT_DATE - 160, CURRENT_DATE - 146, CURRENT_DATE - 132, 'RETURNED'),
  (95, 28, CURRENT_DATE - 121, CURRENT_DATE - 107, CURRENT_DATE - 102, 'RETURNED'),
  (89, 5, CURRENT_DATE - 56, CURRENT_DATE - 42, CURRENT_DATE - 27, 'RETURNED'),
  (177, 12, CURRENT_DATE - 77, CURRENT_DATE - 63, CURRENT_DATE - 50, 'RETURNED'),
  (36, 19, CURRENT_DATE - 58, CURRENT_DATE - 44, CURRENT_DATE - 33, 'RETURNED'),
  (54, 26, CURRENT_DATE - 62, CURRENT_DATE - 48, CURRENT_DATE - 34, 'RETURNED'),
  (183, 3, CURRENT_DATE - 122, CURRENT_DATE - 108, CURRENT_DATE - 122, 'RETURNED'),
  (149, 10, CURRENT_DATE - 62, CURRENT_DATE - 48, CURRENT_DATE - 39, 'RETURNED'),
  (101, 17, CURRENT_DATE - 102, CURRENT_DATE - 88, CURRENT_DATE - 77, 'RETURNED'),
  (5, 24, CURRENT_DATE - 122, CURRENT_DATE - 108, CURRENT_DATE - 97, 'RETURNED'),
  (115, 1, CURRENT_DATE - 188, CURRENT_DATE - 174, CURRENT_DATE - 161, 'RETURNED'),
  (173, 8, CURRENT_DATE - 80, CURRENT_DATE - 66, CURRENT_DATE - 72, 'RETURNED'),
  (148, 15, CURRENT_DATE - 57, CURRENT_DATE - 43, CURRENT_DATE - 32, 'RETURNED'),
  (136, 22, CURRENT_DATE - 196, CURRENT_DATE - 182, CURRENT_DATE - 193, 'RETURNED'),
  (130, 29, CURRENT_DATE - 114, CURRENT_DATE - 100, CURRENT_DATE - 87, 'RETURNED'),
  (170, 6, CURRENT_DATE - 26, CURRENT_DATE - 12, CURRENT_DATE, 'RETURNED'),
  (27, 13, CURRENT_DATE - 137, CURRENT_DATE - 123, CURRENT_DATE - 130, 'RETURNED'),
  (185, 20, CURRENT_DATE - 68, CURRENT_DATE - 54, CURRENT_DATE - 42, 'RETURNED'),
  (105, 27, CURRENT_DATE - 134, CURRENT_DATE - 120, CURRENT_DATE - 123, 'RETURNED'),
  (69, 4, CURRENT_DATE - 95, CURRENT_DATE - 81, CURRENT_DATE - 69, 'RETURNED'),
  (166, 11, CURRENT_DATE - 75, CURRENT_DATE - 61, CURRENT_DATE - 68, 'RETURNED'),
  (63, 18, CURRENT_DATE - 23, CURRENT_DATE - 9, CURRENT_DATE - 2, 'RETURNED'),
  (23, 25, CURRENT_DATE - 66, CURRENT_DATE - 52, CURRENT_DATE - 54, 'RETURNED'),
  (92, 2, CURRENT_DATE - 101, CURRENT_DATE - 87, CURRENT_DATE - 93, 'RETURNED'),
  (180, 9, CURRENT_DATE - 34, CURRENT_DATE - 20, CURRENT_DATE - 4, 'RETURNED'),
  (152, 16, CURRENT_DATE - 88, CURRENT_DATE - 74, CURRENT_DATE - 77, 'RETURNED'),
  (157, 23, CURRENT_DATE - 181, CURRENT_DATE - 167, CURRENT_DATE - 165, 'RETURNED'),
  (70, 30, CURRENT_DATE - 119, CURRENT_DATE - 105, CURRENT_DATE - 98, 'RETURNED'),
  (123, 7, CURRENT_DATE - 154, CURRENT_DATE - 140, CURRENT_DATE - 144, 'RETURNED'),
  (58, 14, CURRENT_DATE - 24, CURRENT_DATE - 10, CURRENT_DATE - 21, 'RETURNED'),
  (182, 21, CURRENT_DATE - 83, CURRENT_DATE - 69, CURRENT_DATE - 78, 'RETURNED'),
  (155, 28, CURRENT_DATE - 165, CURRENT_DATE - 151, CURRENT_DATE - 135, 'RETURNED'),
  (153, 5, CURRENT_DATE - 84, CURRENT_DATE - 70, CURRENT_DATE - 83, 'RETURNED'),
  (97, 12, CURRENT_DATE - 44, CURRENT_DATE - 30, CURRENT_DATE - 25, 'RETURNED'),
  (52, 19, CURRENT_DATE - 128, CURRENT_DATE - 114, CURRENT_DATE - 117, 'RETURNED'),
  (50, 26, CURRENT_DATE - 97, CURRENT_DATE - 83, CURRENT_DATE - 84, 'RETURNED'),
  (139, 3, CURRENT_DATE - 172, CURRENT_DATE - 158, CURRENT_DATE - 156, 'RETURNED'),
  (56, 10, CURRENT_DATE - 46, CURRENT_DATE - 32, CURRENT_DATE - 34, 'RETURNED'),
  (192, 17, CURRENT_DATE - 164, CURRENT_DATE - 150, CURRENT_DATE - 158, 'RETURNED'),
  (35, 24, CURRENT_DATE - 82, CURRENT_DATE - 68, CURRENT_DATE - 81, 'RETURNED'),
  (96, 1, CURRENT_DATE - 198, CURRENT_DATE - 184, CURRENT_DATE - 185, 'RETURNED'),
  (24, 8, CURRENT_DATE - 17, CURRENT_DATE - 3, CURRENT_DATE - 1, 'RETURNED'),
  (113, 15, CURRENT_DATE - 154, CURRENT_DATE - 140, CURRENT_DATE - 133, 'RETURNED'),
  (147, 22, CURRENT_DATE - 201, CURRENT_DATE - 187, CURRENT_DATE - 171, 'RETURNED'),
  (178, 29, CURRENT_DATE - 188, CURRENT_DATE - 174, CURRENT_DATE - 182, 'RETURNED'),
  (28, 6, CURRENT_DATE - 110, CURRENT_DATE - 96, CURRENT_DATE - 97, 'RETURNED'),
  (184, 13, CURRENT_DATE - 34, CURRENT_DATE - 20, CURRENT_DATE - 4, 'RETURNED'),
  (84, 20, CURRENT_DATE - 187, CURRENT_DATE - 173, CURRENT_DATE - 158, 'RETURNED'),
  (39, 27, CURRENT_DATE - 101, CURRENT_DATE - 87, CURRENT_DATE - 82, 'RETURNED'),
  (199, 4, CURRENT_DATE - 97, CURRENT_DATE - 83, CURRENT_DATE - 76, 'RETURNED'),
  (41, 11, CURRENT_DATE - 48, CURRENT_DATE - 34, CURRENT_DATE - 25, 'RETURNED'),
  (8, 18, CURRENT_DATE - 93, CURRENT_DATE - 79, CURRENT_DATE - 77, 'RETURNED'),
  (172, 25, CURRENT_DATE - 96, CURRENT_DATE - 82, CURRENT_DATE - 75, 'RETURNED'),
  (82, 2, CURRENT_DATE - 121, CURRENT_DATE - 107, CURRENT_DATE - 111, 'RETURNED'),
  (2, 9, CURRENT_DATE - 120, CURRENT_DATE - 106, CURRENT_DATE - 98, 'RETURNED'),
  (13, 16, CURRENT_DATE - 92, CURRENT_DATE - 78, CURRENT_DATE - 75, 'RETURNED'),
  (94, 23, CURRENT_DATE - 49, CURRENT_DATE - 35, CURRENT_DATE - 43, 'RETURNED'),
  (71, 30, CURRENT_DATE - 124, CURRENT_DATE - 110, CURRENT_DATE - 103, 'RETURNED'),
  (49, 7, CURRENT_DATE - 114, CURRENT_DATE - 100, CURRENT_DATE - 93, 'RETURNED'),
  (22, 14, CURRENT_DATE - 61, CURRENT_DATE - 47, CURRENT_DATE - 42, 'RETURNED'),
  (61, 21, CURRENT_DATE - 162, CURRENT_DATE - 148, CURRENT_DATE - 153, 'RETURNED'),
  (99, 28, CURRENT_DATE - 120, CURRENT_DATE - 106, CURRENT_DATE - 103, 'RETURNED'),
  (200, 5, CURRENT_DATE - 17, CURRENT_DATE - 3, CURRENT_DATE - 8, 'RETURNED'),
  (91, 12, CURRENT_DATE - 90, CURRENT_DATE - 76, CURRENT_DATE - 84, 'RETURNED'),
  (33, 19, CURRENT_DATE - 127, CURRENT_DATE - 113, CURRENT_DATE - 102, 'RETURNED'),
  (40, 26, CURRENT_DATE - 165, CURRENT_DATE - 151, CURRENT_DATE - 146, 'RETURNED'),
  (125, 3, CURRENT_DATE - 184, CURRENT_DATE - 170, CURRENT_DATE - 174, 'RETURNED'),
  (80, 10, CURRENT_DATE - 136, CURRENT_DATE - 122, CURRENT_DATE - 122, 'RETURNED'),
  (103, 17, CURRENT_DATE - 130, CURRENT_DATE - 116, CURRENT_DATE - 109, 'RETURNED'),
  (107, 24, CURRENT_DATE - 71, CURRENT_DATE - 57, CURRENT_DATE - 55, 'RETURNED'),
  (64, 1, CURRENT_DATE - 138, CURRENT_DATE - 124, CURRENT_DATE - 113, 'RETURNED'),
  (154, 8, CURRENT_DATE - 60, CURRENT_DATE - 46, CURRENT_DATE - 39, 'RETURNED'),
  (93, 15, CURRENT_DATE - 38, CURRENT_DATE - 24, CURRENT_DATE - 29, 'RETURNED'),
  (9, 22, CURRENT_DATE - 148, CURRENT_DATE - 134, CURRENT_DATE - 127, 'RETURNED'),
  (132, 29, CURRENT_DATE - 179, CURRENT_DATE - 165, CURRENT_DATE - 160, 'RETURNED'),
  (164, 6, CURRENT_DATE - 102, CURRENT_DATE - 88, CURRENT_DATE - 100, 'RETURNED'),
  (38, 13, CURRENT_DATE - 77, CURRENT_DATE - 63, CURRENT_DATE - 56, 'RETURNED'),
  (86, 20, CURRENT_DATE - 96, CURRENT_DATE - 82, CURRENT_DATE - 89, 'RETURNED'),
  (156, 27, CURRENT_DATE - 67, CURRENT_DATE - 53, CURRENT_DATE - 63, 'RETURNED'),
  (62, 4, CURRENT_DATE - 23, CURRENT_DATE - 9, CURRENT_DATE - 22, 'RETURNED'),
  (37, 11, CURRENT_DATE - 79, CURRENT_DATE - 65, CURRENT_DATE - 64, 'RETURNED'),
  (191, 18, CURRENT_DATE - 173, CURRENT_DATE - 159, CURRENT_DATE - 146, 'RETURNED'),
  (181, 25, CURRENT_DATE - 35, CURRENT_DATE - 21, CURRENT_DATE - 21, 'RETURNED'),
  (90, 2, CURRENT_DATE - 123, CURRENT_DATE - 109, CURRENT_DATE - 95, 'RETURNED'),
  (12, 9, CURRENT_DATE - 178, CURRENT_DATE - 164, CURRENT_DATE - 160, 'RETURNED'),
  (167, 16, CURRENT_DATE - 66, CURRENT_DATE - 52, CURRENT_DATE - 44, 'RETURNED'),
  (15, 23, CURRENT_DATE - 195, CURRENT_DATE - 181, CURRENT_DATE - 183, 'RETURNED'),
  (79, 30, CURRENT_DATE - 143, CURRENT_DATE - 129, CURRENT_DATE - 131, 'RETURNED'),
  (124, 7, CURRENT_DATE - 79, CURRENT_DATE - 65, CURRENT_DATE - 75, 'RETURNED'),
  (26, 14, CURRENT_DATE - 184, CURRENT_DATE - 170, CURRENT_DATE - 162, 'RETURNED'),
  (151, 21, CURRENT_DATE - 18, CURRENT_DATE - 4, CURRENT_DATE, 'RETURNED'),
  (78, 28, CURRENT_DATE - 44, CURRENT_DATE - 30, CURRENT_DATE - 20, 'RETURNED'),
  (74, 5, CURRENT_DATE - 125, CURRENT_DATE - 111, CURRENT_DATE - 118, 'RETURNED'),
  (133, 12, CURRENT_DATE - 62, CURRENT_DATE - 48, CURRENT_DATE - 37, 'RETURNED'),
  (10, 19, CURRENT_DATE - 195, CURRENT_DATE - 181, CURRENT_DATE - 179, 'RETURNED'),
  (128, 26, CURRENT_DATE - 135, CURRENT_DATE - 121, CURRENT_DATE - 134, 'RETURNED'),
  (51, 3, CURRENT_DATE - 159, CURRENT_DATE - 145, CURRENT_DATE - 152, 'RETURNED'),
  (110, 10, CURRENT_DATE - 48, CURRENT_DATE - 34, CURRENT_DATE - 34, 'RETURNED'),
  (175, 17, CURRENT_DATE - 51, CURRENT_DATE - 37, CURRENT_DATE - 26, 'RETURNED'),
  (83, 24, CURRENT_DATE - 135, CURRENT_DATE - 121, CURRENT_DATE - 114, 'RETURNED'),
  (109, 1, CURRENT_DATE - 152, CURRENT_DATE - 138, CURRENT_DATE - 135, 'RETURNED'),
  (88, 8, CURRENT_DATE - 169, CURRENT_DATE - 155, CURRENT_DATE - 159, 'RETURNED'),
  (11, 15, CURRENT_DATE - 130, CURRENT_DATE - 116, CURRENT_DATE - 111, 'RETURNED'),
  (190, 22, CURRENT_DATE - 201, CURRENT_DATE - 187, CURRENT_DATE - 173, 'RETURNED'),
  (47, 29, CURRENT_DATE - 146, CURRENT_DATE - 132, CURRENT_DATE - 133, 'RETURNED'),
  (30, 6, CURRENT_DATE - 157, CURRENT_DATE - 143, CURRENT_DATE - 143, 'RETURNED'),
  (176, 13, CURRENT_DATE - 57, CURRENT_DATE - 43, CURRENT_DATE - 34, 'RETURNED'),
  (75, 20, CURRENT_DATE - 138, CURRENT_DATE - 124, CURRENT_DATE - 124, 'RETURNED'),
  (106, 27, CURRENT_DATE - 83, CURRENT_DATE - 69, CURRENT_DATE - 59, 'RETURNED')
;

-- Copy status is derived from loan history so the demo stays consistent:
-- copies with an active loan are BORROWED; 20 other copies are under MAINTENANCE.
UPDATE book_copies SET status = 'AVAILABLE';
UPDATE book_copies
SET status = 'BORROWED'
WHERE copy_id IN (SELECT copy_id FROM loans WHERE return_date IS NULL);
UPDATE book_copies
SET status = 'MAINTENANCE'
WHERE copy_id IN (
    SELECT copy_id FROM book_copies
    WHERE status = 'AVAILABLE'
    ORDER BY copy_id
    LIMIT 20
);

-- Book authors (many-to-many)
INSERT INTO book_authors (book_id, author_id) VALUES
  (1, 1), -- Tôi thấy hoa vàng trên cỏ xanh -> Nguyen Nhat Anh
  (2, 1), -- Cho tôi xin một vé đi tuổi thơ -> Nguyen Nhat Anh
  (3, 1), -- Mắt biếc -> Nguyen Nhat Anh
  (4, 1), -- Cửa sổ ô màu hồng -> Nguyen Nhat Anh
  (5, 1), -- Kính voucher mùa nấm hương -> Nguyen Nhat Anh
  (6, 1), -- Đảo mộng -> Nguyen Nhat Anh
  (7, 1), -- Con chó nhỏ mang giẻ màu đỏ -> Nguyen Nhat Anh
  (8, 2), -- Chí Phèo -> Nam Cao
  (9, 2), -- Sống mòn -> Nam Cao
  (10, 2), -- Đời thừa -> Nam Cao
  (11, 2), -- Trăng sáng -> Nam Cao
  (12, 3), -- Số đỏ -> Vu Trong Phung
  (13, 3), -- Làm đĩ -> Vu Trong Phung
  (14, 3), -- Vỡ đê -> Vu Trong Phung
  (15, 3), -- Giông tố -> Vu Trong Phung
  (16, 3), -- Kỹ nghệ lấy Tây -> Vu Trong Phung
  (17, 4), -- Truyện Kiều -> Nguyen Du
  (18, 4), -- Văn chiêu hồn -> Nguyen Du
  (19, 5), -- Nỗi buồn chiến tranh -> Bao Ninh
  (20, 6), -- Thiên thần nhẹ bẫng -> Duong Thu Huong
  (21, 6), -- Bên kia bờ ảo vọng -> Duong Thu Huong
  (22, 7), -- Hương cây trong gió -> Tran Dang Khoa
  (23, 7), -- Góc sân và khoảng trời -> Tran Dang Khoa
  (24, 8), -- Dế mèn phiêu lưu ký -> To Hoai
  (25, 8), -- O quê hương -> To Hoai
  (26, 8), -- Nhà sách đầu ngõ -> To Hoai
  (27, 9), -- Chữ người tử tù -> Nguyen Tuan
  (28, 9), -- Vang bóng một thời -> Nguyen Tuan
  (29, 10), -- Gió đầu mùa -> Thach Lam
  (30, 10), -- Hai đứa trẻ -> Thach Lam
  (31, 10), -- Những ngày mùa thu -> Thach Lam
  (32, 11), -- Nửa cánh xuân -> Khai Hung
  (33, 12), -- Đôi bạn tình -> Nhat Linh
  (34, 12), -- Nắng thu -> Nhat Linh
  (35, 13), -- Thương nhớ Mười Hai -> Vu Bang
  (36, 14), -- Cánh đồng bất tận -> Nguyen Ngoc Tu
  (37, 14), -- Tạp văn Nguyễn Ngọc Tư -> Nguyen Ngoc Tu
  (38, 15), -- Chuyện của đỡ -> Do Phan
  (39, 16), -- Foundation -> Isaac Asimov
  (40, 16), -- Foundation and Empire -> Isaac Asimov
  (41, 16), -- Second Foundation -> Isaac Asimov
  (42, 16), -- I, Robot -> Isaac Asimov
  (43, 16), -- The Caves of Steel -> Isaac Asimov
  (44, 17), -- Clean Code -> Robert C. Martin
  (45, 17), -- Clean Architecture -> Robert C. Martin
  (46, 17), -- The Clean Coder -> Robert C. Martin
  (47, 18), -- Harry Potter and the Philosopher's Stone -> J.K. Rowling
  (48, 18), -- Harry Potter and the Chamber of Secrets -> J.K. Rowling
  (49, 18), -- Harry Potter and the Prisoner of Azkaban -> J.K. Rowling
  (50, 18), -- Harry Potter and the Goblet of Fire -> J.K. Rowling
  (51, 18), -- Harry Potter and the Order of the Phoenix -> J.K. Rowling
  (52, 19), -- The Hobbit -> J.R.R. Tolkien
  (53, 19), -- The Fellowship of the Ring -> J.R.R. Tolkien
  (54, 19), -- The Two Towers -> J.R.R. Tolkien
  (55, 19), -- The Return of the King -> J.R.R. Tolkien
  (56, 19), -- The Silmarillion -> J.R.R. Tolkien
  (57, 20), -- 1984 -> George Orwell
  (58, 20), -- Animal Farm -> George Orwell
  (59, 21), -- The Old Man and the Sea -> Ernest Hemingway
  (60, 21), -- A Farewell to Arms -> Ernest Hemingway
  (61, 21), -- For Whom the Bell Tolls -> Ernest Hemingway
  (62, 22), -- One Hundred Years of Solitude -> Gabriel Garcia Marquez
  (63, 22), -- Love in the Time of Cholera -> Gabriel Garcia Marquez
  (64, 23), -- The Shining -> Stephen King
  (65, 23), -- IT -> Stephen King
  (66, 23), -- Misery -> Stephen King
  (67, 23), -- The Stand -> Stephen King
  (68, 24), -- The Da Vinci Code -> Dan Brown
  (69, 24), -- Angels & Demons -> Dan Brown
  (70, 24), -- Inferno -> Dan Brown
  (71, 25), -- Murder on the Orient Express -> Agatha Christie
  (72, 25), -- And Then There Were None -> Agatha Christie
  (73, 25), -- Death on the Nile -> Agatha Christie
  (74, 26), -- Pride and Prejudice -> Jane Austen
  (75, 26), -- Sense and Sensibility -> Jane Austen
  (76, 26), -- Emma -> Jane Austen
  (77, 27), -- The Great Gatsby -> F. Scott Fitzgerald
  (78, 27), -- Tender Is the Night -> F. Scott Fitzgerald
  (79, 28), -- Refactoring -> Martin Fowler
  (79, 29), -- Refactoring -> Kent Beck
  (80, 28), -- Patterns of Enterprise Application Architecture -> Martin Fowler
  (81, 28), -- Analysis Patterns -> Martin Fowler
  (82, 29), -- Test-Driven Development -> Kent Beck
  (83, 29), -- Extreme Programming Explained -> Kent Beck
  (84, 30), -- The Pragmatic Programmer -> Andrew Hunt
  (85, 30) -- Programming Ruby -> Andrew Hunt
;

COMMIT;

-- Summary:
--   publishers: 20
--   categories: 12
--   authors:    30
--   books:      85
--   copies:     200  (AVAILABLE 150, BORROWED 30, MAINTENANCE 20)
--   members:    30  (ACTIVE 25, INACTIVE 5)
--   loans:      150  (ACTIVE 30, RETURNED 120)
--   book_authors: 86
--   loan_audit: 150  (generated by trg_loans_audit)
