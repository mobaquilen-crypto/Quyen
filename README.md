# ⚡ Contest Testing System
### IOI / ICPC Testcase Preparation & Validation Tool — v1.1.0

---

## 📋 Mục lục
1. [Giới thiệu](#1-giới-thiệu)
2. [Yêu cầu hệ thống](#2-yêu-cầu-hệ-thống)
3. [Cài đặt](#3-cài-đặt)
4. [Build & Chạy ứng dụng](#4-build--chạy-ứng-dụng)
5. [Hướng dẫn sử dụng](#5-hướng-dẫn-sử-dụng)
6. [Tính năng AI Generate](#6-tính-năng-ai-generate)
7. [Cấu trúc dự án](#7-cấu-trúc-dự-án)
8. [FAQ & Xử lý lỗi](#8-faq--xử-lý-lỗi)

---

## 1. Giới thiệu

**Contest Testing System** là ứng dụng Java Desktop (Swing) dành cho **ban ra đề IOI/ICPC**. Ứng dụng tự động hóa toàn bộ pipeline chuẩn bị bộ test:

```
Nhập đề bài (text / ảnh OCR)
    → AI sinh code mẫu AC / WA / TLE / Generator / Checker
        → Compile tự động (g++ / javac / python)
            → Sinh testcase hàng loạt
                → Chạy & đo thời gian thực thi
                    → Validate độ khó bộ test
                        → Xuất file .inp / .out
```

### Tính năng chính

| Tính năng | Mô tả |
|-----------|-------|
| 📄 Nhập đề | Nhập text trực tiếp hoặc upload ảnh trích xuất OCR |
| 🤖 AI Generate | Tự động sinh code AC / WA / TLE / Generator / Checker bằng Groq AI |
| 💻 Code Editor | 5 editor riêng cho từng loại code, có số dòng, syntax coloring |
| 🔨 Auto Compile | Biên dịch C++ / Java / Python tự động |
| ⚡ Sinh testcase | Chạy generator hàng loạt với seed tuần tự |
| ✅ Validation | Kiểm tra AC pass, TLE timeout, WA sai kết quả |
| 📤 Export | Xuất bộ test .inp / .out ra thư mục tùy chọn |

---

## 2. Yêu cầu hệ thống

| Thành phần | Phiên bản tối thiểu | Ghi chú |
|------------|--------------------|-|
| **JDK** | 17+ | Bắt buộc |
| **Maven** | 3.6+ | Để build |
| **G++** | 9+ | Để compile C++ |
| **Tesseract OCR** | 4.0+ | Chỉ cần nếu dùng OCR |
| **RAM** | 512 MB | Khuyến nghị 1GB+ |
| **OS** | Windows 10/11, Ubuntu 20+, macOS 12+ | |

---

## 3. Cài đặt

### Bước 1 — Cài JDK 17+

**Windows:**
```
1. Tải tại: https://adoptium.net/
2. Chạy installer, tick "Add to PATH"
3. Kiểm tra: java -version  →  phải thấy "17" trở lên
```

**Ubuntu / Debian:**
```bash
sudo apt update && sudo apt install openjdk-17-jdk
java -version
```

**macOS:**
```bash
brew install openjdk@17
echo 'export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"' >> ~/.zshrc
source ~/.zshrc
java -version
```

---

### Bước 2 — Cài G++ (Compiler C++)

**Windows:**
```
1. Tải MinGW-w64 tại: https://winlibs.com/
   (chọn bản GCC 13, x86_64, UCRT, ZIP)
2. Giải nén vào C:\mingw64\
3. Thêm C:\mingw64\bin vào PATH:
   - Nhấn Windows → gõ "Environment Variables"
   - System variables → Path → Edit → New
   - Thêm: C:\mingw64\bin
4. Kiểm tra: g++ --version
```

**Ubuntu / Debian:**
```bash
sudo apt install build-essential
g++ --version
```

**macOS:**
```bash
xcode-select --install
g++ --version
```

---

### Bước 3 — Cài Tesseract OCR *(tùy chọn — chỉ cần nếu dùng OCR)*

**Windows:**
```
1. Tải installer tại:
   https://github.com/UB-Mannheim/tesseract/wiki
   (chọn tesseract-ocr-w64-setup-*.exe)
2. Cài đặt, mặc định vào: C:\Program Files\Tesseract-OCR\
3. Trong quá trình cài, tick thêm "Vietnamese" nếu đề tiếng Việt
4. Thêm vào PATH: C:\Program Files\Tesseract-OCR
5. Kiểm tra: tesseract --version
```

**Ubuntu / Debian:**
```bash
sudo apt install tesseract-ocr tesseract-ocr-eng tesseract-ocr-vie
tesseract --version
```

**macOS:**
```bash
brew install tesseract
brew install tesseract-lang
tesseract --version
```

> ⚠️ Nếu báo lỗi **"tessdata not found"**, đặt biến môi trường:
> - Windows: `TESSDATA_PREFIX=C:\Program Files\Tesseract-OCR\tessdata`
> - Linux/Mac: `export TESSDATA_PREFIX=/usr/share/tesseract-ocr/4.00/tessdata`

---

### Bước 4 — Cài Maven

**Windows:**
```
1. Tải tại: https://maven.apache.org/download.cgi
   (chọn Binary zip archive)
2. Giải nén vào C:\maven\
3. Thêm C:\maven\bin vào PATH
4. Kiểm tra: mvn -version
```

**Ubuntu / Debian:**
```bash
sudo apt install maven
mvn -version
```

**macOS:**
```bash
brew install maven
mvn -version
```

---

## 4. Build & Chạy ứng dụng

```bash
# 1. Giải nén project vào thư mục bất kỳ
cd ContestTestingSystem

# 2. Build (lần đầu tải dependencies ~2-3 phút, cần internet)
mvn package -DskipTests

# 3. Chạy ứng dụng
# Windows:
run.bat

# Linux / macOS:
chmod +x run.sh
./run.sh

# Hoặc chạy trực tiếp:
java -jar target/ContestTestingSystem-1.0.0.jar
```

> ✅ Khi khởi động thành công, cửa sổ chính mở ngay — không cần đăng nhập.

---

## 5. Hướng dẫn sử dụng

### Workflow tổng quan

```
[Tab Problem] → [Tab Code Editor] → [Tab Run & Test] → [Tab Testcases]
  Nhập đề         Viết/sinh code      Compile + Chạy     Xem & xuất test
```

---

### Tab 1 — Problem (Nhập đề bài)

**Nhập text trực tiếp:**
1. Điền tên bài vào ô **Problem Title**
2. Đặt **Time Limit** (giây) và **Memory Limit** (MB)
3. Gõ hoặc dán đề bài vào vùng **Problem Statement**
4. Nhấn **Apply ✓** để lưu

**Nhập từ ảnh (OCR):**
1. Nhấn **📂 Upload Image** hoặc kéo-thả ảnh vào khung bên phải
2. Nhấn **🔍 Extract Text (OCR)**
3. Văn bản trích xuất tự động điền vào ô Problem Statement
4. Chỉnh sửa nếu cần → nhấn **Apply ✓**

> 💡 **Mẹo OCR:** Ảnh chụp rõ nét, nền trắng chữ đen, độ phân giải ≥ 1000px cho kết quả tốt nhất.

---

### Tab 2 — Code Editor (Viết code)

Có **5 tab con** tương ứng 5 loại code:

| Tab | Loại | Mục đích |
|-----|------|----------|
| 🎲 Generator | Sinh testcase | Nhận seed, xuất input ngẫu nhiên hợp lệ |
| ✅ Checker | Kiểm tra đáp án | So sánh output thí sinh vs đáp án |
| 🏆 AC Solution | Lời giải đúng + nhanh | Dùng làm đáp án chuẩn |
| ❌ WA Solution | Lời giải sai | Kiểm tra testcase có bẫy không |
| ⏱ TLE Solution | Lời giải đúng + chậm | Kiểm tra testcase có đủ lớn không |

**Các nút trong mỗi tab:**
- **🤖 AI Generate** — Dùng AI tự động sinh code (xem mục 6)
- **Template** — Chèn code mẫu sẵn
- **Load File** — Tải file .cpp / .java / .py từ máy
- **Clear** — Xóa trắng editor

---

### Tab 3 — Run & Test (Compile và chạy)

**Cấu hình trước khi chạy:**

| Tham số | Mô tả | Ví dụ |
|---------|-------|-------|
| Number of Tests | Số testcase cần sinh | 20 |
| Start Seed | Seed bắt đầu cho generator | 1 |
| Use custom Checker | Tick nếu bài có nhiều đáp án đúng | ☑ |

**Các nút:**

| Nút | Chức năng |
|-----|-----------|
| 🔨 **Compile All** | Biên dịch tất cả 5 code đã nhập |
| ⚡ **Generate Testcases** | Sinh testcase (cần compile trước) |
| 🚀 **Compile & Run All** | Compile rồi sinh testcase tự động, log đầy đủ |
| ⏹ **Stop** | Dừng tiến trình đang chạy |

**Đọc Compilation Status:**
- `OK` màu xanh = compile thành công
- `FAIL` màu đỏ = lỗi, xem chi tiết ở Compilation Log bên phải

> 💡 **Lưu ý về testcase Invalid / Lỗi:**  
> Một testcase được coi là **Valid** khi đồng thời thỏa 3 điều kiện:  
> 1. AC chạy đúng và nhanh hơn time limit  
> 2. TLE chạy vượt time limit (hoặc không có TLE code)  
> 3. WA cho kết quả khác AC (hoặc không có WA code)  
>
> **Testcase Invalid là bình thường** khi Generator sinh ra input không đủ lớn để TLE vượt giới hạn,
> hoặc WA tình cờ cho kết quả đúng. Đây là thông tin hữu ích để điều chỉnh Generator.

---

### Tab 4 — Testcases (Xem & xuất kết quả)

Bảng hiển thị từng testcase với các cột:

| Cột | Ý nghĩa |
|-----|---------|
| # | Số thứ tự |
| Status | Valid ✓ / Invalid ✗ |
| AC Time | Thời gian chạy AC solution (ms) |
| TLE Time | Thời gian chạy TLE solution (ms) |
| WA Match? | DIFF = WA cho kết quả khác AC (tốt) |
| Notes | Lý do invalid nếu có |

**Nhấn vào một dòng** → xem chi tiết Input / AC Output / WA Output / TLE Output.

**📤 Export:** Nhấn nút Export ở header → chọn thư mục → xuất toàn bộ `.inp` / `.out`.

---

### Tab 5 — Log

Hiển thị toàn bộ log có timestamp:
- 🔵 **Xanh dương** = thông tin compile / generate
- 🟢 **Xanh lá** = thành công
- 🟡 **Vàng** = cảnh báo / TLE
- 🔴 **Đỏ** = lỗi

---

## 6. Tính năng AI Generate

App tích hợp **Groq AI (Llama 3.3 70B)** để tự động sinh code. Không cần cài đặt thêm gì.

### Cách dùng

1. Vào **Tab Code Editor**
2. Chọn tab loại code muốn sinh (AC / WA / TLE / Generator / Checker)
3. Chọn **ngôn ngữ** (C++ / Java / Python) ở dropdown
4. Nhấn nút **🤖 AI Generate** (màu tím)
5. Trong dialog hiện ra:
   - Kiểm tra đề bài (tự động lấy từ Tab Problem nếu đã nhập)
   - Chỉnh sửa / bổ sung đề nếu cần
   - Nhấn **⚡ Generate**
6. Chờ vài giây → code tự động điền vào editor

### AI sinh code theo từng loại

| Loại | AI sẽ sinh |
|------|-----------|
| 🏆 AC Solution | Thuật toán tối ưu, đúng, có fast I/O |
| ❌ WA Solution | Thuật toán trông có vẻ đúng nhưng sai ở edge case |
| ⏱ TLE Solution | Thuật toán đúng nhưng O(n²) hoặc chậm hơn |
| 🎲 Generator | Sinh input ngẫu nhiên theo đúng constraint đề bài |
| ✅ Checker | So sánh output, xử lý nhiều đáp án đúng |

> 💡 **Mẹo:** Nhập đề bài càng chi tiết (constraint, ví dụ input/output) thì AI sinh code càng chính xác.

---

## 7. Cấu trúc dự án

```
ContestTestingSystem/
├── pom.xml                          # Maven build config
├── run.bat                          # Launcher Windows
├── run.sh                           # Launcher Linux/macOS
├── README.md                        # File này
└── src/main/java/
    ├── Main.java                    # Entry point (mở thẳng app, không login)
    ├── model/
    │   ├── Problem.java             # Model đề bài
    │   ├── SourceCode.java          # Code nguồn (type + language)
    │   ├── Testcase.java            # Một testcase + kết quả
    │   └── ExecutionResult.java     # Kết quả thực thi
    ├── dao/
    │   └── FileDAO.java             # Đọc/ghi file .inp .out .cpp .java
    ├── bus/
    │   ├── AppController.java       # Điều phối trung tâm (Singleton)
    │   ├── ExecutionEngine.java     # Compile + Run + Timeout
    │   ├── TestcaseManager.java     # Pipeline generate & validate
    │   ├── OCRService.java          # Tess4J OCR từ ảnh
    │   └── AICodeGenerator.java     # Groq AI sinh code tự động
    └── gui/
        ├── MainFrame.java           # Cửa sổ chính + header
        └── panels/
            ├── ProblemPanel.java        # Tab 1: Nhập đề + OCR
            ├── CodeEditorPanel.java     # Tab 2: Code editor + AI Generate
            ├── ExecutionPanel.java      # Tab 3: Compile + Run + Log
            ├── TestcaseViewerPanel.java # Tab 4: Xem testcase
            └── LogPanel.java            # Tab 5: Log output
```

---

## 8. FAQ & Xử lý lỗi

**❓ "g++ not found" khi compile C++**
```
→ Cài MinGW và thêm vào PATH (xem Bước 2)
  Kiểm tra: mở CMD gõ  g++ --version
```

**❓ "javac not found" khi compile Java**
```
→ Đảm bảo cài JDK (không phải JRE)
  Kiểm tra: javac -version
  Nếu lỗi: cài lại JDK và thêm %JAVA_HOME%\bin vào PATH
```

**❓ OCR báo lỗi "Tesseract not initialized"**
```
→ Cài Tesseract theo Bước 3
  Windows: https://github.com/UB-Mannheim/tesseract/wiki
```

**❓ OCR cho kết quả lộn xộn**
```
→ 1. Ảnh độ phân giải cao (≥ 1000px chiều rộng)
  2. Nền trắng, chữ đen, không nghiêng
  3. Crop sát vùng chữ, bỏ viền thừa
  4. Dùng PNG thay JPG
```

**❓ AI Generate báo lỗi**
```
→ Kiểm tra kết nối internet
  Groq API free có giới hạn ~30 request/phút
  Chờ 1 phút rồi thử lại
```

**❓ Testcase toàn Invalid — bình thường không?**
```
→ CÓ, hoàn toàn bình thường trong một số trường hợp:
  • Generator sinh input quá nhỏ → TLE không vượt được time limit
  • WA solution tình cờ cho kết quả đúng với input nhỏ
  → Hãy điều chỉnh Generator để sinh input LỚN HƠN theo constraint đề
  → Thử giảm Number of Tests xuống 5 để debug nhanh hơn
  → Xem cột "Notes" trong tab Testcases để biết lý do cụ thể
```

**❓ Compile & Run All không thấy log**
```
→ Đã được sửa trong v1.1.0: log compile hiện đầy đủ trong cả
  tab "Compilation Log" (Tab Run & Test) và tab "Log"
```

**❓ Build lỗi "cannot find symbol"**
```
→ Đảm bảo JDK 17+:  java -version
  Chạy lại:  mvn clean package -DskipTests
```

---

## 📝 Ghi chú

- AI key đã được tích hợp sẵn, không cần cấu hình thêm
- Tesseract là **tùy chọn** — không cài vẫn dùng được, chỉ mất tính năng OCR
- Không cần đăng nhập hay database — mở app và dùng ngay
- Bộ test xuất ra ở định dạng `.inp` / `.out` tương thích với hầu hết hệ thống chấm (VNOJ, Codeforces Polygon, DOMjudge...)

---

*MIT License — Free to use for educational and competitive programming purposes.*
