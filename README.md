# CineMap

**Chủ dự án:** Trinh Van Thanh ([callmeTTr](https://github.com/callmeTTr))

CineMap là ứng dụng Android tiếng Việt mô phỏng chọn ghế rạp chiếu phim. Sơ đồ gồm màn chiếu, lối đi và 168 vị trí trên một Canvas, chia thành 70 ghế thường, 70 ghế VIP và 28 ghế đôi. Dữ liệu vị trí, tình trạng và giá vé là dữ liệu giả lập.

## Chạy ứng dụng

1. Trên thiết bị Android 6.0 trở lên, mở tệp `CineMap.apk` từ bộ bàn giao và xác nhận cài đặt.
2. Mở **CineMap**. Kéo một ngón để di chuyển sơ đồ. Chụm hoặc tách hai ngón để thu phóng quanh tâm cử chỉ. Có nút thu/phóng và **Đặt lại** trên thanh công cụ.
3. Chạm ghế trống để chọn hoặc bỏ chọn. Chạm ghế đã đặt hoặc bị khóa để xem mã và tình trạng.
4. Lọc bằng các nút **Thường**, **VIP** hoặc **Đôi**. **Tìm mã** tìm một phần mã, chẳng hạn `F` hoặc `F08`. Hai điều kiện được kết hợp. Ghế ngoài điều kiện bị làm mờ và chỉ nhận thao tác sau khi điều kiện được bỏ. Nút **Xóa lọc** khôi phục mọi vị trí.
5. Chạm thanh dưới hoặc kéo tay nắm lên/xuống để mở/thu gọn danh sách. Chạm một dòng để định vị ghế. Nếu ghế nằm ngoài bộ lọc, dòng ghi rõ thao tác định vị sẽ xóa bộ lọc. **Bỏ ghế** cập nhật sơ đồ và tổng giá ngay. Danh sách vẫn giữ các ghế được chọn khi lọc hoặc đặt lại góc nhìn.

## Biên dịch từ mã nguồn

Windows cần JDK 17 trở lên, Android SDK Platform 34 và Android SDK Build-Tools 36.0.0. Có thể dùng JDK đi kèm Android Studio. Android SDK Manager cung cấp Platform và Build-Tools.

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

Đường dẫn mặc định của bản biên dịch là `build/CineMap.apk`. Có thể chỉ định vị trí SDK và JDK bằng `-Sdk` và `-Jdk`, hoặc chọn nơi đặt APK bằng `-Output`. Script dùng AAPT2, javac, D8, zipalign và apksigner. Khoá ký debug được tạo riêng trong `build/` ở lần dựng đầu. Nếu APK mới dùng khoá khác bản đã cài, gỡ bản đã cài trước khi thử APK mới.

## Tổ chức mã nguồn

| Tệp | Vai trò |
| --- | --- |
| `Cinema.java` | Tạo dữ liệu cố định cho 14 hàng, mã ghế, trạng thái, giá và hình chữ nhật tương tác trong hệ tọa độ sơ đồ. |
| `Selection.java` | Quản lý danh sách có thứ tự và duy nhất, tổng giá, ghế đang xem, bộ lọc và trạng thái mở bảng. |
| `Camera.java` | Tính tỷ lệ vừa khung, biến đổi tọa độ và giới hạn di chuyển. |
| `SeatMapView.java`, `SeatPalette.java` | Vẽ toàn bộ sơ đồ và xử lý cử chỉ trong một Custom View Android. |
| `MainActivity.java` | Kết nối chú thích, điều kiện lọc, bảng ghế và bộ trạng thái Android khi tạo lại Activity. |
| `test/MapChecks.java` | Kiểm tra mô hình và phép biến đổi tọa độ bằng Java thuần. |

### Tọa độ, cử chỉ và hit-testing

Hệ tọa độ sơ đồ rộng 720 và cao 624 đơn vị. Đặt `fit = min(viewWidth / 720, viewHeight / 624)` và `s = fit × zoom`. Mỗi trục dùng phép biến đổi `screen = world × s + offset` và phép nghịch đảo `world = (screen − offset) / s`. Tọa độ màn hình ở đây tính tương đối với Custom View.

Khi hai ngón thay đổi khoảng cách, hệ số phóng lấy từ tỷ số khoảng cách mới và cũ. Ứng dụng đổi tâm cử chỉ cũ thành tọa độ sơ đồ, sau đó dùng `offset mới = tâm mới − tọa độ sơ đồ × s mới` để giữ đúng điểm neo trong giới hạn biên. Mức phóng từ 80% đến 400% của tỷ lệ vừa khung. **Đặt lại** nội suy về 100% và tâm mặc định trong 290 ms.

Sau cử chỉ chạm, điểm chạm được đổi sang tọa độ sơ đồ và so với bốn cạnh của từng ghế. Khoảng trống giữa hai ghế không tính là hit. Ngưỡng dịch chuyển của Android giúp phân biệt kéo với chạm. Thao tác đa điểm kết thúc mà không phát sinh một lần chọn ghế.

### Trạng thái và hiệu năng

Canvas và bảng ghế đọc cùng một `Selection`. Mỗi ghế có tình trạng giả lập cố định. Trạng thái đang chọn được tính từ tập ID riêng, nên bỏ chọn sẽ trả ghế về đúng hình thức ban đầu. Android Bundle lưu ID đã chọn, ô tìm kiếm, loại ghế, trạng thái bảng và ghế đang xem khi xoay màn hình. Góc nhìn đặt theo kích thước mới.

Một đối tượng `Paint` được dùng lại. Các hình chữ nhật của ghế, mã ghế và dữ liệu phân khu được tạo trước. Các tọa độ vẽ được truyền trực tiếp vào Canvas. Khi kéo và chụm, ứng dụng chỉ cập nhật góc nhìn và yêu cầu vẽ lại. Danh sách chi tiết chỉ được dựng khi bảng đang mở và dữ liệu bảng cần cập nhật.

## Kiểm tra

Chạy kiểm tra mô hình và tọa độ từ thư mục dự án bằng PowerShell với JDK trong PATH.

```powershell
New-Item -ItemType Directory -Path build/checks -Force | Out-Null
$appSrc = 'src/vn/cinemap/app'
javac -encoding UTF-8 -d build/checks "$appSrc/Cinema.java" "$appSrc/Selection.java" "$appSrc/Camera.java" test/MapChecks.java
java -cp build/checks vn.cinemap.app.MapChecks
```

Bài kiểm tra xác minh số ghế, mã duy nhất, lọc, ghế không thể chọn, dữ liệu khi tái tạo trạng thái, điểm neo thu phóng, biên kéo và hit-testing sát cạnh cả 168 đối tượng sau khi kéo/phóng.

Trên máy ảo Android 14, Codex đã cài APK và kiểm tra chú thích, chọn/bỏ chọn, định vị, thao tác kéo và chụm hai ngón, chạm sau biến đổi, tìm kiếm rỗng, lọc, đặt lại và giữ bộ lọc cùng danh sách khi xoay dọc–ngang–dọc.

## Video và lịch sử Git

Mở [CineMap-demo.mp4](../CineMap-demo.mp4) trong bộ bàn giao. Để mở từ README trên máy, giữ tệp video cạnh thư mục `CineMap` đã giải nén. Bản cuối dài khoảng 1 phút 25 giây. Video quay ứng dụng trên máy ảo Android, có thuyết minh tiếng Việt, phụ đề và đánh dấu trực tiếp các điểm cần chú ý.

Video minh họa chọn và bỏ chọn ghế, định vị, kéo sơ đồ, tách và chụm hai ngón để thu phóng, lọc và tìm mã, đặt lại góc nhìn, mở và thu gọn bảng ghế, đồng bộ hai chiều và giữ lựa chọn khi xoay màn hình.

Xem [lịch sử commit trên GitHub](https://github.com/callmeTTr/CineMap/commits/main/) hoặc dùng `git log --oneline` trong thư mục dự án. Bảy commit đầu thuộc phiên triển khai ban đầu. Các commit sau ghi lại những lần cập nhật hồ sơ.

## Nhật ký sử dụng AI Agent

| Agent | Công việc và mã có AI hỗ trợ | Kiểm tra và điều chỉnh |
| --- | --- | --- |
| OpenAI Codex | Đọc PDF, chọn đề tài số 2 là rạp chiếu phim, xác định số lượng từ cả phần yêu cầu kỹ thuật và thang điểm. | Chọn 168 vị trí để nằm trong ngưỡng 150–250 của tiêu chí chấm. |
| OpenAI Codex | Viết và chỉnh sửa mã Java, giao diện Canvas, xử lý cử chỉ, bộ lọc, Bottom Sheet, tài nguyên Android, script dựng và kiểm tra mô hình. | D8 trong Build-Tools 34.0.0 lỗi khi xử lý enum với JDK của môi trường. Đổi sang D8 trong Build-Tools 36.0.0, dựng lại và xác minh chữ ký APK. |
| OpenAI Codex | Chuẩn bị quy trình kiểm thử trên Android Emulator, README, video và lịch sử Git cục bộ theo từng phần. | Android Emulator mất thêm thời gian hoàn tất lần khởi động đầu. Chờ dịch vụ Android sẵn sàng rồi cài APK, kiểm thử tương tác và quay luồng thao tác. |
| OpenAI Codex | Quay lại các thao tác còn thiếu và dựng video với lời đọc tổng hợp, phụ đề và chú thích. | Bổ sung cảnh chụm để thu nhỏ và thu gọn bảng ghế. Chỉnh bố cục và tốc độ theo phản hồi của người dùng rồi kiểm tra lại thời lượng, hình ảnh và độ đồng bộ. |

Nhật ký trên ghi các thao tác đã thực hiện bởi Codex. Sinh viên bổ sung phần tự kiểm tra, điều chỉnh và xác nhận khi đã thực hiện các bước đó.

### Mẫu ghi kết quả tự kiểm tra

| Ngày và thiết bị | Thao tác đã trực tiếp thử | Kết quả thực tế | Điều chỉnh nếu có |
| --- | --- | --- | --- |
|  |  |  |  |

Khi tự kiểm tra, có thể chọn A01, mở bảng ghế, phóng rồi kéo sơ đồ, chọn thêm một ghế và bỏ ghế đó từ bảng. Sau đó lọc VIP, bấm **Đặt lại** và xoay dọc–ngang–dọc để kiểm tra A01 vẫn còn trong danh sách.
