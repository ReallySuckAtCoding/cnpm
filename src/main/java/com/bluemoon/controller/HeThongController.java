package com.bluemoon.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sprint 4 (S4-DT-02, Part-06): điểm kiểm tra sức khỏe cho bản desktop. Ứng dụng JavaFX chỉ hiện giao diện
 * khi trangThai = UP; nếu CSDL lỗi thì báo lỗi cấu hình rõ ràng thay vì màn hình trắng.
 * Công khai (không cần đăng nhập) nhưng KHÔNG trả dữ liệu nghiệp vụ, chuỗi kết nối hay thông báo lỗi gốc.
 */
@Tag(name = "Hệ thống (Sprint 4 – desktop)")
@RestController
@RequestMapping("/api/v1/he-thong")
@RequiredArgsConstructor
public class HeThongController {
    private final DataSource dataSource;

    @Value("${bluemoon.phien-ban:0.4.0-sprint4}")
    private String phienBan;

    @Operation(summary = "Sức khỏe hệ thống: 200 UP khi kết nối được CSDL, 503 DOWN kèm mã lỗi CSDL_KHONG_KET_NOI")
    @GetMapping("/suc-khoe")
    public ResponseEntity<Map<String, Object>> sucKhoe() {
        Map<String, Object> kq = new LinkedHashMap<>();
        boolean csdlOk;
        try (Connection c = dataSource.getConnection()) {
            csdlOk = c.isValid(2);
        } catch (Exception ex) {
            csdlOk = false;
        }
        kq.put("trangThai", csdlOk ? "UP" : "DOWN");
        kq.put("csdl", csdlOk ? "OK" : "LOI");
        if (!csdlOk) {
            kq.put("ma_loi", "CSDL_KHONG_KET_NOI");
            kq.put("thong_bao", "Không kết nối được MySQL. Kiểm tra MySQL đang chạy, DB_URL, DB_USERNAME, DB_PASSWORD và CSDL bluemoon_db đã được nạp.");
        }
        kq.put("phienBan", phienBan);
        kq.put("thoiDiem", LocalDateTime.now().withNano(0).toString());
        return ResponseEntity.status(csdlOk ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(kq);
    }
}
