# BlueMoon – Quản lý cư dân & thu phí chung cư (Nhóm 12, IT3180)

Bản **0.4.0-sprint4** (bản nháp chờ nhóm rà soát):
- Sprint 1: US-001…US-006 (đăng ký/duyệt tài khoản, đăng nhập/đăng xuất, đổi mật khẩu, hồ sơ cá nhân, phân quyền, quản lý hộ dân – căn hộ).
- Sprint 2: US-007 nhân khẩu, US-008 biến động & hộ tại ngày D, US-009 tạm trú/tạm vắng, US-011 biểu phí bắt buộc (MH-01), US-012 đợt đóng góp tự nguyện (MH-02).
- Sprint 3: US-013 lập khoản phải thu theo kỳ (MH-03), US-014 phát hành thông báo (MH-04), US-015 thu phí bắt buộc (MH-05), US-016 ghi nhận đóng góp tự nguyện (MH-06), phiếu thu (MH-07), quyền mới THU_TIEN (mapping đề xuất).
- Sprint 4: US-010 báo cáo dân cư (GUI-14), US-017 tra cứu khoản thu và lịch sử (MH-08), US-018 thống kê phí bắt buộc (MH-09), US-019 thống kê đóng góp tự nguyện (MH-10), US-020 xuất báo cáo thu phí XLSX; điểm sức khỏe `/api/v1/he-thong/suc-khoe`; **ứng dụng desktop JavaFX WebView** (thư mục `desktop/`, xem `desktop/README-desktop.md`).
- Quyết định Sprint 4 (D21–D25) đang ở trạng thái Proposed / Needs Lecturer Confirmation: `docs/thiet-ke/decision-log-sprint4.md`.

> Mã nguồn được viết mới cho Nhóm 12, theo bảng phân công Sprint 1. Bài mẫu Nhóm 13 chỉ dùng để tham khảo cấu trúc; không sao chép mã.

## Công nghệ
Java 17 · Spring Boot 3.3 (Web, Security, Data JPA, Validation) · JWT (jjwt 0.12) · MySQL 8 · HTML/CSS/JS thuần (phục vụ tĩnh bởi Spring) · springdoc-openapi (Swagger) · JUnit 5 + H2 cho kiểm thử · Postman/newman cho kiểm thử API.

## Chạy nhanh (≈ 10 phút trên máy sạch)
Yêu cầu: JDK 17+, Maven 3.9+, MySQL 8.

```bash
# 1. Tạo CSDL bluemoon_db và dữ liệu demo (script tự CREATE DATABASE)
mysql -u root -p < database/schema_sprint1.sql
mysql -u root -p < database/seed_sprint1.sql
mysql -u root -p < database/schema_sprint2.sql   # Sprint 2: nhân khẩu, biến động, tạm trú, biểu phí, đợt đóng góp
mysql -u root -p < database/seed_sprint2.sql     # 38 nhân khẩu trong HD001–HD012, biểu phí, 2 đợt, tài khoản phi01
mysql -u root -p < database/schema_sprint3.sql   # Sprint 3: bảng kê, dòng phải thu, giao dịch thu phí, phân bổ, phiếu thu
mysql -u root -p < database/seed_sprint3.sql     # thu01, hộ HD030 thiếu diện tích, kỳ 11/2026 đã phát hành
mysql -u root -p bluemoon_db < database/schema_sprint4.sql   # Sprint 4: chỉ thêm 5 chỉ mục cho thống kê/báo cáo

# 2. Cấu hình kết nối (mặc định root, mật khẩu rỗng, localhost:3306)
export DB_USERNAME=root
export DB_PASSWORD='<mật khẩu MySQL của bạn>'
export BLUEMOON_JWT_SECRET='<chuỗi ngẫu nhiên ≥ 32 ký tự>'   # bắt buộc đổi khi triển khai thật

# 3. Chạy (nên đặt múi giờ Việt Nam vì hạn nộp/quá hạn tính theo Asia/Ho_Chi_Minh)
mvn spring-boot:run -Dspring-boot.run.jvmArguments=-Duser.timezone=Asia/Ho_Chi_Minh
```

Bản desktop (không cần trình duyệt): `cd desktop && mvn package && ./dong-goi/chay-desktop.sh` – chi tiết, đóng gói jpackage và những gì chưa kiểm chứng trên Windows: `desktop/README-desktop.md`.

Mở trình duyệt:
- Giao diện: http://localhost:8080/login.html
- Swagger: http://localhost:8080/swagger-ui.html

Chạy lại script schema sẽ báo lỗi nếu bảng đã tồn tại; muốn làm sạch: `DROP DATABASE bluemoon_db;` rồi chạy lại bước 1.

