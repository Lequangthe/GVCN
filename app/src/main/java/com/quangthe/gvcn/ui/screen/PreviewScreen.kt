package com.quangthe.gvcn.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quangthe.gvcn.data.ActiveCellState
import com.quangthe.gvcn.data.CellInputType
import com.quangthe.gvcn.data.ColumnHeader
import com.quangthe.gvcn.data.ExcelUtils
import com.quangthe.gvcn.data.NlpcGradeSessionJson
import com.quangthe.gvcn.data.StudentRow
import com.quangthe.gvcn.data.detectInputType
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

    var showBackDialog by remember { mutableStateOf(false) }
    var freezeName by remember { mutableStateOf(false) }
    var freezeColCount by remember { mutableStateOf(2) }
    var showSetupDialog by remember { mutableStateOf(false) }
    var activeCell by remember { mutableStateOf<ActiveCellState?>(null) }
    var selectedKeyboardType by remember { mutableStateOf<CellInputType?>(null) }
    val lazyListState = rememberLazyListState()
    val clipboardManager = LocalClipboardManager.current
    val density = LocalDensity.current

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

    val studentNames = remember(filteredRows) { filteredRows.map { it.studentName } }

    val hasNlpcGradeCols = remember(columns, config) {
        columns.any { col -> detectInputType(col, config) == CellInputType.NLPC }
    }
    val hasRemarkNlpcCols = remember(columns, config) {
        columns.any { col -> detectInputType(col, config) == CellInputType.REMARK_NLPC }
    }
    val nlpcGradeSessionAvailable by viewModel.nlpcGradeSessionAvailable.collectAsState()
    var showNlpcLoadDialog by remember { mutableStateOf(false) }
    var showNlpcSessionDialog by remember { mutableStateOf(false) }
    var showNlpcSaveDialog by remember { mutableStateOf(false) }
    var nlpcSaveSessionName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.refreshNlpcGradeSessionState()
    }

    LaunchedEffect(hasRemarkNlpcCols, nlpcGradeSessionAvailable) {
        if (hasRemarkNlpcCols && nlpcGradeSessionAvailable) {
            snackbarHostState.showSnackbar("Phát hiện session xếp loại NLPC. Nhấn 'NẠP THEO XẾP LOẠI' để random nhận xét.")
        }
    }

    LaunchedEffect(activeCell) {
        activeCell?.let { cell ->
            val index = filteredRows.indexOfFirst { it.rowIndex == cell.rowIndex && it.sheetName == cell.sheetName }
            if (index >= 0) {
                // Cuộn học sinh được chọn đến vị trí cách mép trên một khoảng (khoảng 200dp) 
                // để không bị che bởi bàn phím/bottom sheet và dễ quan sát context
                val offsetPx = with(density) { (-200).dp.roundToPx() }
                lazyListState.animateScrollToItem(index, scrollOffset = offsetPx)
            }
        }
    }

    fun onCellTap(row: StudentRow, col: ColumnHeader) {
        val inputType = detectInputType(col, config)
        activeCell = ActiveCellState(
            rowIndex = row.rowIndex,
            sheetName = row.sheetName,
            colIndex = col.index,
            currentValue = row.rawCells.getOrElse(col.index) { "" },
            inputType = inputType,
            studentName = row.studentName
        )
        selectedKeyboardType = inputType
    }

    fun moveToNextCell(current: ActiveCellState): Boolean {
        val currentIndex = filteredRows.indexOfFirst { it.rowIndex == current.rowIndex && it.sheetName == current.sheetName }
        if (currentIndex < 0 || currentIndex + 1 >= filteredRows.size) return false
        val next = filteredRows[currentIndex + 1]
        val col = columns.find { it.index == current.colIndex } ?: return false
        activeCell = ActiveCellState(
            rowIndex = next.rowIndex,
            sheetName = next.sheetName,
            colIndex = col.index,
            currentValue = next.rawCells.getOrElse(col.index) { "" },
            inputType = current.inputType,
            studentName = next.studentName
        )
        return true
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    if (selectedKeyboardType != null && activeCell != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedKeyboardType = null },
            sheetState = sheetState,
            containerColor = Color.White,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            val cell = activeCell!!
            val row = filteredRows.find { it.rowIndex == cell.rowIndex && it.sheetName == cell.sheetName }
            
            when (selectedKeyboardType) {
                CellInputType.SCORE -> ScoreKeyboard(
                    current = cell.currentValue,
                    info = "${cell.studentName} - ${columns.find { it.index == cell.colIndex }?.text ?: ""}",
                    studentNames = studentNames,
                    onJump = { name ->
                        filteredRows.indexOfFirst { it.studentName == name }.takeIf { it >= 0 }?.let { idx ->
                            val target = filteredRows[idx]
                            activeCell?.let { current ->
                                activeCell = current.copy(
                                    rowIndex = target.rowIndex,
                                    studentName = target.studentName,
                                    currentValue = target.rawCells.getOrElse(current.colIndex) { "" }
                                )
                            }
                        }
                    },
                    onValue = {
                        viewModel.updateRowCellValue(cell.rowIndex, cell.sheetName, cell.colIndex, it)
                        if (!moveToNextCell(cell)) activeCell = cell.copy(currentValue = it)
                    }
                )
                CellInputType.GRADE -> GradeKeyboard(
                    studentNames = studentNames,
                    onJump = { name ->
                        filteredRows.indexOfFirst { it.studentName == name }.takeIf { it >= 0 }?.let { idx ->
                            val target = filteredRows[idx]
                            activeCell?.let { current ->
                                activeCell = current.copy(
                                    rowIndex = target.rowIndex,
                                    studentName = target.studentName,
                                    currentValue = target.rawCells.getOrElse(current.colIndex) { "" }
                                )
                            }
                        }
                    },
                    onValue = {
                        viewModel.updateRowCellValue(cell.rowIndex, cell.sheetName, cell.colIndex, it)
                        if (!moveToNextCell(cell)) activeCell = cell.copy(currentValue = it)
                    },
                    onFillColumn = { viewModel.fillColumn(cell.sheetName, cell.colIndex, CellInputType.GRADE, "H") },
                    onClearColumn = { viewModel.clearColumn(cell.sheetName, cell.colIndex) },
                    onRandomizeColumn = { viewModel.randomizeColumn(cell.sheetName, cell.colIndex) }
                )
                CellInputType.NLPC -> NLPCKeyboard(
                    studentNames = studentNames,
                    onJump = { name ->
                        filteredRows.indexOfFirst { it.studentName == name }.takeIf { it >= 0 }?.let { idx ->
                            val target = filteredRows[idx]
                            activeCell?.let { current ->
                                activeCell = current.copy(
                                    rowIndex = target.rowIndex,
                                    studentName = target.studentName,
                                    currentValue = target.rawCells.getOrElse(current.colIndex) { "" }
                                )
                            }
                        }
                    },
                    onValue = {
                        viewModel.updateRowCellValue(cell.rowIndex, cell.sheetName, cell.colIndex, it)
                        if (!moveToNextCell(cell)) activeCell = cell.copy(currentValue = it)
                    },
                    onFillColumn = { viewModel.fillColumn(cell.sheetName, cell.colIndex, CellInputType.NLPC, "Đ") },
                    onClearColumn = { viewModel.clearColumn(cell.sheetName, cell.colIndex) },
                    onRandomizeColumn = { viewModel.randomizeColumn(cell.sheetName, cell.colIndex) }
                )
                CellInputType.REMARK, CellInputType.REMARK_NLPC -> {
                    val activeRemarks by viewModel.activeRemarks.collectAsState()
                    val commentLibraries by viewModel.commentLibraries.collectAsState()
                    
                    RemarkKeyboard(
                        current = cell.currentValue,
                        grade = row?.grade ?: "",
                        config = config,
                        activeRemarks = activeRemarks,
                        category = config?.subject ?: "Chung",
                        commentLibraries = commentLibraries,
                        studentNames = studentNames,
                        onJump = { name ->
                            filteredRows.indexOfFirst { it.studentName == name }.takeIf { it >= 0 }?.let { idx ->
                                val target = filteredRows[idx]
                                activeCell?.let { current ->
                                    activeCell = current.copy(
                                        rowIndex = target.rowIndex,
                                        studentName = target.studentName,
                                        currentValue = target.rawCells.getOrElse(current.colIndex) { "" }
                                    )
                                }
                            }
                        },
                        onValue = {
                            viewModel.updateRowCellValue(cell.rowIndex, cell.sheetName, cell.colIndex, it)
                            activeCell = cell.copy(currentValue = it)
                        },
                        onFillColumn = { viewModel.fillColumn(cell.sheetName, cell.colIndex, selectedKeyboardType!!, cell.currentValue) },
                        onClearColumn = { viewModel.clearColumn(cell.sheetName, cell.colIndex) },
                        onRandomizeColumn = { viewModel.randomizeColumn(cell.sheetName, cell.colIndex) },
                        onRandomizeAll = { viewModel.randomizeColumn(cell.sheetName, cell.colIndex) },
                        nlpcOnly = selectedKeyboardType == CellInputType.REMARK_NLPC
                    )
                }
                CellInputType.TEXT -> TextKeyboard(
                    current = cell.currentValue,
                    studentNames = studentNames,
                    onJump = { name ->
                        filteredRows.indexOfFirst { it.studentName == name }.takeIf { it >= 0 }?.let { idx ->
                            val target = filteredRows[idx]
                            activeCell?.let { current ->
                                activeCell = current.copy(
                                    rowIndex = target.rowIndex,
                                    studentName = target.studentName,
                                    currentValue = target.rawCells.getOrElse(current.colIndex) { "" }
                                )
                            }
                        }
                    },
                    onValue = {
                        viewModel.updateRowCellValue(cell.rowIndex, cell.sheetName, cell.colIndex, it)
                        activeCell = cell.copy(currentValue = it)
                    }
                )
                else -> {}
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    columns.forEachIndexed { pos, col ->
    }

    BackHandler {
        showBackDialog = true
    }

    if (showBackDialog) {
        AlertDialog(
            onDismissRequest = { showBackDialog = false },
            title = { Text("Xác nhận") },
            text = { Text("Bạn có chắc muốn quay lại? Dữ liệu chưa lưu phiên sẽ mất.") },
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

// === Lưu session xếp loại NLPC (đặt tên) ===
if (showNlpcSaveDialog) {
    AlertDialog(
        onDismissRequest = { showNlpcSaveDialog = false },
        title = { Text("Lưu xếp loại NLPC", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Đặt tên cho session xếp loại:", fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
                OutlinedTextField(
                    value = nlpcSaveSessionName,
                    onValueChange = { nlpcSaveSessionName = it },
                    label = { Text("Tên session") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                showNlpcSaveDialog = false
                viewModel.saveNlpcGradeSession(nlpcSaveSessionName.trim().ifBlank { null })
            }) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = { showNlpcSaveDialog = false }) { Text("Huỷ") }
        }
    )
}

// === Nạp nhận xét NLPC từ session ===
if (showNlpcLoadDialog) {
    val availableClasses by viewModel.availableClasses.collectAsState()
    val allSemesters = remember(availableClasses) { availableClasses.associateWith { viewModel.getSemestersForClass(it) } }
    var dialogClass by remember { mutableStateOf(viewModel.activeClass.value.ifBlank { availableClasses.firstOrNull() ?: "" }) }
    var dialogSemester by remember { mutableStateOf(viewModel.activeSemester.value.ifBlank { "HK1" }) }
    var classExpanded by remember { mutableStateOf(false) }
    var semExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { showNlpcLoadDialog = false },
        title = { Text("Nạp nhận xét từ xếp loại", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Chọn lớp và học kỳ để lấy nhận xét NLPC:", fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
                Text("(App sẽ tự động tìm lớp có môn NLPC)", fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 4.dp))
                Text("Lớp:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Box {
                    OutlinedTextField(
                        value = dialogClass,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth().clickable { classExpanded = true },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
                        singleLine = true
                    )
                    DropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
                        availableClasses.forEach { clazz ->
                            DropdownMenuItem(
                                text = { Text(clazz) },
                                onClick = {
                                    dialogClass = clazz
                                    dialogSemester = allSemesters[clazz]?.firstOrNull() ?: "HK1"
                                    classExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Học kỳ:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Box {
                    OutlinedTextField(
                        value = dialogSemester,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth().clickable { semExpanded = true },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
                        singleLine = true
                    )
                    val sems = allSemesters[dialogClass].orEmpty()
                    DropdownMenu(expanded = semExpanded, onDismissRequest = { semExpanded = false }) {
                        sems.forEach { sem ->
                            DropdownMenuItem(
                                text = { Text(sem) },
                                onClick = { dialogSemester = sem; semExpanded = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Session sẽ dùng ngân hàng nhận xét của $dialogClass - $dialogSemester", fontSize = 11.sp, color = Color.Gray)
            }
        },
        confirmButton = {
            Button(onClick = {
                showNlpcLoadDialog = false
                viewModel.autoRandomNlpcFromSession(dialogClass, dialogSemester)
            }) { Text("Nạp") }
        },
        dismissButton = {
            TextButton(onClick = { showNlpcLoadDialog = false }) { Text("Huỷ") }
        }
    )
}

// === Xem nội dung session ===
if (showNlpcSessionDialog) {
    var sessionData by remember { mutableStateOf<NlpcGradeSessionJson?>(null) }
    var sessionError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            sessionData = viewModel.loadNlpcGradeSession()
            if (sessionData == null) sessionError = true
        } catch (e: Exception) {
            sessionError = true
        }
    }

    AlertDialog(
        onDismissRequest = { showNlpcSessionDialog = false },
        title = { Text("Session xếp loại NLPC", fontWeight = FontWeight.Bold) },
        text = {
            when {
                sessionError -> Text("Không thể đọc session hoặc chưa có session nào.", fontSize = 13.sp)
                sessionData == null -> Text("Đang tải...", fontSize = 13.sp)
                else -> {
                    val data = sessionData!!
                    Column {
                        Text("Session: ${data.sessionName}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("File nguồn: ${data.sourceFileName}", fontSize = 11.sp, color = Color.Gray)
                        Text("Số học sinh: ${data.students.size}", fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Chi tiết xếp loại từng học sinh:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        if (data.students.isNotEmpty()) {
                            Column(modifier = Modifier.heightIn(max = 350.dp).verticalScroll(rememberScrollState())) {
                                data.students.forEachIndexed { i, student ->
                                    val subjList = student.grades.entries.toList()
                                    val tCount = subjList.count { it.value == "T" }
                                    val dCount = subjList.count { it.value == "Đ" }
                                    val cCount = subjList.count { it.value == "C" }
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                                    ) {
                                        Column(modifier = Modifier.padding(6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("${i + 1}. ${student.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                                Text("T:$tCount", fontSize = 10.sp, color = Color(0xFF2E7D32))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Đ:$dCount", fontSize = 10.sp, color = Color(0xFF1565C0))
                                                Spacer(Modifier.width(6.dp))
                                                Text("C:$cCount", fontSize = 10.sp, color = Color(0xFFC62828))
                                                Spacer(Modifier.width(8.dp))
                                                Text("XL:${student.minGrade}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = when(student.minGrade) {
                                                    "T" -> Color(0xFF2E7D32); "Đ" -> Color(0xFF1565C0); else -> Color(0xFFC62828)
                                                })
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(subjList.joinToString(" | ") { "${it.key}:${it.value}" }, fontSize = 9.sp, color = Color.DarkGray)
                                        }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
        },
        confirmButton = {
            TextButton(onClick = { showNlpcSessionDialog = false }) { Text("Đóng") }
        }
    )
}

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(currentSheetName ?: "Xem trước", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        if (selectedFileName != null) {
                            Text(selectedFileName!!, fontSize = 11.sp, fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { showBackDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = { showSetupDialog = true }) {
                        Icon(Icons.Default.Settings, null)
                    }
                    IconButton(onClick = { 
                        val name = selectedFileName?.substringBeforeLast(".") ?: "KetQua"
                        saveAsLauncher.launch("${name}_NX.xlsx")
                    }) {
                        Icon(Icons.Default.Save, null)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFF388E3C),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            // Tab sheet
            if (sheetNames.size > 1) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    edgePadding = 8.dp,
                    containerColor = Color(0xFFF5F5F5),
                    contentColor = Color(0xFF388E3C),
                    divider = {}
                ) {
                    sheetNames.forEachIndexed { index, name ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = { Text(name, fontSize = 12.sp) }
                        )
                    }
                }
            }

            // Controls
            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasNlpcGradeCols) {
                            Button(
                                onClick = {
                                    nlpcSaveSessionName = viewModel.selectedFileName.value?.substringBeforeLast(".") ?: "NLPC"
                                    showNlpcSaveDialog = true
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE91E63)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("LƯU XẾP LOẠI", fontSize = 10.sp)
                            }
                        }
                    }

                    if (hasRemarkNlpcCols && nlpcGradeSessionAvailable) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showNlpcSessionDialog = true },
                                modifier = Modifier.weight(0.3f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF1565C0)),
                                border = BorderStroke(1.dp, Color(0xFF1565C0)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Info, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("XEM", fontSize = 9.sp)
                            }
                            OutlinedButton(
                                onClick = { viewModel.deleteNlpcGradeSession() },
                                modifier = Modifier.weight(0.3f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                                border = BorderStroke(1.dp, Color(0xFFC62828)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("XOÁ", fontSize = 9.sp)
                            }
                            Button(
                                onClick = { showNlpcLoadDialog = true },
                                modifier = Modifier.weight(0.4f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B1FA2)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("NẠP", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Table
            Box(modifier = Modifier.weight(1f)) {
                Column {
                    TableHeader(
                        columns = columns,
                        frozenColumns = frozenColumns,
                        scrollColumns = scrollColumns,
                        freezeName = freezeName,
                        columnWidths = columnWidths,
                        horizontalScrollState = horizontalScrollState
                    )
                    
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 350.dp)
                    ) {
                        itemsIndexed(filteredRows) { _, row ->
                            StudentRowView(
                                row = row,
                                columns = columns,
                                frozenColumns = frozenColumns,
                                scrollColumns = scrollColumns,
                                freezeName = freezeName,
                                columnWidths = columnWidths,
                                horizontalScrollState = horizontalScrollState,
                                activeCell = activeCell,
                                onCellTap = ::onCellTap
                            )
                        }
                    }
                }
            }
        }
    }
} // close PreviewScreen


@Composable
private fun StudentRowView(
    row: StudentRow,
    columns: List<ColumnHeader>,
    frozenColumns: List<ColumnHeader>,
    scrollColumns: List<ColumnHeader>,
    freezeName: Boolean,
    columnWidths: Map<Int, Dp>,
    horizontalScrollState: androidx.compose.foundation.ScrollState,
    activeCell: ActiveCellState?,
    onCellTap: (StudentRow, ColumnHeader) -> Unit
) {
    if (freezeName && frozenColumns.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 0.5.dp, color = Color.LightGray.copy(alpha = 0.5f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            frozenColumns.forEach { col ->
                val value = row.rawCells.getOrElse(col.index) { "" }
                EditableCell(
                    value = value,
                    onTap = { onCellTap(row, col) },
                    modifier = Modifier.width(columnWidths[col.index] ?: 80.dp),
                    fontWeight = FontWeight.Normal,
                    textColor = Color.Black,
                    isActive = activeCell?.rowIndex == row.rowIndex && activeCell?.colIndex == col.index
                )
            }
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(horizontalScrollState),
                verticalAlignment = Alignment.CenterVertically
            ) {
                scrollColumns.forEach { col ->
                    val value = row.rawCells.getOrElse(col.index) { "" }
                    EditableCell(
                        value = value,
                        onTap = { onCellTap(row, col) },
                        modifier = Modifier.width(columnWidths[col.index] ?: 80.dp),
                        fontWeight = FontWeight.Normal,
                        textColor = Color.Black,
                        isActive = activeCell?.rowIndex == row.rowIndex && activeCell?.colIndex == col.index
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 0.5.dp, color = Color.LightGray.copy(alpha = 0.5f))
                .horizontalScroll(horizontalScrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            columns.forEach { col ->
                val value = row.rawCells.getOrElse(col.index) { "" }
                EditableCell(
                    value = value,
                    onTap = { onCellTap(row, col) },
                    modifier = Modifier.width(columnWidths[col.index] ?: 80.dp),
                    fontWeight = FontWeight.Normal,
                    textColor = Color.Black,
                    isActive = activeCell?.rowIndex == row.rowIndex && activeCell?.colIndex == col.index
                )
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
                HeaderCell("${col.text}", columnWidths[col.index] ?: 80.dp)
            }
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(horizontalScrollState),
                verticalAlignment = Alignment.CenterVertically
            ) {
                scrollColumns.forEach { col ->
                    HeaderCell("${col.text}", columnWidths[col.index] ?: 80.dp)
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
                HeaderCell("${col.text}", columnWidths[col.index] ?: 80.dp)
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
    onTap: () -> Unit,
    modifier: Modifier,
    fontWeight: FontWeight,
    textColor: Color,
    isActive: Boolean = false
) {
    Box(
        modifier = modifier
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .clickable { onTap() }
            .then(
                if (isActive) Modifier.border(1.5.dp, Color(0xFF388E3C), RoundedCornerShape(4.dp))
                else Modifier
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = value.ifEmpty { "—" },
            fontSize = 11.sp,
            fontWeight = fontWeight,
            color = if (value.isEmpty()) Color.LightGray else textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
