# LƯU Ý — Những điều KHÔNG được làm

> File này tổng hợp các lệnh cấm tuyệt đối khi làm việc với project `EDU_CN`.

---

## 1. Package & Cấu trúc thư mục

- **KHÔNG** tạo file ngoài `com.quangthe.gvcn/` — đã define rõ từng thư mục
- **KHÔNG** thêm logic vào `MainActivity.kt` — nó chỉ là entry point
- **KHÔNG** đổi package `com.quangthe.gvcn` thành bất kỳ tên nào khác
- **KHÔNG** viện dẫn `com.example.autonx` hay `AutoNxTheme` — những thứ đó không tồn tại

## 2. Data Class & Import

- **KHÔNG** import kiểu `ExcelRepository.SheetConfig` — import từ `Models.kt` trực tiếp
- **KHÔNG** dời data class ra khỏi `Models.kt`

## 3. Navigation

- **KHÔNG** dùng `mutableStateOf` để điều hướng — dùng `Navigation Compose` (`NavGraph.kt`)
- **KHÔNG** tạo thêm route ngoài `Screen.Main` và `Screen.Preview`

## 4. ExcelRepository & Business Logic

- **KHÔNG** thêm business logic vào `ExcelRepository.kt` — nó là facade mỏng
- **KHÔNG** duplicate logic — mỗi class có một nhiệm vụ duy nhất:
  - `ExcelParser` → parse
  - `ExcelWriter` → ghi/export
  - `LibraryStorage` → JSON persistence
  - `SubjectDetector` → detect môn học
  - `ExcelUtils` → utility chung

## 5. Subject Detection

- **KHÔNG** viết `when { n.contains("toan") -> ... }` ở bất cứ đâu ngoài `SubjectDetector.detect()`
- **KHÔNG** duplicate logic detect môn học — gọi `SubjectDetector.detect()` là cách duy nhất

## 6. Keywords

- **KHÔNG** hardcode chuỗi tiếng Việt như `"họ tên"`, `"xl"`, `"nx"` — dùng hằng số trong `ExcelKeywords`
- **KHÔNG** dùng tên cột kiểu chữ hoa chữ thường lung tung — phải theo `ExcelKeywords.GRADE_VALUES`

## 7. Library JSON

- **KHÔNG** revert về format cũ phẳng `{ remarks: { ... } }` — JSON bây giờ có cấu trúc `classes` → `lớp` → `học kỳ`
- **KHÔNG** xoá wrapper `"classes"`
- **KHÔNG** xoá backward compatibility code — v1 format vẫn phải được xử lý

## 8. ViewModel — Class/Semester CRUD

- **KHÔNG** sửa `_activeRemarks` trực tiếp — dùng `updateRemarksByClass()` hoặc `syncActiveRemarks()`
- **KHÔNG** bỏ qua `syncActiveRemarks()` sau khi đổi `_remarksByClass`
- **KHÔNG** dùng `emptyMap()` khi tạo lớp/học kỳ mới — phải copy subject keys từ `_remarksByClass` trực tiếp và clear nội dung (`grades.mapValues { "" }`)
- **KHÔNG** thêm lớp/học kỳ trong ViewModel mà không gọi `syncActiveRemarks()` và `autoSave()`
- **KHÔNG** xoá lớp/học kỳ mà không cập nhật `_activeClass`/`_activeSemester` về giá trị còn lại đầu tiên (hoặc `""`/`"HK1"`)
- **KHÔNG** dùng `data.minus()` lười — dùng `data - name` cho lớp và `classData -= name` cho học kỳ
- **🚨 CỐT LÕI**: `setActiveClass()` phải validate semester — nếu `_activeSemester` không tồn tại trong class mới thì fallback về `available.first()`

## 9. StateFlow — Luôn reactive

