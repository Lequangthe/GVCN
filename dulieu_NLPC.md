# Dữ liệu NLPC (Năng lực, Phẩm chất)

## Giới thiệu

App GVCN làm việc với **2 loại file dữ liệu NLPC** riêng biệt:

1. **File nhận xét NLPC** — kho lưu các câu nhận xét mẫu (remark library)
2. **File xếp loại năng lực phẩm chất** — phiên xếp loại T/Đ/C của từng học sinh (grade session)

Cả 2 loại đều dùng **thang T/Đ/C** (khác với môn học thông thường dùng T/H/C).

---

## 1. File nhận xét NLPC (Remark Library)

### Mục đích

Lưu trữ các câu nhận xét mẫu cho **18 môn NLPC**, mỗi môn có 3 mức: **T** (Tốt), **Đ** (Đạt), **C** (Cần cố gắng). Dùng để tự động điền nhận xét vào cột "Nhận xét NLPC" trong file Excel.

### Danh sách 18 môn NLPC

**Nhóm Năng lực cốt lõi (10 môn):**
1. Tự chủ và tự học
2. Giao tiếp và hợp tác
3. GQVĐ và sáng tạo
4. Ngôn ngữ
5. Tính toán
6. Khoa học
7. Thẩm mĩ
8. Thể chất
9. Công nghệ
10. Tin học

**Nhóm Phẩm chất (5 môn):**
11. Yêu nước
12. Nhân ái
13. Chăm chỉ
14. Trung thực
15. Trách nhiệm

**Nhóm Nhận xét chung (3 môn):**
16. Nhận xét chung về năng lực
17. Nhận xét chung về năng lực đặc thù
18. Nhận xét chung về phẩm chất

### Cấu trúc JSON (v1 — mới)

```json
{
  "libraryName": "Tên thư viện",
  "classes": {
    "3A6": {
      "HK1": {
        "Tự chủ và tự học": {
          "T": "Tự giác hoàn thành bài tập về nhà.\nChủ động tìm kiếm sự trợ giúp khi cần thiết.",
          "Đ": "Biết chuẩn bị đầy đủ đồ dùng học tập.\nBiết tự kiểm tra kết quả bài làm của mình.",
          "C": "Cần rèn thói quen tự học ở nhà."
        },
        "Giao tiếp và hợp tác": {
          "T": "Lắng nghe và tôn trọng ý kiến của bạn.\nBiết cách diễn đạt ý tưởng một cách tự tin.",
          "Đ": "Biết phân công và thực hiện tốt việc nhóm.",
          "C": "Cần mạnh dạn hơn khi trình bày ý kiến."
        },
        "...": { "...": "..." },
        "Nhận xét chung về phẩm chất": {
          "T": "Phẩm chất tốt, gương mẫu trong mọi hoạt động.",
          "Đ": "Có phẩm chất đạo đức tốt, biết đúng sai.",
          "C": "Cần rèn luyện thêm về ý thức kỷ luật."
        }
      }
    }
  }
}
```

> **Quan trọng:** Key grade là **T / Đ / C**, không phải T / H / C. App phát hiện môn NLPC qua `containsKey("Đ")`.

### Cấu trúc JSON (v0 — cũ, chỉ có remarks không có classes)

```json
{
  "libraryName": "Mẫu hệ thống",
  "remarks": {
    "Tự chủ và tự học": {
      "T": "Tự giác hoàn thành bài tập về nhà.\nChủ động tìm kiếm sự trợ giúp...",
      "Đ": "Biết chuẩn bị đầy đủ đồ dùng học tập...",
      "C": "Cần rèn thói quen tự học ở nhà..."
    },
    "...": { "...": "..." }
  }
}
```

> App tự động migrate v0 → v1 khi import.

### Dữ liệu mặc định

Có sẵn trong `seedNlpcSubjects()` (xem `ExcelViewModel.kt:268-384`) và mỗi môn có 3-5 câu cho T, 3-4 câu cho Đ, 2 câu cho C.

---

## 2. File xếp loại năng lực phẩm chất (Grade Session)

### Mục đích

Lưu lại điểm xếp loại T/Đ/C của từng học sinh cho các cột NLPC trong file Excel. File này được **sinh ra khi giáo viên nhập xếp loại NLPC trên PreviewScreen và bấm [LƯU XẾP LOẠI]**.

### Vị trí lưu

`nlpc_grades.json` trong thư mục internal storage của app (`context.filesDir`).

### Cấu trúc JSON

