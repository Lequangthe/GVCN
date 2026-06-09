# Độ rộng cột tự động — chỉ dựa trên data, bỏ qua tiêu đề

## Vấn đề

Before: tất cả cột width cố định `COL_DATA_WIDTH = 100.dp` — cột ngắn thừa space, cột dài bị cắt.

## Công thức

```kotlin
val columnWidths = remember(columns, filteredRows) {
    columns.associate { col ->
        val maxDataLen = filteredRows.maxOfOrNull {
            it.rawCells.getOrElse(col.index) { "" }.length
        } ?: 0
        val width = (maxDataLen * 7).dp.coerceIn(50.dp, 180.dp)
        col.index to width
    }
}
```

- `maxDataLen` = độ dài (ký tự) của ô dài nhất trong cột (data rows)
- `7.dp/ký tự` = ước lượng cho fontSize 11sp
- `coerceIn(50.dp, 180.dp)` = không quá hẹp, không quá rộng
- **Không dùng header text** (header có thể dài hơn data, nhưng header được phép xuống dòng)

## Sử dụng

```kotlin
// Thay Modifier.width(COL_DATA_WIDTH.dp)
val cellWidth = columnWidths[col.index] ?: 80.dp
Modifier.width(cellWidth)
```

Áp dụng cho cả `EditableCell` (data rows) và `HeaderCell`.

## Header xuống dòng

Vì header không tính vào width, cần cho phép header xuống dòng:

```kotlin
@Composable
private fun HeaderCell(text: String, width: Dp) {
    Text(
        text = text,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        textAlign = TextAlign.Center,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        lineHeight = 14.sp
    )
}
```

Header height không còn fixed — `TableHeader` không dùng `.height(HEADER_HEIGHT.dp)` nữa.

## Lưu ý

- `7.dp` là ước lượng — nếu font khác monospace có thể lệch, lúc đó chuyển sang `TextMeasurer`
- `remember(columns, filteredRows)` đảm bảo width chỉ tính lại khi columns hoặc filteredRows thay đổi
- fallback `?: 80.dp` cho cột lạ không có trong map

## File liên quan

- `PreviewScreen.kt` — `columnWidths` + `HeaderCell`
