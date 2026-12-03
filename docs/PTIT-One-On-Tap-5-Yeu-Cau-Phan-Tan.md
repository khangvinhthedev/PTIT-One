# Ôn tập vấn đáp — 5 yêu cầu bắt buộc môn CSDL Phân tán

Tài liệu học, không phải tài liệu kỹ thuật. Mỗi mục: hiểu đơn giản → cách làm
thật → tự chứng minh bằng SSMS → số đo thật → câu hỏi hay gặp.

Dòng có 🖱️ là thao tác bạn tự làm trong SSMS để vừa ôn vừa chụp ảnh minh hoạ.

---

## 0. Phân biệt 5 khái niệm — hỏi đầu tiên thường là cái này

| Khái niệm | Trả lời 1 câu | Dễ nhầm với |
|---|---|---|
| **Phân mảnh** (Fragmentation) | Một bảng logic bị **chia nhỏ**, mỗi phần nằm ở một nơi | Nhân bản (nhầm vì cả hai đều "nhiều nơi") |
| **Nhân bản** (Replication) | Cùng một dữ liệu được **sao y** ra nhiều nơi, không chia nhỏ | Phân mảnh |
| **Giao dịch phân tán** | Một giao dịch **ghi vào từ 2 database trở lên**, phải cùng thành công hoặc cùng thất bại | Tương tranh |
| **Tương tranh** (Concurrency) | Nhiều người **cùng sửa một dòng** cùng lúc, chỉ một nơi | Giao dịch phân tán |
| **Truy vấn phân tán** | Một câu hỏi cần **gom dữ liệu từ nhiều database** để trả lời | Giao dịch phân tán (khác: truy vấn chỉ đọc) |

**Câu hay hỏi:** "Phân mảnh và nhân bản khác nhau ở đâu, cho ví dụ trong đồ án?"
**Đáp:** Phân mảnh — bảng `SinhVien` chia theo `MaCoSoNha`, sinh viên HCM chỉ
nằm ở `PTITONE_HCM`, không có ở `PTITONE_HN`. Nhân bản — bảng `MonHoc` ở
Master được **sao nguyên vẹn** ra cả 3 site, mỗi site có **đủ** bản sao, không
ai giữ một phần.

---

## 1. Yêu cầu #1 — Phân mảnh ngang

### Hiểu đơn giản
Thay vì một bảng `SinhVien` khổng lồ nằm một chỗ, chia theo **hàng** (ngang,
không phải theo cột) — hàng nào thuộc cơ sở nào thì nằm ở database cơ sở đó.

### Vị từ phân mảnh — phần hay bị hỏi xoáy nhất
| Bảng | Đi theo | Bẫy |
|---|---|---|
| `SinhVien`, `GiangVien`, `TaiKhoan`, `LopHocPhan` | Trực tiếp theo mã cơ sở của chính nó | — |
| `DangKyHocPhan` | ⋉ **`LopHocPhan`** | ⚠️ **KHÔNG** theo `SinhVien` |
| `Diem` | ⋉ `DangKyHocPhan` (dẫn xuất **bậc 2**) | Phải suy từ `DangKyHocPhan`, không suy trực tiếp từ `SinhVien` |

**Vì sao `DangKyHocPhan` theo lớp chứ không theo sinh viên?**
Chỗ ngồi là tài sản của **lớp**, lớp thuộc về cơ sở **mở** nó. Sinh viên HCM
học một lớp mở ở Hà Nội thì dòng đăng ký đó phải nằm ở **Hà Nội** — vì Hà Nội
là nơi quản lý sĩ số, phòng học, giảng viên của lớp đó. Nếu để dòng đăng ký ở
HCM theo sinh viên, Hà Nội sẽ không biết lớp mình đầy hay chưa.

**Câu hay hỏi:** "Nếu phân mảnh `DangKyHocPhan` theo sinh viên thì sai ở đâu?"
**Đáp:** Sĩ số lớp (`SoLuongDaDangKy`) và danh sách ghi danh sẽ nằm tách rời ở
nhiều cơ sở khác nhau tuỳ sinh viên tới từ đâu — cơ sở mở lớp mất khả năng tự
kiểm tra sĩ số của chính lớp mình bằng một câu truy vấn cục bộ, phải hỏi ngược
lại tất cả cơ sở khác. Đây đúng là lỗi đã từng mắc khi thiết kế đồ án này.

