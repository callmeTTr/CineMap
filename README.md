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

- **Phần tôi thực hiện** — Tôi lên ý tưởng bố trí giao diện theo các hàng ghế và viết đoạn xử lý cho các nút phóng to, thu nhỏ cùng một số thao tác giao diện trong `MainActivity.java`. Tôi cũng tạo repository GitHub và góp ý các bản demo về bố cục, phụ đề, chú thích và tốc độ lời đọc.
- **Đóng góp vào kiểm thử mã** — Tôi chọn kịch bản xóa bộ lọc rồi chạm lại A01. Codex bổ sung ca này trong `test/MapChecks.java` và chạy bộ kiểm thử.
- **Phần AI hỗ trợ** — Tôi dùng OpenAI Codex để phân tích đề, viết mã Android và script build, kiểm thử trên máy ảo, viết tài liệu và dựng video. Khi D8 trong Build-Tools 34.0.0 gặp lỗi, Codex chuyển sang 36.0.0, dựng lại và xác minh chữ ký APK.

### Kết quả kiểm tra đã xác minh

| Môi trường và người thực hiện | Thao tác kiểm tra | Kết quả thực tế | Điều chỉnh nếu có |
| --- | --- | --- | --- |
| Java trên Windows, Codex | Chọn A01, lọc VIP và tìm A01 để tạo kết quả rỗng, sau đó xóa cả hai điều kiện. | Từ 0 kết quả về đủ 168 vị trí. A01 vẫn được chọn, tổng tiền vẫn là 70.000 đ. | Bổ sung ca kiểm tra trong `MapChecks.java`. |
| Java trên Windows, Codex | Chạm lại A01 trên cùng sơ đồ sau khi xóa bộ lọc. | Danh sách ghế đã chọn trở về rỗng và tổng tiền về 0 đ. | Bổ sung kiểm tra bỏ chọn trong `MapChecks.java`. |
| Java trên Windows, Codex | Phóng và kéo sơ đồ, sau đó kiểm tra điểm sát cạnh từng ghế và điểm nằm ngay ngoài cạnh. | Cả 168 điểm phía trong trúng đúng ghế. Các điểm phía ngoài nằm trong lối đi và không trúng ghế. | Bộ kiểm thử chạy thành công. |
| Máy ảo Android 14, Codex | Kéo và thu phóng bằng hai ngón, chọn F08 trên sơ đồ rồi bỏ F08 từ bảng ghế. | F08 được thêm vào bảng khi chọn. Khi bỏ từ bảng, ghế trở về màu ban đầu và tổng tiền giảm từ 170.000 đ về 70.000 đ. | Đã ghi lại trong video demo. |
| Máy ảo Android 14, Codex | Giữ ghế A01 trong bảng, bật lọc VIP, bấm **Đặt lại** và xoay dọc–ngang–dọc. | Tỷ lệ về 100%, bộ lọc vẫn báo 70/168 vị trí và bảng vẫn giữ A01 sau khi xoay. | Đã ghi lại trong video demo. |

Khi tự chạy thử, sinh viên có thể bổ sung một dòng ghi ngày, thiết bị, thao tác đã thử và kết quả thực tế của mình.
