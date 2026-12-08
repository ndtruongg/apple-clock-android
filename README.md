# Apple Clock Android (`com.appleclock.android`)

Ứng dụng đồng hồ phong cách Apple Clock (iOS) dành cho Android, xây dựng bằng Kotlin và Jetpack Compose, hỗ trợ **Android 16 Live Updates** và **Xiaomi HyperOS 3 Hyper Island**.

---

## Tính năng chính

- **World Clock (Giờ thế giới)**
  - Xem giờ theo thời gian thực của các thành phố trên thế giới từ danh mục `WorldCityCatalog`.
  - Thêm, xóa và kéo thả để sắp xếp thứ tự các thành phố.
- **Alarms & Sleep | Wake Up (Báo thức & Lịch ngủ)**
  - Tạo, chỉnh sửa, bật/tắt và xóa báo thức; hỗ trợ lặp theo các ngày trong tuần, nhãn tùy chỉnh, chọn nhạc chuông (`SoundCatalog`) và Snooze.
  - Hỗ trợ lịch ngủ/thức (**Sleep | Wake Up**) với ID riêng (`SleepSchedule.SLEEP_ALARM_ID`).
  - Hiển thị màn hình đổ chuông toàn màn hình trên màn hình khóa (`AlarmRingingActivity`), kèm thông báo ưu tiên cao có nút **Stop** / **Snooze**.
  - Tự động lên lịch lại các báo thức và timer đang chạy sau khi khởi động lại thiết bị hoặc thay đổi giờ/múi giờ (`BootReceiver`).
- **Stopwatch (Bấm giờ)**
  - Bộ đếm thời gian đơn điệu sử dụng `SystemClock.elapsedRealtime()` (`StopwatchManager`).
  - Ghi nhận các vòng (**Lap**), tự động đánh dấu vòng nhanh nhất và chậm nhất (khi có từ 2 vòng trở lên).
  - Đồng bộ trạng thái và thao tác (Start/Pause/Lap/Reset) giữa UI và `StopwatchForegroundService` / Hyper Island.
- **Timers (Hẹn giờ)**
  - Chạy đồng thời nhiều bộ đếm ngược, lưu danh sách timer gần đây (`RecentTimer`).
  - Hỗ trợ tùy chọn **Stop Playing** (`stopPlayingOnEnd`) để tạm dừng phát nhạc hệ thống khi hết giờ bằng `AudioFocusRequest`.
  - Đồng bộ trực tiếp với `TimerForegroundService` và Hyper Island (hỗ trợ Pause, Resume, Cancel, Repeat).

---

## Yêu cầu & Tech Stack

| Thành phần | Phiên bản / Cấu hình |
| --- | --- |
| Android SDK | `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` |
| JDK | Java 17 |
| Gradle / AGP | Gradle `8.13`, Android Gradle Plugin `8.11.0` |
| Kotlin | `2.1.21` |
| Jetpack Compose | Compose BOM `2025.05.00`, Material 3, Material Icons Extended |
| Serialization & Async | `kotlinx-serialization-json:1.8.1`, `kotlinx-coroutines-android:1.10.2` |
| Hyper Island | `io.github.d4viddf:hyperisland_kit:0.4.5` |
| Testing | `junit:4.13.2`, `kotlinx-coroutines-test:1.10.2` |

---

## Cấu trúc mã nguồn

