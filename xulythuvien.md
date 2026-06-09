# Kỹ năng: Xử lý thư viện nhận xét (EDU_CN)

## Cấu trúc dữ liệu

```
_remarksByClass: Map<Lớp, Map<Học kỳ, Map<Môn, Map<XL, String>>>>
```

Ví dụ:
```json
{
  "3A6": {
    "HK1": {
      "Toán": { "T": "câu NX...", "H": "...", "C": "..." },
      "Tiếng Việt": { "T": "...", "H": "...", "C": "..." }
    },
    "HK2": { ... }
  }
}
```

## Luồng dữ liệu trong ViewModel

```
_remarksByClass                        # dữ liệu gốc (toàn bộ)
  → availableClasses                   # _remarksByClass.keys (StateFlow .map)
  → availableSemesters                 # _remarksByClass[_activeClass]?.keys (combine)
  → syncActiveRemarks() → _activeRemarks  # bản ghi đang xem
    → _availableSubjects               # _activeRemarks.keys
      → filteredSubjects               # _availableSubjects lọc theo _searchQuery
```

## Quản lý Lớp

| Hành động | Hàm ViewModel | Ghi chú |
|-----------|---------------|---------|
| Thêm lớp | `addClass(name)` | Copy subject keys từ class hiện tại, clear nội dung. Tự động set active về HK1 |
| Chọn lớp | `setActiveClass(name)` | **Phải validate semester**: nếu semester cũ không tồn tại trong class mới, fallback về `available.first()` |
| Xoá lớp | `deleteClass(name)` | Xoá khỏi map, set active về class đầu tiên còn lại (hoặc rỗng) |
| Đổi tên | (chưa có) | |

## Quản lý Học kỳ

| Hành động | Hàm ViewModel | Ghi chú |
|-----------|---------------|---------|
| Thêm HK | `addSemester(name)` | Copy subject keys từ HK hiện tại, clear nội dung |
| Chọn HK | `setActiveSemester(name)` | |
| Xoá HK | `deleteSemester(name)` | Xoá khỏi map của class, set active về HK đầu tiên còn lại |

## Quản lý Môn

| Hành động | Hàm ViewModel | Ghi chú |
|-----------|---------------|---------|
| Thêm môn | `addSubject(name)` | Thêm vào `_activeRemarks`, khởi tạo T/H/C rỗng |
| Xoá môn | `deleteSubject(name)` | Xoá khỏi `_activeRemarks` và cập nhật `_sheetMapping` |
| Sửa NX | `updateRemark(subject, grade, text)` | Ghi đè toàn bộ text của grade đó |
| Dán từ clipboard | `appendFromClipboard(subject, grade, text)` | Tách dòng, gộp + distinct, nối bằng `\n` |

## Thư viện (Lưu/Nạp)

| Hành động | Hàm ViewModel | File lưu |
|-----------|---------------|----------|
| Lưu vào máy | `saveLibraryToApp()` | `filesDir/libraries/{name}.json` |
| Nạp từ máy | `loadLibraryFromApp(name)` | Đọc từ `filesDir/libraries/{name}.json` |
| Xoá khỏi máy | `deleteLibraryFromApp(name)` | Xoá file |
| Xuất JSON | `exportRemarksJson()` → tay người dùng chọn vị trí | |
| Nhập JSON | `importRemarksFromJson(json)` | Tự động detect v1 (flat) vs v2 (class/semester) |
| Tự động lưu | `autoSave()` | Mỗi thay đổi → ghi vào `last_used_library.json` |
| Gợi ý tên | `suggestLibraryName()` | Ghép `"{lớp}_{HK}_{X}môn"` |

## Nạp môn mẫu

- `getAvailableSampleSubjects()` → danh sách môn từ `SampleBank`
- `loadSampleSubjects(selectedSubjects: Set<String>)` → nạp môn đã chọn vào class "Mẫu"/HK1
- Luôn dùng dialog checkbox, không bao giờ nạp cứng tất cả

## Quy tắc bất di bất dịch

1. **KHÔNG** sửa `_activeRemarks` trực tiếp — dùng `updateRemarksByClass()` hoặc `syncActiveRemarks()`
2. **KHÔNG** dùng `.combine(MutableStateFlow(Unit))` — dùng `.map { }` cho `availableClasses`
3. **KHÔNG** dùng `_activeRemarks` làm template — dùng `_remarksByClass.value[_activeClass.value]?.get(_activeSemester.value)`
4. **KHÔNG** để semester sai class — `setActiveClass` phải validate semester
5. **KHÔNG** dùng `emptyMap()` cho class/semester mới — copy subject keys từ nhánh hiện tại
6. **KHÔNG** xoá lớp/HK mà không cập nhật `_activeClass`/`_activeSemester`
7. **KHÔNG** gọi `saveLibraryToApp()` trực tiếp — gọi `updateLibraryName()` trước nếu đổi tên

## File liên quan

- `Models.kt` — `SheetConfig`, `StudentRow`, `DetectionLog`
- `SampleBank.kt` — Hardcoded mẫu nhận xét cho 10+ môn
- `LibraryStorage.kt` — CRUD JSON trong `filesDir`
- `ExcelKeywords.kt` — Hằng số `GRADE_T/H/C`, `GRADE_VALUES`
- `ExcelViewModel.kt` — Xương sống của toàn bộ logic