## Tài khoản demo (chỉ dữ liệu thử, không phải bí mật thật)
Mật khẩu chung của mọi tài khoản demo: `BlueMoon@2026`

| Tên đăng nhập | Vai trò / trạng thái | Dùng để demo |
|---|---|---|
| admin | Quản trị | Duyệt, từ chối, đổi vai trò, khóa; toàn quyền hộ dân |
| bqt01 | Thành viên BQT, quyền Xem + Sửa hộ dân | Thêm/sửa/ngừng hiệu lực hộ, căn |
| xem01 | Thành viên BQT, chỉ quyền Xem (hộ dân + khoản thu) | Thấy dữ liệu nhưng không có nút sửa; gọi API ghi bị 403 |
| phi01 | Thành viên BQT, quyền Xem + Cấu hình khoản thu (Sprint 2) | Thêm mức giá biểu phí, tạo/kết thúc/xóa đợt đóng góp; không sửa được hộ dân |
| thu01 | Thành viên BQT, quyền Xem khoản thu + Thu tiền (Sprint 3) | Thu phí, ghi nhận đóng góp, in phiếu; không lập/phát hành kỳ thu |
| cho01 | Chờ duyệt | Đăng nhập bị chặn; xuất hiện ở tab Chờ duyệt |
| tuchoi01 | Bị từ chối | Đăng nhập bị chặn kèm lý do |
| khoa01 | Bị khóa | Đăng nhập bị chặn |

## Kiểm thử
```bash
mvn test                       # 78 ca JUnit (59 ca Sprint 1–3 + 19 ca Sprint 4), dùng H2, không cần MySQL
# Cần app đang chạy trên CSDL vừa nạp 7 script ở bước 1. Chạy giao diện S3 và Postman S3 trước (mỗi bộ chạy được một lần cho mỗi lần nạp CSDL):
cd kiem-thu-giao-dien && npm i playwright-core && node luong-giao-dien-sprint3.js ../docs/demo/anh && cd ..   # 24 điểm kiểm, ảnh 60–74
npx newman run postman/BlueMoon_Sprint3.postman_collection.json   # 47 request, 91 kiểm tra (kỳ = tháng kế tiếp)
npx newman run postman/BlueMoon_Sprint1.postman_collection.json   # 49 request, 87 kiểm tra (hồi quy Sprint 1)
npx newman run postman/BlueMoon_Sprint2.postman_collection.json   # 62 request, 109 kiểm tra (chạy lặp lại được)
cd kiem-thu-giao-dien && npm i playwright-core && node luong-giao-dien-sprint2.js ../docs/demo/anh   # 30 điểm kiểm giao diện
node luong-giao-dien.js ../docs/demo/anh && cd ..                                                    # 34 điểm kiểm (hồi quy Sprint 1)
# Sprint 4 chỉ đọc dữ liệu, chạy lặp được:
npx newman run postman/BlueMoon_Sprint4.postman_collection.json   # 39 request, 92 kiểm tra
cd kiem-thu-giao-dien && node luong-giao-dien-sprint4.js ../docs/demo/anh-sprint4   # 20 điểm kiểm, ảnh 80–88
```
Kết quả chạy ngày 12/12/2026: `docs/kiem-thu/bien-ban-kiem-thu-sprint4.md`.

## Cấu trúc
```
database/        schema_sprint1/2/3.sql, seed_sprint1/2/3.sql (chạy theo thứ tự 1, 2, 3)
src/main/java/com/bluemoon/
  config/ controller/ dto/ exception/ model/ repository/ security/ service/
src/main/resources/static/   login, dang-ky, trang-chu, phan-quyen, ho-so, doi-mat-khau, ho-dan, can-ho, nhan-khau, bien-dong, tam-tru, danh-muc-phi, dot-dong-gop, ky-thu, thong-bao-phi, thu-phi, thu-dong-gop, phieu-thu, 403 + css/js
src/test/java/com/bluemoon/  US001…US016 *Test.java
postman/         Collection kiểm thử API + phân quyền
docs/            Quy ước, CSDL, API, ma trận quyền, bổ sung GUI, sơ đồ tuần tự, kết quả kiểm thử, kịch bản demo
```

## Quy ước chính
Xem `docs/QUY_UOC.md`. Tóm tắt: API `/api/v1/<tài-nguyên>` kebab-case tiếng Việt; lỗi `{ma_loi, thong_bao, loi_truong, thoi_diem}`; phân trang `{items, page, size, tongSo, tongTrang}`; không xóa vật lý hộ dân (ngừng hiệu lực).
