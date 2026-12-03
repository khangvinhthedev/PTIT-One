# PTIT One — Báo cáo tiến độ Phase 1 → Phase 2

Nguồn cho đội slide. Mỗi mục `##` = **một slide**. Dòng có 📸 ở Phase 1
(Slide 3) là chỗ cần ảnh chụp/demo thật — Phase 1 chạy trên một máy, demo
được ổn định. Phase 2 (Slide 6–11) **không yêu cầu demo trực tiếp** (VPN,
máy site có thể chập chờn) — mỗi slide tự giải thích *cách thực hiện hoá*
(thuật toán/kỹ thuật) bằng lời, kèm kết quả đã đo được một lần trên máy
thật.

---

## Slide 1 — Tóm tắt

| | |
|---|---|
| **Phase 1** | Xong — UI/UX + nghiệp vụ đầy đủ trên 1 database tập trung |
| **Phase 2** | 5/5 yêu cầu bắt buộc **PASS**, trên 3 máy thật qua VPN |
| **Hai môn cùng chấm** | Cơ sở dữ liệu phân tán (5 yêu cầu kỹ thuật) + Đồ án thực tập cơ sở (năng lực làm sản phẩm thật) |

---

## Slide 2 — Phase 1 là gì

PTIT One là hệ thống **đăng ký tín chỉ đa cơ sở** — một trường có nhiều cơ
sở (TP.HCM, Hà Nội, Đà Nẵng), mỗi cơ sở tự quản sinh viên, lớp học, điểm của
mình. Phase 1 xây **toàn bộ nghiệp vụ đó** trước, chạy trên 1 database
duy nhất, để:

- Có sản phẩm hoạt động được ngay từ sớm, không chờ hạ tầng phân tán xong
- Dữ liệu demo thật (sinh viên, lớp, điểm) sinh ra ở đây — Phase 2 không
  thể tách dữ liệu chưa tồn tại

Phạm vi: đăng nhập/phân quyền, danh mục đào tạo, mở lớp, đăng ký học phần,
nhập/công bố điểm, thống kê, thông báo — **đủ một chu kỳ học vụ hoàn chỉnh**.

---

## Slide 3 — Phase 1: đã demo được gì

| Nhóm | Nội dung |
|---|---|
| Xác thực | Đăng nhập, refresh, logout, phân quyền theo vai trò |
| Học vụ | Môn học, lớp học phần, đợt đăng ký, đăng ký/huỷ học phần |
| Điểm | Nhập điểm, công bố, khoá điểm |
| Khác | Thống kê, thông báo, hồ sơ cá nhân |

📸 **Demo trực tiếp:** đăng nhập → đăng ký học phần → xem điểm/lịch (1 phiên SV)
📸 **Demo trực tiếp:** Admin cơ sở mở lớp + mở đợt đăng ký
📸 **Demo trực tiếp:** 100 luồng tranh 30 chỗ — đúng 30 vào, không ai vào
thừa — đây là ca kiểm tương tranh sẽ **dùng lại nguyên vẹn** ở Phase 2

---

## Slide 4 — Từ một database đến ba cơ sở thật

Phase 1 trả lời: *"Hệ thống làm được gì."* Phase 2 trả lời câu hỏi khó hơn:
**"Khi dữ liệu không còn nằm chung một chỗ, hệ thống còn đúng không?"**

Ba cơ sở trong đời thực không chia sẻ một ổ cứng — chúng đặt tại ba thành
phố cách nhau hàng nghìn km. Phase 2 là bước đưa đúng nghiệp vụ của Phase 1
ra chạy trên đúng thực tế đó: tách dữ liệu, nhân bản phần dùng chung, và giữ
cho mọi ràng buộc (sĩ số, trần tín chỉ, không trùng lịch) vẫn đúng dù dữ
liệu nằm ở ba nơi khác nhau.

---

## Slide 5 — Phase 1 khoá cứng thiết kế Phase 2

Ba quyết định ở Phase 1 không sửa lại được bằng cấu hình ở Phase 2 — sai là
phải viết lại schema:

| Quyết định Phase 1 | Bắt buộc ở Phase 2 |
|---|---|
| `DangKyHocPhan` khoá theo lớp, không theo sinh viên | Tách mảnh phải theo **lớp**, không theo sinh viên |
| Mã lớp mang sẵn mã cơ sở | Phân mảnh tự nhiên, không cần cột định tuyến riêng |
| Bộ đếm sĩ số do ứng dụng giữ | Nhân bản tuyệt đối không được đụng vào bộ đếm này |

---

## Slide 6 — Kiến trúc Phase 2

```
              PTITONE_MASTER (danh mục + danh bạ)
                        │
        nhân bản MỘT CHIỀU qua VPN
                        │
     ┌──────────────────┼──────────────────┐
     ▼                  ▼                  ▼
  HCM                  HN                 ĐN
  (Subscriber)      (Subscriber)      (Subscriber)
```

