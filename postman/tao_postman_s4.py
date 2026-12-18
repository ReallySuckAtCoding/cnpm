import json, sys
B='{{baseUrl}}'
items=[]
def req(name, method, path, token=None, body=None, tests=(), pre=None):
    h=[{"key":"Content-Type","value":"application/json"}]
    if token: h.append({"key":"Authorization","value":"Bearer {{"+token+"}}"})
    p=path.split('?')[0].strip('/').split('/')
    r={"method":method,"header":h,"url":{"raw":B+path,"host":[B],"path":p}}
    if '?' in path:
        r["url"]["query"]=[{"key":kv.split('=')[0],"value":kv.split('=',1)[1]} for kv in path.split('?',1)[1].split('&')]
    if body is not None: r["body"]={"mode":"raw","raw":body if isinstance(body,str) else json.dumps(body,ensure_ascii=False)}
    ev=[{"listen":"test","script":{"exec":list(tests),"type":"text/javascript"}}]
    if pre: ev.append({"listen":"prerequest","script":{"exec":list(pre),"type":"text/javascript"}})
    items.append({"name":name,"request":r,"event":ev})
def st(c): return f"pm.test('HTTP {c}', () => pm.response.to.have.status({c}));"
def ma(m): return f"pm.test('ma_loi {m}', () => pm.expect(pm.response.json().ma_loi).to.eql('{m}'));"
def setv(k,expr): return f"pm.collectionVariables.set('{k}', {expr});"
J="pm.response.json()"
def co(ten, bieuThuc): return f"pm.test('{ten}', () => pm.expect({bieuThuc}).to.be.true);"

# Sprint 4: BM-US-010, 017, 018, 019, 020. Chỉ ĐỌC dữ liệu (không ghi CSDL) nên chạy được nhiều lần,
# miễn là CSDL có seed Sprint 3 (kỳ 11/2026 phát hành, hạn 30/11/2026, HD002 nộp 15/11/2026; đợt DOT-2026-01).
# Các phép thử dùng ngày chốt cố định (trước 12/2026) nên không bị lệch bởi giao dịch do Postman/UI Sprint 3 tạo.
for u,k in [('admin','tkAdmin'),('bqt01','tkBqt'),('xem01','tkXem'),('thu01','tkThu')]:
    req(f"S-0 Đăng nhập {u}","POST","/api/v1/auth/dang-nhap",body='{"tenDangNhap": "%s", "matKhau": "{{matKhauDemo}}"}'%u,tests=[st(200),setv(k,J+".token")])
req("Điểm sức khỏe không cần đăng nhập","GET","/api/v1/he-thong/suc-khoe",tests=[st(200),
    "pm.test('UP + CSDL OK', () => { pm.expect("+J+".trangThai).to.eql('UP'); pm.expect("+J+".csdl).to.eql('OK'); });"])
XLSX=["pm.test('Kiểu XLSX', () => pm.expect(pm.response.headers.get('Content-Type')).to.include('spreadsheetml'));",
      "pm.test('Tên file .xlsx', () => pm.expect(pm.response.headers.get('Content-Disposition')).to.include('.xlsx'));",
      "pm.test('Có nội dung', () => pm.expect(pm.response.responseSize).to.be.above(1000));"]
KHONGFILE="pm.test('Không trả file', () => pm.expect(pm.response.headers.get('Content-Type') || '').to.not.include('spreadsheetml'));"
# ------------------------------------------------------------------ US-018
req("Phân quyền: bqt01 (không có KHOAN_THU_XEM) xem thống kê phí -> 403","GET","/api/v1/thong-ke/phi-bat-buoc?thang=2026-11",'tkBqt',tests=[st(403)])
req("Thiếu kỳ -> 400","GET","/api/v1/thong-ke/phi-bat-buoc",'tkThu',tests=[st(400),ma('DU_LIEU_KHONG_HOP_LE')])
req("Kỳ sai định dạng -> 400","GET","/api/v1/thong-ke/phi-bat-buoc?thang=2026-13",'tkThu',tests=[st(400),ma('DU_LIEU_KHONG_HOP_LE')])
req("Ngày chốt sai định dạng -> 400","GET","/api/v1/thong-ke/phi-bat-buoc?thang=2026-11&ngayChot=30/11/2026",'tkThu',tests=[st(400),ma('DU_LIEU_KHONG_HOP_LE')])
req("AC-018A T=14/11: chưa có giao dịch, đã thu 0","GET","/api/v1/thong-ke/phi-bat-buoc?thang=2026-11&ngayChot=2026-11-14",'tkThu',tests=[st(200),
    "pm.test('Phải thu > 0, đã thu 0, tỷ lệ 0', () => { const d="+J+"; pm.expect(d.phaiThu).to.be.above(0); pm.expect(d.daThu).to.eql(0); pm.expect(d.tyLeTheoTien).to.eql(0); });",
    "pm.test('Chốt 23:59:59 ngày 14/11', () => pm.expect("+J+".thoiDiemChot).to.eql('2026-11-14T23:59:59'));",
    setv('phaiThu11',J+".phaiThu")])
