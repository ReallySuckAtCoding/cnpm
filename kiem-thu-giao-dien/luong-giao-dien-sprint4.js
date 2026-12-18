// Luồng giao diện Sprint 4: tra cứu khoản thu (US-017), thống kê phí bắt buộc (US-018),
// thống kê đóng góp (US-019), xuất XLSX (US-020), báo cáo dân cư (US-010) và quyền xem/xuất.
// Chỉ đọc dữ liệu: chạy được trên CSDL có seed Sprint 1–3 (+ schema_sprint4), dùng ngày chốt cố định.
// Ảnh đánh số từ 80. Người phụ trách rà soát: Lường Nguyễn Anh Minh.
const { chromium } = require('playwright-core');
const fs = require('fs');
const OUT = process.argv[2]; const B = 'http://localhost:8080'; const PW = process.env.MAT_KHAU_DEMO || 'BlueMoon@2026';
let stt = 80;
function kiem(ten, dk) { console.log(dk ? 'Đạt' : 'KHÔNG ĐẠT', ten); if (!dk) process.exitCode = 1; }
(async () => {
  const br = await chromium.launch({ executablePath: process.env.CHROME_PATH || '/usr/bin/google-chrome', args: ['--no-sandbox'] });
  const moi = async () => { const c = await br.newContext({ viewport: { width: 1440, height: 900 }, acceptDownloads: true }); return c.newPage(); };
  const chup = (p, ten) => p.screenshot({ path: `${OUT}/${stt++}-${ten}.png`, fullPage: true });
  const dangNhap = async (p, u) => { await p.goto(B + '/login.html'); await p.fill('#tenDangNhap', u); await p.fill('#matKhau', PW); await p.click('#nut-dang-nhap'); await p.waitForURL(/trang-chu/, { timeout: 8000 }); };
  const chu = async (p, sel) => (await p.textContent(sel)) || '';
  const taiVe = async (p) => { const [d] = await Promise.all([p.waitForEvent('download', { timeout: 10000 }), p.click('#nut-xuat')]); const duong = `${OUT}/${d.suggestedFilename()}`; await d.saveAs(duong); return { ten: d.suggestedFilename(), co: fs.statSync(duong).size }; };

  const a = await moi(); await dangNhap(a, 'thu01');
  kiem('Menu thu01 có nhóm "Tra cứu & báo cáo" với Tra cứu khoản thu, Thống kê phí bắt buộc', (await a.locator('nav >> text=Tra cứu khoản thu').count()) > 0 && (await a.locator('nav >> text=Thống kê phí bắt buộc').count()) > 0);
  kiem('Menu thu01 (không có HO_DAN_XEM) không có Báo cáo dân cư', (await a.locator('nav >> text=Báo cáo dân cư').count()) === 0);

  // US-017
  await a.goto(B + '/tra-cuu-khoan-thu.html'); await a.waitForTimeout(800);
  await a.fill('#tuKhoa', 'HD002'); await a.fill('#thang', '2026-11'); await a.click('#form-loc button[type=submit]'); await a.waitForTimeout(800);
  const bang = await chu(a, '#than-bang');
  kiem('US-017 Lọc HD002 kỳ 11/2026 thấy bảng kê BK-202611-HD002 và phiếu PT-202611-00001', bang.includes('BK-202611-HD002') && bang.includes('PT-202611-00001')); await chup(a, 'tra-cuu-hd002');
  await a.click('#nut-xoa-loc'); await a.waitForTimeout(500);
  await a.selectOption('#dotId', '1'); await a.click('#form-loc button[type=submit]'); await a.waitForTimeout(800);
  const bangDot = await chu(a, '#than-bang');
  kiem('US-017 Lọc theo đợt DOT-2026-01 chỉ ra dòng đóng góp tự nguyện', bangDot.includes('Tự nguyện') && !bangDot.includes('Bắt buộc')); await chup(a, 'tra-cuu-theo-dot');
  await a.click('#nut-xoa-loc'); await a.fill('#tuKhoa', 'KHONG-TON-TAI-XYZ'); await a.click('#form-loc button[type=submit]'); await a.waitForTimeout(800);
  kiem('US-017 Không có kết quả hiển thị thông báo rõ ràng', (await chu(a, 'main')).includes('Không tìm thấy')); await chup(a, 'tra-cuu-rong');
  await a.click('#nut-xoa-loc'); await a.fill('#tuKhoa', 'HD002'); await a.click('#form-loc button[type=submit]'); await a.waitForTimeout(800);
  const f1 = await taiVe(a); kiem(`US-020 Xuất XLSX tra cứu: ${f1.ten}`, f1.ten.endsWith('.xlsx') && f1.co > 1000);

  // US-018
  await a.goto(B + '/thong-ke-thu-phi.html'); await a.waitForTimeout(600);
  await a.fill('#thang', '2026-11'); await a.fill('#ngayChot', '2026-11-30'); await a.click('#form-loc button[type=submit]'); await a.waitForTimeout(900);
  kiem('US-018 Chốt đúng hạn 30/11: 0 hộ quá hạn', (await chu(a, '#tk-qua-han')).trim().startsWith('0')); await chup(a, 'thong-ke-phi-dung-han');
  await a.fill('#ngayChot', '2026-12-01'); await a.click('#form-loc button[type=submit]'); await a.waitForTimeout(900);
  const quaHan = await chu(a, '#bang-qua-han');
  kiem('US-018 Chốt 01/12 (D+1): danh sách quá hạn có HD001, không có HD002', quaHan.includes('HD001') && !quaHan.includes('HD002'));
  kiem('US-018 Có tỷ lệ thu theo tiền (%)', (await chu(a, '#tk-ty-le')).includes('%')); await chup(a, 'thong-ke-phi-qua-han');
  const f2 = await taiVe(a); kiem(`US-020 Xuất XLSX thống kê phí: ${f2.ten}`, f2.ten.endsWith('.xlsx') && f2.co > 1000);
  await a.fill('#thang', '2026-05'); await a.fill('#ngayChot', '2026-05-31'); await a.click('#form-loc button[type=submit]'); await a.waitForTimeout(900);
  kiem('US-018 Kỳ không phát hành: tỷ lệ "Không áp dụng"', (await chu(a, '#tk-ty-le')).includes('Không áp dụng')); await chup(a, 'thong-ke-phi-khong-ap-dung');

  // US-019
  await a.goto(B + '/thong-ke-dong-gop.html'); await a.waitForTimeout(700);
  await a.selectOption('#dotId', '1'); await a.fill('#ngayChot', '2026-10-31'); await a.click('#form-loc button[type=submit]'); await a.waitForTimeout(900);
  kiem('US-019 Đợt DOT-2026-01: tổng 300.000 đ, 2 hộ', (await chu(a, '#tk-tong')).replace(/\D/g, '') === '300000' && (await chu(a, '#tk-so-ho')).includes('2'));
  kiem('US-019 Nêu mẫu số, không tính nợ', (await chu(a, '#ghi-chu-mau-so')).includes('không bị tính nợ')); await chup(a, 'thong-ke-dong-gop');
  const f3 = await taiVe(a); kiem(`US-020 Xuất XLSX đóng góp: ${f3.ten}`, f3.ten.endsWith('.xlsx') && f3.co > 1000);
  await a.goto(B + '/bao-cao-dan-cu.html'); await a.waitForTimeout(800);
  kiem('US-010 thu01 mở báo cáo dân cư bằng URL → trang 403', a.url().includes('403'));

  // US-010
  const b = await moi(); await dangNhap(b, 'bqt01');
  kiem('Menu bqt01 có Báo cáo dân cư, không có Thống kê phí bắt buộc', (await b.locator('nav >> text=Báo cáo dân cư').count()) > 0 && (await b.locator('nav >> text=Thống kê phí bắt buộc').count()) === 0);
  await b.goto(B + '/bao-cao-dan-cu.html'); await b.waitForTimeout(600);
  await b.selectOption('#loai', 'HO'); await b.fill('#tuKhoa', 'HD001'); await b.click('#form-loc button[type=submit]'); await b.waitForTimeout(900);
  kiem('US-010 Báo cáo hộ tìm HD001 có đúng 1 hộ và nêu điều kiện lọc', (await chu(b, '#than-bang')).includes('Tổng: 1 hộ') && (await chu(b, '#dieu-kien')).includes('HD001')); await chup(b, 'bao-cao-dan-cu-ho');
  const f4 = await taiVe(b); kiem(`US-010 Xuất XLSX báo cáo dân cư: ${f4.ten}`, f4.ten.startsWith('bao-cao-dan-cu-') && f4.ten.endsWith('.xlsx'));
  await b.selectOption('#loai', 'BIEN_DONG'); await b.fill('#tuKhoa', ''); await b.fill('#tuNgay', '2026-01-01'); await b.fill('#denNgay', '2026-12-31'); await b.click('#form-loc button[type=submit]'); await b.waitForTimeout(900);
  kiem('US-010 Báo cáo biến động theo khoảng hiển thị tiêu đề', (await chu(b, '#tieu-de-bc')).length > 0); await chup(b, 'bao-cao-dan-cu-bien-dong');
  await b.goto(B + '/thong-ke-thu-phi.html'); await b.waitForTimeout(800);
  kiem('US-020 bqt01 mở thống kê thu phí bằng URL → trang 403', b.url().includes('403'));
  await br.close();
})().catch(e => { console.error(e); process.exit(1); });
