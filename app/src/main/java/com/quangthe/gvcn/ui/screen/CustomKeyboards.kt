package com.quangthe.gvcn.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quangthe.gvcn.data.ActiveCellState
import com.quangthe.gvcn.data.CellInputType
import com.quangthe.gvcn.data.SheetConfig

// ─────────────────────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Lấy chữ cái đầu tiên của **tên** (từ cuối cùng trong chuỗi họ tên).
 * Ví dụ: "Nguyễn Thị Tuyền" → 'T'
 */
private fun String.firstNameInitial(): Char =
    trim().split("\\s+".toRegex()).lastOrNull()?.firstOrNull()?.uppercaseChar() ?: ' '

/**
 * Nhóm danh sách tên theo chữ cái đầu tên, đã sắp xếp.
 * Map<Char, List<String>> — key theo thứ tự bảng chữ cái.
 */
private fun groupByInitial(studentNames: List<String>): Map<Char, List<String>> =
    studentNames
        .groupBy { it.firstNameInitial() }
        .mapValues { (_, names) -> names.sortedBy { it.firstNameInitial() } }
        .toSortedMap()

// ─────────────────────────────────────────────────────────────────────────────
// JumpRow — dùng chung cho cả 4 bàn phím
// ─────────────────────────────────────────────────────────────────────────────

private data class LongPressPopupState(
    val names: List<String>,
    val startOffsetY: Float,
    val cumulativeDragY: Float = 0f,
    val selectedIndex: Int = 0
)