req("AC-018A/B T=30/11 (đúng hạn): HD002 đã nộp, chưa hộ nào quá hạn","GET","/api/v1/thong-ke/phi-bat-buoc?thang=2026-11&ngayChot=2026-11-30",'tkThu',tests=[st(200),
    "const d="+J+"; const h=d.chiTiet.find(x=>x.maHo==='HD002');",
    "pm.test('Phải thu không đổi theo T', () => pm.expect(d.phaiThu).to.eql(pm.collectionVariables.get('phaiThu11')*1));",
    "pm.test('Đã thu = bảng kê HD002, HD002 Đã nộp', () => { pm.expect(d.daThu).to.eql(h.phaiThu); pm.expect(h.trangThai).to.eql('DA_NOP'); });",
    "pm.test('Còn thiếu = phải thu - đã thu', () => pm.expect(d.conThieu).to.eql(d.phaiThu - d.daThu));",
    "pm.test('Tỷ lệ = đã thu/phải thu×100 (2 số lẻ)', () => pm.expect(d.tyLeTheoTien).to.eql(Math.round(d.daThu/d.phaiThu*10000)/100));",
    "pm.test('Ngày D chưa quá hạn', () => { pm.expect(d.soHoQuaHan).to.eql(0); pm.expect(d.hoQuaHan.length).to.eql(0); });",
    "pm.test('Tổng theo loại phí = tổng chung', () => pm.expect(d.theoLoaiPhi.reduce((s,x)=>s+x.phaiThu,0)).to.eql(d.phaiThu));"])
req("AC-018B T=01/12 (D+1): hộ chưa nộp thành quá hạn 1 ngày","GET","/api/v1/thong-ke/phi-bat-buoc?thang=2026-11&ngayChot=2026-12-01",'tkThu',tests=[st(200),
    "const d="+J+";",
    "pm.test('Số hộ quá hạn = số hộ chưa nộp, > 0', () => { pm.expect(d.soHoQuaHan).to.be.above(0); pm.expect(d.soHoQuaHan).to.eql(d.soHoChuaNop); });",
    "pm.test('Quá hạn 1 ngày', () => pm.expect(d.hoQuaHan.every(x=>x.soNgayQuaHan===1 && x.trangThai==='QUA_HAN')).to.be.true);",
    "pm.test('HD002 không trong danh sách quá hạn', () => pm.expect(d.hoQuaHan.some(x=>x.maHo==='HD002')).to.be.false);"])
req("AC-018C Kỳ chưa phát hành: phải thu 0 -> Không áp dụng","GET","/api/v1/thong-ke/phi-bat-buoc?thang=2026-05&ngayChot=2026-05-31",'tkThu',tests=[st(200),
    "pm.test('Tỷ lệ null + ghi chú Không áp dụng', () => { pm.expect("+J+".tyLeTheoTien).to.eql(null); pm.expect("+J+".ghiChuTyLe).to.include('Không áp dụng'); });"])
# ------------------------------------------------------------------ US-019
req("Phân quyền: bqt01 xem thống kê đóng góp -> 403","GET","/api/v1/thong-ke/dong-gop?dotId=1",'tkBqt',tests=[st(403)])
req("AC-019A/B Đợt DOT-2026-01 chốt 31/10: 2 hộ, 300.000 đ","GET","/api/v1/thong-ke/dong-gop?dotId=1&ngayChot=2026-10-31",'tkXem',tests=[st(200),
    "const d="+J+";",
    "pm.test('Tổng thực nhận 300.000', () => pm.expect(d.tongTien).to.eql(300000));",
    "pm.test('2 hộ tham gia, 2 giao dịch', () => { pm.expect(d.soHoThamGia).to.eql(2); pm.expect(d.soGiaoDich).to.eql(2); pm.expect(d.hoThamGia.length).to.eql(2); });",
    "pm.test('AC-019C nêu mẫu số, không tính nợ', () => { pm.expect(d.ghiChuMauSo).to.include('Mẫu số'); pm.expect(d.ghiChuMauSo).to.include('không bị tính nợ'); });",
    "pm.test('Không có trường còn thiếu/nợ', () => pm.expect(JSON.stringify(d)).to.not.include('conThieu'));",
    "pm.test('Tỷ lệ tham gia = hộ tham gia/hộ xét', () => pm.expect(d.tyLeThamGia).to.eql(Math.round(d.soHoThamGia/d.soHoXet*10000)/100));"])