- **KHÔNG** dùng `.combine(MutableStateFlow(Unit))` để derive state — dùng `.map { }` trực tiếp
- **KHÔNG** tạo `availableClasses` từ `combine` với `MutableStateFlow` tĩnh — nó KHÔNG reactive, UI sẽ không update khi `_remarksByClass` thay đổi
- **KHÔNG** dùng `_activeRemarks` làm nguồn template cho `addClass`/`addSemester` — `_activeRemarks` có thể chưa sync, dùng `_remarksByClass.value[_activeClass.value]?.get(_activeSemester.value)`

## 10. FileProvider

- **KHÔNG** thêm `external-path` — `file_paths.xml` chỉ cho phép `cache-path`
- **KHÔNG** widen path thành `"."` — lỗ hổng bảo mật đã được fix

## 11. Build & Theme

- **KHÔNG** đổi `applicationId` / `namespace`
- **KHÔNG** rename `GVCNTheme` hoặc `Theme.GVCN` — không được quay về `AutoNxTheme`
- **KHÔNG** đổi `minSdk` (26), `targetSdk` (36), `compileSdk` (36)
- **KHÔNG** đổi tên app `EDU_CN` trong `strings.xml`

## 12. Nạp môn mẫu — Chọn môn theo checkbox

- **KHÔNG** nạp toàn bộ môn mẫu cứng — phải cho người dùng chọn môn qua checkbox dialog
- **KHÔNG** dùng "gõ ok" để xác nhận — dùng checkbox và nút "Nạp X môn" thông minh
- **KHÔNG** hardcode danh sách môn trong UI — gọi `viewModel.getAvailableSampleSubjects()` từ `SampleBank`
- **KHÔNG** nạp khi chưa chọn môn nào — disable nút xác nhận nếu `selectedSubjects.isEmpty()`
- **KHÔNG** gọi `loadSampleSubjects()` không tham số nữa — luôn gọi `loadSampleSubjects(selectedSubjects)` với set các môn đã chọn

## 13. Lưu thư viện — Tự động gợi ý tên

- **KHÔNG** để tên thư viện tĩnh — dùng `viewModel.suggestLibraryName()` để gợi ý tên ghép từ lớp_HK_số môn
- **KHÔNG** lưu thư viện mà không xác nhận — phải hiện dialog "Lưu thư viện" kèm ô nhập tên + thông tin lớp, học kỳ, số môn
- **KHÔNG** dùng `OutlinedTextField` tĩnh — khởi tạo với `suggestLibraryName()` để người dùng có thể chỉnh sửa
- **KHÔNG** gọi `saveLibraryToApp()` trực tiếp từ nút — gọi `updateLibraryName(saveName)` trước để đồng bộ tên

## 14. UI — Class/Semester Selector

- **KHÔNG** dùng `FilterChip` row để chọn lớp/học kỳ — phải dùng `DropdownMenu` với `OutlinedButton` làm anchor
- **KHÔNG** giấu hierarchy — luôn hiển thị "Lớp:" và "HK:" rõ ràng, có dropdown để chọn
- **KHÔNG** cho phép chọn học kỳ trước khi chọn lớp — semester chỉ hiện sau khi có lớp hợp lệ
- **KHÔNG** hardcode danh sách lớp/học kỳ — lấy từ `availableClasses` / `availableSemesters` trong ViewModel
- **KHÔNG** thiếu nút "+" để thêm lớp/học kỳ mới — luôn có `IconButton(Icons.Default.Add)` cạnh dropdown
- **KHÔNG** bỏ qua trường hợp `availableClasses` rỗng — phải hiển thị nút "THÊM LỚP MỚI" để người dùng tạo lớp đầu tiên
- **KHÔNG** thiếu nút xoá lớp/học kỳ trong dropdown — phải có `HorizontalDivider()` + `DropdownMenuItem` màu đỏ "Xoá..."
- **KHÔNG** xoá lớp mà không xác nhận bằng gõ "ok" — dialog phải có `OutlinedTextField` kiểm tra `confirmText.lowercase() == "ok"`
- **KHÔNG** xoá học kỳ mà không cảnh báo — dialog phải liệt kê các học kỳ còn lại của lớp đó

