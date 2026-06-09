# Xử lý ô nối (merged cells) - không hiện cột ma

## Vấn đề

Excel có ô nối (merged cells) ở dòng header, ví dụ "Họ và tên" nối từ cột B sang C.
Khi `extractHeaders` quét tất cả `cIdx`, cột C được thêm vào `columns` với text rỗng.
PreviewScreen render cột C dù không có header → xuất hiện **cột ma** (blank header chiếm diện tích).

## Giải pháp

### Một lớp filter duy nhất: UI layer

**Không sửa** `ExcelParser.extractHeaders` — vẫn thêm tất cả cột (kể cả merged slave).
**Không sửa** `ExcelParser.parseExcelForPreview` — `rawCells` giữ nguyên theo index Excel.

**Chỉ filter** ở `PreviewScreen.kt` khi build `columns`:

```kotlin
val columns = headers?.columns?.filter { col ->
    col.text.isNotBlank() || filteredRows.any {
        it.rawCells.getOrElse(col.index) { "" }.isNotBlank()
    }
} ?: run {
    val maxCols = filteredRows.maxOfOrNull { it.rawCells.size } ?: 0
    (0 until maxCols)
        .map { i -> ColumnHeader(i, ExcelUtils.indexToColumnLetter(i), ExcelUtils.indexToColumnLetter(i)) }
        .filter { col -> filteredRows.any { it.rawCells.getOrElse(col.index) { "" }.isNotBlank() } }
}
```

### Nguyên tắc

- Cột giữ lại nếu **có header text** hoặc **có ít nhất 1 dòng dữ liệu**
- merged slave column (header rỗng, data có) → **giữ** (quan trọng: không làm mất cột tên)
- Ghost column thật (header rỗng, data rỗng) → **lọc**
- Fallback path (khi `headers == null`) cũng filter tương tự

### Tại sao không filter ở tầng đọc file

- `rawCells` trong `StudentRow` được index theo `col.index` (index Excel thật)
- Nếu skip merged slave ở `extractHeaders`, cột đó biến mất khỏi `columns` → không thể lookup `rawCells[col.index]`
- Lookup dùng `row.rawCells.getOrElse(col.index)` -> col.index là index Excel, không phải position trong list
- Cần `rawCells` đầy đủ để lookup đúng cột

## File liên quan

- `PreviewScreen.kt` — filter columns
- `ExcelParser.kt` — extractHeaders (KHÔNG sửa)
- `Models.kt` — ColumnHeader, StudentRow.rawCells