req("AC-019A Chỉ tính giao dịch đến T (chốt 17/10: 1 hộ, 100.000)","GET","/api/v1/thong-ke/dong-gop?dotId=1&ngayChot=2026-10-17",'tkXem',tests=[st(200),
    "pm.test('1 hộ, 100.000', () => { pm.expect("+J+".soHoThamGia).to.eql(1); pm.expect("+J+".tongTien).to.eql(100000); });"])
req("Đợt không tồn tại -> 404","GET","/api/v1/thong-ke/dong-gop?dotId=999999",'tkXem',tests=[st(404)])
# ------------------------------------------------------------------ US-017
req("Phân quyền: bqt01 tra cứu khoản thu -> 403","GET","/api/v1/tra-cuu/khoan-thu?tuKhoa=HD002",'tkBqt',tests=[st(403)])
req("AC-017A Lọc kỳ 11/2026 + HD002: chỉ phí bắt buộc, đã nộp có số phiếu","GET","/api/v1/tra-cuu/khoan-thu?tuKhoa=HD002&thang=2026-11",'tkThu',tests=[st(200),
    "const d="+J+";",
    "pm.test('1 dòng BAT_BUOC', () => { pm.expect(d.tongSo).to.eql(1); pm.expect(d.items[0].loai).to.eql('BAT_BUOC'); });",
    "pm.test('Đã nộp, phiếu PT-202611-00001', () => { pm.expect(d.items[0].trangThai).to.eql('DA_NOP'); pm.expect(d.items[0].soPhieu).to.eql('PT-202611-00001'); });",
    "pm.test('Bộ lọc được nêu', () => pm.expect(d.boLoc['Kỳ']).to.include('2026'));"])
req("AC-017A Lọc theo đợt: chỉ đóng góp tự nguyện, không có phải thu/còn thiếu","GET","/api/v1/tra-cuu/khoan-thu?dotId=1",'tkThu',tests=[st(200),
    "const d="+J+";",
    "pm.test('Có 2 dòng TU_NGUYEN', () => { pm.expect(d.tongSo).to.eql(2); pm.expect(d.items.every(x=>x.loai==='TU_NGUYEN')).to.be.true; });",
    "pm.test('Không phát sinh nợ', () => pm.expect(d.items.every(x=>x.phaiThu===null && x.conThieu===null)).to.be.true);"])
req("AC-017C Xem lại phiếu cũ: số phiếu không đổi","GET","/api/v1/tra-cuu/khoan-thu?tuKhoa=HD002&thang=2026-11",'tkXem',tests=[st(200),
    "pm.test('Vẫn PT-202611-00001', () => pm.expect("+J+".items[0].soPhieu).to.eql('PT-202611-00001'));"])
req("AC-017B Không có kết quả -> danh sách rỗng + thông báo","GET","/api/v1/tra-cuu/khoan-thu?tuKhoa=KHONG-TON-TAI-XYZ",'tkThu',tests=[st(200),
    "pm.test('Rỗng + thông báo', () => { pm.expect("+J+".items.length).to.eql(0); pm.expect("+J+".thongBao).to.be.a('string').and.not.empty; });"])