### Cách hiện thực hoá
Script `migrate/50-tach-du-lieu.sql` chạy **một lần** trên Master: với mỗi
bảng, lọc đúng điều kiện ở bảng trên rồi `INSERT` sang đúng database site,
theo đúng thứ tự khoá ngoại (cha trước, con sau). Không dùng trigger để tự
tách — tách là thao tác **một lần duy nhất** lúc khởi tạo dữ liệu.

### 🖱️ Tự chứng minh bằng SSMS
1. Mở 3 kết nối SSMS: `DESKTOP-2G45589` (HCM), `DESKTOP-IDRP0NT\PTITONE` (HN),
   `LAPTOP-M28LPG8G\PTITONE` (ĐN) — SQL Server Authentication, `ptitone_admin`.
2. Mỗi kết nối, chạy: `SELECT MaCoSoNha, COUNT(*) FROM dbo.SinhVien GROUP BY MaCoSoNha;`
   trên đúng database (`PTITONE_HCM`/`PTITONE_HN`/`PTITONE_DN`).
3. Chỉ ra: mỗi site **chỉ có đúng một giá trị** `MaCoSoNha` của chính nó — đó
   là bằng chứng trực quan nhất của phân mảnh, dễ giải thích hơn hẳn đọc script.

### Kết quả thật đã đo (hôm nay, 3 máy)
```
SinhVien 8=8  GiangVien 6=6  TaiKhoan 15=15  SinhVienHocKy 5=5  DotDangKy 4=4
LopHocPhan 11=11  LichHoc 11=11  DangKyHocPhan 7=7  DangKyMonHoc 7=7  Diem 7=7
PHAN MANH NGANG: PASS — tổng mọi mảnh bằng đúng số dòng ở CENTRAL
```

---

## 2. Yêu cầu #2 — Nhân bản một chiều (Transactional Replication)

### Hiểu đơn giản
Danh mục dùng chung (môn học, khoa, chương trình đào tạo...) sửa **một nơi
duy nhất** (Master), rồi SQL Server **tự động sao y** xuống cả 3 site trong
vài giây. Site chỉ đọc, không được sửa.

### Cách hiện thực hoá — 3 vai trò của SQL Server Replication
| Vai trò | Ở đâu | Làm gì |
|---|---|---|
| **Publisher** | Master | Nguồn sự thật, nơi duy nhất được ghi |
| **Distributor** | Master (local) | Giữ hàng đợi lệnh đã ghi, chờ gửi đi |
| **Subscriber** | HCM, HN, ĐN | Nhận lệnh, áp vào bản sao của mình |

Cơ chế: SQL Server đọc **transaction log** tại Publisher (không phải chụp lại
toàn bảng), đẩy từng lệnh đã ghi theo **đúng thứ tự** xuống Distributor rồi
tới Subscriber — vì vậy gọi là *transactional*.

### 4 bẫy đã thực sự vấp phải hôm nay — khả năng cao sẽ bị hỏi
| Bẫy | Hậu quả nếu sai | Cách đúng |
|---|---|---|
| Trigger ở Subscriber thiếu `NOT FOR REPLICATION` | Trigger tự chặn luôn Distribution Agent, nhân bản chết với lỗi không liên quan | Luôn thêm `NOT FOR REPLICATION` cho trigger ở site |
| SQL Server Agent chạy bằng virtual account | Không ra được UNC share lúc sinh snapshot (workgroup, không domain) | Tạo tài khoản Windows cục bộ **trùng tên/mật khẩu mọi máy** |
| `@immediate_sync = 'false'` nhưng không sinh lại snapshot sau khi thêm subscription | Subscriber rỗng dữ liệu mà Replication Monitor không báo đỏ | Luôn sinh lại Snapshot Agent sau `sp_addsubscription` |
| Subscriber không `DENY INSERT/UPDATE/DELETE` | Site có thể tự sửa, sinh ra 3 phiên bản dữ liệu khác nhau | `DENY` là lớp chính, trigger chỉ là lớp phụ |

### 🖱️ Tự chứng minh bằng SSMS
1. Connect Master → chuột phải **Replication** → **Launch Replication
   Monitor**. Xem cây bên trái → publication `PUB_ThamChieu` → tab **"All
   Subscriptions"**: cả 3 dòng phải **Running / Excellent**.
2. Đo độ trễ thật bằng tracer token (chạy trên Master):
   ```sql
   EXEC sp_posttracertoken @publication = 'PUB_ThamChieu';
   -- đợi 15-20 giây
   EXEC sp_helptracertokens @publication = 'PUB_ThamChieu';   -- lấy tracer_id mới nhất
   EXEC sp_helptracertokenhistory @publication = 'PUB_ThamChieu', @tracer_id = <id>;
   ```
   Xem cột `subscriber_latency`/`overall_latency` — **đây là số liệu B6 chính
   thức** đưa vào báo cáo.
