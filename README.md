# SmartStay Manager — Hướng dẫn thực thi dự án

> **Dự án:** SmartStay Manager — Hệ thống quản lý khách sạn (JavaFX + C/JNI + PostgreSQL)
> **Phase hiện tại:** Phase 5 — Kiểm thử hệ thống & Bàn giao (UAT & Delivery)

---

## ✅ Yêu cầu môi trường (Prerequisites)

| Công cụ | Phiên bản tối thiểu | Kiểm tra |
|---|---|---|
| **JDK** | 21 (LTS) | `java -version` |
| **CMake** | 3.20+ | `cmake --version` |
| **CBMC** | 6.8+ | `cbmc --version` |
| **GCC (MinGW)** | 15.0+ | `gcc --version` |
| **PostgreSQL** | 15+ | `psql --version` |
| **Gradle Wrapper** | 8.8 (bundled) | `.\gradlew --version` |

### Kiểm tra JAVA_HOME

```powershell
echo $env:JAVA_HOME
# Phải ra: C:\Program Files\Java\jdk-21
```

Nếu chưa set:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
```

### Kích hoạt MSVC (cho build DLL)

Mở **Developer PowerShell for VS 2022** hoặc chạy lệnh sau trong PowerShell thường:

```powershell
& "C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\VC\Auxiliary\Build\vcvars64.bat"
```

---

## 🗂️ Cấu trúc thư mục quan trọng

```
project/
├── build.gradle               # Gradle build config
├── CMakeLists.txt             # CMake build DLL
├── build_native.bat           # Script build DLL (chạy bước 2)
├── src/
│   ├── main/
│   │   ├── java/com/smartstay/
│   │   │   ├── MainApp.java          # Entry point JavaFX
│   │   │   ├── db/                   # Database layer
│   │   │   ├── jni/                  # NativeBillingConnector
│   │   │   ├── model/                # Phong, DatPhong
│   │   │   └── ui/                   # DashboardView, BillingView
│   │   ├── c/
│   │   │   ├── tinh_toan_phong.c     # C Billing Engine (R1-R4)
│   │   │   └── include/
│   │   │       └── tinh_toan_phong.h # JNI Header
│   │   └── resources/
│   │       ├── application.properties # Cấu hình DB
│   │       └── db/
│   │           ├── schema.sql        # Tạo bảng
│   │           └── seed.sql          # Dữ liệu mẫu
│   └── test/                         # JUnit 5 tests
└── build/
    └── native/                       # DLL output (sau khi build C)
```

---

## 🚀 Thực thi từng bước (Phase 1 Verification)

### Bước 1 — Chuẩn bị PostgreSQL

Đảm bảo PostgreSQL đang chạy, sau đó tạo database và chạy SQL:

```powershell
# Từ thư mục project/
psql -U postgres -c "CREATE DATABASE smartstay_db;"

# Tạo schema (bảng phong, thanhvien, datphong)
psql -U postgres -d smartstay_db -f src/main/resources/db/schema.sql

# Chèn dữ liệu mẫu (20 phòng + 5 thành viên)
psql -U postgres -d smartstay_db -f src/main/resources/db/seed.sql
```

> **Lưu ý:** Mật khẩu mặc định trong `application.properties` là `123`.
> Sửa file nếu PostgreSQL của bạn dùng mật khẩu khác.

---

### Bước 2 — Build DLL C/JNI ✳️ (Xác thực 3.4)

```powershell
# Từ thư mục project/
.\build_native.bat
```

**Kết quả mong đợi:**

```
[SUCCESS] DLL da duoc tao: build\native\smartstay_manager_native.dll
```

Sau đó Gradle sẽ tự copy DLL vào `src/main/resources/native/` khi build.

---

### Bước 3 — Build Java & Chạy Unit Tests

```powershell
# Từ thư mục project/
.\gradlew test
```

**Kết quả mong đợi (sau khi có DLL):**

```
> Task :test
PhongRepositoryTest   > findAll() trả về toàn bộ 4 phòng         PASSED
NativeBillingConnectorTest > CalculateSteps trả về mảng 6 phần tử PASSED
...
BUILD SUCCESSFUL
```

Xem báo cáo HTML chi tiết:

```
build/reports/tests/test/index.html
```

---

### Bước 4 — Chạy ứng dụng JavaFX ✳️ (Xác thực 3.3)

```powershell
# Từ thư mục project/
.\gradlew run
```

**Kết quả mong đợi:**

- Cửa sổ Dashboard hiển thị **20 ô vuông phòng** (màu xanh = Trống, đỏ = Đã đặt, vàng = Đang dọn)
- Điểu hướng Single Window mượt mà: Click vào ô phòng → hiển thị BillingView với step-by-step R1-R4
- Có nút **Xuất CSV** non-blocking và nút **Quay Lại** để điều hướng trực quan. Mọi logic nặng chạy Background Task.

---

## 🔬 Xác thực Hệ thống — Checklist (Tới Phase 2)

| # | Hạng mục | Lệnh | Trạng thái |
|---|---|---|---|
| 1 | `compileJava` BUILD SUCCESSFUL | `.\gradlew compileJava` | ✅ Done |
| 2 | Unit Test Java passed | `.\gradlew test` | ✅ Done |
| 3 | Core C Unit Test passed (33/33) | `.\build\test\test_billing.exe` | ✅ Done |
| 4 | CBMC Xác thực Hình thức (Pass 100%) | `cbmc ... --gcc` | ✅ Done |
| 5 | JNI: Java gọi CalculateSteps thành công | `.\build_native.bat` + `.\gradlew test` | ✅ Done |
| 6 | Dashboard hiển thị 20 ô phòng | `.\gradlew run` | ✅ Done |

---

## 🐛 Troubleshooting thường gặp

### Lỗi: `UnsatisfiedLinkError: smartstay_manager_native`

**Nguyên nhân:** DLL chưa được build hoặc không nằm đúng đường dẫn.

**Giải pháp:**

```powershell
.\build_native.bat
.\gradlew copyNativeLib
```

### Lỗi: CMake configure thất bại

**Nguyên nhân:** `JAVA_HOME` chưa được set hoặc MSVC chưa kích hoạt.

**Giải pháp:**

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
# Kích hoạt MSVC rồi chạy lại build_native.bat
```

### Lỗi: `Connection refused` khi kết nối PostgreSQL

**Nguyên nhân:** PostgreSQL chưa chạy hoặc sai mật khẩu.

**Giải pháp:** Sửa `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/smartstay_db
spring.datasource.username=postgres
spring.datasource.password=<mật_khẩu_của_bạn>
```

### Lỗi Gradle: `Unsupported class file major version 65`

**Nguyên nhân:** VS Code Java extension dùng Gradle init script cũ không tương thích Java 21.

**Giải pháp:** Đã được fix trong `.vscode/settings.json`. Chạy `Ctrl+Shift+P` → `Java: Clean Language Server Workspace`.

---

## 📋 Thứ tự thực thi hoàn chỉnh (Copy & Paste)

```powershell
# 1. Setup DB
psql -U postgres -c "CREATE DATABASE smartstay_db;"
psql -U postgres -d smartstay_db -f src/main/resources/db/schema.sql
psql -U postgres -d smartstay_db -f src/main/resources/db/seed.sql

# 2. Build DLL (trong Developer PowerShell for VS 2022)
.\build_native.bat

# 3. Chạy tất cả tests
.\gradlew test

# 4. Chạy ứng dụng
.\gradlew run
```
