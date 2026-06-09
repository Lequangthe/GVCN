package com.quangthe.gvcn.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quangthe.gvcn.data.ColumnHeader
import com.quangthe.gvcn.data.ExcelUtils
import com.quangthe.gvcn.data.StudentRow
import com.quangthe.gvcn.ui.viewmodel.ExcelUiState
import com.quangthe.gvcn.ui.viewmodel.ExcelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    viewModel: ExcelViewModel,
    onBack: () -> Unit
) {
    val tableRows by viewModel.tableRows.collectAsState()
    val sheetNames by viewModel.sheetNames.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val inputUri by viewModel.inputUri.collectAsState()
    val selectedFileName by viewModel.selectedFileName.collectAsState()
    val sheetHeaders by viewModel.sheetHeaders.collectAsState()
    val sheetMapping by viewModel.sheetMapping.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val horizontalScrollState = rememberScrollState()

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = object : ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") {
            override fun createIntent(context: Context, input: String): Intent {
                return super.createIntent(context, input).apply {
                    if (input.endsWith(".xls", ignoreCase = true)) {
                        type = "application/vnd.ms-excel"
                    }
                }
            }
        }
    ) { uri: Uri? ->
        val sourceUri = inputUri
        if (uri != null && sourceUri != null) {
            viewModel.exportWithCurrentRemarks(sourceUri, uri)
        }
    }

    var selectedTabIndex by remember { mutableStateOf(0) }
    val currentSheetName = sheetNames.getOrNull(selectedTabIndex)
    val filteredRows = if (currentSheetName != null) {
        tableRows.filter { it.sheetName == currentSheetName }
    } else {
        tableRows
    }

    val headers = currentSheetName?.let { sheetHeaders[it] }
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

    val columnWidths = remember(columns, filteredRows) {
        columns.associate { col ->
            val maxDataLen = filteredRows.maxOfOrNull {
                it.rawCells.getOrElse(col.index) { "" }.length
            } ?: 0
            val width = (maxDataLen * 7).dp.coerceIn(50.dp, 180.dp)
            col.index to width
        }
    }

    val config = currentSheetName?.let { sheetMapping[it] }

    var randomizeOnlyCurrentSheet by remember { mutableStateOf(true) }
    var showBackDialog by remember { mutableStateOf(false) }
    var freezeName by remember { mutableStateOf(false) }
    var freezeColCount by remember { mutableStateOf(2) }
    var freezeHeader by remember { mutableStateOf(true) }
    var showSetupDialog by remember { mutableStateOf(false) }

    val nameColumn = config?.nameColumnIndex?.takeIf { it >= 0 }
        ?.let { configIdx -> columns.find { it.index == configIdx } }
        ?: columns.firstOrNull { col ->
            val raw = col.text.trim().lowercase()
            raw.contains("họ và tên") || raw.contains("họ tên")
        }
    val nameIndex = nameColumn?.index ?: -1
    val namePos = columns.indexOfFirst { it.index == nameIndex }
    val frozenIndices = if (freezeName && namePos >= 0)
        (namePos until minOf(namePos + freezeColCount, columns.size)).map { columns[it].index }
    else emptyList()
    val frozenColumns = columns.filter { it.index in frozenIndices }
    val scrollColumns = if (freezeName) columns.filter { it.index !in frozenIndices } else columns

    Log.d("FREEZE_DEBUG", "=== Sheet: $currentSheetName ===")
    Log.d("FREEZE_DEBUG", "nameIndex = $nameIndex | namePos = $namePos")
    Log.d("FREEZE_DEBUG", "config?.nameColumnIndex = ${config?.nameColumnIndex}")
    Log.d("FREEZE_DEBUG", "freezeColCount = $freezeColCount")
    Log.d("FREEZE_DEBUG", "frozenIndices = $frozenIndices")
    Log.d("FREEZE_DEBUG", "--- Toàn bộ columns ---")
    columns.forEachIndexed { pos, col ->
        Log.d("FREEZE_DEBUG", "  pos=$pos | col.index=${col.index} | col.letter=${col.letter} | col.text='${col.text}'")
    }
    Log.d("FREEZE_DEBUG", "frozenColumns = ${frozenColumns.map { "${it.letter}(${it.index})" }}")
    Log.d("FREEZE_DEBUG", "scrollColumns = ${scrollColumns.map { "${it.letter}(${it.index})" }}")

    BackHandler {
        showBackDialog = true
    }

    if (showBackDialog) {
        AlertDialog(
            onDismissRequest = { showBackDialog = false },
            title = { Text("Xác nhận") },
            text = { Text("Bạn có chắc muốn quay lại? Dữ liệu chưa được lưu sẽ mất.") },
            confirmButton = {
                Button(
                    onClick = { showBackDialog = false; onBack() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
                ) { Text("Quay lại") }
            },
            dismissButton = {
                TextButton(onClick = { showBackDialog = false }) { Text("Ở lại") }
            }
        )
    }

    if (showSetupDialog) {
        AlertDialog(
            onDismissRequest = { showSetupDialog = false },
            title = { Text("Cài đặt bảng", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { freezeName = !freezeName }.padding(vertical = 8.dp)) {
                        Checkbox(checked = freezeName, onCheckedChange = { freezeName = it })
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Đóng băng tên", fontWeight = FontWeight.SemiBold)
                            Text("Cột tên học sinh luôn hiển thị khi cuộn ngang", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { freezeHeader = !freezeHeader }.padding(vertical = 8.dp)) {
                        Checkbox(checked = freezeHeader, onCheckedChange = { freezeHeader = it })
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Đóng băng tiêu đề", fontWeight = FontWeight.SemiBold)
                            Text("Dòng tiêu đề luôn hiển thị khi cuộn dọc", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    }
                    HorizontalDivider()
                    if (freezeName) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text("Số cột đóng băng: ", fontWeight = FontWeight.SemiBold)
                            IconButton(onClick = { if (freezeColCount > 1) freezeColCount-- }) { Text("-", fontWeight = FontWeight.Bold) }
                            Text("$freezeColCount", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                            IconButton(onClick = { if (freezeColCount < 4) freezeColCount++ }) { Text("+", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showSetupDialog = false }) { Text("Xong") } }
        )
    }

    LaunchedEffect(uiState) {
        if (uiState is ExcelUiState.Success) {
            snackbarHostState.showSnackbar((uiState as ExcelUiState.Success).message)
        } else if (uiState is ExcelUiState.Error) {
            snackbarHostState.showSnackbar((uiState as ExcelUiState.Error).message)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("XEM-SỬA", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSetupDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Cài đặt")
                    }
                    IconButton(onClick = {
                        val extension = if (selectedFileName?.lowercase()?.endsWith(".xls") == true) ".xls" else ".xlsx"
                        val baseName = selectedFileName?.substringBeforeLast(".") ?: "KetQua"
                        saveAsLauncher.launch("${baseName}_DaNX$extension")
                    }) {
                        Icon(Icons.Default.Save, contentDescription = "Export")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF388E3C),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(16.dp)
                    .navigationBarsPadding()
            ) {
                val hasGradeCount = filteredRows.count { it.grade.isNotEmpty() }
                val hasNoGradeCount = filteredRows.size - hasGradeCount

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$hasGradeCount / ${filteredRows.size} HS có điểm",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        color = if (hasNoGradeCount > 0) MaterialTheme.colorScheme.error else Color.DarkGray,
                        fontWeight = FontWeight.Bold
                    )

                    Text("Chế độ: ", style = MaterialTheme.typography.labelMedium)
                    FilterChip(
                        selected = randomizeOnlyCurrentSheet,
                        onClick = { randomizeOnlyCurrentSheet = true },
                        label = { Text("Sheet này", fontSize = 10.sp) }
                    )
                    Spacer(Modifier.width(4.dp))
                    FilterChip(
                        selected = !randomizeOnlyCurrentSheet,
                        onClick = { randomizeOnlyCurrentSheet = false },
                        label = { Text("Tất cả", fontSize = 10.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (randomizeOnlyCurrentSheet) {
                                viewModel.randomizeAll(currentSheetName)
                            } else {
                                viewModel.randomizeAll(null)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (randomizeOnlyCurrentSheet) "RANDOM SHEET NÀY" else "RANDOM TẤT CẢ", fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            val extension = if (selectedFileName?.lowercase()?.endsWith(".xls") == true) ".xls" else ".xlsx"
                            val baseName = selectedFileName?.substringBeforeLast(".") ?: "KetQua"
                            saveAsLauncher.launch("${baseName}_DaNX$extension")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("XUẤT FILE", fontSize = 11.sp)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            if (sheetNames.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    edgePadding = 16.dp,
                    containerColor = Color(0xFFE8F5E9),
                    contentColor = Color(0xFF388E3C),
                    divider = {}
                ) {
                    sheetNames.forEachIndexed { index, name ->
                        val count = tableRows.count { it.sheetName == name }
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = {
                                Text(
                                    text = "$name ($count)",
                                    fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            }
                        )
                    }
                }
            }

            // --- Table header ---
            TableHeader(
                columns = columns,
                frozenColumns = frozenColumns,
                scrollColumns = scrollColumns,
                freezeName = freezeName,
                columnWidths = columnWidths,
                horizontalScrollState = horizontalScrollState
            )

            // --- Table body ---
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(
                    items = filteredRows,
                    key = { index, row -> "${row.sheetName}_${row.rowIndex}_$index" }
                ) { index, row ->
                    val bgColor = if (index % 2 == 0) Color.White else Color(0xFFF5F5F5)
                    val hasBottomBorder = index < filteredRows.lastIndex

                    if (freezeName) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bgColor)
                                .then(if (hasBottomBorder) Modifier.border(0.5.dp, Color(0xFFE0E0E0)) else Modifier),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            frozenColumns.forEach { col ->
                                val cellValue = row.rawCells.getOrElse(col.index) { "" }
                                val cellWidth = columnWidths[col.index] ?: 100.dp
                                EditableCell(
                                    value = cellValue,
                                    onValueChange = {
                                        viewModel.updateRowCellValue(row.rowIndex, row.sheetName, col.index, it)
                                    },
                                    modifier = Modifier.width(cellWidth),
                                    fontWeight = FontWeight.Bold,
                                    textColor = Color(0xFF3D2B6E)
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(horizontalScrollState),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                scrollColumns.forEach { col ->
                                    val cellValue = row.rawCells.getOrElse(col.index) { "" }
                                    val cellWidth = columnWidths[col.index] ?: 100.dp
                                    EditableCell(
                                        value = cellValue,
                                        onValueChange = { viewModel.updateRowCellValue(row.rowIndex, row.sheetName, col.index, it) },
                                        modifier = Modifier.width(cellWidth),
                                        fontWeight = FontWeight.Normal,
                                        textColor = Color(0xFF555555)
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bgColor)
                                .horizontalScroll(horizontalScrollState)
                                .then(if (hasBottomBorder) Modifier.border(0.5.dp, Color(0xFFE0E0E0)) else Modifier),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            columns.forEach { col ->
                                val cellValue = row.rawCells.getOrElse(col.index) { "" }
                                val cellWidth = columnWidths[col.index] ?: 100.dp
                                EditableCell(
                                    value = cellValue,
                                    onValueChange = { viewModel.updateRowCellValue(row.rowIndex, row.sheetName, col.index, it) },
                                    modifier = Modifier.width(cellWidth),
                                    fontWeight = FontWeight.Normal,
                                    textColor = Color(0xFF555555)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeader(
    columns: List<ColumnHeader>,
    frozenColumns: List<ColumnHeader>,
    scrollColumns: List<ColumnHeader>,
    freezeName: Boolean,
    columnWidths: Map<Int, Dp>,
    horizontalScrollState: androidx.compose.foundation.ScrollState
) {
    if (freezeName && frozenColumns.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF388E3C)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            frozenColumns.forEach { col ->
                HeaderCell("${col.letter}: ${col.text}", columnWidths[col.index] ?: 80.dp)
            }
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(horizontalScrollState),
                verticalAlignment = Alignment.CenterVertically
            ) {
                scrollColumns.forEach { col ->
                    HeaderCell("${col.letter}: ${col.text}", columnWidths[col.index] ?: 80.dp)
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF388E3C))
                .horizontalScroll(horizontalScrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            columns.forEach { col ->
                HeaderCell("${col.letter}: ${col.text}", columnWidths[col.index] ?: 80.dp)
            }
        }
    }
}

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

@Composable
private fun EditableCell(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    fontWeight: FontWeight,
    textColor: Color
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .padding(horizontal = 4.dp, vertical = 6.dp),
        textStyle = TextStyle(
            fontSize = 11.sp,
            fontWeight = fontWeight,
            color = textColor
        ),
        singleLine = true,
        decorationBox = { innerTextField: @Composable () -> Unit ->
            Box(Modifier.fillMaxSize()) {
                innerTextField()
            }
        }
    )
}