Ba cơ sở đối xứng — không cơ sở nào có đặc quyền lên dữ liệu cơ sở khác.
Master không chứa dữ liệu vận hành (không có sinh viên, lớp, điểm) — chỉ giữ
cái **dùng chung**: danh mục môn học, danh bạ định vị người dùng thuộc cơ sở
nào.

📸 **Ảnh:** sơ đồ kiến trúc vẽ lại đẹp từ hình trên

---

## Slide 7 — Yêu cầu #1 và #2: dữ liệu đặt đúng chỗ, dùng chung đồng bộ

**#1 Phân mảnh ngang — dữ liệu "thuộc về" đúng cơ sở của nó.**
Sinh viên, lớp, điểm của cơ sở nào thì nằm ở database của cơ sở đó. Không
phải chia ngẫu nhiên — chia theo **ai sở hữu dữ liệu đó trong thực tế**.
*Thuật toán:* mỗi dòng dữ liệu đã mang sẵn mã cơ sở ngay trong khoá của nó
(ví dụ mã lớp `BAS1150-2026-1-HCM01` chứa sẵn `HCM`) — nên quy tắc ghi dữ
liệu chỉ đơn giản là "khớp mã nào thì ghi vào database của cơ sở đó".

**#2 Nhân bản một chiều — dữ liệu dùng chung chỉ có một nguồn sự thật.**
Danh mục môn học, chương trình đào tạo: Master là nơi **duy nhất** được sửa,
rồi tự động sao y nguyên xuống cả ba cơ sở trong vài giây. Ba cơ sở chỉ
được đọc, không được sửa — tránh tình trạng ba nơi tự sửa, sinh ra ba phiên
bản "môn học" khác nhau.
*Thuật toán:* SQL Server tự ghi lại từng thay đổi tại Master vào một nhật
ký giao dịch, rồi phát lại **đúng những thay đổi đó**, **đúng thứ tự**, cho
từng cơ sở — không phải chép lại toàn bộ bảng mỗi lần.

| Yêu cầu | Kết quả đã đo được |
|---|---|
| #1 Phân mảnh | 10/10 bảng khớp số dòng, kiểm trên 3 máy thật |
| #2 Nhân bản | Sửa tại Master → cả 3 cơ sở nhận được sau tối đa **9 giây** — đo thật qua Radmin VPN trên 3 máy vật lý (HCM 9s, ĐN 9s, HN 7s), không phải đo trong một máy |

---

## Slide 8 — Yêu cầu #3: giao dịch phân tán (2PC)

**Tình huống:** sinh viên chuyển cơ sở học (ví dụ HCM → Hà Nội). Việc này
phải ghi vào **hai** database — xoá ở nơi cũ, tạo ở nơi mới — và **không
được phép dở dang**: hoặc cả hai nơi cùng xong, hoặc không nơi nào đổi gì cả.
Nếu giữa chừng mất mạng mà một nơi đã lỡ ghi, sinh viên đó coi như "biến
mất" khỏi hệ thống.

**Cách giải quyết — 2PC (Two-Phase Commit):** cả hai database cùng được hỏi
"sẵn sàng chưa" trước, chỉ khi **cả hai** đều gật mới cho ghi thật; một bên
từ chối thì cả hai cùng huỷ, không ai đổi gì.

| Thử nghiệm | Kết quả |
|---|---|
| Cho qua bình thường | Cả hai nơi cùng cập nhật |
| Ép lỗi giữa chừng | Cả hai nơi cùng **quay lui**, không nơi nào bị lỡ dở |

*Thuật toán:* hai giai đoạn — **Hỏi** (Prepare: cả hai nơi khoá dữ liệu và
báo "sẵn sàng") rồi mới **Ghi thật** (Commit); nếu một bên báo không sẵn
sàng (hoặc mất mạng), bộ điều phối ra lệnh **Huỷ** (Rollback) ở cả hai nơi —
không có trạng thái nửa vời vì không bên nào được ghi thật trước khi cả hai
cùng gật.

---

## Slide 9 — Yêu cầu #4 và #5: chịu tải, và đọc dữ liệu từ xa cho đúng cách

**#4 Tương tranh — nhiều người tranh cùng một chỗ trống.**
100 sinh viên bấm đăng ký cùng lúc vào một lớp chỉ còn 30 chỗ. Hệ thống phải
cho **đúng 30 người** vào, không ai bị "vào nhầm" làm lớp vượt sĩ số.

**#5 Truy vấn phân tán — hỏi số liệu từ cả ba cơ sở mà không kéo hết dữ
liệu về.** Khi Admin cần biết "cả trường có bao nhiêu sinh viên", hệ thống
hỏi từng cơ sở "cơ sở bạn có bao nhiêu" rồi cộng lại ba con số — thay vì kéo
toàn bộ danh sách sinh viên của cả ba cơ sở về rồi mới đếm.

