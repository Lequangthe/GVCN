package com.quangthe.gvcn.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quangthe.gvcn.data.DetectionLog
import com.quangthe.gvcn.data.ExcelKeywords
import com.quangthe.gvcn.data.SheetConfig
import com.quangthe.gvcn.data.SheetHeaders
import com.quangthe.gvcn.ui.viewmodel.ExcelUiState
import com.quangthe.gvcn.ui.viewmodel.ExcelViewModel
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed

@Composable
fun GradeRemarkInput(
    grade: String,
    value: String,
    color: Color,
    subject: String,
    onValueChange: (String) -> Unit,
    onPasteAppend: (String) -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Danh mục nhận xét $subject - Mức $grade", color = color) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp)) {
                    Text("Nội dung nhận xét (Mỗi dòng một câu):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth().height(350.dp),
                        textStyle = MaterialTheme.typography.bodySmall,
                        placeholder = { Text("Nhập các câu nhận xét, mỗi câu nằm trên một dòng...") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showEditDialog = false }) { Text("Xong") }
            }
        )
    }

    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp), modifier = Modifier.size(24.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(grade, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Mức $grade", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.weight(1f))
            
            FilledTonalIconButton(onClick = { showEditDialog = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Sửa", modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(4.dp))
            
            IconButton(
                onClick = {
                    clipboardManager.getText()?.text?.let { text ->
                        if (text.isNotBlank()) {
                            onPasteAppend(text)
                            android.widget.Toast.makeText(context, "Đã dán nhận xét!", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Default.ContentPasteGo, contentDescription = "Dán", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        
        if (value.isNotEmpty()) {
            val lines = value.split("\n").filter { it.isNotBlank() }
            Text(
                text = "Đã có ${lines.size} câu nhận xét",
                style = MaterialTheme.typography.bodySmall,
                color = color.copy(alpha = 0.8f),
                modifier = Modifier.padding(start = 32.dp)
            )
        }
    }
}

@Composable
fun RemarkDialog(subject: String, viewModel: ExcelViewModel, onDismiss: () -> Unit) {
    val activeRemarks by viewModel.activeRemarks.collectAsState()
    val subjectRemarks = activeRemarks[subject] ?: emptyMap()
    var showDeleteSubjectConfirm by remember { mutableStateOf(false) }

    if (showDeleteSubjectConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteSubjectConfirm = false },
            title = { Text("Xóa môn học?") },
            text = { Text("Bạn có chắc chắn muốn xóa môn $subject khỏi thư viện không?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSubject(subject)
                        showDeleteSubjectConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Xóa môn") }
            },
            dismissButton = { TextButton(onClick = { showDeleteSubjectConfirm = false }) { Text("Hủy") } }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Danh mục nhận xét: $subject", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { showDeleteSubjectConfirm = true }) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = "Xóa môn", tint = MaterialTheme.colorScheme.error)
                }
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Nhận xét được lấy ngẫu nhiên từ danh sách dưới đây.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Spacer(modifier = Modifier.height(12.dp))
                
                GradeRemarkInput(ExcelKeywords.GRADE_T, subjectRemarks[ExcelKeywords.GRADE_T] ?: "", Color(0xFF4CAF50), subject, { viewModel.updateRemark(subject, ExcelKeywords.GRADE_T, it) }, { viewModel.appendFromClipboard(subject, ExcelKeywords.GRADE_T, it) })
                GradeRemarkInput(ExcelKeywords.GRADE_H, subjectRemarks[ExcelKeywords.GRADE_H] ?: "", Color(0xFF2196F3), subject, { viewModel.updateRemark(subject, ExcelKeywords.GRADE_H, it) }, { viewModel.appendFromClipboard(subject, ExcelKeywords.GRADE_H, it) })
                GradeRemarkInput(ExcelKeywords.GRADE_C, subjectRemarks[ExcelKeywords.GRADE_C] ?: "", Color(0xFFFF9800), subject, { viewModel.updateRemark(subject, ExcelKeywords.GRADE_C, it) }, { viewModel.appendFromClipboard(subject, ExcelKeywords.GRADE_C, it) })
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Hoàn tất") } }
    )
}

@Composable
private fun ColumnDropdown(
    columns: List<com.quangthe.gvcn.data.ColumnHeader>,
    selectedIndex: Int,
    label: String,
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = columns.find { it.index == selectedIndex }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
        ) {
            Text(
                text = if (selected != null) "${selected.letter}: ${selected.text}" else label,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            columns.forEach { col ->
                DropdownMenuItem(
                    text = { Text("${col.letter}: ${col.text}", fontSize = 11.sp) },
                    onClick = { onSelected(col.index); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(viewModel: ExcelViewModel, onNavigateToPreview: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val tableRows by viewModel.tableRows.collectAsState()
    val inputUriFromVm by viewModel.inputUri.collectAsState()
    val sheetNames by viewModel.sheetNames.collectAsState()
    val sheetMapping by viewModel.sheetMapping.collectAsState()
    val libraryName by viewModel.libraryName.collectAsState()
    val activeRemarks by viewModel.activeRemarks.collectAsState()
    val availableSubjects by viewModel.availableSubjects.collectAsState()
    val filteredSubjects by viewModel.filteredSubjects.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val savedLibraries by viewModel.savedLibraries.collectAsState()
    val detectionLogs by viewModel.detectionLogs.collectAsState()
    val sheetHeaders by viewModel.sheetHeaders.collectAsState()
    val availableClasses by viewModel.availableClasses.collectAsState()
    val activeClass by viewModel.activeClass.collectAsState()
    val availableSemesters by viewModel.availableSemesters.collectAsState()
    val activeSemester by viewModel.activeSemester.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var inputUri by remember { mutableStateOf<Uri?>(null) }
    var inputFileName by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(tableRows) {
        if (tableRows.isNotEmpty()) {
            onNavigateToPreview()
        }
    }

    var activeSubjectDialog by remember { mutableStateOf<String?>(null) }
    var showSampleConfirm by remember { mutableStateOf(false) }
    var showViewLibraries by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = object : ActivityResultContracts.CreateDocument("application/json") {}
    ) { uri: Uri? ->
        uri?.let {
            val json = viewModel.exportRemarksJson()
            context.contentResolver.openOutputStream(it)?.use { out -> out.write(json.toByteArray()) }
            android.widget.Toast.makeText(context, "Đã xuất JSON thành công!", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.use { input ->
                val json = input.bufferedReader().readText()
                if (viewModel.importRemarksFromJson(json)) {
                    android.widget.Toast.makeText(context, "Đã nhập JSON thành công!", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            inputUri = it
            val fileName = context.contentResolver.query(it, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                cursor.moveToFirst()
                cursor.getString(nameIndex)
            } ?: "file.xlsx"
            inputFileName = fileName
            viewModel.showFilePreview(it, fileName)
        }
    }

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
            viewModel.processFile(sourceUri, uri)
        }
    }

    // Dialog Nạp môn mẫu — chọn môn (Điểm 9)
    if (showSampleConfirm) {
        val allSubjects = remember { viewModel.getAvailableSampleSubjects() }
        var selectedSubjects by remember { mutableStateOf(allSubjects.toSet()) }
        AlertDialog(
            onDismissRequest = { showSampleConfirm = false },
            title = { Text("Chọn môn mẫu để nạp") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                    Text("Chọn các môn muốn nạp từ thư viện mẫu:", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    allSubjects.forEach { subject ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable {
                            selectedSubjects = if (subject in selectedSubjects) selectedSubjects - subject else selectedSubjects + subject
                        }.padding(vertical = 4.dp)) {
                            Checkbox(checked = subject in selectedSubjects, onCheckedChange = {
                                selectedSubjects = if (it) selectedSubjects + subject else selectedSubjects - subject
                            })
                            Spacer(Modifier.width(4.dp))
                            Text(subject, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.loadSampleSubjects(selectedSubjects)
                        showSampleConfirm = false
                    },
                    enabled = selectedSubjects.isNotEmpty()
                ) { Text("Nạp ${selectedSubjects.size} môn") }
            },
            dismissButton = { TextButton(onClick = { showSampleConfirm = false }) { Text("Hủy") } }
        )
    }

    // Dialog Xem thư viện (Điểm 4)
    if (showViewLibraries) {
        AlertDialog(
            onDismissRequest = { showViewLibraries = false },
            title = { Text("Thư viện đã lưu") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                    if (savedLibraries.isEmpty()) {
                        Text("Chưa có thư viện nào được lưu trong máy.", color = Color.Gray)
                    } else {
                        savedLibraries.forEach { name ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                                Text(name, modifier = Modifier.weight(1f))
                                TextButton(onClick = { 
                                    viewModel.loadLibraryFromApp(name)
                                    showViewLibraries = false 
                                }) { Text("Nạp") }
                                IconButton(onClick = { viewModel.deleteLibraryFromApp(name) }) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showViewLibraries = false }) { Text("Đóng") } }
        )
    }

    if (activeSubjectDialog != null) {
        RemarkDialog(activeSubjectDialog!!, viewModel, { activeSubjectDialog = null })
    }

    val filePreview by viewModel.filePreview.collectAsState()
    if (filePreview != null && inputFileName != null) {
        AlertDialog(
            onDismissRequest = { viewModel.resetState(); inputUri = null; inputFileName = null },
            title = { Text("Thông tin file") },
            text = {
                Column {
                    Text("Tên: ${filePreview!!.fileName}", fontWeight = FontWeight.Bold)
                    Text("Số sheet: ${filePreview!!.sheetCount}")
                    Text("Tổng số dòng: ${filePreview!!.totalRows}")
                    Spacer(Modifier.height(8.dp))
                    filePreview!!.sheets.forEach { sheet ->
                        Text("  • ${sheet.name}: ${sheet.rowCount} dòng × ${sheet.columnCount} cột", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.onFileSelected(inputUri!!, inputFileName!!)
                    viewModel.parseToPreview(inputUri!!)
                }) { Text("XỬ LÝ") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.resetState()
                    inputUri = null
                    inputFileName = null
                }) { Text("HỦY") }
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("VÔ ĐIỂM NHẬN XÉT", fontWeight = FontWeight.ExtraBold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = MaterialTheme.colorScheme.onPrimary)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Tên thư viện + bút (standalone)
            var showNameDialog by remember { mutableStateOf(false) }
            if (showNameDialog) {
                var tempName by remember { mutableStateOf(libraryName) }
                AlertDialog(
                    onDismissRequest = { showNameDialog = false },
                    title = { Text("Đổi tên thư viện") },
                    text = { OutlinedTextField(value = tempName, onValueChange = { tempName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Tên thư viện") }) },
                    confirmButton = { Button(onClick = { viewModel.updateLibraryName(tempName); showNameDialog = false }) { Text("Lưu") } },
                    dismissButton = { TextButton(onClick = { showNameDialog = false }) { Text("Hủy") } }
                )
            }
            Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Icon(Icons.Default.LibraryBooks, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(text = "Bạn đang xem thư viện: \"$libraryName\"", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = { showNameDialog = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Đổi tên", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Card 1: LỚP HỌC
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                Column {
                    Surface(modifier = Modifier.fillMaxWidth(), color = Color(0xFF6750A4)) {
                        Text("LỚP HỌC", modifier = Modifier.padding(12.dp).fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.ExtraBold, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                    Column(modifier = Modifier.padding(16.dp)) {
                        var showAddClass by remember { mutableStateOf(false) }
                        if (showAddClass) {
                            var newClass by remember { mutableStateOf("") }
                            AlertDialog(
                                onDismissRequest = { showAddClass = false },
                                title = { Text("Thêm lớp mới") },
                                text = { OutlinedTextField(value = newClass, onValueChange = { newClass = it }, label = { Text("Tên lớp (vd: 3A6)") }, modifier = Modifier.fillMaxWidth()) },
                                confirmButton = { Button(onClick = { viewModel.addClass(newClass); showAddClass = false }) { Text("Thêm") } },
                                dismissButton = { TextButton(onClick = { showAddClass = false }) { Text("Hủy") } }
                            )
                        }
                        var showDeleteClass by remember { mutableStateOf(false) }
                        if (showDeleteClass) {
                            var confirmText by remember { mutableStateOf("") }
                            AlertDialog(
                                onDismissRequest = { showDeleteClass = false },
                                title = { Text("Xoá lớp $activeClass?") },
                                text = {
                                    Column {
                                        Text("Hành động này sẽ xoá toàn bộ nhận xét của lớp $activeClass.", color = MaterialTheme.colorScheme.error)
                                        Spacer(Modifier.height(8.dp))
                                        Text("Gõ \"ok\" để xác nhận:", fontWeight = FontWeight.Bold)
                                        OutlinedTextField(value = confirmText, onValueChange = { confirmText = it }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                    }
                                },
                                confirmButton = { Button(onClick = { viewModel.deleteClass(activeClass); showDeleteClass = false }, enabled = confirmText.lowercase() == "ok", colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Xoá") } },
                                dismissButton = { TextButton(onClick = { showDeleteClass = false }) { Text("Hủy") } }
                            )
                        }
                        if (availableClasses.isNotEmpty()) {
                            var classExpanded by remember { mutableStateOf(false) }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                Text("Lớp:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.width(50.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(onClick = { classExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                        Text(activeClass.ifEmpty { "Chọn lớp" }, modifier = Modifier.weight(1f))
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                    DropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
                                        availableClasses.forEach { clazz ->
                                            DropdownMenuItem(text = { Text(clazz) }, onClick = { viewModel.setActiveClass(clazz); classExpanded = false })
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(text = { Text("Xoá lớp $activeClass", color = Color.Red) }, onClick = { showDeleteClass = true; classExpanded = false })
                                    }
                                }
                                IconButton(onClick = { showAddClass = true }) { Icon(Icons.Default.Add, contentDescription = "Thêm lớp") }
                            }
                            var showDeleteSem by remember { mutableStateOf(false) }
                            if (showDeleteSem) {
                                val remainingSems = availableSemesters.filter { it != activeSemester }
                                AlertDialog(
                                    onDismissRequest = { showDeleteSem = false },
                                    title = { Text("Xoá $activeSemester lớp $activeClass?") },
                                    text = {
                                        Column {
                                            Text("Nếu xoá $activeSemester, lớp $activeClass chỉ còn:", color = MaterialTheme.colorScheme.error)
                                            Spacer(Modifier.height(4.dp))
                                            if (remainingSems.isEmpty()) {
                                                Text("(không còn học kỳ nào)", fontWeight = FontWeight.Bold)
                                            } else {
                                                remainingSems.forEach { sem -> Text("• $sem", fontWeight = FontWeight.Bold) }
                                            }
                                        }
                                    },
                                    confirmButton = { Button(onClick = { viewModel.deleteSemester(activeSemester); showDeleteSem = false }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Xoá") } },
                                    dismissButton = { TextButton(onClick = { showDeleteSem = false }) { Text("Hủy") } }
                                )
                            }
                            if (availableSemesters.isNotEmpty()) {
                                var showAddSem by remember { mutableStateOf(false) }
                                if (showAddSem) {
                                    var newSem by remember { mutableStateOf("") }
                                    AlertDialog(
                                        onDismissRequest = { showAddSem = false },
                                        title = { Text("Thêm học kỳ mới") },
                                        text = { OutlinedTextField(value = newSem, onValueChange = { newSem = it }, label = { Text("Học kỳ (vd: HK2)") }, modifier = Modifier.fillMaxWidth()) },
                                        confirmButton = { Button(onClick = { viewModel.addSemester(newSem); showAddSem = false }) { Text("Thêm") } },
                                        dismissButton = { TextButton(onClick = { showAddSem = false }) { Text("Hủy") } }
                                    )
                                }
                                var semExpanded by remember { mutableStateOf(false) }
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                                    Text("HK:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.width(50.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedButton(onClick = { semExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                            Text(activeSemester, modifier = Modifier.weight(1f))
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                        }
                                        DropdownMenu(expanded = semExpanded, onDismissRequest = { semExpanded = false }) {
                                            availableSemesters.forEach { sem ->
                                                DropdownMenuItem(text = { Text(sem) }, onClick = { viewModel.setActiveSemester(sem); semExpanded = false })
                                            }
                                            HorizontalDivider()
                                            DropdownMenuItem(text = { Text("Xoá $activeSemester", color = Color.Red) }, onClick = { showDeleteSem = true; semExpanded = false })
                                        }
                                    }
                                    IconButton(onClick = { showAddSem = true }) { Icon(Icons.Default.Add, contentDescription = "Thêm học kỳ") }
                                }
                            }
                        } else {
                            OutlinedButton(onClick = { showAddClass = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("THÊM LỚP MỚI")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Tabbed section: DANH MỤC NHẬN XÉT MÔN | NHẬN XÉT NLPC
            var selectedTab by remember { mutableIntStateOf(0) }
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                Column {
                    TabRow(selectedTabIndex = selectedTab, containerColor = Color(0xFF2E7D32), contentColor = Color.White, divider = {}) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("DANH MỤC NHẬN XÉT MÔN", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp) })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("NHẬN XÉT NLPC", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp) })
                    }
                    when (selectedTab) {
                        0 -> {
                            Column(modifier = Modifier.padding(16.dp)) {
                                var showAddSubjectDialog by remember { mutableStateOf(false) }
                                var newSubjectName by remember { mutableStateOf("") }
                                var deleteSubject by remember { mutableStateOf<String?>(null) }

                                if (showAddSubjectDialog) {
                                    AlertDialog(
                                        onDismissRequest = { showAddSubjectDialog = false },
                                        title = { Text("Thêm môn mới") },
                                        text = { OutlinedTextField(value = newSubjectName, onValueChange = { newSubjectName = it }, label = { Text("Tên môn") }, modifier = Modifier.fillMaxWidth()) },
                                        confirmButton = {
                                            Button(onClick = { viewModel.addSubject(newSubjectName); newSubjectName = ""; showAddSubjectDialog = false }) { Text("Thêm") }
                                        },
                                        dismissButton = { TextButton(onClick = { showAddSubjectDialog = false }) { Text("Hủy") } }
                                    )
                                }

                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { viewModel.setSearchQuery(it) },
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    placeholder = { Text("Tìm môn học...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall
                                )

                                if (availableSubjects.isEmpty()) {
                                    Text("Chưa có môn nào. Hãy thêm môn mới hoặc nạp từ hệ thống.", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(8.dp))
                                }

                                FlowRow(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    filteredSubjects.forEach { subject ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            FilterChip(selected = false, onClick = { activeSubjectDialog = subject }, label = { Text(subject, fontWeight = FontWeight.Bold) }, leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp)) }, colors = FilterChipDefaults.filterChipColors(containerColor = Color.White))
                                            IconButton(onClick = { deleteSubject = subject }, modifier = Modifier.size(22.dp)) {
                                                Icon(Icons.Default.Delete, contentDescription = "Xoá", modifier = Modifier.size(14.dp), tint = Color.Red.copy(alpha = 0.6f))
                                            }
                                        }
                                    }
                                    AssistChip(onClick = { showAddSubjectDialog = true }, label = { Text("THÊM MÔN") }, leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) })
                                }
                                if (deleteSubject != null) {
                                    AlertDialog(
                                        onDismissRequest = { deleteSubject = null },
                                        title = { Text("Xoá môn") },
                                        text = { Text("Xoá môn \"${deleteSubject}\"? Nhận xét của môn này sẽ bị xoá theo.") },
                                        confirmButton = { Button(onClick = { viewModel.deleteSubject(deleteSubject!!); deleteSubject = null }) { Text("OK") } },
                                        dismissButton = { TextButton(onClick = { deleteSubject = null }) { Text("Huỷ") } }
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = { showSampleConfirm = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2E7D32)), shape = RoundedCornerShape(8.dp)) {
                                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("NẠP MÔN MẪU HỆ THỐNG", fontSize = 11.sp)
                                }
                            }
                        }
                        1 -> {
                            CommentLibraryTab(viewModel = viewModel)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Card 3: THƯ VIỆN
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                Column {
                    Surface(modifier = Modifier.fillMaxWidth(), color = Color(0xFFE65100)) {
                        Text("THƯ VIỆN", modifier = Modifier.padding(12.dp).fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.ExtraBold, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                    Column(modifier = Modifier.padding(16.dp)) {
                        var showSaveConfirm by remember { mutableStateOf(false) }
                        if (showSaveConfirm) {
                            var saveName by remember { mutableStateOf(viewModel.suggestLibraryName()) }
                            val classInfo = activeClass.ifEmpty { "Chưa chọn" }
                            val subjectSummary = availableSubjects.let { subs ->
                                if (subs.isEmpty()) "0 môn"
                                else "${subs.size} môn: ${subs.joinToString(", ")}"
                            }
                            AlertDialog(
                                onDismissRequest = { showSaveConfirm = false },
                                title = { Text("Lưu thư viện") },
                                text = {
                                    Column {
                                        OutlinedTextField(value = saveName, onValueChange = { saveName = it }, label = { Text("Tên thư viện") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                        Spacer(Modifier.height(8.dp))
                                        Text("Lớp: $classInfo  |  HK: $activeSemester")
                                        Text(subjectSummary)
                                    }
                                },
                                confirmButton = { Button(onClick = { viewModel.updateLibraryName(saveName); viewModel.saveLibraryToApp(); showSaveConfirm = false }) { Text("Lưu") } },
                                dismissButton = { TextButton(onClick = { showSaveConfirm = false }) { Text("Hủy") } }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showSaveConfirm = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("LƯU VÀO MÁY", fontSize = 11.sp)
                            }
                            Button(onClick = { showViewLibraries = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7))) {
                                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("XEM THƯ VIỆN", fontSize = 11.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { exportJsonLauncher.launch("${libraryName}.json") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE3F2FD), contentColor = Color(0xFF1565C0)), shape = RoundedCornerShape(8.dp)) {
                                Icon(Icons.Default.Output, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("XUẤT JSON", fontSize = 11.sp)
                            }
                            Button(onClick = { importJsonLauncher.launch("application/json") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE3F2FD), contentColor = Color(0xFF1565C0)), shape = RoundedCornerShape(8.dp)) {
                                Icon(Icons.Default.Input, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("NHẬP JSON", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Các nút hành động chính
            AnimatedContent(targetState = uiState, label = "") { state ->
                when (state) {
                    is ExcelUiState.Idle -> {
                        Column {
                            if (inputUri == null) {
                                Button(onClick = { filePickerLauncher.launch("*/*") }, modifier = Modifier.fillMaxWidth().height(90.dp), shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Default.FileUpload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("CHỌN FILE EXCEL CẦN NHẬN XÉT", textAlign = TextAlign.Center)
                                }
                            } else {
                                OutlinedButton(onClick = { viewModel.resetState(); inputUri = null; inputFileName = null }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray)) {
                                    Icon(Icons.Default.Cancel, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("HỦY CHỌN FILE")
                                }
                            }
                        }
                    }
                    is ExcelUiState.Loading -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator(); Text("Đang xử lý...", modifier = Modifier.padding(top = 8.dp)) }
                    }
                    is ExcelUiState.Success -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(64.dp))
                            Text(state.message, color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.resetState(); inputUri = null; inputFileName = null }) { Text("Tiếp tục file khác") }
                        }
                    }
                    is ExcelUiState.Error -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(64.dp))
                            Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp))
                            
                            if (detectionLogs.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("THÔNG TIN CHẨN ĐOÁN:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        detectionLogs.forEach { log ->
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                                            Text("• Sheet: \"${log.sheetName}\"", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Text("  - Dòng tiêu đề: ${log.headerRow ?: "Không thấy"}", style = MaterialTheme.typography.bodySmall)
                                            Text("  - Cột Tên: ${log.nameCol ?: "N/A"}${if (log.nameSpan > 1) " (merged, span=${log.nameSpan})" else ""}", style = MaterialTheme.typography.bodySmall)
                                            Text("  - Cột Điểm/XL: ${log.ktCol ?: "N/A"} / ${log.xlCol ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                                            Text("  - Số HS tìm thấy: ${log.studentCount}", style = MaterialTheme.typography.bodySmall, fontWeight = if (log.studentCount > 0) FontWeight.Bold else FontWeight.Normal, color = if (log.studentCount > 0) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error)
                                            
                                            if (log.samples.isNotEmpty()) {
                                                Text("  - Dữ liệu mẫu:", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
                                                log.samples.forEach { sample ->
                                                    Text("    • $sample", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = Color.DarkGray)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.resetState() }) { Text("Thử lại") }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommentLibraryTab(viewModel: ExcelViewModel) {
    val commentLibraries by viewModel.commentLibraries.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var showAddCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showSeedConfirm by remember { mutableStateOf(false) }
    var seedConfirmText by remember { mutableStateOf("") }
    var showCategoryComments by remember { mutableStateOf<String?>(null) }
    var showAddComment by remember { mutableStateOf(false) }
    var editingCommentIndex by remember { mutableStateOf(-1) }
    var commentText by remember { mutableStateOf("") }
    var deleteCategoryName by remember { mutableStateOf<String?>(null) }
    var deleteCommentInfo by remember { mutableStateOf<Pair<String, Int>?>(null) }

    Column(modifier = Modifier.padding(16.dp)) {
        // Nạp nhận xét hệ thống
        if (commentLibraries.isEmpty()) {
            Text("Chưa có thư mục nhận xét nào.", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { showSeedConfirm = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F8E9), contentColor = Color(0xFF2E7D32)), shape = RoundedCornerShape(8.dp)) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("NẠP NHẬN XÉT TỪ HỆ THỐNG", fontWeight = FontWeight.Bold)
            }
        } else {
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                commentLibraries.keys.sorted().forEach { category ->
                    val count = commentLibraries[category]?.size ?: 0
                    Surface(
                        onClick = { showCategoryComments = category },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFF43A047)),
                        modifier = Modifier.fillMaxWidth(0.47f)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF43A047))
                            Spacer(Modifier.width(6.dp))
                            Text(category, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 2)
                            Text("$count", fontSize = 10.sp, color = Color.Gray)
                            IconButton(onClick = { deleteCategoryName = category }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.Red.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
                AssistChip(onClick = { showAddCategory = true; newCategoryName = "" }, label = { Text("THÊM THƯ MỤC") }, leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) })
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { showSeedConfirm = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2E7D32)), shape = RoundedCornerShape(8.dp)) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("NẠP NHẬN XÉT HỆ THỐNG", fontSize = 11.sp)
            }
        }
    }

    // Dialog xác nhận xoá thư mục
    if (deleteCategoryName != null) {
        AlertDialog(
            onDismissRequest = { deleteCategoryName = null },
            title = { Text("Xoá thư mục") },
            text = { Text("Xoá thư mục \"${deleteCategoryName}\"? Toàn bộ nhận xét trong thư mục này sẽ bị xoá.") },
            confirmButton = { Button(onClick = { viewModel.deleteCategory(deleteCategoryName!!); deleteCategoryName = null }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { deleteCategoryName = null }) { Text("Huỷ") } }
        )
    }

    // Dialog xác nhận xoá nhận xét
    if (deleteCommentInfo != null) {
        AlertDialog(
            onDismissRequest = { deleteCommentInfo = null },
            title = { Text("Xoá nhận xét") },
            text = { Text("Xoá nhận xét này?") },
            confirmButton = { Button(onClick = { viewModel.deleteCommentFromCategory(deleteCommentInfo!!.first, deleteCommentInfo!!.second); deleteCommentInfo = null }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { deleteCommentInfo = null }) { Text("Huỷ") } }
        )
    }

    // Dialog thêm thư mục
    if (showAddCategory) {
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text("Thêm thư mục nhận xét") },
            text = { OutlinedTextField(value = newCategoryName, onValueChange = { newCategoryName = it }, label = { Text("Tên thư mục") }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(onClick = { viewModel.addCategory(newCategoryName); showAddCategory = false }) { Text("Thêm") } },
            dismissButton = { TextButton(onClick = { showAddCategory = false }) { Text("Hủy") } }
        )
    }

    // Dialog xác nhận nạp hệ thống
    if (showSeedConfirm) {
        AlertDialog(
            onDismissRequest = { showSeedConfirm = false; seedConfirmText = "" },
            title = { Text("Nạp nhận xét hệ thống") },
            text = {
                Column {
                    Text("Hệ thống sẽ nạp các bộ nhận xét chuẩn Thông tư 27. Dữ liệu hiện tại sẽ bị ghi đè!")
                    Spacer(Modifier.height(16.dp))
                    Text("Nhập 'ok' để xác nhận:", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = seedConfirmText, onValueChange = { seedConfirmText = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("ok") })
                }
            },
            confirmButton = { Button(onClick = { viewModel.seedCommentLibraries(); showSeedConfirm = false; seedConfirmText = "" }, enabled = seedConfirmText.lowercase() == "ok") { Text("Xác nhận") } },
            dismissButton = { TextButton(onClick = { showSeedConfirm = false; seedConfirmText = "" }) { Text("Hủy") } }
        )
    }

    // Dialog xem/sửa nhận xét trong thư mục
    if (showCategoryComments != null) {
        val category = showCategoryComments!!
        val comments = commentLibraries[category] ?: emptyList()
        AlertDialog(
            onDismissRequest = {
                showCategoryComments = null
                editingCommentIndex = -1
                commentText = ""
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(category, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        val text = clipboardManager.getText()?.text ?: ""
                        viewModel.pasteCommentsFromClipboard(category, text)
                        android.widget.Toast.makeText(context, "Đã dán nhận xét từ clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "Dán")
                    }
                }
            },
            text = {
                if (comments.isEmpty()) {
                    Text("Chưa có nhận xét nào. Nhấn nút + để thêm.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                        itemsIndexed(comments) { index, comment ->
                            ListItem(
                                headlineContent = { Text(comment, fontSize = 13.sp) },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = {
                                            editingCommentIndex = index
                                            commentText = comment
                                            showAddComment = true
                                        }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Sửa", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = {
                                            deleteCommentInfo = category to index
                                        }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Xoá", modifier = Modifier.size(18.dp), tint = Color.Red.copy(alpha = 0.7f))
                                        }
                                    }
                                }
                            )
                            if (index < comments.lastIndex) HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showAddComment = true
                    editingCommentIndex = -1
                    commentText = ""
                }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Thêm nhận xét")
                }
            },
            dismissButton = { TextButton(onClick = { showCategoryComments = null; editingCommentIndex = -1; commentText = "" }) { Text("Đóng") } }
        )
    }

    // Dialog thêm/sửa nhận xét
    if (showAddComment && showCategoryComments != null) {
        val cat = showCategoryComments!!
        AlertDialog(
            onDismissRequest = { showAddComment = false; editingCommentIndex = -1; commentText = "" },
            title = { Text(if (editingCommentIndex >= 0) "Sửa nhận xét" else "Thêm nhận xét") },
            text = { OutlinedTextField(value = commentText, onValueChange = { commentText = it }, label = { Text("Nội dung") }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = {
                    if (commentText.isNotBlank()) {
                        if (editingCommentIndex >= 0) {
                            viewModel.updateCommentInCategory(cat, editingCommentIndex, commentText)
                        } else {
                            viewModel.addCommentToCategory(cat, commentText)
                        }
                        showAddComment = false
                        editingCommentIndex = -1
                        commentText = ""
                    }
                }) { Text(if (editingCommentIndex >= 0) "Lưu" else "Thêm") }
            },
            dismissButton = { TextButton(onClick = { showAddComment = false; editingCommentIndex = -1; commentText = "" }) { Text("Hủy") } }
        )
    }
}
