package com.bluemoon;

import com.bluemoon.service.baocao.BangBaoCao;
import com.bluemoon.service.baocao.BangBaoCao.Cot;
import com.bluemoon.service.baocao.XuatXlsx;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Sprint 4 – Part-04: bộ ghi XLSX dùng chung (QD-13, AC-020A/B). Không cần Spring. */
class S4XuatXlsxTest {

    /** Đọc toàn bộ ô dạng chữ (như người dùng nhìn thấy trong Excel) để so sánh. */
    static List<String> docO(byte[] xlsx) throws Exception {
        List<String> kq = new ArrayList<>();
        DataFormatter f = new DataFormatter(java.util.Locale.US);
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            Sheet sh = wb.getSheetAt(0);
            for (Row r : sh) r.forEach(c -> kq.add(f.formatCellValue(c)));
        }
        return kq;
    }

    @Test
    @DisplayName("Có bộ lọc, thời điểm chốt/xuất, chi tiết và dòng tổng; tiền là ô số")
    void coDuLieu() throws Exception {
        BangBaoCao bc = new BangBaoCao.Dung("Báo cáo thử").loc("Kỳ", "11/2026").loc("Trạng thái", null)
                .chot(LocalDateTime.of(2026, 11, 30, 23, 59, 59))
                .phan("Chi tiết", List.of(Cot.chu("Mã hộ"), Cot.tien("Phải thu")),
                        List.of(List.of("HD001", new BigDecimal("1920000")), List.of("HD002", new BigDecimal("960000"))),
                        List.of("Tổng", new BigDecimal("2880000")))
                .xong();
        List<String> o = docO(XuatXlsx.ghi(bc, LocalDateTime.of(2026, 12, 12, 9, 0), "admin"));
        assertThat(o).contains("Báo cáo thử", "Kỳ", "11/2026", "Trạng thái", "Tất cả", "30/11/2026 23:59:59",
                "12/12/2026 09:00:00", "admin", "HD001", "1,920,000", "Tổng", "2,880,000");
        assertThat(o).doesNotContain(XuatXlsx.KHONG_CO_DU_LIEU);
    }

    @Test
    @DisplayName("AC-020B: bảng rỗng → chỉ tiêu đề, bộ lọc và dòng 'Không có dữ liệu'")
    void rong() throws Exception {
        BangBaoCao bc = new BangBaoCao.Dung("Báo cáo rỗng").loc("Kỳ", "01/2030")
                .phan("Chi tiết", List.of(Cot.chu("Mã hộ"), Cot.tien("Phải thu")), List.of(), null).xong();
        List<String> o = docO(XuatXlsx.ghi(bc, LocalDateTime.now(), null));
        assertThat(o).contains("Báo cáo rỗng", "01/2030", XuatXlsx.KHONG_CO_DU_LIEU, "Mã hộ");
        assertThat(o).noneMatch(s -> s.startsWith("HD"));
    }
}
