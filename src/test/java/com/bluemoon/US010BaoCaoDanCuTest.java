package com.bluemoon;

import com.bluemoon.model.HoDan;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** BM-US-010 Báo cáo dân cư – AC-010A…D (Sprint 4, Part-01 Đoàn Trung Nghĩa). */
class US010BaoCaoDanCuTest extends KiemThuCoSo {

    private HoDan[] chuanBi() throws Exception {
        HoDan a = taoHo("HD501", "C-501"), b = taoHo("HD502", "C-502");
        String t = dangNhap("bqt01");
        themNhanKhau(t, a.getId(), "Nguyễn Văn An", "001090000501", "CHU_HO", "2026-02-01");
        themNhanKhau(t, a.getId(), "Trần Thị Bình", "001090000502", "VO_CHONG", "2026-02-01");
        themNhanKhau(t, b.getId(), "Lê Văn Cường", "001090000503", "CHU_HO", "2026-03-10");
        return new HoDan[]{a, b};
    }

    @Test
    @DisplayName("AC-010A: báo cáo hộ/nhân khẩu theo mốc và biến động theo khoảng khớp truy vấn, ghi rõ điều kiện lọc")
    void ac010a_khopTruyVan() throws Exception {
        chuanBi();
        String t = dangNhap("xem01");
        goi(GET("/api/v1/bao-cao/dan-cu?loai=HO&ngay=2026-12-01"), t, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.boLoc['Mốc ngày']").value("01/12/2026"))
                .andExpect(jsonPath("$.phan[0].dong.length()").value(2))
                .andExpect(jsonPath("$.phan[0].dong[0][0]").value("HD501"))
                .andExpect(jsonPath("$.phan[0].dong[0][5]").value(2))
                .andExpect(jsonPath("$.phan[0].dongTong[5]").value(3));
        // Mốc 01/03/2026: HD502 đã hiệu lực (từ 01/01) nhưng Cường chưa cư trú (từ 10/03)
        goi(GET("/api/v1/bao-cao/dan-cu?loai=NHAN_KHAU&ngay=2026-03-01"), t, null)
                .andExpect(jsonPath("$.phan[0].dong.length()").value(2))
                .andExpect(jsonPath("$.phan[0].cot[*].ten").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("Số định danh"))));
        goi(GET("/api/v1/bao-cao/dan-cu?loai=BIEN_DONG&tuNgay=2026-03-01&denNgay=2026-03-31"), t, null)
                .andExpect(jsonPath("$.boLoc['Từ ngày']").value("01/03/2026"))
                .andExpect(jsonPath("$.phan[0].dong.length()").value(1))
                .andExpect(jsonPath("$.phan[0].dong[0][3]").value("Lê Văn Cường"));
    }

    @Test
    @DisplayName("AC-010B: không có bản ghi → 'Không có dữ liệu' (file chỉ có tiêu đề + bộ lọc); khoảng ngày sai → 400")
    void ac010b_rong() throws Exception {
        chuanBi();
        String t = dangNhap("xem01");
        goi(GET("/api/v1/bao-cao/dan-cu?loai=BIEN_DONG&tuNgay=2025-01-01&denNgay=2025-01-31"), t, null)
                .andExpect(jsonPath("$.phan[0].dong.length()").value(0))
                .andExpect(jsonPath("$.phan[0].dongTong").doesNotExist());
        MockHttpServletResponse r = goi(GET("/api/v1/bao-cao/dan-cu/xuat?loai=BIEN_DONG&tuNgay=2025-01-01&denNgay=2025-01-31"), t, null)
                .andExpect(status().isOk()).andReturn().getResponse();
        List<String> o = S4XuatXlsxTest.docO(r.getContentAsByteArray());
        assertThat(o).contains("Không có dữ liệu", "01/01/2025", "31/01/2025");
        assertThat(o).noneMatch(s -> s.contains("Cường"));
        goi(GET("/api/v1/bao-cao/dan-cu?loai=BIEN_DONG&tuNgay=2026-03-31&denNgay=2026-03-01"), t, null).andExpect(status().isBadRequest());
        goi(GET("/api/v1/bao-cao/dan-cu?loai=SAI"), t, null).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("AC-010C: không có quyền dân cư → 403, không tạo file; có quyền → XLSX + nhật ký XUAT_BAO_CAO")
    void ac010c_quyen() throws Exception {
        chuanBi();
        goi(GET("/api/v1/bao-cao/dan-cu/xuat?loai=HO"), dangNhap("xemphi01"), null)
                .andExpect(status().isForbidden())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("json")));
        goi(GET("/api/v1/bao-cao/dan-cu?loai=HO"), dangNhap("thu01"), null).andExpect(status().isForbidden());
        goi(GET("/api/v1/bao-cao/dan-cu/xuat?loai=HO"), null, null).andExpect(status().isUnauthorized());
        assertThat(nhatKyRepo.findAll()).noneMatch(n -> n.getHanhDong().equals("XUAT_BAO_CAO"));
        MockHttpServletResponse r = goi(GET("/api/v1/bao-cao/dan-cu/xuat?loai=HO&ngay=" + LocalDate.now()), dangNhap("xem01"), null)
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("bao-cao-dan-cu-ho-")))
                .andReturn().getResponse();
        assertThat(r.getContentType()).contains("spreadsheetml");
        assertThat(S4XuatXlsxTest.docO(r.getContentAsByteArray())).contains("HD501", "HD502", "xem01");
        assertThat(nhatKyRepo.findAll()).anyMatch(n -> n.getHanhDong().equals("XUAT_BAO_CAO"));
    }

    @Test
    @DisplayName("AC-010D: tìm theo mã hộ, mã căn, tên, mã nhân khẩu trả đúng đối tượng")
    void ac010d_traCuu() throws Exception {
        chuanBi();
        String t = dangNhap("xem01");
        goi(GET("/api/v1/bao-cao/dan-cu?loai=HO&tuKhoa=C-502"), t, null)
                .andExpect(jsonPath("$.phan[0].dong.length()").value(1)).andExpect(jsonPath("$.phan[0].dong[0][0]").value("HD502"));
        goi(GET("/api/v1/bao-cao/dan-cu?loai=NHAN_KHAU&tuKhoa=bình"), t, null)
                .andExpect(jsonPath("$.phan[0].dong.length()").value(1)).andExpect(jsonPath("$.phan[0].dong[0][1]").value("Trần Thị Bình"));
        String maNk = nhanKhauRepo.findAll().stream().filter(n -> n.getHoTen().equals("Lê Văn Cường")).findFirst().orElseThrow().getMaNhanKhau();
        goi(GET("/api/v1/bao-cao/dan-cu?loai=NHAN_KHAU&tuKhoa=" + maNk), t, null)
                .andExpect(jsonPath("$.phan[0].dong.length()").value(1)).andExpect(jsonPath("$.phan[0].dong[0][4]").value("HD502"));
        goi(GET("/api/v1/bao-cao/dan-cu?loai=HO&tuKhoa=HD501"), t, null).andExpect(jsonPath("$.phan[0].dong.length()").value(1));
    }
}
