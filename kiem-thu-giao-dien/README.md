# Kiểm thử giao diện bằng trình duyệt (Playwright)
Cần: Node 18+, Google Chrome, app đang chạy ở http://localhost:8080 trên CSDL vừa nạp seed.
```bash
cd kiem-thu-giao-dien && npm i playwright-core
CHROME_PATH=/duong/dan/chrome node chup-man-hinh.js ../docs/demo/anh      # 16 ảnh màn hình chính
CHROME_PATH=/duong/dan/chrome node luong-giao-dien.js ../docs/demo/anh    # luồng E2E 17 điểm kiểm, ảnh 20–31
```
`luong-giao-dien.js` tạo hộ HD021 trên căn trống đầu tiên; chạy lần 2 cần nạp lại seed.
`luong-giao-dien-sprint3.js` (ảnh 60–74) lập và phát hành kỳ 12/2026: chạy ngay sau khi nạp 6 script, trước Postman Sprint 1.
`luong-giao-dien-sprint4.js` (ảnh 80–88) chỉ đọc dữ liệu, dùng ngày chốt cố định; chạy được nhiều lần trên CSDL có seed Sprint 1–3.
