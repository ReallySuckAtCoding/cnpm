package com.bluemoon.service.baocaodancu;

import com.bluemoon.exception.LoiNghiepVu;
import com.bluemoon.model.BienDongNhanKhau;
import com.bluemoon.model.CuTru;
import com.bluemoon.model.HoDan;
import com.bluemoon.model.NhanKhau;
import com.bluemoon.model.TamTruTamVang;
import com.bluemoon.repository.BienDongNhanKhauRepository;
import com.bluemoon.repository.CuTruRepository;
import com.bluemoon.repository.HoDanRepository;
import com.bluemoon.repository.TamTruTamVangRepository;
import com.bluemoon.service.NhatKyService;
import com.bluemoon.service.baocao.BangBaoCao;
import com.bluemoon.service.baocao.BangBaoCao.Cot;
import com.bluemoon.service.baocao.XuatXlsx;
import com.bluemoon.service.thongke.MocChot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Sprint 4 – Part-01 (Đoàn Trung Nghĩa). BM-US-010 Báo cáo dân cư (GUI-14, AC-010A…D, QD-07, QD-13).
 * Bốn loại báo cáo: HO (hộ hiệu lực tại mốc), NHAN_KHAU (người cư trú tại mốc), BIEN_DONG (biến động trong khoảng),
 * TAM_TRU_TAM_VANG (bản ghi giao với khoảng). Khoảng [tuNgay, denNgay] tính cả hai đầu.
 * - AC-010A: danh sách khớp truy vấn, file ghi rõ điều kiện lọc.
 * - AC-010B: không có bản ghi → "Không có dữ liệu"; mỗi lần gọi tính lại theo bộ lọc, không giữ dữ liệu kỳ khác.
 * - AC-010C: quyền HO_DAN_XEM (D21, Proposed); thiếu quyền → 403, không tạo file. Chỉ xuất trường cần thiết
 *   (không xuất số định danh/CCCD). Mẫu hành chính của công an chưa được cung cấp nên dùng mẫu bảng chung.
 * - AC-010D: tìm theo mã hộ, mã căn hộ, tên hoặc mã nhân khẩu; kết quả có mã để mở hồ sơ/lịch sử ở GUI-08/10/11.
 */
@Service
@RequiredArgsConstructor
public class BaoCaoDanCuService {
    public static final List<String> CAC_LOAI = List.of("HO", "NHAN_KHAU", "BIEN_DONG", "TAM_TRU_TAM_VANG");
    private static final DateTimeFormatter TEN_FILE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final HoDanRepository hoDanRepository;
    private final CuTruRepository cuTruRepository;
    private final BienDongNhanKhauRepository bienDongRepository;
    private final TamTruTamVangRepository tamTruRepository;
    private final NhatKyService nhatKyService;

    public record BoLoc(String loai, String ngay, String tuNgay, String denNgay, String tuKhoa) {
    }

    @Transactional(readOnly = true)
    public BangBaoCao lap(BoLoc loc) {
        String loai = loc.loai() == null ? "" : loc.loai().trim().toUpperCase(Locale.ROOT);
        if (!CAC_LOAI.contains(loai)) {
            throw LoiNghiepVu.duLieuSai("loai", "Chọn loại báo cáo: HO, NHAN_KHAU, BIEN_DONG hoặc TAM_TRU_TAM_VANG.");
        }
        String tk = loc.tuKhoa() == null || loc.tuKhoa().isBlank() ? null : loc.tuKhoa().trim().toLowerCase(Locale.ROOT);
        return switch (loai) {
            case "HO" -> baoCaoHo(mocNgay(loc), tk, loc.tuKhoa());
            case "NHAN_KHAU" -> baoCaoNhanKhau(mocNgay(loc), tk, loc.tuKhoa());
            default -> {
                LocalDate tu = MocChot.ngay("tuNgay", loc.tuNgay());
                LocalDate den = MocChot.ngay("denNgay", loc.denNgay());
                if (tu == null) tu = LocalDate.now().withDayOfMonth(1);
                if (den == null) den = LocalDate.now();
                if (tu.isAfter(den)) throw LoiNghiepVu.duLieuSai("denNgay", "Đến ngày phải sau hoặc bằng từ ngày.");
                yield loai.equals("BIEN_DONG") ? baoCaoBienDong(tu, den, tk, loc.tuKhoa()) : baoCaoTamTru(tu, den, tk, loc.tuKhoa());
            }
        };
    }