```json
{
  "sourceFileName": "Học bạ lớp 3A6.xlsx",
  "sheetName": "Sheet1",
  "sessionName": "3A6 HK1",
  "students": [
    {
      "name": "Nguyễn Văn A",
      "minGrade": "Đ",
      "grades": {
        "Tự chủ và tự học": "T",
        "Giao tiếp và hợp tác": "Đ",
        "GQVĐ và sáng tạo": "T",
        "Ngôn ngữ": "Đ",
        "Tính toán": "Đ",
        "Khoa học": "T",
        "Thẩm mĩ": "Đ",
        "Thể chất": "Đ",
        "Công nghệ": "Đ",
        "Tin học": "Đ",
        "Yêu nước": "T",
        "Nhân ái": "Đ",
        "Chăm chỉ": "Đ",
        "Trung thực": "Đ",
        "Trách nhiệm": "Đ"
      }
    },
    {
      "name": "Trần Thị B",
      "minGrade": "C",
      "grades": {
        "Tự chủ và tự học": "C",
        "Giao tiếp và hợp tác": "Đ",
        "...": "..."
      }
    }
  ]
}
```

### Giải thích các field

| Field | Mô tả |
|-------|-------|
| `sourceFileName` | Tên file Excel gốc khi lưu session |
| `sheetName` | Tên sheet đang làm việc |
| `sessionName` | Tên do người dùng đặt hoặc tự động lấy từ tên file |
| `students[].name` | Tên học sinh (khớp với cột tên trong Excel) |
| `students[].minGrade` | Xếp loại thấp nhất trong tất cả các môn NLPC của học sinh đó (thứ tự: C < Đ < T). Dùng để chọn mức nhận xét chung. |
| `students[].grades` | Map gồm **tên cột NLPC** → **giá trị T/Đ/C**. Tên cột lấy từ header của Excel (giữ nguyên chữ hoa/thường, khoảng trắng). |

### Cách app phát hiện cột NLPC trong Excel

Có **2 loại cột NLPC** trong Excel, app phát hiện khác nhau:

#### a) Cột xếp loại NLPC (GRADE) — ghi T/Đ/C

Header chứa từ trong `NLPC_SUB_ITEMS`:

```kotlin
val NLPC_SUB_ITEMS = listOf(
    "tự chủ", "giao tiếp", "hợp tác", "giải quyết", "sáng tạo",
    "yêu nước", "nhân ái", "chăm chỉ", "trung thực", "trách nhiệm",
    "ngôn ngữ", "tính toán", "khoa học", "công nghệ", "tin học",
    "thẩm mĩ", "thể chất"
)
```

Ví dụ cột: "Tự chủ và tự học", "Giao tiếp và hợp tác", "Yêu nước"...

#### b) Cột nhận xét NLPC (REMARK) — ghi câu nhận xét

Header chứa một trong các cụm sau (phát hiện bằng `nhận xét` + từ khóa đặc thù):

```
"nhận xét về năng lực"
"nhận xét về phẩm chất"
"nhận xét chung về"
```

Ví dụ cột: "Nhận xét về năng lực", "Nhận xét về năng lực đặc thù", "Nhận xét về phẩm chất".

> **Lưu ý:** App dùng `ExcelUtils.norm()` chỉ lowercases + trim, **không** remove dấu tiếng Việt. Nên so sánh phải giữ nguyên dấu.

### Flow xử lý 2 loại file

#### Khi [NẠP] session:

1. **File có cột "nhận xét" + NLPC** (REMARK file):  
   → App ghi câu nhận xét ngẫu nhiên từ remark library tương ứng với `minGrade` của học sinh vào các cột nhận xét.

2. **File có cột NLPC không có "nhận xét"** (GRADE file):  
   → App ghi lại điểm T/Đ/C từ session vào các cột NLPC tương ứng (match theo tên cột).

### Lưu ý cho AI (Gemini)

- **Không nhầm lẫn 2 loại file**: File nhận xét chứa **câu chữ** (đoạn văn), file xếp loại chứa **điểm T/Đ/C**.
- **Thang NLPC là T/Đ/C**, không phải T/H/C. Key `"Đ"` là "Đạt", không phải "Điểm".
- **Khi tạo dữ liệu nhận xét**: Mỗi môn NLPC phải có cả 3 mức T, Đ, C. Mỗi mức nên có 2-5 câu để random.
- **Khi xử lý xếp loại**: `minGrade` phải được tính theo thứ tự C < Đ < T, dùng để chọn mức nhận xét phù hợp nhất.
- **18 môn là cố định**: 15 môn NLPC con + 3 môn "Nhận xét chung". App không thêm bớt được.
- **Normalize tên môn**: Khi match tên cột Excel với tên môn trong session, dùng `ExcelUtils.norm()` (lowercase + trim + remove accent).