3. Minh hoạ "một chiều": sửa một môn học tại Master, F5 lại trên site → thấy
   thay đổi. Rồi thử `UPDATE` trực tiếp tại site → bị `DENY` chặn ngay.

### Kết quả thật đã đo (hôm nay, 3 máy thật qua Radmin VPN)
| Site | overall_latency |
|---|---|
| HCM | 9 giây |
| ĐN | 9 giây |
| HN | 7 giây |

**Câu hay hỏi:** "Vì sao không dùng merge replication (2 chiều) cho tiện?"
**Đáp:** Đề bài yêu cầu nhân bản **một chiều**, và quan trọng hơn: hai chiều
mở ra nguy cơ xung đột ghi (hai site cùng sửa một dòng) — bài toán này không
cần hai chiều vì chỉ Master mới có quyền sửa danh mục dùng chung.

---

## 3. Yêu cầu #3 — Giao dịch phân tán (2PC)

### Hiểu đơn giản
Một thao tác phải ghi đồng thời vào **hai database khác nhau** (ví dụ: sinh
viên chuyển cơ sở học — xoá ở nơi cũ, tạo ở nơi mới), và **không được phép**
chỉ một bên ghi xong còn bên kia thì không.

### Cách hiện thực hoá — Two-Phase Commit qua MS DTC
| Pha | Việc làm | Nếu một bên từ chối |
|---|---|---|
| **Prepare** (Pha 1) | Cả hai database được hỏi "sẵn sàng ghi chưa", khoá dữ liệu lại | Coordinator ra lệnh huỷ ở **cả hai** |
| **Commit** (Pha 2) | Chỉ khi **cả hai** đều gật mới ghi thật, bỏ khoá | Không bao giờ chạy tới bước này |

Thực thi qua **MS DTC** (Microsoft Distributed Transaction Coordinator) — hệ
điều hành tự điều phối hai pha này, ứng dụng chỉ cần mở
`TransactionScope`/giao dịch phân tán, không tự viết lại giao thức 2PC.

### Quy tắc bắt buộc đi kèm
- `SET XACT_ABORT ON` — bắt buộc, để bất kỳ lỗi nào cũng tự động rollback
  toàn bộ, không để giao dịch "treo" nửa chừng.
- **Chỉ dùng cho chuyển cơ sở sinh viên** — **tuyệt đối không** dùng 2PC cho
  đăng ký học phần (xem phần "Câu hay hỏi" bên dưới).

### 🖱️ Tự chứng minh bằng SSMS
1. Mở SSMS, kiểm MS DTC đang chạy: **Component Services** (gõ `dcomcnfg`) →
   My Computer → Distributed Transaction Coordinator → Local DTC phải
   **Running**.
2. Chạy kịch bản thật:
   ```powershell
   .\run.ps1 -Script tests\91-demo-chuyen-co-so.sql -On MASTER
   ```
   Script tự làm 2 lần: một lần **thành công** (cả hai nơi cùng cập nhật),
   một lần **ép lỗi giữa chừng** (cả hai nơi cùng quay lui) — in `2PC: PASS`.
3. Muốn nhìn tận mắt pha Prepare: mở **SQL Server Profiler**, bật trace, chạy
   lại script — thấy sự kiện `TM: Begin Tran`/`Prepare`/`Commit` theo đúng
   thứ tự hai pha.

### Kết quả thật đã đo (hôm nay)
```
Giao dich phan tan ... PASS
```

**Câu hay hỏi:** "Vì sao đăng ký học phần liên cơ sở không dùng 2PC luôn cho
đơn giản?" **Đáp:** 2PC giữ khoá ở **cả hai** database suốt từ Prepare tới
Commit — với một thao tác hiếm (chuyển cơ sở, vài lượt/ngày) thì chấp nhận
được, nhưng đăng ký học phần liên cơ sở xảy ra **hàng chục nghìn lượt/ngày
cao điểm**; giữ khoá xuyên site ở tần suất đó sẽ làm nghẽn cả hai hệ thống.
Thay vào đó dùng **Saga** — chuỗi bước có trạng thái chờ an toàn
(`DANG_XU_LY`), không giữ khoá xuyên site.

---

## 4. Yêu cầu #4 — Tương tranh (100 luồng tranh 30 chỗ)

