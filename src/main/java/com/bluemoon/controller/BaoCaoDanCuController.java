package com.bluemoon.controller;

import com.bluemoon.security.BaoMat;
import com.bluemoon.security.NguoiDungHienTai;
import com.bluemoon.service.baocao.BangBaoCao;
import com.bluemoon.service.baocao.PhanHoiFile;
import com.bluemoon.service.baocaodancu.BaoCaoDanCuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Sprint 4 – Part-01: báo cáo dân cư (BM-US-010, GUI-14). Quyền xem và xuất: HO_DAN_XEM (D21, Proposed). */
@Tag(name = "Báo cáo dân cư (BM-US-010, GUI-14)")
@RestController
@RequestMapping("/api/v1/bao-cao/dan-cu")
@RequiredArgsConstructor
public class BaoCaoDanCuController {
    private final BaoCaoDanCuService service;

    @Operation(summary = "Xem báo cáo: loai = HO | NHAN_KHAU (theo mốc ngay) | BIEN_DONG | TAM_TRU_TAM_VANG (theo tuNgay–denNgay); tuKhoa theo mã hộ/căn/tên/mã NK")
    @PreAuthorize("hasAuthority('HO_DAN_XEM')")
    @GetMapping
    public BangBaoCao xem(@RequestParam(required = false) String loai, @RequestParam(required = false) String ngay,
                          @RequestParam(required = false) String tuNgay, @RequestParam(required = false) String denNgay,
                          @RequestParam(required = false) String tuKhoa) {
        return service.lap(new BaoCaoDanCuService.BoLoc(loai, ngay, tuNgay, denNgay, tuKhoa));
    }

    @Operation(summary = "Xuất XLSX cùng bộ lọc (AC-010A/B); ghi nhật ký XUAT_BAO_CAO; thiếu quyền → 403, không tạo file (AC-010C)")
    @PreAuthorize("hasAuthority('HO_DAN_XEM')")
    @GetMapping("/xuat")
    public ResponseEntity<byte[]> xuat(@RequestParam(required = false) String loai, @RequestParam(required = false) String ngay,
                                       @RequestParam(required = false) String tuNgay, @RequestParam(required = false) String denNgay,
                                       @RequestParam(required = false) String tuKhoa) {
        NguoiDungHienTai nd = BaoMat.hienTai();
        BaoCaoDanCuService.FileBaoCao f = service.xuat(new BaoCaoDanCuService.BoLoc(loai, ngay, tuNgay, denNgay, tuKhoa), nd.id(), nd.tenDangNhap());
        return PhanHoiFile.xlsx(f.tenFile(), f.noiDung());
    }
}
