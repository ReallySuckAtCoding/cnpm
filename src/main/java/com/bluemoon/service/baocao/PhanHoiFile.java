package com.bluemoon.service.baocao;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/** Sprint 4 (Part-04): phản hồi tải file XLSX có tên file tiếng Việt (RFC 5987) và không lưu đệm. */
public final class PhanHoiFile {
    private PhanHoiFile() {
    }

    public static ResponseEntity<byte[]> xlsx(String tenFile, byte[] noiDung) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.parseMediaType(XuatXlsx.KIEU_MIME));
        h.setContentDisposition(ContentDisposition.attachment().filename(tenFile, StandardCharsets.UTF_8).build());
        h.setCacheControl("no-store");
        h.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.CONTENT_DISPOSITION);
        return ResponseEntity.ok().headers(h).body(noiDung);
    }
}
