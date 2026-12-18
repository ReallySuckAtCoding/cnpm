package com.bluemoon.service.baocao;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sprint 4 (Part-04, QD-13): mô hình báo cáo dạng bảng dùng chung cho màn hình và file XLSX,
 * để số liệu hiển thị và số liệu trong file sinh từ cùng một nguồn (AC-020A "chi tiết và tổng khớp kết quả hiển thị").
 *
 * @param tieuDe        tiêu đề báo cáo
 * @param boLoc         điều kiện lọc đã áp dụng (nhãn → giá trị), ghi rõ trong file (AC-010A, AC-020A)
 * @param thoiDiemChot  thời điểm chốt T (null nếu báo cáo không có mốc chốt)
 * @param phan          các bảng con (tổng hợp, chi tiết…)
 */
public record BangBaoCao(String tieuDe, Map<String, String> boLoc, LocalDateTime thoiDiemChot, List<Phan> phan) {

    /** Một bảng con: tiêu đề, tên cột, các dòng và dòng tổng (có thể null). Dòng rỗng → "Không có dữ liệu" (AC-020B). */
    public record Phan(String tieuDe, List<Cot> cot, List<List<Object>> dong, List<Object> dongTong) {
        public boolean rong() { return dong == null || dong.isEmpty(); }
    }

    /** Kiểu cột quyết định định dạng ô Excel. */
    public enum KieuCot { CHU, SO, TIEN, NGAY, NGAY_GIO, TY_LE }

    public record Cot(String ten, KieuCot kieu) {
        public static Cot chu(String ten) { return new Cot(ten, KieuCot.CHU); }
        public static Cot so(String ten) { return new Cot(ten, KieuCot.SO); }
        public static Cot tien(String ten) { return new Cot(ten, KieuCot.TIEN); }
        public static Cot ngay(String ten) { return new Cot(ten, KieuCot.NGAY); }
        public static Cot ngayGio(String ten) { return new Cot(ten, KieuCot.NGAY_GIO); }
        public static Cot tyLe(String ten) { return new Cot(ten, KieuCot.TY_LE); }
    }

    /** Trình dựng gọn cho dịch vụ báo cáo. */
    public static final class Dung {
        private final String tieuDe;
        private final Map<String, String> boLoc = new LinkedHashMap<>();
        private LocalDateTime thoiDiemChot;
        private final List<Phan> phan = new ArrayList<>();

        public Dung(String tieuDe) { this.tieuDe = tieuDe; }

        public Dung loc(String nhan, Object giaTri) {
            boLoc.put(nhan, giaTri == null || giaTri.toString().isBlank() ? "Tất cả" : giaTri.toString());
            return this;
        }

        public Dung chot(LocalDateTime t) { this.thoiDiemChot = t; return this; }

        public Dung phan(String tieuDePhan, List<Cot> cot, List<List<Object>> dong, List<Object> dongTong) {
            phan.add(new Phan(tieuDePhan, cot, dong, dongTong));
            return this;
        }

        public BangBaoCao xong() { return new BangBaoCao(tieuDe, boLoc, thoiDiemChot, phan); }
    }
}