req("Phân trang sai (size=0) -> 400","GET","/api/v1/tra-cuu/khoan-thu?size=0",'tkThu',tests=[st(400)])
# ------------------------------------------------------------------ US-020
req("AC-020C bqt01 xuất báo cáo phí -> 403, không có file","GET","/api/v1/bao-cao/thu-phi/phi-bat-buoc/xuat?thang=2026-11",'tkBqt',tests=[st(403),KHONGFILE])
req("AC-020A Xuất XLSX phí bắt buộc kỳ 11/2026","GET","/api/v1/bao-cao/thu-phi/phi-bat-buoc/xuat?thang=2026-11&ngayChot=2026-12-01",'tkThu',tests=[st(200)]+XLSX)
req("AC-020B Xuất kỳ không có dữ liệu vẫn có file (ghi Không có dữ liệu)","GET","/api/v1/bao-cao/thu-phi/phi-bat-buoc/xuat?thang=2026-05",'tkThu',tests=[st(200)]+XLSX[:2])
req("AC-020A Xuất XLSX đóng góp tự nguyện","GET","/api/v1/bao-cao/thu-phi/dong-gop/xuat?dotId=1",'tkThu',tests=[st(200)]+XLSX)
req("AC-020A Xuất XLSX kết quả tra cứu","GET","/api/v1/bao-cao/thu-phi/tra-cuu/xuat?tuKhoa=HD002",'tkThu',tests=[st(200)]+XLSX)
req("Xuất sai kỳ -> 400, không có file","GET","/api/v1/bao-cao/thu-phi/phi-bat-buoc/xuat?thang=abc",'tkThu',tests=[st(400),KHONGFILE])
# ------------------------------------------------------------------ US-010
req("AC-010C thu01 (không có HO_DAN_XEM) xem báo cáo dân cư -> 403","GET","/api/v1/bao-cao/dan-cu?loai=HO",'tkThu',tests=[st(403)])
req("AC-010C thu01 xuất báo cáo dân cư -> 403, không có file","GET","/api/v1/bao-cao/dan-cu/xuat?loai=HO",'tkThu',tests=[st(403),KHONGFILE])
req("AC-010D Báo cáo hộ, tìm HD001","GET","/api/v1/bao-cao/dan-cu?loai=HO&ngay=2026-12-01&tuKhoa=HD001",'tkBqt',tests=[st(200),
    "const p="+J+".phan[0];",
    "pm.test('1 hộ HD001', () => { pm.expect(p.dong.length).to.eql(1); pm.expect(p.dong[0][0]).to.eql('HD001'); });",
    "pm.test('AC-010A Bộ lọc được nêu', () => { pm.expect("+J+".boLoc['Từ khóa']).to.eql('HD001'); pm.expect("+J+".boLoc['Mốc ngày']).to.eql('01/12/2026'); });"])
req("AC-010D Báo cáo nhân khẩu, không xuất số CCCD","GET","/api/v1/bao-cao/dan-cu?loai=NHAN_KHAU&tuKhoa=HD001",'tkXem',tests=[st(200),
    "pm.test('Có nhân khẩu HD001', () => pm.expect("+J+".phan[0].dong.length).to.be.above(0));",
    "pm.test('Không có cột CCCD', () => pm.expect(JSON.stringify("+J+".phan[0].cot)).to.not.include('CCCD'));"])
req("Báo cáo biến động theo khoảng","GET","/api/v1/bao-cao/dan-cu?loai=BIEN_DONG&tuNgay=2026-01-01&denNgay=2026-12-31",'tkBqt',tests=[st(200),
    "pm.test('Có phần dữ liệu', () => pm.expect("+J+".phan.length).to.be.above(0));"])
req("Báo cáo tạm trú/tạm vắng theo khoảng","GET","/api/v1/bao-cao/dan-cu?loai=TAM_TRU_TAM_VANG&tuNgay=2026-01-01&denNgay=2026-12-31",'tkBqt',tests=[st(200)])
req("AC-010B Không có kết quả -> danh sách rỗng","GET","/api/v1/bao-cao/dan-cu?loai=HO&tuKhoa=KHONG-TON-TAI-XYZ",'tkBqt',tests=[st(200),
    "pm.test('0 dòng', () => pm.expect("+J+".phan[0].dong.length).to.eql(0));"])
req("Loại báo cáo sai -> 400","GET","/api/v1/bao-cao/dan-cu?loai=SAI",'tkBqt',tests=[st(400),ma('DU_LIEU_KHONG_HOP_LE')])
req("Khoảng ngày ngược -> 400","GET","/api/v1/bao-cao/dan-cu?loai=BIEN_DONG&tuNgay=2026-12-31&denNgay=2026-01-01",'tkBqt',tests=[st(400)])
req("AC-010A Xuất XLSX báo cáo hộ","GET","/api/v1/bao-cao/dan-cu/xuat?loai=HO&tuKhoa=HD001",'tkBqt',tests=[st(200)]+XLSX)
c={"info":{"name":"BlueMoon Sprint 4 – kiểm thử API US-010, 017, 018, 019, 020",
  "description":"Chỉ đọc dữ liệu, chạy được nhiều lần trên CSDL có seed Sprint 1–3 (+ schema_sprint4). Ngày chốt cố định nên không phụ thuộc ngày chạy. Mật khẩu là mật khẩu demo của seed, không phải bí mật thật. Người phụ trách: Lường Nguyễn Anh Minh.",
  "schema":"https://schema.getpostman.com/json/collection/v2.1.0/collection.json"},
  "variable":[{"key":"baseUrl","value":"http://localhost:8080"},{"key":"matKhauDemo","value":"BlueMoon@2026"}],
  "item":items}
json.dump(c,open(sys.argv[1],'w'),ensure_ascii=False,indent=1)
print(len(items))