```text
app/src/main/java/com/appleclock/android/
├── ClockApplication.kt                 # Khởi tạo Repository, AlarmScheduler, StopwatchManager & Notification Channels
├── MainActivity.kt                     # Single-activity host với bottom tab bar (World Clock, Alarms, Stopwatch, Timers)
├── data/
│   ├── ClockRepository.kt              # Lưu trữ & phát StateFlow qua SharedPreferences ("apple_clock_prefs") + JSON
│   ├── WorldCityCatalog.kt             # Danh mục thành phố và múi giờ mặc định
│   └── model/
│       └── ClockModels.kt              # WorldCity, AlarmItem, SleepSchedule, StopwatchLap, TimerItem, RecentTimer, SoundOption
├── receiver/
│   ├── AlarmReceiver.kt                # Xử lý trigger báo thức/timer, Dismiss, Snooze, Repeat Timer
│   └── BootReceiver.kt                 # Lên lịch lại báo thức/timer khi BOOT_COMPLETED, TIME_SET, TIMEZONE_CHANGED
├── service/
│   ├── AlarmCalculator.kt              # Tính toán thời điểm kích hoạt tiếp theo, snooze và định dạng hiển thị
│   ├── AlarmScheduler.kt               # Đặt lịch và hủy PendingIntent với AlarmManager
│   ├── AlarmRingingService.kt          # Foreground service phát chuông, rung và mở AlarmRingingActivity
│   ├── TimerForegroundService.kt       # Foreground service hiển thị timer trên Live Updates / Hyper Island
│   ├── StopwatchForegroundService.kt   # Foreground service hiển thị stopwatch trên Live Updates / Hyper Island
│   ├── StopwatchManager.kt             # Engine bấm giờ scope toàn ứng dụng
│   ├── HyperIslandHelper.kt            # Tạo thông báo dual-layer: Android 16 Promoted Ongoing + Xiaomi Hyper Island
│   └── SoundCatalog.kt                 # Đọc danh sách nhạc chuông hệ thống
└── ui/
    ├── ClockViewModel.kt               # ViewModel kết nối UI với Repository, Scheduler và StopwatchManager
    ├── alarms/AlarmsScreen.kt          # Giao diện danh sách báo thức, Sleep | Wake Up và màn hình chỉnh sửa
    ├── worldclock/WorldClockScreen.kt  # Giao diện giờ thế giới
    ├── stopwatch/StopwatchScreen.kt    # Giao diện bấm giờ & danh sách Lap
    ├── timers/TimersScreen.kt          # Giao diện hẹn giờ & danh sách Recent Timers
    ├── ringing/AlarmRingingActivity.kt # Màn hình đổ chuông toàn màn hình
    ├── components/IosComponents.kt     # Các component UI phong cách iOS (IosSwitch, IosWheelPicker, IosModalSheet...)
    └── theme/Theme.kt                  # Bảng màu iOS Dark & Typography

app/src/test/java/com/appleclock/android/
├── AlarmCalculatorTest.kt              # Unit test cho logic tính giờ báo thức
└── WorldCityCatalogTest.kt             # Unit test cho danh mục thành phố
```

---

## Kiến trúc & Luồng hoạt động

1. **Lưu trữ dữ liệu (`ClockRepository`)**
   - Toàn bộ cấu hình (thành phố, báo thức, lịch ngủ, timer đang chạy, timer gần đây) được tuần tự hóa thành JSON bằng `kotlinx.serialization` và lưu trong `SharedPreferences` (`apple_clock_prefs`), đồng thời phát ra dưới dạng `StateFlow` để UI tự động cập nhật.

2. **Luồng đặt lịch & đổ chuông (`AlarmScheduler` → `AlarmReceiver` → `AlarmRingingService`)**
   - `AlarmScheduler` sử dụng `AlarmManager.setAlarmClock()` (khi có quyền đặt báo thức chính xác, fallback sang `setAndAllowWhileIdle()` nếu bị giới hạn).
   - Khi hủy báo thức hoặc timer (`cancelAlarm`, `cancelTimer`), `AlarmScheduler.cancelRequest()` truyền đúng `action` (`ACTION_ALARM_TRIGGER` hoặc `ACTION_TIMER_TRIGGER`) để khớp `Intent.filterEquals()` với `PendingIntent` đã đăng ký.
   - Khi nhận broadcast, `AlarmReceiver` kiểm tra lại trạng thái hiện tại trong `ClockRepository` (không phát chuông nếu báo thức thường/sleep alarm đã tắt hoặc bị xóa, hoặc nếu timer đang ở trạng thái không phải `RUNNING`), lên lịch lần lặp tiếp theo (hoặc tắt báo thức 1 lần), rồi khởi chạy `AlarmRingingService`.

