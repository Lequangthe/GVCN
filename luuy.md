# Hợp nhất NLPC vào _remarksByClass

Hợp nhất NLPC (Năng lực, Phẩm chất) vào cùng cấu trúc dữ liệu `_remarksByClass` với môn học thông thường (chung rễ/chung data model)

## Kiến trúc

```
_remarksByClass: Class → Semester → Subject → {Grade: Text}
  ├── Môn học: T/H/C (Toàn diện/Đạt/Chưa đạt)
  └── Môn NLPC: T/Đ/C (phát hiện qua containsKey("Đ"))

commentLibraries = computed từ _activeRemarks (lọc môn có "Đ")
```

## Phát hiện cột REMARK NLPC trong Excel

`ExcelUtils.norm()` chỉ lowercase + trim, **không** remove dấu tiếng Việt.

`isRemarkFile` detect và `targetCols` filter dùng:

```kotlin
nc.contains("nhận xét về")           // match "Nhận xét về năng lực", "Nhận xét về năng lực đặc thù", "Nhận xét về phẩm chất"
nc.contains("nhận xét chung về")     // fallback
ExcelKeywords.NLPC_SUB_ITEMS.any { nc.contains(it) }  // 15 cột môn NLPC con
```

→ Tổng cộng 18 cột: 3 cột "Nhận xét về..." + 15 cột môn con.

## Luồng chính

```
File có cột NLPC (T/Đ/C)
  → Nhập xếp loại cho học sinh
  → LƯU XẾP LOẠI → nlpc_grades.json

File remark-only (cột Nhận xét NLPC)
  → LaunchedEffect phát hiện session → snackbar
  → [XEM] dialog xem session (file nguồn, HS, xếp loại từng em)
  → [XOÁ] xoá session
  → [NẠP] → dialog chọn lớp/HK
    → findNlpcClass() auto-detect class có NLPC subjects (ưu tiên chọn → fallback tất cả class → fallback activeRemarks)
    → remarksByGrade[T/Đ/C] = options.random() → ghi cột REMARK_NLPC
```

## Các file đã thay đổi

| File | Vai trò |
|------|---------|
| `data/LibraryStorage.kt` | +4 hàm `save/load/delete/hasNlpcGrades` — file `nlpc_grades.json` |
| `data/ExcelRepository.kt` | Expose storage + `deleteNlpcGrades` |
| `viewmodel/ExcelViewModel.kt` | Xoá `_commentLibraries` state → computed; xoá CRUD category/comment; thêm `findNlpcClass()`, `saveNlpcGradeSession()`, `autoRandomNlpcFromSession()`, `deleteNlpcGradeSession()`, `loadNlpcGradeSession()`, `seedNlpcSubjects()`; sửa export/import JSON (migrate format cũ→mới); fix REMARK file detection & targetCols filter; thêm Log.d NLPC_DEBUG |
| `screen/MainScreen.kt` | `CommentLibraryTab` dùng `activeRemarks` filter "Đ"; `NlpcRemarkDialog` |
| `screen/PreviewScreen.kt` | 3 nút [XEM] [XOÁ] [NẠP]; snackbar auto-detect session; dialog chọn lớp/HK; dialog xem session |

## Tự động nhảy ô (auto-jump) khi nhập điểm/xếp loại

Khi nhập giá trị ở ScoreKeyboard, GradeKeyboard hoặc NLPCKeyboard, app tự động chuyển xuống học sinh kế tiếp cùng cột. Logic trong `moveToNextCell()` ở `PreviewScreen.kt`:

- Tìm index hiện tại trong `filteredRows`
- Nếu có học sinh kế tiếp → set `activeCell` = ô cùng cột của học sinh đó
- Keyboard giữ nguyên (không đóng), `LaunchedEffect(activeCell)` tự cuộn
- Nếu đã là học sinh cuối → giữ nguyên ô hiện tại (không nhảy)

Không auto-jump cho RemarkKeyboard và TextKeyboard (vì cần ấn Xong thủ công).

### Khoảng đệm cuối danh sách (300dp)

`LazyColumn` có `contentPadding = PaddingValues(bottom = 300.dp)` để cuộn danh sách lên cao hơn, tránh bị bàn phím/bottom sheet che hàng cuối.

## Điều kiện giữ nguyên (chủ ý thiết kế — không xoá, không sửa nếu chưa hỏi)

- 2 tab (DANH MỤC / NHẬN XÉT NLPC) trong MainScreen
- 4 bàn phím: Score, Grade, NLPC, Remark — không gộp, không bỏ
- `CellInputType.NLPC` / `REMARK_NLPC` và keyword detection giữ nguyên
- `commentLibraries: Map<String, List<String>>` API giữ nguyên (dù giờ là computed)