/**
 * Hàng chữ cái nhảy nhanh.
 *
 * - Nhấn 1 lần  → gọi [onJump] với tên học sinh đầu tiên có chữ đó
 *   (caller chịu trách nhiệm scroll đến đúng hàng + giữ cột hiện tại).
 * - Nhấn giữ + rê  → popup chọn tên cụ thể, rê ngón tay để chọn, buông là xong.
 *
 * @param studentNames  Danh sách họ tên đầy đủ của học sinh.
 * @param onJump        Callback trả về tên đầy đủ được chọn.
 */

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun JumpRow(
    studentNames: List<String>,
    onJump: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = remember(studentNames) { groupByInitial(studentNames) }

    var popupState by remember { mutableStateOf<LongPressPopupState?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            grouped.forEach { (initial, names) ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .combinedClickable(
                            onClick = {
                                names.firstOrNull()?.let { onJump(it) }
                            }
                        )
                        .pointerInput(Unit) {
                            val itemHeightPx = 36.dp.toPx()

                            detectDragGesturesAfterLongPress(
                                onDragStart = { startOffset ->
                                    popupState = LongPressPopupState(
                                        names = names,
                                        startOffsetY = startOffset.y
                                    )
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    popupState?.let { state ->
                                        val newCumulativeY = state.cumulativeDragY + dragAmount.y
                                        val totalY = state.startOffsetY + newCumulativeY
                                        val index = (totalY / itemHeightPx).toInt()
                                            .coerceIn(0, state.names.lastIndex)
                                        popupState = state.copy(
                                            cumulativeDragY = newCumulativeY,
                                            selectedIndex = index
                                        )
                                    }
                                },
                                onDragEnd = {
                                    popupState?.let { state ->
                                        state.names.getOrNull(state.selectedIndex)?.let { onJump(it) }
                                    }
                                    popupState = null
                                },
                                onDragCancel = { popupState = null }
                            )
                        }
                        .border(
                            width = 1.dp,
                            color = Color(0xFF388E3C),
                            shape = RoundedCornerShape(4.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial.toString(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF388E3C)
                    )
                }
            }
        }

        popupState?.let { state ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                shadowElevation = 4.dp,
                color = Color.White
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    state.names.forEachIndexed { index, name ->
                        val isSelected = index == state.selectedIndex
                        Text(
                            text = name,
                            fontSize = 14.sp,
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) Color(0xFFE8F5E9)
                                    else Color.Transparent
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            color = if (isSelected) Color(0xFF2E7D32) else Color(0xFF212121),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// BulkOpsRow
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun BulkOpsRow(
    fillLabel: String = "Điền cột",
    showRandom: Boolean = true,
    onFillColumn: () -> Unit,
    onPasteColumn: () -> Unit,
    onCopyColumn: () -> Unit,
    onClearColumn: () -> Unit,
    onRandomizeColumn: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Button(
            onClick = onFillColumn,
            modifier = Modifier.weight(1.2f).height(36.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(0.dp)
        ) { Text(fillLabel, fontSize = 11.sp, color = Color.White) }
        Button(
            onClick = onPasteColumn,
            modifier = Modifier.weight(1f).height(36.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(0.dp)
        ) { Text("Dán", fontSize = 11.sp, color = Color.White) }
        Button(
            onClick = onCopyColumn,
            modifier = Modifier.weight(1f).height(36.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(0.dp)
        ) { Text("Chép", fontSize = 11.sp, color = Color.White) }
        Button(
            onClick = onClearColumn,
            modifier = Modifier.weight(1f).height(36.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100)),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(0.dp)
        ) { Text("Xoá", fontSize = 11.sp, color = Color.White) }
        if (showRandom) {
            Button(
                onClick = onRandomizeColumn,
                modifier = Modifier.weight(1f).height(36.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(0.dp)
            ) { Text("Rnd", fontSize = 11.sp, color = Color.White) }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ScoreKeyboard
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ScoreKeyboard(
    current: String,
    info: String,
    studentNames: List<String>,
    onJump: (String) -> Unit,
    onValue: (String) -> Unit
) {
    var input by remember(current) { mutableStateOf(current) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Jump row
        JumpRow(
            studentNames = studentNames,
            onJump = onJump,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = info,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF388E3C),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = input.ifEmpty { "—" },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (input.isEmpty()) Color.LightGray else Color(0xFF388E3C)
            )
        }

        val rows = listOf(
            listOf("1", "2", "3", "4", "5"),
            listOf("6", "7", "8", "9", "10")
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { num ->
                    Button(
                        onClick = { onValue(num) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(num, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onValue("") },
                modifier = Modifier.weight(1f).height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBDBDBD)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Xoá", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// GradeKeyboard  (có BulkOpsRow bên trong)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun GradeKeyboard(
    studentNames: List<String>,
    onJump: (String) -> Unit,
    onValue: (String) -> Unit,
    onFillColumn: () -> Unit,
    onPasteColumn: () -> Unit,
    onCopyColumn: () -> Unit,
    onClearColumn: () -> Unit,
    onRandomizeColumn: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Jump row
        JumpRow(
            studentNames = studentNames,
            onJump = onJump,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradeButton("T", "Tốt",    Color(0xFF2E7D32), Modifier.weight(1f), onValue)
            GradeButton("H", "Hoàn thành", Color(0xFF1565C0), Modifier.weight(1f), onValue)
            GradeButton("C", "Cần CG", Color(0xFFE65100), Modifier.weight(1f), onValue)
            Button(
                onClick = { onValue("") },
                modifier = Modifier.weight(1f).height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBDBDBD)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Xoá", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(Modifier.height(8.dp))

        BulkOpsRow(
            fillLabel         = "Điền H",
            showRandom        = false,
            onFillColumn      = onFillColumn,
            onPasteColumn     = onPasteColumn,
            onCopyColumn      = onCopyColumn,
            onClearColumn     = onClearColumn,
            onRandomizeColumn = onRandomizeColumn,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// NLPCKeyboard (giống GradeKeyboard nhưng H→Đ)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun NLPCKeyboard(
    studentNames: List<String>,
    onJump: (String) -> Unit,
    onValue: (String) -> Unit,
    onFillColumn: () -> Unit,
    onPasteColumn: () -> Unit,
    onCopyColumn: () -> Unit,
    onClearColumn: () -> Unit,
    onRandomizeColumn: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        JumpRow(
            studentNames = studentNames,
            onJump = onJump,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradeButton("T", "Tốt",    Color(0xFF2E7D32), Modifier.weight(1f), onValue)
            GradeButton("Đ", "Đạt",    Color(0xFF1565C0), Modifier.weight(1f), onValue)
            GradeButton("C", "Cần CG", Color(0xFFE65100), Modifier.weight(1f), onValue)
            Button(
                onClick = { onValue("") },
                modifier = Modifier.weight(1f).height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBDBDBD)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Xoá", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(Modifier.height(8.dp))

        BulkOpsRow(
            fillLabel         = "Điền Đ",
            showRandom        = false,
            onFillColumn      = onFillColumn,
            onPasteColumn     = onPasteColumn,
            onCopyColumn      = onCopyColumn,
            onClearColumn     = onClearColumn,
            onRandomizeColumn = onRandomizeColumn,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Private helpers (GradeKeyboard)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GradeButton(
    code: String,
    label: String,
    color: Color,
    modifier: Modifier,
    onValue: (String) -> Unit
) {
    Button(
        onClick = { onValue(code) },
        modifier = modifier.height(44.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(code, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// KeyboardPickerGrid — không thay đổi
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun KeyboardPickerGrid(
    suggested: CellInputType,
    onSelect: (CellInputType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PickerButton("Điểm",         CellInputType.SCORE,  suggested, Modifier.weight(1f), onSelect)
            PickerButton("Xếp loại",     CellInputType.GRADE,  suggested, Modifier.weight(1f), onSelect)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PickerButton("Nhận xét môn", CellInputType.REMARK,      suggested, Modifier.weight(1f), onSelect)
            PickerButton("Văn bản",      CellInputType.TEXT,        suggested, Modifier.weight(1f), onSelect)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PickerButton("Nhận xét NLPC", CellInputType.REMARK_NLPC, suggested, Modifier.weight(1f), onSelect)
            PickerButton("NLPC",          CellInputType.NLPC,        suggested, Modifier.weight(1f), onSelect)
        }
    }
}

@Composable
private fun PickerButton(
    label: String,
    type: CellInputType,
    suggested: CellInputType,
    modifier: Modifier,
    onSelect: (CellInputType) -> Unit
) {
    Button(
        onClick = { onSelect(type) },
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (type == suggested) Color(0xFF388E3C) else Color(0xFF9E9E9E)
        ),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(label, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// RemarkKeyboard (thống nhất) — lấy nhận xét từ cả 2 nguồn:
//   lớp>hk>môn  (activeRemarks[subject][grade])
//   +  lớp>hk>nlpc (activeRemarks["NLPC"][grade])
//   +  thư viện (commentLibraries[category])
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemarkKeyboard(
    current: String,
    grade: String,
    config: SheetConfig?,
    activeRemarks: Map<String, Map<String, String>>,
    category: String,
    commentLibraries: Map<String, List<String>>,
    studentNames: List<String>,
    onJump: (String) -> Unit,
    onValue: (String) -> Unit,
    onFillColumn: () -> Unit,
    onPasteColumn: () -> Unit,
    onCopyColumn: () -> Unit,
    onClearColumn: () -> Unit,
    onRandomizeColumn: () -> Unit,
    nlpcOnly: Boolean = false
) {
    var input by remember(current) { mutableStateOf(current) }

    val subject = config?.subject ?: category

    val subjectOptions = remember(grade, subject, activeRemarks) {
        if (nlpcOnly) emptyList()
        else {
            val fromSubject = activeRemarks[subject]?.get(grade)
            val fromCategory = if (subject != category) activeRemarks[category]?.get(grade) else null
            (fromSubject ?: fromCategory)
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() } ?: emptyList()
        }
    }

    val nlpcOptions = remember(grade, activeRemarks) {
        activeRemarks["NLPC"]?.get(grade)
            ?.split("\n")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
    } ?: emptyList()

    val libraryOptions = commentLibraries[category].orEmpty()

    val allOptions = remember(subjectOptions, nlpcOptions, libraryOptions) {
        (subjectOptions + nlpcOptions + libraryOptions).distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        JumpRow(
            studentNames = studentNames,
            onJump = onJump,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            val label = if (nlpcOnly) "NHẬN XÉT NLPC" else subject
            Text(
                text = if (grade.isNotEmpty()) "$label ($grade)" else label,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color(0xFF388E3C),
                modifier = Modifier.weight(1f)
            )
            if (allOptions.isNotEmpty()) {
                TextButton(
                    onClick = { input = allOptions.random() },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("🎲 Random", fontSize = 12.sp, color = Color(0xFF1565C0))
                }
            }
        }

        BasicTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF388E3C), RoundedCornerShape(8.dp))
                .padding(8.dp),
            textStyle = TextStyle(fontSize = 14.sp),
            singleLine = false,
            maxLines = 3,
            decorationBox = { innerTextField ->
                if (input.isEmpty()) {
                    Text("Nhập nhận xét...", color = Color.LightGray, fontSize = 14.sp)
                }
                innerTextField()
            }
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onValue(input) },
                modifier = Modifier.weight(1.5f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Xong", fontWeight = FontWeight.Bold, color = Color.White) }
            Button(
                onClick = { onValue("") },
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBDBDBD)),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Xoá", fontWeight = FontWeight.Bold, color = Color.White) }
        }

        Spacer(Modifier.height(8.dp))

        BulkOpsRow(
            fillLabel = "Điền mẫu",
            showRandom = true,
            onFillColumn = onFillColumn,
            onPasteColumn = onPasteColumn,
            onCopyColumn = onCopyColumn,
            onClearColumn = onClearColumn,
            onRandomizeColumn = onRandomizeColumn,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        val scrollState = rememberScrollState()
        Column(modifier = Modifier.heightIn(max = 200.dp).verticalScroll(scrollState)) {
            if (subjectOptions.isNotEmpty()) {
                Text("Gợi ý $subject:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectOptions.forEach { remark ->
                        Surface(
                            onClick = { input = remark },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFE8F5E9),
                            border = BorderStroke(1.dp, Color(0xFFA5D6A7))
                        ) {
                            Text(remark, fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = Color(0xFF2E7D32))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (nlpcOptions.isNotEmpty()) {
                Text("Gợi ý NLPC:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    nlpcOptions.forEach { remark ->
                        Surface(
                            onClick = { input = remark },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFE3F2FD),
                            border = BorderStroke(1.dp, Color(0xFF90CAF9))
                        ) {
                            Text(remark, fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = Color(0xFF1565C0))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (libraryOptions.isNotEmpty()) {
                Text("Thư viện ($category):", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    libraryOptions.forEach { comment ->
                        Surface(
                            onClick = { input = comment },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFFFF3E0),
                            border = BorderStroke(1.dp, Color(0xFFFFCC80))
                        ) {
                            Text(comment, fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = Color(0xFFE65100))
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// TextKeyboard
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TextKeyboard(
    current: String,
    studentNames: List<String>,
    onJump: (String) -> Unit,
    onValue: (String) -> Unit
) {
    var input by remember { mutableStateOf(current) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // Jump row
        JumpRow(
            studentNames = studentNames,
            onJump = onJump,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        BasicTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF388E3C), RoundedCornerShape(8.dp))
                .padding(12.dp),
            textStyle = TextStyle(fontSize = 14.sp),
            singleLine = false,
            maxLines = 5,
            decorationBox = { innerTextField ->
                if (input.isEmpty()) {
                    Text("Nhập nội dung...", color = Color.LightGray, fontSize = 14.sp)
                }
                innerTextField()
            }
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onValue("") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBDBDBD))
            ) {
                Text("Xoá", fontWeight = FontWeight.Bold, color = Color.White)
            }
            Button(
                onClick = { onValue(input) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
            ) {
                Text("Xong", fontWeight = FontWeight.Bold)
            }
        }
    }
}