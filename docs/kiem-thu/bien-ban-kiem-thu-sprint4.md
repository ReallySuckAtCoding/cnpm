# Kết quả kiểm thử Sprint 4 (bản 0.4.0-sprint4)

> Người phụ trách tổng hợp theo phân công Sprint 4: Lường Nguyễn Anh Minh (S4-KT-01…03). Chạy toàn bộ trên máy Linux
> ngày 12/12/2026 (giờ Việt Nam): JDK 21 chạy mã đích Java 17, MySQL 8.0.46, Chrome + playwright-core, newman 6, Xvfb.
> **Chưa thành viên nào chạy lại hoặc xác nhận.** Đây là kết quả máy, không phải biên bản họp; không có chữ ký.

## 1. Kiểm tra lại số liệu Sprint 3 (yêu cầu "59/59 JUnit, 91/91 Postman")
| Hạng mục | Sprint 3 đã báo cáo | Chạy lại trên bản 0.3.0 (trước khi sửa) | Chạy lại trên bản 0.4.0 |
|---|---|---|---|
| JUnit Sprint 1–3 | 59/59 | 59/59 đạt (`mvn test`, commit e494a3b) | 59/59 đạt (nằm trong 78/78) |
| Postman Sprint 3 | 91/91 | không chạy lại riêng | 47 request, **91/91** đạt |
| Postman Sprint 2 | 109/109 | | 62 request, **109/109** đạt |
| Postman Sprint 1 | 87/87 | | 49 request, **87/87** đạt |
| Giao diện Sprint 3 / 2 / 1 | 24/24, 30/30, 34/34 | | **24/24, 30/30, 34/34** đạt |

Kết luận: số liệu Sprint 3 khớp khi chạy lại; Sprint 4 không làm hỏng chức năng cũ.

## 2. Kết quả Sprint 4
| Bộ kiểm thử | Phạm vi | Kết quả | File |
|---|---|---|---|
| JUnit (H2) | toàn bộ, gồm 19 ca mới (US-010: 4, US-017: 3, US-018: 4, US-019: 2, US-020: 3, XLSX: 2, sức khỏe: 1) | **78/78** đạt | `junit-sprint4/` |
| Postman `BlueMoon_Sprint4` | AC-010A–D, 017A–C, 018A–C, 019A–C, 020A–C, phân quyền, lỗi đầu vào | 39 request, **92/92** đạt | `newman-ket-qua-sprint4.txt` |
| Giao diện `luong-giao-dien-sprint4.js` | menu theo quyền, lọc, quá hạn D/D+1, "Không áp dụng", tải 4 file XLSX, 403 khi gõ URL | **20/20** đạt | `ket-qua-luong-giao-dien-sprint4.txt`, ảnh `docs/demo/anh-sprint4/` |
| Desktop tự kiểm tra (`java -jar`) | DT-01…DT-11 | 17/17 + DT-11 đạt | `desktop-sprint4/ket-qua-tu-kiem-tra-ban-java-jar.txt` |
| Desktop tự kiểm tra (bản jpackage Linux app-image) | DT-01…DT-11, app tự chạy backend | 17/17 + DT-11 đạt | `desktop-sprint4/ket-qua-tu-kiem-tra-ban-jpackage-linux.txt`, 11 ảnh |
| Unit test desktop | đọc phản hồi sức khỏe | 2/2 đạt | `desktop/target/surefire-reports` |

Thứ tự chạy trên CSDL sạch: nạp 7 script (`nap-csdl-7-script.txt`) → giao diện S3 → Postman S3 → S2 → S1 → giao diện S2 → S1 → Postman S4 → giao diện S4.
Sau đó nạp lại CSDL sạch rồi chạy tự kiểm tra desktop (bước DT-06 ghi một giao dịch thu thật).

## 3. Lỗi phát hiện và đã sửa trong Sprint 4
| Lỗi | Phát hiện bởi | Sửa |
|---|---|---|
| Thống kê mặc định (không chọn ngày chốt) bỏ sót giao dịch tạo trong cùng giây | JUnit US-018/019 lần đầu | Mốc T mặc định dùng thời điểm hiện tại đầy đủ (Part-03) |
| Ngày trong bộ lọc báo cáo dân cư in dạng ISO | JUnit US-010 | Định dạng dd/MM/yyyy (Part-01) |
| Tra cứu: bấm Xóa lọc rồi Tìm ngay, phản hồi cũ ghi đè kết quả mới | Giao diện S4 | Chỉ hiển thị lần gọi mới nhất (Part-02, commit riêng) |

## 4. Chưa kiểm chứng
- Bản Windows `.exe/.msi` (không có Windows/WiX trong môi trường); in thật ra máy in; màn hình thật (chỉ Xvfb); macOS.
- AC-010D "mở thành viên/lịch sử": báo cáo hiện mã hộ/mã nhân khẩu nhưng chưa có liên kết sang GUI-08/GUI-10 (một phần).
- Mẫu báo cáo hành chính riêng (nếu giảng viên yêu cầu) chưa có; PDF không làm (QD-13 chỉ cam kết XLSX).