| Yêu cầu | Kết quả đo được |
|---|---|
| #4 Tương tranh | 100 luồng tranh 30 chỗ → đúng 30, không lệch |
| #5 Truy vấn phân tán | Hỏi gọn: 1 dòng/33 ms — so với kéo hết dữ liệu về: 50.000 dòng/118 ms |

*Thuật toán #4 — cập nhật có điều kiện:* không "đếm rồi mới quyết" (hai
người cùng đếm ra 29 thì cùng lọt), mà gộp đếm-và-ghi vào **một câu lệnh**:
"tăng số đã đăng ký thêm 1, **nhưng chỉ khi** số đó còn nhỏ hơn sĩ số tối
đa". CSDL tự xếp hàng 100 lệnh này; 30 lệnh đầu đủ điều kiện thì thắng, 70
lệnh sau thấy điều kiện đã sai nên tự bị chặn — không cần khoá tay ở tầng
ứng dụng.

*Thuật toán #5 — gom tại chỗ rồi mới cộng (scatter–gather):* thay vì kéo
toàn bộ danh sách sinh viên của ba cơ sở về Master rồi đếm, Master gửi
**cùng một câu hỏi** "đếm giúp tôi" tới cả ba cơ sở; mỗi cơ sở tự đếm trên
dữ liệu của mình, trả về đúng **một con số**; Master chỉ cộng ba con số đó.
Phép tính được đẩy xuống nơi có dữ liệu, không kéo dữ liệu lên nơi cần tính.

---

## Slide 10 — Đăng ký lớp ở cơ sở khác (nghiệp vụ mở rộng)

**Tình huống:** sinh viên HCM muốn học một lớp **trực tuyến** đang mở ở Hà
Nội. Đây là giao dịch chạm **hai** database, nhưng khác hẳn Slide 8 — xảy ra
rất thường xuyên (hàng chục nghìn lượt/ngày cao điểm), nên **không dùng
2PC** (giữ khoá cả hai nơi cùng lúc sẽ làm hệ thống nghẽn).

**Cách làm — hỏi tuần tự, có trạng thái chờ:**

1. Sinh viên gửi yêu cầu → Home (cơ sở nhà) ghi nhận, **giữ chỗ tín chỉ** cho
   sinh viên, trạng thái "đang chờ duyệt"
2. Home hỏi sang Host (cơ sở có lớp) → Host tự kiểm còn chỗ không, ghi kết
   quả
3. Home đọc kết quả, cập nhật "đã đăng ký" hoặc "bị từ chối"

Nếu mất mạng giữa chừng, hệ thống **hỏi lại đúng yêu cầu cũ** thay vì tạo
yêu cầu mới — không bao giờ ghi danh hai lần cho cùng một yêu cầu.

*Thuật toán — Saga + người nhận biết trùng (Idempotent Receiver):* thay một
giao dịch 2PC bằng một **chuỗi bước có trạng thái chờ an toàn** ở giữa
("đang chờ duyệt" không làm hỏng gì nếu dừng ở đó mãi); mỗi yêu cầu mang
**một mã riêng** — hỏi lại bằng đúng mã cũ thì Host nhận ra đã xử lý rồi và
trả lại đúng kết quả cũ, không xử lý trùng lần hai.

---

## Slide 11 — Cấp tài khoản xuyên cơ sở (nghiệp vụ mở rộng)

**Tình huống:** Admin Master cấp hồ sơ cho một sinh viên mới, cơ sở nhà là
Đà Nẵng. Nhưng Master **không chứa** dữ liệu sinh viên — hồ sơ thật phải nằm
ở Đà Nẵng. Nếu Admin ngồi ở HCM mà chờ ghi thẳng sang Đà Nẵng, một đường
mạng chập chờn là cả thao tác treo.

**Cách làm — ghi một nơi, tự động chuyển đi (Outbox):**

1. Master ghi nhận "đã cấp" **và** một dòng "cần chuyển tiếp" trong **cùng
   một lần ghi**
2. Một tiến trình nền tự động đọc dòng "cần chuyển tiếp", ghi dữ liệu thật
   sang Đà Nẵng
3. Chuyển xong mới đánh dấu hoàn tất — chuyển hỏng thì tự thử lại, không
   mất yêu cầu

Admin không phải chờ mạng tới Đà Nẵng phản hồi mới xong việc — tách "ghi
nhận" ra khỏi "chuyển dữ liệu đi".

