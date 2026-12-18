package com.bluemoon;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sprint 4 – S4-DT-02 (Part-06): điểm sức khỏe dùng cho bản desktop. */
class S4HeThongSucKhoeTest extends KiemThuCoSo {

    @Test
    @DisplayName("Sức khỏe: không cần đăng nhập, trả UP + CSDL OK, không lộ dữ liệu nghiệp vụ")
    void sucKhoeCongKhai() throws Exception {
        goi(GET("/api/v1/he-thong/suc-khoe"), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("UP"))
                .andExpect(jsonPath("$.csdl").value("OK"))
                .andExpect(jsonPath("$.phienBan").exists())
                .andExpect(jsonPath("$.items").doesNotExist());
        // Các API khác vẫn bắt buộc đăng nhập
        goi(GET("/api/v1/ho-dan"), null, null).andExpect(status().isUnauthorized());
        goi(POST("/api/v1/he-thong/suc-khoe"), null, null).andExpect(status().isUnauthorized());
    }
}