3. **Live Updates & Hyper Island (`HyperIslandHelper`)**
   - Tạo thông báo hai lớp trên kênh `CHANNEL_LIVE_CLOCK` (`IMPORTANCE_DEFAULT`, silent):
     - **Android 16+**: gắn `android.requestPromotedOngoing` cùng native chronometer.
     - **Xiaomi HyperOS 3**: gắn payload `miui.focus.param` thông qua `hyperisland_kit` (`HyperIslandNotification`, `HyperAction`, `HyperPicture`).

---

## Quyền sử dụng (`AndroidManifest.xml`)

| Quyền | Mục đích |
| --- | --- |
| `POST_NOTIFICATIONS` | Hiển thị thông báo báo thức, timer và stopwatch (Android 13+) |
| `POST_PROMOTED_NOTIFICATIONS` | Hỗ trợ Live Updates / Promoted Ongoing Notifications (Android 16+) |
| `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM` | Đặt lịch báo thức và timer chính xác theo thời gian thực |
| `USE_FULL_SCREEN_INTENT` | Mở `AlarmRingingActivity` toàn màn hình khi màn hình đang khóa |
| `WAKE_LOCK`, `VIBRATE` | Đánh thức thiết bị và rung khi báo thức kêu |
| `RECEIVE_BOOT_COMPLETED` | Khôi phục lịch báo thức/timer sau khi khởi động lại máy |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `FOREGROUND_SERVICE_SPECIAL_USE` | Chạy service phát chuông và service đếm giờ/bấm giờ liên tục |

---

## Hướng dẫn Build & Test

Chạy các lệnh sau tại thư mục gốc dự án (`/Users/truong/Development/apple-clock-android`):

### Debug & Unit Test

- **Chạy Unit Tests (Debug):**
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Build Debug APK:**
  ```bash
  ./gradlew :app:assembleDebug
  ```

### Build Release (R8 Full Mode + Shrink Resources)

1. **Cấu hình ký bản Release (`keystore.properties`):**
   Tạo file `keystore.properties` ở thư mục gốc dự án trước khi chạy task release:
   ```properties
   storeFile=keystore/release.jks
   storePassword=<store_password>
   keyAlias=<key_alias>
   keyPassword=<key_password>
   ```

2. **Lệnh build Release:**
   - Build Release APK:
     ```bash
     ./gradlew :app:assembleRelease
     ```
   - Build Android App Bundle (AAB):
     ```bash
     ./gradlew :app:bundleRelease
     ```

3. **Cấu hình R8 trong `app/build.gradle.kts`:**
   - `buildTypes.release` bật `isMinifyEnabled = true` (R8 Full Mode mặc định trên AGP 8.11), `isShrinkResources = true` và `isDebuggable = false`.
   - Sử dụng `proguard-android-optimize.txt` kết hợp với `app/proguard-rules.pro`.

4. **Các quy tắc R8 quan trọng (`app/proguard-rules.pro`):**
   - **Serialization (`kotlinx.serialization`)**: Giữ `Companion`, `serializer(...)`, `$$serializer` và các class `@Serializable` cho cả `com.appleclock.android.data.model.**` lẫn `io.github.d4viddf.hyperisland_kit.models.**` (do `hyperisland_kit:0.4.5` đóng gói `consumer proguard.txt` rỗng nên bắt buộc phải có rule tường minh để tránh lỗi JSON Hyper Island ở bản release).
   - **Android Components**: Giữ các class khai báo trong `AndroidManifest.xml` (`ClockApplication`, `MainActivity`, `AlarmRingingActivity`, `receiver.**`, `service.**`).
   - **Mapping & Stack Trace**: Giữ `SourceFile` và `LineNumberTable` để đọc stack trace khi có crash. Cần lưu lại file `app/build/outputs/mapping/release/mapping.txt` cho mỗi bản phát hành để giải mã (retrace).
   - **Log Stripping**: Loại bỏ `Log.v`, `Log.d`, `Log.i` và `Log.isLoggable` trong bản release thông qua `-assumenosideeffects`.

5. **Lưu ý khi bảo trì:**
   - Nếu thêm class `@Serializable` mới nằm ngoài package `com.appleclock.android.data.model.**` (hoặc thêm thư viện mới dùng reflection/serialization), cần bổ sung keep rule tương ứng vào `app/proguard-rules.pro` và kiểm tra kỹ trên bản release.