### Hiểu đơn giản
100 sinh viên bấm đăng ký cùng lúc vào một lớp chỉ còn 30 chỗ → phải có
**đúng 30 người** vào, không ai "lọt" làm lớp vượt sĩ số.

### Cách hiện thực hoá — cập nhật có điều kiện, không "đếm rồi mới ghi"
```sql
UPDATE dbo.LopHocPhan
   SET SoLuongDaDangKy = SoLuongDaDangKy + 1
 WHERE MaLopHP = @ma AND SoLuongDaDangKy < SoLuongToiDa;
-- Kiem @@ROWCOUNT: = 1 la thanh cong, = 0 la lop da day
```
**Vì sao đúng:** câu lệnh này là **một bước nguyên tử** ở tầng chính SQL
Server — 100 lệnh `UPDATE` cùng gửi tới, SQL Server tự xếp hàng xử lý **tuần
tự**, 30 lệnh đầu thấy điều kiện đúng thì thắng, 70 lệnh sau thấy điều kiện
đã sai (vì bộ đếm đã tăng) nên tự bị chặn ngay trong câu `WHERE`.

**Cách sai thường gặp (và vì sao sai):**
```sql
-- SAI: tach biet doc va ghi, hai luong co the cung doc duoc SoLuong = 29
SELECT SoLuongDaDangKy FROM LopHocPhan WHERE MaLopHP = @ma;
IF (@soLuong < @toiDa) INSERT ... UPDATE SoLuongDaDangKy = @soLuong + 1;
```
Giữa câu `SELECT` và câu `UPDATE` có một khoảng hở thời gian — hai luồng có
thể cùng đọc được `29`, cùng tưởng còn chỗ, cùng ghi `30` → vượt sĩ số.

### Bẫy liên quan — khoá trước khi kiểm, không khoá khi đã muộn
`sp_getapplock` theo (`MaSinhVien`, `MaHocKy`) phải chạy **trước** mọi bước
kiểm tra (trùng môn, trùng lịch, trần tín chỉ) — không phải lúc cộng bộ đếm.
Nếu khoá muộn, hai request đã **cùng vượt qua** bước kiểm tra trước khi
giành khoá, lúc đó khoá không còn tác dụng ngăn trùng.

### 🖱️ Tự chứng minh bằng SSMS
Mở 2 cửa sổ Query cùng kết nối tới một site, dán **cùng lúc** (Ctrl+Enter gần
như đồng thời ở cả hai cửa sổ) câu `UPDATE` ở trên với cùng một `@ma` đang
còn **đúng 1 chỗ trống** — một cửa sổ báo `(1 row affected)`, cửa sổ kia báo
`(0 rows affected)`. Đây là cách dễ nhất diễn lại tương tranh ngay trong SSMS
mà không cần chạy test Java.

### Kết quả thật đã đo (Phase 1, test tích hợp `EnrollmentConcurrencyIntegrationTest`)
100 luồng, lớp 30 chỗ → **đúng 30 người đậu**, 70 người còn lại bị từ chối
**vì lớp đầy** (`CLASS_FULL`), không vì deadlock/timeout. Đối soát: bộ đếm sĩ
số = số dòng ghi danh = số dòng điểm = tổng tín chỉ cộng vào, khớp tuyệt đối.

**Câu hay hỏi:** "Dùng `sp_getapplock` để làm gì nếu câu `UPDATE` đã tự an
toàn rồi?" **Đáp:** Câu `UPDATE` chỉ an toàn cho **một điều kiện** (sĩ số).
Một lượt đăng ký còn phải kiểm **nhiều điều kiện khác** (trùng môn, trùng
lịch, trần tín chỉ học kỳ) nằm ở **nhiều bảng khác nhau** — không gộp được
hết vào một câu `UPDATE` duy nhất. `sp_getapplock` tuần tự hoá **toàn bộ
chuỗi kiểm tra** của cùng một sinh viên, để không có hai request của cùng
người đó chạy xen kẽ nhau.

---

## 5. Yêu cầu #5 — Truy vấn phân tán

### Hiểu đơn giản
Khi cần biết "cả trường có bao nhiêu sinh viên", có hai cách: kéo hết dữ liệu
thô về rồi đếm (chậm), hoặc nhờ từng nơi tự đếm rồi chỉ gửi về **một con số**
(nhanh). Yêu cầu là phải làm theo cách thứ hai.

