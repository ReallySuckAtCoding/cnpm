package com.bluemoon.service.baocao;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Sprint 4 (Part-04, QD-13): ghi {@link BangBaoCao} ra XLSX bằng Apache POI.
 * Bố cục: tiêu đề → bộ lọc → thời điểm chốt → thời điểm xuất/người xuất → từng bảng con (tiêu đề, dòng cột, dữ liệu, tổng).
 * Bảng con rỗng ghi một dòng "Không có dữ liệu" (AC-020B). Tiền là ô số định dạng #,##0 (không dùng số thực để tính).
 */
public final class XuatXlsx {
    public static final String KIEU_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    public static final String KHONG_CO_DU_LIEU = "Không có dữ liệu";
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private XuatXlsx() {
    }

    public static byte[] ghi(BangBaoCao bc, LocalDateTime thoiDiemXuat, String nguoiXuat) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            KieuO k = new KieuO(wb);
            Sheet sh = wb.createSheet("Bao cao");
            int soCotToiDa = bc.phan().stream().mapToInt(p -> p.cot().size()).max().orElse(2);
            int r = 0;
            o(sh.createRow(r), 0, bc.tieuDe(), k.tieuDe);
            sh.addMergedRegion(new CellRangeAddress(r, r, 0, Math.max(1, soCotToiDa - 1)));
            r += 2;
            for (Map.Entry<String, String> e : bc.boLoc().entrySet()) {
                Row row = sh.createRow(r++);
                o(row, 0, e.getKey(), k.nhan);
                o(row, 1, e.getValue(), null);
            }
            if (bc.thoiDiemChot() != null) {
                Row row = sh.createRow(r++);
                o(row, 0, "Thời điểm chốt (T)", k.nhan);
                o(row, 1, bc.thoiDiemChot().format(NGAY_GIO), null);
            }
            Row rx = sh.createRow(r++);
            o(rx, 0, "Thời điểm xuất", k.nhan);
            o(rx, 1, thoiDiemXuat.format(NGAY_GIO), null);
            if (nguoiXuat != null) {
                Row rn = sh.createRow(r++);
                o(rn, 0, "Người xuất", k.nhan);
                o(rn, 1, nguoiXuat, null);
            }
            for (BangBaoCao.Phan p : bc.phan()) {
                r++;
                o(sh.createRow(r++), 0, p.tieuDe(), k.tieuDePhan);
                Row dau = sh.createRow(r++);
                for (int c = 0; c < p.cot().size(); c++) o(dau, c, p.cot().get(c).ten(), k.dauCot);
                if (p.rong()) {
                    o(sh.createRow(r++), 0, KHONG_CO_DU_LIEU, k.nghieng);
                    continue;
                }
                for (List<Object> d : p.dong()) ghiDong(sh.createRow(r++), p.cot(), d, k, false);
                if (p.dongTong() != null) ghiDong(sh.createRow(r++), p.cot(), p.dongTong(), k, true);
            }
            for (int c = 0; c < Math.max(soCotToiDa, 2); c++) {
                sh.autoSizeColumn(c);
                sh.setColumnWidth(c, Math.min(Math.max(sh.getColumnWidth(c) + 512, 3000), 60 * 256));
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static void ghiDong(Row row, List<BangBaoCao.Cot> cot, List<Object> d, KieuO k, boolean tong) {
        for (int c = 0; c < cot.size() && c < d.size(); c++) {
            Object v = d.get(c);
            BangBaoCao.KieuCot kieu = cot.get(c).kieu();
            Cell cell = row.createCell(c);
            if (v == null) {
                cell.setCellValue("");
            } else if (v instanceof BigDecimal b && (kieu == BangBaoCao.KieuCot.TIEN || kieu == BangBaoCao.KieuCot.SO || kieu == BangBaoCao.KieuCot.TY_LE)) {
                cell.setCellValue(b.doubleValue()); // chỉ để hiển thị: giá trị đã tính bằng BigDecimal ở dịch vụ
                cell.setCellStyle(tong ? (kieu == BangBaoCao.KieuCot.TY_LE ? k.tyLeDam : k.tienDam) : (kieu == BangBaoCao.KieuCot.TY_LE ? k.tyLe : k.tien));
                continue;
            } else if (v instanceof Number n) {
                cell.setCellValue(n.doubleValue());
                cell.setCellStyle(tong ? k.tienDam : k.soNguyen);
                continue;
            } else if (v instanceof LocalDateTime t) {
                cell.setCellValue(t.format(NGAY_GIO));
            } else if (v instanceof LocalDate t) {
                cell.setCellValue(t.format(NGAY));
            } else {
                cell.setCellValue(v.toString());
            }
            if (tong) cell.setCellStyle(k.nhan);
        }
    }

    private static void o(Row row, int c, String giaTri, CellStyle kieu) {
        Cell cell = row.createCell(c);
        cell.setCellValue(giaTri);
        if (kieu != null) cell.setCellStyle(kieu);
    }

    /** Kiểu ô dùng lại (POI giới hạn số CellStyle trong một workbook). */
    private static final class KieuO {
        final CellStyle tieuDe, tieuDePhan, nhan, dauCot, tien, tienDam, soNguyen, tyLe, tyLeDam, nghieng;

        KieuO(XSSFWorkbook wb) {
            Font fTieuDe = wb.createFont(); fTieuDe.setBold(true); fTieuDe.setFontHeightInPoints((short) 14);
            Font fDam = wb.createFont(); fDam.setBold(true);
            Font fTrang = wb.createFont(); fTrang.setBold(true); fTrang.setColor(IndexedColors.WHITE.getIndex());
            Font fNghieng = wb.createFont(); fNghieng.setItalic(true);
            tieuDe = wb.createCellStyle(); tieuDe.setFont(fTieuDe);
            tieuDePhan = wb.createCellStyle(); tieuDePhan.setFont(fDam);
            nhan = wb.createCellStyle(); nhan.setFont(fDam);
            dauCot = wb.createCellStyle(); dauCot.setFont(fTrang);
            dauCot.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            dauCot.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            dauCot.setBorderBottom(BorderStyle.THIN);
            short dinhDangTien = wb.createDataFormat().getFormat("#,##0");
            short dinhDangTyLe = wb.createDataFormat().getFormat("0.00");
            tien = wb.createCellStyle(); tien.setDataFormat(dinhDangTien);
            tienDam = wb.createCellStyle(); tienDam.setDataFormat(dinhDangTien); tienDam.setFont(fDam);
            soNguyen = wb.createCellStyle(); soNguyen.setDataFormat(dinhDangTien);
            tyLe = wb.createCellStyle(); tyLe.setDataFormat(dinhDangTyLe);
            tyLeDam = wb.createCellStyle(); tyLeDam.setDataFormat(dinhDangTyLe); tyLeDam.setFont(fDam);
            nghieng = wb.createCellStyle(); nghieng.setFont(fNghieng);
        }
    }
}