*Thuật toán — Transactional Outbox:* "ghi nhận" và "ghi dòng cần chuyển"
nằm trong **cùng một giao dịch** tại Master, nên không thể xảy ra cảnh ghi
nhận xong mà quên gửi đi. Tiến trình nền đọc dòng chưa xử lý, ghi dữ liệu
thật ở Đà Nẵng **trước**, chỉ đánh dấu "đã gửi" **sau** khi chắc chắn ghi
thành công — đảo thứ tự hai bước này là mất sự kiện vĩnh viễn.

---

## Slide 12 — Còn lại

| Việc | Ghi chú |
|---|---|
| Giữ 3 máy ổn định cùng lúc trên VPN | Vướng hạ tầng vật lý, không phải code |
| Ảnh chụp đầy đủ cho báo cáo | Đang hoàn thiện |
| X-Ray Phân Tán, frontend liên cơ sở | Phần nâng cao — cắt được nếu thiếu giờ |

---

## Slide 13 — Vì sao đây là bài toán thật, không phải bài tập

Trường nhiều cơ sở: mỗi nơi vận hành gần như độc lập, nhưng vẫn là một tổ
chức, cần số liệu toàn hệ thống. **Đây là bài toán của mọi tổ chức đa chi
nhánh** — ngân hàng, chuỗi bán lẻ, bệnh viện đa cơ sở, không riêng giáo dục.

---

## Slide 14 — 4 lý do bắt buộc phân tán

> ⚠️ Không dùng lý do "tải cao" — với quy mô này một máy chủ tầm trung vẫn
> xử lý được. Lập luận đó yếu, dễ bị bẻ.

1. **Địa lý** — các cơ sở cách nhau ~1.700 km, không máy nào tối ưu được
2. **Tự chủ quản trị** — mỗi cơ sở tự chịu trách nhiệm dữ liệu của mình
3. **Cô lập lỗi** — một cơ sở sập không kéo sập cơ sở khác
4. Yêu cầu môn học

---

## Slide 15 — Số liệu thật đứng sau quyết định

| Quan sát thực tế | Quyết định kỹ thuật |
|---|---|
| >99% truy cập là trong nội bộ một cơ sở | Dữ liệu đặt tại chỗ, không hỏi qua mạng |
| Danh mục: đọc nhiều, sửa rất hiếm | Nhân bản một chiều |
| Đăng ký học phần dồn vào ít dòng dữ liệu | Giữ cùng chỗ với bộ đếm chỗ trống |
| Liên cơ sở chỉ ~0,5% lượt dùng | Chỉ dùng kỹ thuật nặng (saga/2PC) cho phần nhỏ này |

---

## Slide 16 — Ứng dụng ngoài ngành giáo dục

| Đã làm trong đồ án | Dùng được cho |
|---|---|
| Dữ liệu thuộc đúng nơi phát sinh | Chi nhánh ngân hàng, kho hàng bán lẻ, cơ sở bệnh viện |
| Nhân bản dữ liệu dùng chung | Danh mục sản phẩm, biểu phí, quy định tập đoàn |
| Giao dịch xuyên chi nhánh an toàn | Chuyển khoản liên chi nhánh, đặt hàng liên kho |
| Đồng bộ dữ liệu hai chiều có kiểm soát | Đồng bộ tồn kho, hồ sơ khách hàng |

---

## Slide 17 — Vì sao dự án này cũng có giá trị cho môn Đồ án thực tập cơ sở

Môn Cơ sở dữ liệu phân tán chấm **5 yêu cầu kỹ thuật** (Slide 7–9). Môn Đồ
án thực tập cơ sở nhìn vào **cách làm ra một sản phẩm thật**, nên cần nêu
riêng:

| Tiêu chí thường được đánh giá | PTIT One đã có |
|---|---|
| Giải quyết một bài toán thật, không phải đề bài giả định | Bài toán đa chi nhánh có thật (Slide 13) |
| Có kiểm thử, không chỉ "chạy là xong" | 194 test tự động, kiểm tự động đối soát dữ liệu sau mỗi lần triển khai |
| Vận hành được, không chỉ code chạy trên máy lập trình viên | Triển khai thật trên 3 máy vật lý qua VPN, có script tự động hoá cài đặt/kiểm tra |
| Có tầng bảo mật, không chỉ nghiệp vụ đúng | Phân quyền theo vai trò ở cả tầng ứng dụng lẫn tầng CSDL |
| Khả năng mở rộng/tái dùng cho bài toán khác | Slide 16 — mẫu kiến trúc áp dụng được cho doanh nghiệp thật |

---

## Slide 18 — Kết luận

- Phase 1 không phải bước đệm — nó khoá cứng toàn bộ thiết kế Phase 2
- Phase 2 chứng minh đủ 5 yêu cầu bằng số đo thật trên hạ tầng thật
- Kiến trúc này tái dùng được cho mọi tổ chức đa chi nhánh, không chỉ trường học,
  và thể hiện năng lực làm sản phẩm thật — không chỉ bài tập đúng lý thuyết