## 15. Layout màn hình chính

- **KHÔNG** gộp class/HK, thư viện, lưu, JSON, mẫu vào chung một card — tách thành 3 card: LỚP HỌC, DANH MỤC NHẬN XÉT, THƯ VIỆN
- **KHÔNG** để nút "ĐỔI TÊN THƯ VIỆN" riêng — tích hợp icon bút ✏️ vào dòng "Bạn đang xem thư viện: ..."
- **KHÔNG** đặt tên thư viện bên trong card LỚP HỌC — để standalone phía trên tất cả cards

## 16. Session — Lưu phiên làm việc

- **KHÔNG** dùng nút Save (đĩa mềm) để export file nữa — nó gọi `viewModel.saveSession()` để lưu trạng thái bảng vào `current_session.json`
- **KHÔNG** thay đổi tên file `current_session.json` — nó được đọc bởi `NavGraph` khi vào Preview
- **KHÔNG** xoá `session` khỏi `LibraryStorage` — `ExcelViewModel` phụ thuộc vào nó
- **KHÔNG** bỏ qua `loadSession()` khi vào Preview — nếu không load, `tableRows` rỗng và Preview sẽ không hiện
- **KHÔNG** lẫn lộn giữa "save session" và "export file" — export file (Xuất file) giữ nguyên ở bottom bar
- **KHÔNG** dùng `Popup` cho JumpRow drag-to-select — dùng inline Column vì Kotlin 2.2.10 không hỗ trợ `positionInWindow/Root`
- **KHÔNG** thay `detectDragGesturesAfterLongPress` bằng `combinedClickable(onLongClick)` — dialog AlertDialog cũ đã được thay thế

## 17. Back Navigation — PreviewScreen

- **KHÔNG** gọi `clearPreviewData()` trước `popBackStack()` — sẽ gây trắng màn hình
- **LUÔN** `popBackStack()` trước, rồi mới `clearPreviewData()`
- `deleteSession()` phải clear data đồng bộ trước khi navigate về
- Skill `back` (`.opencode/skills/back/SKILL.md`) ghi nhớ pattern này

## 18. Header Detection — `extractHeaders` trong `ExcelParser.kt`

- **KHÔNG** dùng keyword detection làm primary — priority là tìm dòng data đầu tiên (không merge + STT số)
- **KHÔNG** sửa `isDataRow()` mà không kiểm tra lại với file Năng lực phẩm chất + Lớp_3a6_2 + tieng_viet_3a6
- **LUÔN** giữ fallback keyword detection nếu không tìm thấy data row
- **LUÔN** đi lên từ headerRowIdx đến 0 để lấy header cho cột trống (multi-level header)

## 19. Delete Chip — Phải có xác nhận OK/Huỷ

- **KHÔNG** xoá chip (môn học / thư mục / nhận xét) ngay khi bấm nút thùng rác — phải hiện `AlertDialog` hỏi lại
- `deleteSubject`, `deleteCategoryName`, `deleteCommentInfo` là state kiểm soát dialog

## 20. REMARK_NLPC Keyboard

- `detectInputType` trả về `REMARK_NLPC` cho `NLPC_SUB_ITEMS` (tự chủ, giao tiếp, yêu nước...) — không phải `NLPC` (grade T/Đ/C)
- `RemarkKeyboard` suggestion giờ là `FlowRow` chip (Surface có border) thay vì bullet text
- Label khi `nlpcOnly` là "NHẬN XÉT NLPC" thay vì "NLPC"

## 21. Code Style

- **KHÔNG** dùng `e.printStackTrace()` — dùng `Log.e(TAG, msg, e)`
- **KHÔNG** comment code thừa thãi
- **KHÔNG** format lại toàn bộ file chỉ vì thích — chỉ sửa đúng chỗ cần

---

> ⚠️ **Nguyên tắc vàng**: Nếu không chắc chắn, đừng sửa. Hỏi lại người dùng trước khi thay đổi bất kỳ cấu trúc nào.
