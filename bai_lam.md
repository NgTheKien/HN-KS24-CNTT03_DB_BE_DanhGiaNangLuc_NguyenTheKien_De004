# Bài làm CinemaBox – Database + Backend

Họ tên: Nguyễn Thế Kiên
Mã sinh viên:
Lớp: HN-KS24-CNTT03

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/movies/{id}/showtimes
- [x] F1  - [x] F2  - [x] F3  - [ ] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):
- Mốc 1 em mới xong POST /api/customers (validate, 409 email trùng). GET /{id}, danh sách có lọc memberLevel và lỗi page/size làm tiếp ở Pha 2.

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Em dùng 3 lớp:
1. **Khoá theo suất chiếu** (`ShowtimeLocks`, mỗi suất một `ReentrantLock`). Request cùng suất xếp hàng, khác suất vẫn chạy song song. Khoá bọc ngoài transaction, nhả sau khi commit/rollback xong, nên request sau luôn thấy đúng số ghế, kể cả khi request trước thanh toán lỗi rồi rollback. Không từ chối nhầm.
2. **Trừ ghế nguyên tử**: `UPDATE showtimes SET available_seats = available_seats - :q WHERE id = :id AND available_seats >= :q`. Trả về 0 dòng là không đủ ghế, ném 409 NOT_ENOUGH_SEATS. Không có khe "đọc xong mới ghi".
3. **CHECK trong DB**: `available_seats >= 0` trong schema.sql, code có sai thì DB vẫn chặn ghế âm.

Không giữ khoá dòng DB trong lúc gọi cổng thanh toán (~80 ms) vì nhiều request xếp hàng dễ lock timeout.

Kiểm chứng: test `nhieuNguoiDatCungLuc...` (12 luồng, 5 ghế: đúng 5 vé 201, 7 lần 409, còn 0 ghế), `dongThoiHaiSuatChieu...`, `dongThoiLanThanhToanLoi...`.

### Cách bạn hoàn tác khi thanh toán lỗi

Trừ ghế, gọi `PaymentGateway.charge()` và lưu vé nằm chung một `@Transactional` (`BookingTxService.book`). Thứ tự: trừ ghế trước, thanh toán sau, rồi mới lưu vé. `charge()` ném `PaymentFailedException` (RuntimeException) thì Spring rollback cả transaction: ghế vừa trừ được trả lại, chưa có dòng bookings nào. `GlobalExceptionHandler` đổi lỗi đó thành 402 PAYMENT_FAILED. Không đủ ghế thì ném 409 trước khi gọi thanh toán nên không bị trừ tiền.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

Lớp `vn.rikkei.cinemabox.booking.BookingApiTest`. Mỗi test tự tạo khách và suất chiếu riêng, không dùng id cứng.

| Test | Kiểm tra |
| --- | --- |
| `datVeHopLe_tra201_truGhe_luuVeConfirmedCoPaymentRef` | 201 đúng body, trừ đúng ghế, vé CONFIRMED có paymentRef `PAY-...` |
| `khachGold_duocGiam5Phan_lamTronXuong` | GOLD: 99.999 × 3 giảm 5% = 284.997 (làm tròn xuống) |
| `datDungBangSoGheConLai_duoc_vuotThi409_vaKhongDoiDuLieu` | Đặt hết đúng 3/3 ghế được; đặt thêm 409 NOT_ENOUGH_SEATS, dữ liệu không đổi |
| `duLieuSai_tra400_khongDoiDuLieu` | quantity 0 và 6, body rỗng (3 lỗi details), JSON hỏng: 400; ghế không đổi |
| `khachHoacSuatChieuKhongTonTai_tra404` | Khách hoặc suất không có: 404 NOT_FOUND |
| `thanhToanBiTuChoi_tra402_gheGiuNguyen_khongCoVeConfirmed` | 1.200.000 > hạn mức: 402, ghế giữ nguyên, 0 vé CONFIRMED (hoàn tác) |
| `huyVe_traLaiGhe_huyLanHaiThi409_veKhongTonTaiThi404` | Huỷ: 200 CANCELLED, trả ghế; huỷ lại: 409 INVALID_STATE; vé không có: 404 |
| `nhieuNguoiDatCungLuc_banDungBangSoGhe_khongVuot` | 12 luồng vào suất 5 ghế: đúng 5 thành công, ghế = 0 |
| `dongThoiLanThanhToanLoi_veHopLeVanDatDuoc_duLieuKhop` | 12 luồng, nửa bị từ chối thanh toán: 6 × 201, 6 × 402, ghế ban đầu = còn lại + vé CONFIRMED |
| `dongThoiHaiSuatChieu_khongSuatNaoBanVuot` | 16 luồng chia 2 suất (3 và 4 ghế): mỗi suất bán đúng số ghế |

Chạy: `./gradlew test` (hoặc Run All Tests trong IntelliJ).

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
| --- | --- | --- | --- |
| 1 | Dán link repo và đề 04, nhờ làm Mục 4.3: API đặt vé, chống bán vượt ghế khi đồng thời, hoàn tác khi thanh toán lỗi, huỷ vé | Khoá theo suất chiếu bọc ngoài transaction + UPDATE trừ ghế có điều kiện + CHECK `available_seats >= 0`; trừ ghế, charge, lưu vé chung một `@Transactional`; thêm `decreaseSeats/increaseSeats` vào ShowtimeRepository | **Giữ**. Em giữ nguyên query `findByMovieIdOrderByStartTime` của 4.1.4 khi gộp ShowtimeRepository. Hiểu vì sao không giữ khoá dòng DB lúc gọi thanh toán 80 ms. Kiểm chứng: `./gradlew test` ra ___ test xanh |
| 2 | Nhờ viết test cho tình huống khó, có test đồng thời | 10 test MockMvc, test đồng thời dùng ExecutorService + CountDownLatch, mỗi test tự tạo khách và suất | **Sửa**: đổi theo đề 04 (quantity tối đa 5 nên test 6 thay 11; GOLD giảm 5% nên kỳ vọng 284.997) |
| 3 | Nhờ xem lại API khách hàng còn thiếu gì so với 4.2.4 | Thiếu GET /{id}, danh sách có `memberLevel`, kiểm tra page/size (size 1–25), JSON hỏng đang trả VALIDATION_FAILED thay vì BAD_REQUEST | **Giữ**. Thêm `findByMemberLevel`, `BadRequestException`, sửa handler JSON hỏng thành BAD_REQUEST. Kiểm chứng bằng curl: ___ |
