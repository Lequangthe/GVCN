package com.quangthe.gvcn.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

/**
 * Hàng chữ cái nhảy nhanh.
 *
 * - Nhấn 1 lần  → gọi [onJump] với tên học sinh đầu tiên có chữ đó
 *   (caller chịu trách nhiệm scroll đến đúng hàng + giữ cột hiện tại).
 * - Nhấn giữ   → hiện dialog danh sách tên bắt đầu bằng chữ đó để chọn cụ thể.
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

    // Trạng thái dialog long-press
    var dialogInitial by remember { mutableStateOf<Char?>(null) }

    // Dialog chọn tên cụ thể
    dialogInitial?.let { initial ->
        val names = grouped[initial].orEmpty()
        AlertDialog(
            onDismissRequest = { dialogInitial = null },
            title = {
                Text(
                    text = "Chữ \"$initial\"",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                LazyColumn {
                    itemsIndexed(names) { _, name ->
                        Text(
                            text = name,
                            fontSize = 15.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onJump(name)
                                    dialogInitial = null
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            color = Color(0xFF212121)
                        )
                        if (names.indexOf(name) < names.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = Color(0xFFEEEEEE))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { dialogInitial = null }) {
                    Text("Đóng")
                }
            },
            shape = RoundedCornerShape(12.dp)
        )
    }

    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        grouped.forEach { (initial, names) ->
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .combinedClickable(
                        onClick = {
                            // Nhấn nhanh → nhảy đến tên đầu tiên của nhóm
                            names.firstOrNull()?.let { onJump(it) }
                        },
                        onLongClick = {
                            // Giữ → mở dialog chọn tên
                            dialogInitial = initial
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = Color(0xFF388E3C),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF388E3C)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// BulkOpsRow
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun BulkOpsRow(
    onFillColumn: () -> Unit,
    onPasteColumn: () -> Unit,
    onCopyColumn: () -> Unit,
    onClearColumn: () -> Unit,
    onRandomizeColumn: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = onFillColumn,
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Điền cột", fontSize = 11.sp, color = Color.White) }
            Button(
                onClick = onPasteColumn,
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Dán cột", fontSize = 11.sp, color = Color.White) }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = onCopyColumn,
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Sao chép cột", fontSize = 11.sp, color = Color.White) }
            Button(
                onClick = onClearColumn,
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100)),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Xoá cột", fontSize = 11.sp, color = Color.White) }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = onRandomizeColumn,
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                shape = RoundedCornerShape(8.dp)
            ) { Text("Random cột", fontSize = 11.sp, color = Color.White) }
            Spacer(Modifier.weight(1f))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ScoreKeyboard
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ScoreKeyboard(
    current: String,
    studentNames: List<String>,
    onJump: (String) -> Unit,
    onValue: (String) -> Unit
) {
    var input by remember { mutableStateOf(current) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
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

        Text(
            text = if (input.isEmpty()) "Nhập điểm" else input,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = if (input.isEmpty()) Color.LightGray else Color(0xFF388E3C),
            modifier = Modifier.padding(bottom = 16.dp)
        )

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
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(num, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onValue("") },
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBDBDBD)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Xoá", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            OutlinedButton(
                onClick = { onValue((input.toDoubleOrNull()?.plus(0.5))?.toString() ?: "") },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(".5", fontSize = 18.sp, fontWeight = FontWeight.Bold)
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
            .padding(16.dp),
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

        // Xếp loại buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradeButton("T", "Tốt",    Color(0xFF2E7D32), Modifier.weight(1f), onValue)
            GradeButton("H", "Hoàn thành", Color(0xFF1565C0), Modifier.weight(1f), onValue)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradeButton("C", "Cần CG", Color(0xFFE65100), Modifier.weight(1f), onValue)
            Button(
                onClick = { onValue("") },
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBDBDBD)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Xoá", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(Modifier.height(12.dp))

        HorizontalDivider(thickness = 1.dp, color = Color(0xFFE0E0E0))

        Spacer(Modifier.height(8.dp))
        BulkOpsRow(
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
            .padding(16.dp),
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
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradeButton("C", "Cần CG", Color(0xFFE65100), Modifier.weight(1f), onValue)
            Button(
                onClick = { onValue("") },
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBDBDBD)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Xoá", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(thickness = 1.dp, color = Color(0xFFE0E0E0))
        Spacer(Modifier.height(8.dp))

        BulkOpsRow(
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
        modifier = modifier.height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text("$code — $label", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
        modifier = modifier.height(52.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (type == suggested) Color(0xFF388E3C) else Color(0xFF9E9E9E)
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(label, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// RemarkKeyboard (thống nhất) — lấy nhận xét từ cả 2 nguồn:
//   lớp>hk>môn  (activeRemarks[subject][grade])
//   +  lớp>hk>nlpc (activeRemarks["NLPC"][grade])
//   +  thư viện (commentLibraries[category])
// ─────────────────────────────────────────────────────────────────────────────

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
    nlpcOnly: Boolean = false
) {
    var input by remember { mutableStateOf(current) }

    val subject = config?.subject

    val subjectOptions = remember(grade, subject, activeRemarks) {
        if (nlpcOnly) emptyList()
        else subject?.let { s ->
            activeRemarks[s]?.get(grade)
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
        } ?: emptyList()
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
            .padding(16.dp)
    ) {
        JumpRow(
            studentNames = studentNames,
            onJump = onJump,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )

        Text(
            text = if (nlpcOnly) "NLPC — " else "$subject — ",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Color(0xFF388E3C)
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
                onClick = { onValue("") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBDBDBD))
            ) { Text("Xoá", fontWeight = FontWeight.Bold, color = Color.White) }
            if (allOptions.isNotEmpty()) {
                Button(
                    onClick = { input = allOptions.random() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
                ) { Text("Random", fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(4.dp))
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onValue(input) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
            ) { Text("Xong", fontWeight = FontWeight.Bold, color = Color.White) }
        }

        if (subjectOptions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Gợi ý từ $subject ($grade):", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.DarkGray)
            Spacer(Modifier.height(4.dp))
            LazyColumn(modifier = Modifier.height(100.dp)) {
                itemsIndexed(subjectOptions) { _, remark ->
                    Text("• $remark", fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth().clickable { input = remark }.padding(vertical = 4.dp),
                        color = Color(0xFF555555))
                }
            }
        }

        if (nlpcOptions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Gợi ý từ NLPC ($grade):", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.DarkGray)
            Spacer(Modifier.height(4.dp))
            LazyColumn(modifier = Modifier.height(100.dp)) {
                itemsIndexed(nlpcOptions) { _, remark ->
                    Text("• $remark", fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth().clickable { input = remark }.padding(vertical = 4.dp),
                        color = Color(0xFF555555))
                }
            }
        }

        if (libraryOptions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Gợi ý từ thư viện ($category):", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.DarkGray)
            Spacer(Modifier.height(4.dp))
            LazyColumn(modifier = Modifier.height(100.dp)) {
                itemsIndexed(libraryOptions) { _, comment ->
                    Text("• $comment", fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth().clickable { input = comment }.padding(vertical = 4.dp),
                        color = Color(0xFF555555))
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