### Cách hiện thực hoá — Linked Server, đẩy phép tính xuống nơi có dữ liệu
| Cách viết | Việc gì xảy ra | Tốc độ |
|---|---|---|
| **4 phần `SRV_HN.PTITONE_HN.dbo.SinhVien`** | Kéo **toàn bộ dòng thô** về máy gọi rồi mới `COUNT`/lọc tại đó | Chậm khi dữ liệu lớn |
| **`OPENQUERY(SRV_HN, 'SELECT COUNT(*) FROM ...')`** | Câu lệnh **chạy tại HN**, HN tự đếm, chỉ gửi về **một số** | Nhanh — đây là "gọn" |

`OPENQUERY` biến HN thành một "hàm từ xa": SQL Server gửi nguyên văn câu lệnh
sang cho HN thực thi bằng chính CPU/ổ cứng của HN, chỉ kết quả cuối mới đi
qua mạng. Bốn-phần thì ngược lại — SQL Server local phải tự kéo dữ liệu về
rồi tự tính, mạng phải tải nhiều hơn rất nhiều.

### 🖱️ Tự chứng minh bằng SSMS — cách thuyết phục nhất là xem Execution Plan
1. Mở New Query trên Master, bật **Include Actual Execution Plan** (Ctrl+M).
2. Chạy cả hai câu:
   ```sql
   -- Cach gon
   SELECT * FROM OPENQUERY(SRV_HN, 'SELECT COUNT(*) AS N FROM PTITONE_HN.dbo.SinhVien');
   -- Cach keo het (bon phan)
   SELECT COUNT(*) FROM SRV_HN.PTITONE_HN.dbo.SinhVien;
   ```
3. Tab **Execution Plan**: câu `OPENQUERY` chỉ có **một node Remote Query**
   đơn giản; câu bốn-phần hiện **Remote Scan** kéo toàn bộ dòng — di chuột
   vào từng node, so **Estimated/Actual Number of Rows** giữa hai cách. Đây
   là hình ảnh trực quan nhất để chỉ cho giảng viên thấy sự khác biệt.
4. Chạy `tests\92-do-truy-van-phan-tan.sql` (`run.ps1 -On MASTER`) để lấy số
   đo mili-giây thật, in `TRUY VAN PHAN TAN: PASS`.

### Kết quả thật đã đo (hôm nay)
| Cách | Số dòng kéo về | Thời gian |
|---|---|---|
| Gọn (đẩy xuống từng site) | 1 dòng | 33 ms |
| Kéo hết về rồi đếm | 50.000 dòng | 118 ms |

Thêm bằng chứng trực quan: màn **"Tổng quan" của Admin Master** (ảnh
`admin-master-tong-quan.png`) có bảng **"So sánh cơ sở"** — số liệu khác
nhau giữa Đà Nẵng/HCM/HN, chứng minh dữ liệu thật sự gộp từ 3 database vật
lý khác nhau, không phải demo giả.

**Câu hay hỏi:** "`CrossSiteQuery` trong code Java dùng cơ chế nào trong hai
cách trên?" **Đáp:** Ứng dụng gọi song song (`CompletableFuture`/tương tự)
tới từng site qua JDBC trực tiếp (không qua Linked Server) khi cần **gộp dữ
liệu ở tầng ứng dụng** cho các màn của Admin Master; Linked Server/`OPENQUERY`
dùng khi cần **gộp ngay trong T-SQL** (ví dụ thủ tục báo cáo ở Master). Hai
cơ chế khác công cụ nhưng cùng một nguyên lý: đẩy phép tính xuống nơi có dữ
liệu, không kéo dữ liệu thô về.

---

## 6. Bảng tổng kết nhanh — nhìn một lần trước khi vào phòng vấn đáp

| # | Yêu cầu | Một câu trả lời nếu bị hỏi dồn | Kết quả |
|---|---|---|---|
| 1 | Phân mảnh | `DangKyHocPhan` theo **lớp**, không theo sinh viên | PASS, 10/10 bảng khớp |
| 2 | Nhân bản | Transactional replication, `NOT FOR REPLICATION` + `DENY` ở site | PASS, 7-9 giây |
| 3 | 2PC | Prepare rồi mới Commit, qua MS DTC, chỉ dùng cho chuyển cơ sở | PASS |
| 4 | Tương tranh | `UPDATE ... WHERE SoLuong < ToiDa` + `@@ROWCOUNT`, không `SELECT` rồi `IF` | PASS, đúng 30/30 |
| 5 | Truy vấn phân tán | `OPENQUERY` đẩy tính toán xuống site, không kéo dữ liệu thô | PASS, 33ms vs 118ms |