    /** Xuất XLSX và ghi nhật ký XUAT_BAO_CAO (Ma_tran_quyen: "có nhật ký xuất"). */
    @Transactional
    public FileBaoCao xuat(BoLoc loc, Long nguoiId, String tenNguoi) {
        BangBaoCao bc = lap(loc);
        LocalDateTime luc = LocalDateTime.now();
        byte[] noiDung = XuatXlsx.ghi(bc, luc, tenNguoi);
        int soDong = bc.phan().isEmpty() ? 0 : bc.phan().get(0).dong().size();
        nhatKyService.ghi(nguoiId, "XUAT_BAO_CAO", "BAO_CAO_DAN_CU", null,
                "Xuất " + bc.tieuDe() + " (" + soDong + " dòng), lọc: " + bc.boLoc());
        String ten = "bao-cao-dan-cu-" + loc.loai().trim().toLowerCase(Locale.ROOT).replace('_', '-') + "-" + luc.format(TEN_FILE) + ".xlsx";
        return new FileBaoCao(ten, noiDung);
    }

    public record FileBaoCao(String tenFile, byte[] noiDung) {
    }

    private static String dd(LocalDate d) {
        return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private static LocalDate mocNgay(BoLoc loc) {
        LocalDate d = MocChot.ngay("ngay", loc.ngay());
        return d == null ? LocalDate.now() : d;
    }

    private static boolean khop(String tk, String... giaTri) {
        if (tk == null) return true;
        for (String g : giaTri) if (g != null && g.toLowerCase(Locale.ROOT).contains(tk)) return true;
        return false;
    }

    private static boolean hieuLuc(HoDan h, LocalDate d) {
        return !h.getNgayBatDau().isAfter(d) && (h.getNgayNgung() == null || h.getNgayNgung().isAfter(d));
    }

    private BangBaoCao baoCaoHo(LocalDate moc, String tk, String tuKhoaGoc) {
        List<CuTru> cuTruTaiMoc = cuTruRepository.findAll().stream().filter(c -> c.hieuLucTai(moc)).toList();
        List<List<Object>> dong = new ArrayList<>();
        hoDanRepository.findAll().stream()
                .filter(h -> hieuLuc(h, moc))
                .filter(h -> khop(tk, h.getMaHo(), h.getCanHo().getMaCanHo(), h.getTenChuHo()))
                .sorted(Comparator.comparing(HoDan::getMaHo))
                .forEach(h -> dong.add(List.of(h.getMaHo(), h.getCanHo().getMaCanHo(), h.getTenChuHo(),
                        h.getSoDienThoai() == null ? "" : h.getSoDienThoai(), h.getNgayBatDau(),
                        cuTruTaiMoc.stream().filter(c -> c.getHoDan().getId().equals(h.getId())).count())));
        long tongNk = dong.stream().mapToLong(d -> (Long) d.get(5)).sum();
        return new BangBaoCao.Dung("Báo cáo hộ dân tại ngày " + moc.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                .loc("Loại báo cáo", "Hộ dân").loc("Mốc ngày", dd(moc)).loc("Từ khóa", tuKhoaGoc)
                .phan("Danh sách hộ đang hiệu lực tại mốc",
                        List.of(Cot.chu("Mã hộ"), Cot.chu("Căn hộ"), Cot.chu("Chủ hộ"), Cot.chu("Số điện thoại"), Cot.ngay("Ngày bắt đầu"), Cot.so("Số nhân khẩu")),
                        dong, dong.isEmpty() ? null : List.of("Tổng: " + dong.size() + " hộ", "", "", "", "", tongNk))
                .xong();
    }

    private BangBaoCao baoCaoNhanKhau(LocalDate moc, String tk, String tuKhoaGoc) {
        List<List<Object>> dong = new ArrayList<>();
        cuTruRepository.findAll().stream().filter(c -> c.hieuLucTai(moc))
                .filter(c -> khop(tk, c.getNhanKhau().getMaNhanKhau(), c.getNhanKhau().getHoTen(), c.getHoDan().getMaHo(),
                        c.getHoDan().getCanHo().getMaCanHo()))
                .sorted(Comparator.comparing((CuTru c) -> c.getHoDan().getMaHo()).thenComparing(c -> c.getQuanHe().ordinal()))
                .forEach(c -> {
                    NhanKhau n = c.getNhanKhau();
                    dong.add(List.of(java.util.Objects.toString(n.getMaNhanKhau(), ""), n.getHoTen(), n.getNgaySinh(), n.getGioiTinh().getTen(),
                            c.getHoDan().getMaHo(), c.getHoDan().getCanHo().getMaCanHo(), c.getQuanHe().getTen(), c.getTuNgay()));
                });
        return new BangBaoCao.Dung("Báo cáo nhân khẩu cư trú tại ngày " + moc.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                .loc("Loại báo cáo", "Nhân khẩu").loc("Mốc ngày", dd(moc)).loc("Từ khóa", tuKhoaGoc)
                .phan("Nhân khẩu đang cư trú tại mốc (không gồm số định danh)",
                        List.of(Cot.chu("Mã nhân khẩu"), Cot.chu("Họ tên"), Cot.ngay("Ngày sinh"), Cot.chu("Giới tính"), Cot.chu("Mã hộ"),
                                Cot.chu("Căn hộ"), Cot.chu("Quan hệ với chủ hộ"), Cot.ngay("Cư trú từ")),
                        dong, dong.isEmpty() ? null : List.of("Tổng: " + dong.size() + " người"))
                .xong();
    }

    private BangBaoCao baoCaoBienDong(LocalDate tu, LocalDate den, String tk, String tuKhoaGoc) {
        List<List<Object>> dong = new ArrayList<>();
        bienDongRepository.findAll().stream()
                .filter(b -> !b.getNgayHieuLuc().isBefore(tu) && !b.getNgayHieuLuc().isAfter(den))
                .filter(b -> khop(tk, b.getNhanKhau().getMaNhanKhau(), b.getNhanKhau().getHoTen(),
                        b.getHoCu() == null ? null : b.getHoCu().getMaHo(), b.getHoMoi() == null ? null : b.getHoMoi().getMaHo()))
                .sorted(Comparator.comparing(BienDongNhanKhau::getNgayHieuLuc).thenComparing(BienDongNhanKhau::getId))
                .forEach(b -> dong.add(List.of(b.getNgayHieuLuc(), b.getLoai().getTen(), java.util.Objects.toString(b.getNhanKhau().getMaNhanKhau(), ""), b.getNhanKhau().getHoTen(),
                        b.getHoCu() == null ? "" : b.getHoCu().getMaHo(), b.getHoMoi() == null ? "" : b.getHoMoi().getMaHo(),
                        b.getLyDo() == null ? "" : b.getLyDo())));
        return new BangBaoCao.Dung("Báo cáo biến động nhân khẩu")
                .loc("Loại báo cáo", "Biến động nhân khẩu").loc("Từ ngày", dd(tu)).loc("Đến ngày (tính cả ngày)", dd(den)).loc("Từ khóa", tuKhoaGoc)
                .phan("Biến động có ngày hiệu lực trong khoảng",
                        List.of(Cot.ngay("Ngày hiệu lực"), Cot.chu("Loại"), Cot.chu("Mã nhân khẩu"), Cot.chu("Họ tên"), Cot.chu("Hộ cũ"),
                                Cot.chu("Hộ mới"), Cot.chu("Lý do")),
                        dong, dong.isEmpty() ? null : List.of("Tổng: " + dong.size() + " biến động"))
                .xong();
    }

    private BangBaoCao baoCaoTamTru(LocalDate tu, LocalDate den, String tk, String tuKhoaGoc) {
        List<List<Object>> dong = new ArrayList<>();
        tamTruRepository.findAll().stream()
                .filter(t -> !t.getTuNgay().isAfter(den) && (t.getDenNgay() == null || t.getDenNgay().isAfter(tu)))
                .filter(t -> khop(tk, t.getNhanKhau().getMaNhanKhau(), t.getNhanKhau().getHoTen(), t.getHoDan().getMaHo()))
                .sorted(Comparator.comparing(TamTruTamVang::getTuNgay).thenComparing(TamTruTamVang::getId))
                .forEach(t -> dong.add(List.of(t.getLoai().getTen(), java.util.Objects.toString(t.getNhanKhau().getMaNhanKhau(), ""), t.getNhanKhau().getHoTen(), t.getHoDan().getMaHo(),
                        t.getTuNgay(), t.getDenNgay() == null ? "Chưa kết thúc" : t.getDenNgay(), t.getDiaChi(), t.getLyDo())));
        return new BangBaoCao.Dung("Báo cáo tạm trú / tạm vắng")
                .loc("Loại báo cáo", "Tạm trú / tạm vắng").loc("Từ ngày", dd(tu)).loc("Đến ngày (tính cả ngày)", dd(den)).loc("Từ khóa", tuKhoaGoc)
                .phan("Bản ghi có hiệu lực giao với khoảng",
                        List.of(Cot.chu("Loại"), Cot.chu("Mã nhân khẩu"), Cot.chu("Họ tên"), Cot.chu("Mã hộ"), Cot.ngay("Từ ngày"),
                                Cot.ngay("Đến ngày"), Cot.chu("Địa chỉ"), Cot.chu("Lý do")),
                        dong, dong.isEmpty() ? null : List.of("Tổng: " + dong.size() + " bản ghi"))
                .xong();
    }
}
