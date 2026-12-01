# Nhật ký thay đổi

Chỉ ghi những gì **phiên bản hiện tại** đang làm được. Lịch sử các bản trước không còn được lưu ở đây.

## [1.4.0] — đang phát triển (chưa phát hành, chưa chạy thử trên Windows: `NOT_RUN`)

### Emulator (Java) — `BUILD_VERIFIED` + kiểm thử tự động trên Linux
- Menu **Options**: **Hiển thị...** (hộp thoại: mức phóng x1–x4 của cửa sổ Scaled display, nội suy Gần nhất/Mượt, luôn trên cùng, toàn màn hình, Khôi phục mặc định), **Toàn màn hình (F11)**, **Luôn nằm trên cùng**. Mặc định giữ đúng cách cũ (Gần nhất). Menu **Che779**: **Tự dọn khi HEAP vượt ngưỡng** (Tắt/70/80/90%), **Xem RAM / CPU**. Chưa có giao diện Tối/Sáng cho Emulator V1 (khung MicroEmulator cũ).
- Menu **File**: Xuất/Nhập bộ dữ liệu (.zip; mật khẩu proxy mã hóa lại bằng cụm mật khẩu, để trống = không xuất), Khôi phục từ sao lưu, Mở thư mục dữ liệu. Menu **Help**: Mở thư mục dữ liệu, Xuất báo cáo lỗi (không chứa proxy).
- `proxies.txt` có dòng đầu `#che779 schema=2`; mật khẩu proxy mã hóa AES-GCM (khóa ngẫu nhiên trong `.key`); tệp cũ tự chuyển đổi khi mở.
- `che779.xml` và `proxies.txt` ghi nguyên tử; lần ghi đầu mỗi phiên sao lưu bản cũ vào `backup/<ngày-giờ>/` (giữ 5 bản).
- Linux/Termux: thư mục riêng `~/.che779/Che779-Emulator`; dữ liệu cũ ở `~/.che779` được **chép** sang (không xóa bản cũ).

### Remoter Windows (C#) — chỉ CI biên dịch, chưa chạy thử (`NOT_RUN`)
- Thanh menu: Tệp (Lưu/Nạp hồ sơ, Khôi phục cấu hình từ sao lưu, Mở thư mục dữ liệu, Thoát), Xem (Giao diện tối, Luôn nằm trên cùng), Trợ giúp (Phiên bản, Mở thư mục dữ liệu).
- Cột **Ghi chú** và **Nhóm** cho từng tab (sửa trực tiếp, lưu trong cấu hình); menu **Xem → Tích chọn theo nhóm...** tích chọn cả nhóm.
- **Bố cục Mới** (mặc định) và **Bố cục Cổ điển** (như 1.3.1), đổi ở **Xem → Bố cục**, lưu trong ini (`layout`). Bố cục Mới: thanh điều hướng trái (Cửa sổ / Cài đặt, Tối/Sáng, Phiên bản), thanh công cụ có ô **Tìm tab** (lọc theo tên, game, ghi chú, nhóm, trạng thái), trạng thái dạng chip màu, màu nhóm theo tên nhóm, panel phải (đồng bộ & bàn phím, tiện ích) và thẻ **Trung tâm sự kiện** (ghi Bắt đầu/Dừng/Đóng hết/Ngủ/Thức/Dọn RAM/tab thoát). Hai bố cục dùng chung điều khiển nên Macro, hẹn giờ, hồ sơ, bàn phím đầy đủ… giữ nguyên.
- Chưa làm: phím nóng toàn cục, đồng bộ theo nhóm màu, nút Treo→khởi động lại.
- `che779_remoter.ini` có dòng đầu `#che779 schema=2`, ghi qua tệp tạm, sao lưu 5 bản vào `backup\` ở lần lưu đầu mỗi phiên.

## [1.3.1] — Bản phát hành (chỉ Windows)

- **Nhật ký build:** CI đăng log mỗi lần push main lên Release `buildlog`; Phát hành kiểm tra thẻ khớp `VERSION`.
So với 1.3.0: lệnh chụp màn hình của cổng IPC chỉ ghi tệp `.png` và từ chối đích không phải tệp thường (giảm rủi ro ghi đè tệp tùy ý; token IPC vẫn chưa có). Chưa chạy thử trên Windows (`NOT_RUN`).

> Từ 1.3.0 repo này chỉ dành cho Windows. Bản Linux (kể cả Remoter Linux) nằm ở Che779-Linux.

### Che779 Emulator (Java)
- Chạy game J2ME `.jar`, mỗi game một tiến trình Java riêng, dựa trên MicroEmulator 3.0.0.
- Menu **Che779**: Clean RAM, Sleep (F12) và tự Sleep, giảm FPS, tốc độ game (bước 0,1), giảm đồ họa, màu.
- Thay IP máy chủ: ưu tiên `server.txt` trong jar game, rồi máy chủ chọn từ `servers.txt`, rồi tự nhập IP/cổng.
- Quản lý Proxy HTTP (có xác thực) và SOCKS5.
- Cổng điều khiển IPC chỉ mở trên `127.0.0.1`, JSON một dòng; 17 lệnh (xem `docs/IPC_PROTOCOL.md`).
- Dữ liệu cấu hình nằm ngoài thư mục chương trình (`%APPDATA%\Che779\Che779-Emulator`).

### Che779 Remoter — Windows (C#)
- Mở nhiều tab game cùng lúc, theo dõi trạng thái (cổng, CPU, RAM, PID), Hiện/Ẩn, Ngủ, dừng và mở lại.
- Tự sắp xếp cửa sổ theo lưới; Hiện lại từng tab về đúng vị trí cũ.
- Đồng bộ phím, đồng bộ chuột, bàn phím ảo đầy đủ.
- Macro phím (ghi rồi phát lặp), chụp màn hình, hẹn giờ đóng, tự mở lại tab khi thoát.
- Lưu và nạp hồ sơ `.che779`; tách dữ liệu từng tab; giao diện tối.

### Phát hành
- Gắn thẻ `vX.Y.Z` → GitHub Actions build **trên Windows** (`build_emulator.ps1` + `dotnet build`) và tạo `Che779-Emulator-<phiên bản>-Windows.zip` cùng `SHA256SUMS.txt` (mã băm tính sau cùng trên đúng file zip).
