package com.quangthe.gvcn.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quangthe.gvcn.data.CellInputType
import com.quangthe.gvcn.data.ColumnHeader
import com.quangthe.gvcn.data.DetectionLog
import com.quangthe.gvcn.data.ExcelKeywords
import com.quangthe.gvcn.data.ExcelRepository
import com.quangthe.gvcn.data.AppMoshi
import com.quangthe.gvcn.data.ExcelUtils
import com.quangthe.gvcn.data.FilePreview
import com.quangthe.gvcn.data.NlpcGradeSessionJson
import com.quangthe.gvcn.data.NlpcMode
import com.quangthe.gvcn.data.NlpcStudentJson
import com.quangthe.gvcn.data.RemarksLibraryJson
import com.quangthe.gvcn.data.SessionJson
import com.quangthe.gvcn.data.SheetConfig
import com.quangthe.gvcn.data.SheetHeaders
import com.quangthe.gvcn.data.SheetHeadersJson
import com.quangthe.gvcn.data.StudentRow
import com.quangthe.gvcn.data.StudentRowJson
import com.quangthe.gvcn.data.SubjectDetector
import com.quangthe.gvcn.data.detectInputType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class ExcelUiState {
    object Idle : ExcelUiState()
    object Loading : ExcelUiState()
    data class Success(val message: String) : ExcelUiState()
    data class Error(val message: String) : ExcelUiState()
}

class ExcelViewModel(private val repository: ExcelRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<ExcelUiState>(ExcelUiState.Idle)
    val uiState: StateFlow<ExcelUiState> = _uiState.asStateFlow()

    private val _selectedFileName = MutableStateFlow<String?>(null)
    val selectedFileName: StateFlow<String?> = _selectedFileName.asStateFlow()

    private val _inputUri = MutableStateFlow<Uri?>(null)
    val inputUri: StateFlow<Uri?> = _inputUri.asStateFlow()

    private val _sheetNames = MutableStateFlow<List<String>>(emptyList())
    val sheetNames: StateFlow<List<String>> = _sheetNames.asStateFlow()

    private val _sheetMapping = MutableStateFlow<Map<String, SheetConfig>>(emptyMap())
    val sheetMapping: StateFlow<Map<String, SheetConfig>> = _sheetMapping.asStateFlow()

    private val _libraryName = MutableStateFlow("Thư viện mới")
    val libraryName: StateFlow<String> = _libraryName.asStateFlow()

    private val _teacherName = MutableStateFlow("")
    val teacherName: StateFlow<String> = _teacherName.asStateFlow()

    private val _remarksByClass = MutableStateFlow<Map<String, Map<String, Map<String, Map<String, String>>>>>(emptyMap())
    private val _activeClass = MutableStateFlow("")
    val activeClass: StateFlow<String> = _activeClass.asStateFlow()
    private val _activeSemester = MutableStateFlow("HK1")
    val activeSemester: StateFlow<String> = _activeSemester.asStateFlow()

    val availableClasses: StateFlow<List<String>> = _remarksByClass
        .map { it.keys.toList().sorted() }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val availableSemesters: StateFlow<List<String>> = combine(
        _remarksByClass, _activeClass
    ) { data, clazz ->
        data[clazz]?.keys?.toList()?.sorted() ?: emptyList()
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _activeRemarks = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    val activeRemarks: StateFlow<Map<String, Map<String, String>>> = _activeRemarks.asStateFlow()

    private val _availableSubjects = MutableStateFlow<List<String>>(emptyList())
    val availableSubjects: StateFlow<List<String>> = _availableSubjects.asStateFlow()

    val filteredSubjects: StateFlow<List<String>> = _availableSubjects

    val commentLibraries: StateFlow<Map<String, List<String>>> = _activeRemarks
        .map { remarks ->
            remarks.filter { (_, grades) -> grades.containsKey("Đ") }
                .mapValues { (_, grades) ->
                    grades.values.flatMap {
                        it.split("\n").map { s -> s.trim() }.filter { it.isNotEmpty() }
                    }
                }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    private val _savedLibraries = MutableStateFlow<List<String>>(emptyList())
    val savedLibraries: StateFlow<List<String>> = _savedLibraries.asStateFlow()

    private val _filePreview = MutableStateFlow<FilePreview?>(null)
    val filePreview: StateFlow<FilePreview?> = _filePreview.asStateFlow()

    private val _tableRows = MutableStateFlow<List<StudentRow>>(emptyList())
    val tableRows: StateFlow<List<StudentRow>> = _tableRows.asStateFlow()

    private val _detectionLogs = MutableStateFlow<List<DetectionLog>>(emptyList())
    val detectionLogs: StateFlow<List<DetectionLog>> = _detectionLogs.asStateFlow()

    private val _snackbarEvent = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val snackbarEvent: SharedFlow<String> = _snackbarEvent.asSharedFlow()

    private val _sheetHeaders = MutableStateFlow<Map<String, SheetHeaders>>(emptyMap())
    val sheetHeaders: StateFlow<Map<String, SheetHeaders>> = _sheetHeaders.asStateFlow()

    private val _hasSavedSession = MutableStateFlow(false)
    val hasSavedSession: StateFlow<Boolean> = _hasSavedSession.asStateFlow()

    init {
        refreshSavedLibraries()
        _hasSavedSession.value = repository.hasSession()
        viewModelScope.launch {
            repository.loadLastUsedLibrary()?.let { library ->
                importRemarks(library)
            }
        }
    }

    private fun syncActiveRemarks() {
        val clazz = _activeClass.value
        val semester = _activeSemester.value
        _activeRemarks.value = _remarksByClass.value[clazz]?.get(semester) ?: emptyMap()
        updateAvailableSubjects()
    }

    private fun updateRemarksByClass(update: (Map<String, Map<String, Map<String, Map<String, String>>>>) -> Map<String, Map<String, Map<String, Map<String, String>>>>) {
        _remarksByClass.update { current ->
            update(current)
        }
        syncActiveRemarks()
    }

    fun setActiveClass(clazz: String) {
        _activeClass.value = clazz
        val available = _remarksByClass.value[clazz]?.keys?.toList().orEmpty()
        if (available.isNotEmpty() && _activeSemester.value !in available) {
            _activeSemester.value = available.first()
        }
        if (_activeClass.value.isNotEmpty() && _activeSemester.value.isNotEmpty()) {
            syncActiveRemarks()
        }
        autoSave()
    }

    fun setActiveSemester(semester: String) {
        _activeSemester.value = semester
        if (_activeClass.value.isNotEmpty() && _activeSemester.value.isNotEmpty()) {
            syncActiveRemarks()
        }
        autoSave()
    }

    fun addClass(name: String) {
        if (name.isBlank()) return
        if (_remarksByClass.value.containsKey(name)) {
            _uiState.value = ExcelUiState.Error("Lop \"$name\" da ton tai")
            return
        }
        val template = _remarksByClass.value[_activeClass.value]
            ?.get(_activeSemester.value)
            ?.mapValues { (_, grades) -> grades.mapValues { "" } }
            ?: emptyMap()
        _remarksByClass.update { data ->
            data + (name to mapOf("HK1" to template))
        }
        _activeClass.value = name
        _activeSemester.value = "HK1"
        syncActiveRemarks()
        autoSave()
    }

    fun addSemester(name: String) {
        if (name.isBlank()) return
        if (name == _activeSemester.value) return
        val clazz = _activeClass.value
        if (clazz.isEmpty()) return
        val template = _remarksByClass.value[clazz]
            ?.get(_activeSemester.value)
            ?.mapValues { (_, grades) -> grades.mapValues { "" } }
            ?: emptyMap()
        _remarksByClass.update { data ->
            val classData = data[clazz]?.toMutableMap() ?: return@update data
            if (classData.containsKey(name)) return@update data
            classData[name] = template
            data + (clazz to classData)
        }
        _activeSemester.value = name
        syncActiveRemarks()
        autoSave()
    }

    fun deleteClass(name: String) {
        if (name.isBlank()) return
        if (!_remarksByClass.value.containsKey(name)) return
        _remarksByClass.update { data -> data - name }
        val remaining = _remarksByClass.value.keys.toList().sorted()
        _activeClass.value = remaining.firstOrNull() ?: ""
        _activeSemester.value = "HK1"
        syncActiveRemarks()
        autoSave()
    }

    fun deleteSemester(name: String) {
        if (name.isBlank()) return
        val clazz = _activeClass.value
        if (clazz.isEmpty()) return
        _remarksByClass.update { data ->
            val classData = data[clazz]?.toMutableMap() ?: return@update data
            classData -= name
            data + (clazz to classData)
        }
        val remaining = _remarksByClass.value[clazz]?.keys?.toList().orEmpty()
        _activeSemester.value = remaining.firstOrNull() ?: "HK1"
        syncActiveRemarks()
        autoSave()
    }

    private fun updateAvailableSubjects() {
        _availableSubjects.value = _activeRemarks.value.keys.toList().sorted()
    }

    private fun autoSave() {
        updateAvailableSubjects()
        val library = buildRemarksLibrary()
        viewModelScope.launch {
            repository.saveCurrentState(library)
        }
    }

    private fun refreshSavedLibraries() {
        viewModelScope.launch {
            _savedLibraries.value = repository.getSavedLibraryNames()
        }
    }

    fun seedNlpcSubjects() {
        val nlpcData = mapOf(
            "Tu chu va tu hoc" to mapOf(
                "T" to listOf("Tu giai hoan thanh bai tap ve nha.", "Chu dong tim kiem su tro giup khi can thiet.", "Co thoi quen tu doc sach va tim hieu them.", "Kien tri vuot qua kho khan trong hoc tap.", "Chu dong tham gia phat bieu xay dung bai."),
                "D" to listOf("Biet chuan bi day du do dung hoc tap.", "Biet tu kiem tra ket qua bai lam cua minh.", "Tu sap xep thoi gian bieu hop ly.", "Biet dat muc tieu hoc tap cho ban than."),
                "C" to listOf("Can ren thoi quen tu hoc o nha.", "Can chu dong hon trong viec chuan bi bai.")
            ),
            "Giao tiep va hop tac" to mapOf(
                "T" to listOf("Lang nghe va ton trong y kien cua ban.", "Biet cach dien dat y tuong mot cach tu tin.", "Hoa dong, than thien voi tat ca ban be.", "Co ky nang lam viec nhom rat hieu qua.", "Giao tiep lich su, le phep voi thay co."),
                "D" to listOf("Biet phan cong va thuc hien tot viec nhom.", "San sang giup do ban khi ban gap kho khan.", "Tich cuc dong gop y kien cho nhom.", "Luon niem no va coi mo trong giao tiep."),
                "C" to listOf("Can manh dan hon khi trinh bay y kien.", "Can ren ky nang lam viec nhom.")
            ),
            "GQVD va sang tao" to mapOf(
                "T" to listOf("Co nhieu y tuong moi la trong bai lam.", "Biet cach giai quyet van de bang nhieu cach.", "Tim ra cach giai ngan gon, thong minh.", "Co nang khieu trong viec sang tao do dung.", "Co kha nang quan sat va duc ket tot."),
                "D" to listOf("Hay dat cau hoi thac mac ve bai hoc.", "Biet lien he kien thuc cu va moi.", "Biet ap dung cong thuc vao bai toan kho.", "Tich cuc tham gia cac tro choi tri tue."),
                "C" to listOf("Can ren tu duy sang tao hon.", "Can co gang tim nhieu cach giai khac nhau.")
            ),
            "Ngon ngu" to mapOf(
                "T" to listOf("Doc to, ro rang, dien cam cac bai tap doc.", "Viet chu dep, dung mau, giu vo sach.", "Von tu phong phu, giao tiep tu tin.", "Ke chuyen hay, hap dan nguoi nghe.", "Viet doan van mach lac, dung ngu phap."),
                "D" to listOf("Biet cach dung tu dat cau sinh dong.", "Biet tom tat noi dung chinh cua bai.", "Co kha nang ghi nho tu moi nhanh.", "Biet su dung cac bien phap tu tu co ban."),
                "C" to listOf("Can ren ky nang doc dien cam.", "Can luyen viet chu dep hon.")
            ),
            "Tinh toan" to mapOf(
                "T" to listOf("Thuc hien cac phep tinh nhanh va chinh xac.", "Nam vung bang cuu chuong va cac quy tac.", "Co tu duy nhay ben trong toan hoc.", "Giai duoc cac bai toan do o muc do kho.", "Nhan biet tot cac hinh khoi khong gian."),
                "D" to listOf("Giai bai toan co loi van mach lac.", "Co ky nang uoc luong ket qua kha tot.", "Biet cach doc va phan tich so lieu.", "Tinh toan can than, it sai sot."),
                "C" to listOf("Can ren ky nang tinh nham.", "Can on lai bang cuu chuong.")
            ),
            "Khoa hoc" to mapOf(
                "T" to listOf("Yeu thich kham pha thien nhien va vu tru.", "Nho tot cac kien thuc ve moi truong song.", "Tich cuc tham gia cac thi nghiem khoa hoc.", "Biet quan sat va giai thich cac hien tuong.", "Hay tim hieu ve cac phat minh khoa hoc."),
                "D" to listOf("Co y thuc bao ve moi truong xanh.", "Nam vung cac bo phan cua co the nguoi.", "Co thoi quen ve sinh ca nhan tot.", "Co kien thuc thuc te ve the gioi xung quanh."),
                "C" to listOf("Can quan sat ky hon cac hien tuong thien nhien.", "Can tich cuc tham gia cac hoat dong kham pha.")
            ),
            "Tham mi" to mapOf(
                "T" to listOf("Ve tranh sinh dong, phoi mau hai hoa.", "Hat dung nhac, dung loi, tu tin bieu dien.", "Sang tao trong cac bai thu cong, cat dan.", "Co doi ban tay kheo leo trong tao hinh.", "Co kha nang cam thu am nhac tot."),
                "D" to listOf("Biet thuong thuc cai dep trong cuoc song.", "Yeu thich nghe thuat va cac hoat dong van hoa.", "Biet cach trang tri goc hoc tap dep mat.", "Nang no tham gia cac hoi thi van nghe."),
                "C" to listOf("Can ren ky nang ve va to mau.", "Can manh dan hon khi bieu dien.")
            ),
            "The chat" to mapOf(
                "T" to listOf("Nhanh nhen, ben bi trong cac bai tap.", "Thuc hien dung cac dong tac the duc.", "Co tinh than dong doi cao trong thi dau.", "The luc tot, luon tran day nang luong.", "Yeu thich van dong va cac tro choi dan gian."),
                "D" to listOf("Biet cach tu bao ve minh khi van dong.", "Tuan thu nghiem tuc noi quy gio hoc.", "Co ky nang phoi hop tay chan linh hoat.", "Tich cuc tham gia cac cau lac bo the thao."),
                "C" to listOf("Can tap luyen the duc the thao nhieu hon.", "Can ren su deo dai va ben bi.")
            ),
            "Cong nghe" to mapOf(
                "T" to listOf("Su dung dung cu hoc tap an toan, dung cach.", "Tu tay lam duoc cac san pham don gian.", "Lap rap mo hinh ky thuat chinh xac.", "Co tu duy thiet ke va che tao tot.", "Ham hoc hoi cac quy trinh cong nghe."),
                "D" to listOf("Hieu biet ve cac loai vat lieu thong dung.", "Co y thuc tiet kiem trong thuc hanh.", "Thich tim hieu ve cac may moc co khi.", "Biet cach bao quan do dung ca nhan."),
                "C" to listOf("Can thuc hanh nhieu hon de kheo tay.", "Can chu y an toan khi su dung dung cu.")
            ),
            "Tin hoc" to mapOf(
                "T" to listOf("Thao tac chuot va ban phim thanh thao.", "Su dung duoc cac phan mem hoc tap co ban.", "Tiep thu nhanh cac khai niem ve lap trinh.", "Yeu thich kham pha cac ung dung moi.", "Thuc hien tot cac bai tap ve tren may."),
                "D" to listOf("Co y thuc bao ve may tinh va du lieu.", "Biet cach tim kiem thong tin don gian.", "Biet cach tat mo may dung quy trinh.", "Co ky nang soan thao van ban co ban."),
                "C" to listOf("Can ren thao tac su dung may tinh.", "Can tap go ban phim nhanh hon.")
            ),
            "Yeu nuoc" to mapOf(
                "T" to listOf("Kinh trong cac anh hung dan toc.", "Yeu quy va tu hao ve que huong minh.", "Tich cuc tham gia cac hoat dong cong dong.", "Thuoc long cac bai hat ve to quoc.", "Thich tim hieu ve lich su van hoa Viet."),
                "D" to listOf("Co y thuc bao ve danh lam thang canh.", "Co hanh dong thiet thuc bao ve moi truong.", "Ton trong quoc ky va quoc ca.", "Biet tran trong cac gia tri truyen thong."),
                "C" to listOf("Can tim hieu them ve lich su dan toc.", "Can tich cuc tham gia cac hoat dong cong dong.")
            ),
            "Nhan ai" to mapOf(
                "T" to listOf("Biet tha loi va cam thong cho ban.", "Thuong xuyen giup do nguoi gap kho khan.", "Ton trong su khac biet cua moi nguoi.", "Biet lang nghe va thau hieu tam tu ban.", "Luon mang lai niem vui cho moi nguoi xung quanh."),
                "D" to listOf("Tich cuc tham gia cac phong trao tu thien.", "Luon yeu thuong va cham soc dong vat.", "Biet noi loi cam on va xin loi dung luc.", "Hanh xu lich thiep, van minh."),
                "C" to listOf("Can quan tam va chia se voi ban be nhieu hon.", "Can ren thoi quen giup do moi nguoi.")
            ),
            "Cham chi" to mapOf(
                "T" to listOf("Can cu trong hoc tap va ren luyen.", "Luon co gang hoan thanh viec kho.", "Ham hoc hoi va tim hieu kien thuc moi.", "Kien tri tap luyen the duc the thao.", "Tu giac tham gia cac hoat dong cua truong."),
                "D" to listOf("Cham soc tot cho cac do dung ca nhan.", "Tich cuc lam viec nha giup cha me.", "Co thoi quen doc sach moi ngay.", "Luon co y thuc tu vuon len."),
                "C" to listOf("Can cham chi va co gang hon trong hoc tap.", "Can hoan thanh day du bai tap o nha.")
            ),
            "Trung thuc" to mapOf(
                "T" to listOf("Khong quay cop, khong chep bai ban.", "Biet nhan loi khi minh lam sai.", "Luon noi dung su that trong moi viec.", "Bao ve le phai va su cong bang.", "That tha trong viec tu danh gia ban than."),
                "D" to listOf("Khong tu y lay do cua nguoi khac.", "Song phang va cong bang voi moi nguoi.", "Giup dung loi hua voi thay co va ban be.", "Tra lai do roi cho nguoi bi mat."),
                "C" to listOf("Can ren tinh trung thuc trong kiem tra.", "Can dung cam nhan loi khi lam sai.")
            ),
            "Trach nhiem" to mapOf(
                "T" to listOf("Hoan thanh tot nhiem vu duoc giao pho.", "Co tinh than tu quan rat tot.", "Co y thuc xay dung tap the vung manh.", "San sang nhan nhiem vu kho khan.", "Chiu trach nhiem ve hanh vi cua ban than."),
                "D" to listOf("Co y thuc bao ve ve sinh lop hoc.", "Tu giac chap hanh luat giao thong.", "Biet tiet kiem dien, nuoc trong truong.", "Nhac nho ban be cung thuc hien noi quy."),
                "C" to listOf("Can ren tinh tu giac va trach nhiem.", "Can hoan thanh nhiem vu duoc giao day du.")
            ),
            "Nhan xet chung ve nang luc" to mapOf(
                "T" to listOf("Nang luc noi bat, vuot troi so voi yeu cau.", "The hien nang luc tot o hau het cac linh vuc.", "Co nang luc hoc tap va van dung kien thuc linh hoat.", "Phat trien nang luc toan dien, dang khen ngoi.", "Nang luc vuot troi, co to chat lanh dao."),
                "D" to listOf("Dap ung tot yeu cau ve nang luc hoc tap.", "Co nang luc, biet van dung kien thuc co ban.", "Hoan thanh cac nhiem vu hoc tap o muc kha.", "Nang luc dat yeu cau, can phat huy them."),
                "C" to listOf("Nang luc con han che, can ren luyen them.", "Can co gang nhieu hon de dap ung yeu cau.", "Nang luc chua dat, can co ke hoach phu dao.")
            ),
            "Nhan xet chung ve nang luc dac thu" to mapOf(
                "T" to listOf("Co nang khieu dac biet o mon hoc yeu thich.", "The hien tu duy vuot troi o cac mon dac thu.", "Kha nang cam thu va sang tao nghe thuat tot.", "Co to chat the thao va nang khieu van dong.", "Xuat sac trong cac linh vuc nang khieu."),
                "D" to listOf("Hoan thanh tot cac mon hoc dac thu.", "Co hung thu va tien bo o cac mon nang khieu.", "Tham gia tich cuc cac hoat dong nghe thuat, the thao.", "Co kha nang phat trien nang khieu neu duoc boi duong."),
                "C" to listOf("Can ren luyen them cac mon nang khieu.", "Chua co hung thu ro ret voi cac mon dac thu.", "Can khuyen khich tham gia cac hoat dong ngoai gio.")
            ),
            "Nhan xet chung ve pham chat" to mapOf(
                "T" to listOf("Pham chat tot, guong mau trong moi hoat dong.", "Luon trung thuc, trach nhiem va nhan ai voi moi nguoi.", "Co y thuc ky luat cao, tam guong cho ban be noi theo.", "Song co ly tuong, biet yeu thuong va se chia.", "Pham chat dao duc xuat sac, rat dang tu hao."),
                "D" to listOf("Co pham chat dao duc tot, biet dung sai.", "Chap hanh noi quy truong lop nghiem tuc.", "Biet quan tam va giup do ban be xung quanh.", "Trung thuc va co trach nhiem voi viec duoc giao."),
                "C" to listOf("Can ren luyen them ve y thuc ky luat.", "Can dieu chinh hanh vi de hoa dong voi tap the.", "Can ren tinh trung thuc va tinh than trach nhiem.")
            )
        )
        val targetClass = _activeClass.value.ifBlank {
            val key = _remarksByClass.value.keys.firstOrNull() ?: "Mac dinh"
            if (key == "Mac dinh" && !_remarksByClass.value.containsKey("Mac dinh")) {
                _remarksByClass.value = mapOf("Mac dinh" to mapOf("HK1" to emptyMap()))
            }
            key
        }
        val targetSemester = _activeSemester.value.ifBlank { "HK1" }
        _remarksByClass.update { data ->
            val classData = data.toMutableMap()
            val semData = (classData[targetClass] ?: emptyMap()).toMutableMap()
            val existing = (semData[targetSemester] ?: emptyMap()).toMutableMap()
            nlpcData.forEach { (subject, grades) ->
                existing[subject] = grades.mapValues { (_, list) -> list.joinToString("\n") }
            }
            semData[targetSemester] = existing
            classData[targetClass] = semData
            classData
        }
        _activeSemester.value = targetSemester
        if (targetClass.isNotBlank()) _activeClass.value = targetClass
        syncActiveRemarks()
        autoSave()
    }

    fun saveLibraryToApp() {
        val name = _libraryName.value.trim()
        if (name.isBlank()) {
            _uiState.value = ExcelUiState.Error("Vui long nhap ten thu vien")
            return
        }
        val hasContent = _remarksByClass.value.values.any { semesters ->
            semesters.values.any { subjects ->
                subjects.values.any { grades ->
                    grades.values.any { it.isNotBlank() }
                }
            }
        }
        if (!hasContent) {
            _uiState.value = ExcelUiState.Error("Khong co nhan xet nao de luu")
            return
        }
        viewModelScope.launch {
            try {
                val existing = repository.getSavedLibraryNames()
                if (name in existing) {
                    _uiState.value = ExcelUiState.Error("Thu vien \"$name\" da ton tai. Hay dat ten khac hoac xoa thu vien cu.")
                    return@launch
                }
                val library = buildRemarksLibrary()
                repository.saveLibraryLocally(_libraryName.value, library)
                refreshSavedLibraries()
                _uiState.value = ExcelUiState.Success("Da luu thu vien \"$name\"")
            } catch (e: Exception) {
                _uiState.value = ExcelUiState.Error("Loi khi luu thu vien: ${e.message}")
            }
        }
    }

    fun loadLibraryFromApp(name: String) {
        viewModelScope.launch {
            try {
                val library = repository.loadLibraryLocally(name)
                if (library != null) {
                    importRemarks(library)
                    autoSave()
                }
            } catch (e: Exception) {
                _uiState.value = ExcelUiState.Error("Loi khi tai thu vien: ${e.message}")
            }
        }
    }

    fun deleteLibraryFromApp(name: String) {
        viewModelScope.launch {
            repository.deleteLibraryLocally(name)
            refreshSavedLibraries()
        }
    }

    fun updateLibraryName(name: String) { 
        _libraryName.value = name 
        autoSave()
    }
    fun getAvailableSampleSubjects(): List<String> =
        repository.getSampleBank().keys.toList().sorted()

    fun loadSampleSubjects(selectedSubjects: Set<String>) {
        if (selectedSubjects.isEmpty()) {
            _uiState.value = ExcelUiState.Error("Chua chon mon nao")
            return
        }
        val sampleBank = repository.getSampleBank()
        val converted = sampleBank.filterKeys { it in selectedSubjects }
            .mapValues { (_, grades) ->
                grades.mapValues { (_, list) -> list.joinToString("\n") }
            }
        val targetClass = _activeClass.value.ifBlank { _remarksByClass.value.keys.firstOrNull() ?: "" }
        val targetSemester = _activeSemester.value.ifBlank { "HK1" }

        _remarksByClass.update { data ->
            val classData = data.toMutableMap()
            val semData = (classData[targetClass] ?: emptyMap()).toMutableMap()
            val existing = (semData[targetSemester] ?: emptyMap()).toMutableMap()
            existing.putAll(converted)
            semData[targetSemester] = existing
            classData[targetClass] = semData
            classData
        }
        _activeSemester.value = targetSemester
        if (targetClass.isNotBlank()) _activeClass.value = targetClass
        syncActiveRemarks()
        autoSave()
    }

    fun suggestLibraryName(): String {
        val clazz = _activeClass.value
        val sem = _activeSemester.value
        val count = _activeRemarks.value.size
        val parts = listOfNotNull(
            clazz.ifBlank { null },
            sem.takeIf { it.isNotBlank() },
            if (count > 0) "${count}mon" else null
        )
        return if (parts.isNotEmpty()) parts.joinToString("_") else _libraryName.value
    }

    fun addSubject(subject: String, gradeValues: List<String> = ExcelKeywords.GRADE_VALUES) {
        if (subject.isBlank()) return
        updateRemarksByClass { data ->
            val clazz = _activeClass.value
            val semester = _activeSemester.value
            if (clazz.isEmpty() || semester.isEmpty()) return@updateRemarksByClass data
            val classData = data[clazz]?.toMutableMap() ?: mutableMapOf()
            val semData = classData[semester]?.toMutableMap() ?: mutableMapOf()
            if (!semData.containsKey(subject)) {
                semData[subject] = gradeValues.associateWith { "" }
            }
            classData[semester] = semData
            data + (clazz to classData)
        }
        autoSave()
    }

    fun deleteSubject(subject: String) {
        updateRemarksByClass { data ->
            val clazz = _activeClass.value
            val semester = _activeSemester.value
            if (clazz.isEmpty() || semester.isEmpty()) return@updateRemarksByClass data
            val classData = data[clazz]?.toMutableMap() ?: return@updateRemarksByClass data
            val semData = classData[semester]?.toMutableMap() ?: return@updateRemarksByClass data
            classData[semester] = semData - subject
            data + (clazz to classData)
        }
        _sheetMapping.update { mapping ->
            mapping.mapValues { (_, config) ->
                if (config.subject == subject) {
                    config.copy(subject = _availableSubjects.value.firstOrNull() ?: "")
                } else {
                    config
                }
            }
        }
        autoSave()
    }

    fun updateRemark(subject: String, grade: String, text: String) {
        updateRemarksByClass { data ->
            val clazz = _activeClass.value
            val semester = _activeSemester.value
            if (clazz.isEmpty() || semester.isEmpty()) return@updateRemarksByClass data
            val classData = data[clazz]?.toMutableMap() ?: mutableMapOf()
            val semData = classData[semester]?.toMutableMap() ?: mutableMapOf()
            val subjectMap = semData[subject]?.toMutableMap() ?: mutableMapOf()
            subjectMap[grade] = text
            semData[subject] = subjectMap
            classData[semester] = semData
            data + (clazz to classData)
        }
        autoSave()
    }

    fun appendFromClipboard(subject: String, grade: String, clipboardText: String) {
        val current = _activeRemarks.value[subject]?.get(grade) ?: ""
        val newItems = clipboardText.split(Regex("[\\n\\r]+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (newItems.isEmpty()) return
        
        val existingItems = current.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        val combined = (existingItems + newItems).distinctBy { it.lowercase() }
        
        updateRemark(subject, grade, combined.joinToString("\n"))
        autoSave()
    }

    fun showFilePreview(uri: Uri, fileName: String) {
        _selectedFileName.value = fileName
        _inputUri.value = uri
        viewModelScope.launch {
            _filePreview.value = repository.parser.getFilePreview(uri, fileName)
        }
    }

    fun onFileSelected(uri: Uri, fileName: String) {
        _filePreview.value = null
        _selectedFileName.value = fileName
        _inputUri.value = uri
        viewModelScope.launch {
            try {
                val names = repository.getSheetNames(uri)
                _sheetNames.value = names

                val headers = repository.extractHeaders(uri)
                _sheetHeaders.value = headers.associateBy { it.sheetName }

                val (_, logs) = repository.parseExcelForPreview(uri, emptyMap(), emptyMap())
                _detectionLogs.value = logs

                val initialMapping = names.associateWith { name ->
                    val log = logs.find { it.sheetName == name }
                    val headerInfo = headers.find { it.sheetName == name }
                    val subject = SubjectDetector.detect(name)

                    val startRow = log?.headerRow?.let { it + 1 } ?: 8

                    val scoreColIdx = headerInfo?.columns?.firstOrNull { col ->
                        val nc = ExcelUtils.norm(col.text)
                        ExcelKeywords.GRADE_SCORE.any { nc.contains(it) }
                    }?.index ?: -1

                    val gradeColIdx = headerInfo?.columns?.firstOrNull { col ->
                        val nc = ExcelUtils.norm(col.text)
                        ExcelKeywords.GRADE_XL.any { nc.contains(it) }
                    }?.index ?: -1

                    val nameColIdx = headerInfo?.columns?.firstOrNull { col ->
                        val raw = col.text.trim().lowercase()
                        raw.contains("ho va ten") || raw.contains("ho ten")
                    }?.index ?: -1

                    val remarkColIdx = headerInfo?.columns?.firstOrNull { col ->
                        val nc = ExcelUtils.norm(col.text)
                        nc.contains("nhan xet")
                    }?.index ?: -1

                    val scoreCol = if (scoreColIdx >= 0) ExcelUtils.indexToColumnLetter(scoreColIdx) else (log?.ktCol ?: "F")
                    val gradeCol = if (gradeColIdx >= 0) ExcelUtils.indexToColumnLetter(gradeColIdx) else (log?.xlCol ?: "G")
                    val remarkCol = if (remarkColIdx >= 0) ExcelUtils.indexToColumnLetter(remarkColIdx) else (log?.remarkCol ?: "E")
                    val nameCol = if (nameColIdx >= 0) ExcelUtils.indexToColumnLetter(nameColIdx) else (log?.nameCol ?: "C")

                    val hasNlpcNhanXetColumn = headerInfo?.columns?.any { col ->
                        val nc = ExcelUtils.norm(col.text)
                        nc.contains("nhan xet") && ExcelKeywords.NLPC_SUB_ITEMS.any { nc.contains(it) }
                    } ?: false
                    val subItemCount = headerInfo?.columns?.count { col ->
                        val nc = ExcelUtils.norm(col.text)
                        ExcelKeywords.NLPC_SUB_ITEMS.any { nc.contains(it) }
                    } ?: 0
                    val nlpcMode = when {
                        hasNlpcNhanXetColumn -> NlpcMode.REMARK
                        subItemCount >= 2 -> NlpcMode.GRADE
                        else -> NlpcMode.NONE
                    }

                    SheetConfig(
                        subject = subject,
                        startRow = startRow,
                        startColumnLetter = scoreCol,
                        remarkColumnLetter = remarkCol,
                        nameColumnLetter = nameCol,
                        nameColumnIndex = nameColIdx,
                        scoreColumnIndex = scoreColIdx,
                        gradeColumnIndex = gradeColIdx,
                        remarkColumnIndex = remarkColIdx,
                        nlpcMode = nlpcMode
                    )
                }
                _sheetMapping.value = initialMapping
            } catch (e: Exception) {
                _uiState.value = ExcelUiState.Error("Loi khi doc file: ${e.message}")
            }
        }
    }

    fun updateSheetConfigWithIndices(sheetName: String, startRow: Int, nameColIdx: Int, gradeColIdx: Int, remarkColIdx: Int) {
        _sheetMapping.update { current ->
            val config = current[sheetName] ?: SheetConfig("Toan", startRow, "F", "E", "B", "")
            current + (sheetName to config.copy(
                startRow = startRow,
                nameColumnIndex = nameColIdx,
                gradeColumnIndex = gradeColIdx,
                remarkColumnIndex = remarkColIdx,
                nameColumnLetter = if (nameColIdx >= 0) ExcelUtils.indexToColumnLetter(nameColIdx) else config.nameColumnLetter,
                startColumnLetter = if (gradeColIdx >= 0) ExcelUtils.indexToColumnLetter(gradeColIdx) else config.startColumnLetter,
                remarkColumnLetter = if (remarkColIdx >= 0) ExcelUtils.indexToColumnLetter(remarkColIdx) else config.remarkColumnLetter
            ))
        }
    }

    fun parseToPreview(uri: Uri) {
        viewModelScope.launch {
            try {
                _uiState.value = ExcelUiState.Loading
                val processedRemarks = _activeRemarks.value.mapValues { (_, grades) ->
                    grades.mapValues { (_, remarkStr) ->
                        remarkStr.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                    }
                }
                val (rows, logs) = repository.parseExcelForPreview(uri, _sheetMapping.value, processedRemarks)
                _detectionLogs.value = logs
                
                if (rows.isEmpty()) {
                    _uiState.value = ExcelUiState.Error("Khong tim thay du lieu hoc sinh. Vui long kiem tra lai cau hinh cot/dong va ten Sheet.")
                } else {
                    _tableRows.value = rows
                    _uiState.value = ExcelUiState.Idle
                }
            } catch (e: Exception) {
                _uiState.value = ExcelUiState.Error("Loi khi doc file: ${e.message}")
            }
        }
    }

    fun updateRowCellValue(rowIndex: Int, sheetName: String, colIndex: Int, newValue: String) {
        _tableRows.update { rows ->
            rows.map { row ->
                if (row.rowIndex != rowIndex || row.sheetName != sheetName) return@map row
                val updated = row.rawCells.toMutableList()
                if (colIndex in updated.indices) updated[colIndex] = newValue
                
                val config = _sheetMapping.value[sheetName]
                var updatedName = row.studentName
                var updatedGrade = row.grade
                var updatedRemark = row.remark
                
                if (config != null) {
                    if (colIndex == config.nameColumnIndex) updatedName = newValue
                    if (colIndex == config.gradeColumnIndex) updatedGrade = newValue
                    if (colIndex == config.remarkColumnIndex) updatedRemark = newValue

                    val colHeader = _sheetHeaders.value[sheetName]?.columns?.find { it.index == colIndex }
                    val isScoreCol = (config.scoreColumnIndex == colIndex) || 
                                     (colHeader?.let { detectInputType(it, config) == CellInputType.SCORE } ?: false)
                    
                    var targetGradeIdx = config.gradeColumnIndex
                    if (targetGradeIdx < 0) {
                        targetGradeIdx = _sheetHeaders.value[sheetName]?.columns?.firstOrNull { 
                             val nc = ExcelUtils.norm(it.text)
                             ExcelKeywords.GRADE_XL.any { kw -> nc.contains(kw) }
                        }?.index ?: -1
                    }

                    if (isScoreCol && targetGradeIdx >= 0 && colIndex != targetGradeIdx) {
                        val score = newValue.toDoubleOrNull()
                        if (score != null) {
                            val autoGrade = when {
                                score >= 9 -> "T"
                                score >= 5 -> "H"
                                else -> "C"
                            }
                            while (updated.size <= targetGradeIdx) updated.add("")
                            updated[targetGradeIdx] = autoGrade
                            updatedGrade = autoGrade
                            
                            var targetRemarkIdx = config.remarkColumnIndex
                            if (targetRemarkIdx < 0) {
                                targetRemarkIdx = _sheetHeaders.value[sheetName]?.columns?.firstOrNull { 
                                     val nc = ExcelUtils.norm(it.text)
                                     ExcelKeywords.REMARK.any { kw -> nc.contains(kw) }
                                }?.index ?: -1
                            }

                            if (targetRemarkIdx >= 0) {
                                val currentRemark = updated.getOrElse(targetRemarkIdx) { "" }
                                if (currentRemark.isBlank()) {
                                    val bankStr = _activeRemarks.value[config.subject]?.get(autoGrade)
                                    if (!bankStr.isNullOrBlank()) {
                                        val options = bankStr.split("\n")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                        if (options.isNotEmpty()) {
                                            val randomRemark = options.random()
                                            while (updated.size <= targetRemarkIdx) updated.add("")
                                            updated[targetRemarkIdx] = randomRemark
                                            updatedRemark = randomRemark
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                row.copy(studentName = updatedName, grade = updatedGrade, remark = updatedRemark, rawCells = updated.toList())
            }
        }
    }

    // === Bulk operations ===

    fun fillColumn(sheetName: String, colIndex: Int, inputType: CellInputType, fillValue: String? = null) {
        val default = fillValue ?: when (inputType) {
            CellInputType.GRADE -> "H"
            CellInputType.NLPC -> "Đ"
            CellInputType.SCORE -> "5"
            else -> return
        }
        _tableRows.update { rows ->
            val config = _sheetMapping.value[sheetName]
            rows.map { row ->
                if (row.sheetName != sheetName) return@map row
                val cells = row.rawCells.toMutableList()
                val current = cells.getOrElse(colIndex) { "" }
                if (current.isBlank()) {
                    while (cells.size <= colIndex) cells.add("")
                    cells[colIndex] = default
                }
                
                var updatedGrade = row.grade
                if (config?.gradeColumnIndex == colIndex) updatedGrade = cells[colIndex]
                
                row.copy(grade = updatedGrade, rawCells = cells.toList())
            }
        }
    }

    fun randomizeColumn(sheetName: String, colIndex: Int, inputType: CellInputType = CellInputType.TEXT) {
        _tableRows.update { rows ->
            rows.map { row ->
                if (row.sheetName != sheetName) return@map row
                val config = _sheetMapping.value[sheetName] ?: return@map row
                val cells = row.rawCells.toMutableList()
                while (cells.size <= colIndex) cells.add("")

                val allOptions = if (inputType == CellInputType.NLPC) {
                    _snackbarEvent.tryEmit("Khong the random xep loai NLPC (T/D/C). Vui long nhap bang ban phim xep loai NLPC.")
                    return@map row
                } else if (inputType == CellInputType.REMARK_NLPC) {
                    val activeBank = _activeRemarks.value.entries
                        .filter { (_, grades) -> grades.containsKey("Đ") }
                        .flatMap { (_, grades) ->
                            grades.values.flatMap {
                                it.split("\n").map { s -> s.trim() }.filter { s -> s.isNotEmpty() }
                            }
                        }
                    if (activeBank.isEmpty()) {
                        _snackbarEvent.tryEmit("Vui long nap thu vien nhan xet NLPC truoc khi random")
                        return@map row
                    }
                    activeBank
                } else if (inputType == CellInputType.REMARK) {
                    val category = _sheetHeaders.value[sheetName]?.columns?.find { it.index == colIndex }?.text
                        ?: config.subject
                    val catBank = _activeRemarks.value[category]?.values?.flatMap {
                        it.split("\n").map { s -> s.trim() }.filter { s -> s.isNotEmpty() }
                    }
                    if (!catBank.isNullOrEmpty()) catBank else {
                        _activeRemarks.value.values.flatMap { grades ->
                            grades.values.flatMap {
                                it.split("\n").map { s -> s.trim() }.filter { s -> s.isNotEmpty() }
                            }
                        }.ifEmpty { null }
                    }
                } else {
                    val grade = row.grade
                    if (grade.isBlank()) return@map row
                    val subject = config.subject
                    _activeRemarks.value[subject]?.get(grade)
                        ?.split("\n")
                        ?.map { it.trim() }
                        ?.filter { it.isNotEmpty() }
                }

                if (allOptions.isNullOrEmpty()) {
                    return@map row
                }
                val value = allOptions.random()
                cells[colIndex] = value

                var updatedRemark = row.remark
                var updatedGrade = row.grade
                if (colIndex == config.remarkColumnIndex) updatedRemark = cells[colIndex]
                if (colIndex == config.gradeColumnIndex) updatedGrade = cells[colIndex]

                row.copy(remark = updatedRemark, grade = updatedGrade, rawCells = cells.toList())
            }
        }
    }

    fun clearColumn(sheetName: String, colIndex: Int) {
        _tableRows.update { rows ->
            rows.map { row ->
                if (row.sheetName != sheetName) return@map row
                val cells = row.rawCells.toMutableList()
                if (colIndex < cells.size) cells[colIndex] = ""
                
                val config = _sheetMapping.value[sheetName]
                var updatedGrade = row.grade
                var updatedRemark = row.remark
                if (config?.gradeColumnIndex == colIndex) updatedGrade = ""
                if (config?.remarkColumnIndex == colIndex) updatedRemark = ""
                
                row.copy(grade = updatedGrade, remark = updatedRemark, rawCells = cells.toList())
            }
        }
    }

    fun exportWithCurrentRemarks(inputUri: Uri, outputUri: Uri) {
        viewModelScope.launch {
            _uiState.value = ExcelUiState.Loading
            val result = repository.saveExcelWithRemarks(
                inputUri,
                outputUri,
                _sheetMapping.value,
                _tableRows.value
            )
            result.fold(
                onSuccess = {
                    _uiState.value = ExcelUiState.Success("Da xuat file thanh cong")
                },
                onFailure = { error ->
                    _uiState.value = ExcelUiState.Error(error.message ?: "Da xay ra loi khi xuat file")
                }
            )
        }
    }

    fun processFile(inputUri: Uri, outputUri: Uri) {
        viewModelScope.launch {
            _uiState.value = ExcelUiState.Loading
            
            val processedRemarks = _activeRemarks.value.mapValues { (_, grades) ->
                grades.mapValues { (_, remarkStr) ->
                    remarkStr.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                }
            }

            val result = repository.processExcelFile(
                inputUri, 
                outputUri, 
                _sheetMapping.value,
                processedRemarks,
                _teacherName.value
            )
            result.fold(
                onSuccess = {
                    _uiState.value = ExcelUiState.Success("Xu ly va luu file thanh cong!")
                },
                onFailure = { error ->
                    _uiState.value = ExcelUiState.Error(error.message ?: "Da xay ra loi khong xac dinh")
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = ExcelUiState.Idle
        _selectedFileName.value = null
        _inputUri.value = null
        _sheetNames.value = emptyList()
        _sheetMapping.value = emptyMap()
        _sheetHeaders.value = emptyMap()
        _tableRows.value = emptyList()
        _filePreview.value = null
    }

    fun clearPreviewData() {
        _tableRows.value = emptyList()
        _uiState.value = ExcelUiState.Idle
        _filePreview.value = null
    }

    suspend fun loadSession() {
        try {
            val session = repository.loadSession() ?: return

            _selectedFileName.value = session.selectedFileName.ifBlank { null }
            val uriStr = session.inputUri
            _inputUri.value = if (uriStr.isNotEmpty()) Uri.parse(uriStr) else null

            _tableRows.value = session.tableRows.map { rowJson ->
                StudentRow(
                    rowIndex = rowJson.rowIndex,
                    sheetName = rowJson.sheetName,
                    studentName = rowJson.studentName,
                    grade = rowJson.grade,
                    remark = rowJson.remark,
                    rawCells = rowJson.rawCells
                )
            }

            _sheetNames.value = session.sheetNames

            _sheetMapping.value = session.sheetMapping.mapValues { (_, cfg) ->
                SheetConfig(
                    subject = cfg.subject,
                    startRow = cfg.startRow,
                    startColumnLetter = cfg.startColumnLetter,
                    remarkColumnLetter = cfg.remarkColumnLetter,
                    nameColumnLetter = cfg.nameColumnLetter,
                    name2ColumnLetter = cfg.name2ColumnLetter,
                    nameColumnIndex = cfg.nameColumnIndex,
                    scoreColumnIndex = cfg.scoreColumnIndex,
                    gradeColumnIndex = cfg.gradeColumnIndex,
                    remarkColumnIndex = cfg.remarkColumnIndex
                )
            }

            _sheetHeaders.value = session.sheetHeaders.mapValues { (name, h) ->
                SheetHeaders(
                    sheetName = h.sheetName,
                    headerRow = h.headerRow,
                    columns = h.columns.map { col ->
                        ColumnHeader(
                            index = col.index,
                            letter = col.letter,
                            text = col.text
                        )
                    }
                )
            }

            _hasSavedSession.value = true
        } catch (e: Exception) {
            Log.e("ExcelViewModel", "Loi khi nap phien", e)
            _uiState.value = ExcelUiState.Error("Khong the nap phien lam viec")
        }
    }

    private fun buildRemarksLibrary(): RemarksLibraryJson {
        return RemarksLibraryJson(
            libraryName = _libraryName.value,
            classes = _remarksByClass.value,
            activeClass = _activeClass.value,
            activeSemester = _activeSemester.value
        )
    }

    // === NLPC Grade Session (xep loai NLPC) ===

    private val _nlpcGradeSessionAvailable = MutableStateFlow(false)
    val nlpcGradeSessionAvailable: StateFlow<Boolean> = _nlpcGradeSessionAvailable.asStateFlow()

    fun refreshNlpcGradeSessionState() {
        _nlpcGradeSessionAvailable.value = repository.hasNlpcGrades()
    }

    fun saveNlpcGradeSession(sessionName: String? = null) {
        viewModelScope.launch {
            try {
                val rows = _tableRows.value
                if (rows.isEmpty()) {
                    _snackbarEvent.tryEmit("Khong co du lieu de luu xep loai NLPC")
                    return@launch
                }
                val headers = _sheetHeaders.value
                val sheetNamesList = _sheetNames.value

                val nlpcColumnsBySheet = sheetNamesList.associate { name ->
                    val h = headers[name]
                    val cols = h?.columns?.filter { col ->
                        val nc = ExcelUtils.norm(col.text)
                        ExcelKeywords.NLPC_SUB_ITEMS.any { nc.contains(it) } ||
                        nc.contains("nang luc") || nc.contains("pham chat")
                    } ?: emptyList()
                    name to cols
                }

                val studentsData = rows.map { row ->
                    val sheetCols = nlpcColumnsBySheet[row.sheetName] ?: emptyList()
                    val grades = mutableMapOf<String, String>()
                    sheetCols.forEach { col ->
                        val gradeVal = row.rawCells.getOrElse(col.index) { "" }
                        if (gradeVal.isNotBlank() && listOf("T", "Đ", "C").contains(gradeVal.uppercase())) {
                            grades[col.text.trim()] = gradeVal.uppercase()
                        }
                    }
                    grades to row.studentName
                }.filter { it.first.isNotEmpty() }

                if (studentsData.isEmpty()) {
                    _snackbarEvent.tryEmit("Khong tim thay xep loai NLPC nao de luu")
                    return@launch
                }

                val session = NlpcGradeSessionJson(
                    sourceFileName = _selectedFileName.value ?: "",
                    sheetName = sheetNamesList.firstOrNull() ?: "",
                    sessionName = sessionName ?: _selectedFileName.value?.substringBeforeLast(".") ?: "NLPC",
                    students = studentsData.map { (grades, name) ->
                        val minGrade = listOf("C", "Đ", "T").firstOrNull { g -> grades.values.any { it == g } } ?: "Đ"
                        NlpcStudentJson(
                            name = name,
                            minGrade = minGrade,
                            grades = grades
                        )
                    }
                )

                repository.saveNlpcGrades(session)
                _nlpcGradeSessionAvailable.value = true
                _snackbarEvent.tryEmit("Da luu xep loai NLPC cua ${studentsData.size} hoc sinh")
            } catch (e: Exception) {
                Log.e("ExcelViewModel", "Loi luu xep loai NLPC", e)
                _snackbarEvent.tryEmit("Loi khi luu xep loai NLPC: ${e.message}")
            }
        }
    }

    private fun findNlpcClass(preferredClass: String?, preferredSemester: String?): Pair<String, String>? {
        if (preferredClass != null && preferredClass.isNotBlank() && preferredSemester != null && preferredSemester.isNotBlank()) {
            val subs = _remarksByClass.value[preferredClass]?.get(preferredSemester)
            if (subs != null && subs.any { it.value.containsKey("Đ") }) {
                return preferredClass to preferredSemester
            }
        }
        for ((cls, sems) in _remarksByClass.value) {
            for ((sem, subs) in sems) {
                if (subs.any { it.value.containsKey("Đ") }) {
                    return cls to sem
                }
            }
        }
        if (_activeRemarks.value.any { it.value.containsKey("Đ") }) {
            return _activeClass.value to _activeSemester.value
        }
        return null
    }

    fun autoRandomNlpcFromSession(targetClass: String? = null, targetSemester: String? = null) {
        viewModelScope.launch {
            try {
                val sessionData = repository.loadNlpcGrades() ?: run {
                    _snackbarEvent.tryEmit("Chua co session xep loai NLPC nao duoc luu")
                    return@launch
                }

                val (useClass, useSem) = findNlpcClass(targetClass, targetSemester) ?: run {
                    _snackbarEvent.tryEmit("Khong tim thay ngan hang nhan xet NLPC. Hay them mon NLPC trong tab NHAN XET NLPC truoc.")
                    return@launch
                }

                val sessionGrades = mutableMapOf<String, Pair<String, Map<String, String>>>()
                sessionData.students.forEach { student ->
                    sessionGrades[student.name] = student.minGrade to student.grades
                }

                val remarks = _remarksByClass.value[useClass]?.get(useSem) ?: emptyMap()

                val remarksByGrade = mapOf(
                    "T" to remarks.entries
                        .filter { (_, g) -> g.containsKey("Đ") }
                        .flatMap { (_, g) -> g["T"]?.split("\n")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList() },
                    "Đ" to remarks.entries
                        .filter { (_, g) -> g.containsKey("Đ") }
                        .flatMap { (_, g) -> g["Đ"]?.split("\n")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList() },
                    "C" to remarks.entries
                        .filter { (_, g) -> g.containsKey("Đ") }
                        .flatMap { (_, g) -> g["C"]?.split("\n")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList() }
                )

                if (remarksByGrade.values.all { it.isEmpty() }) {
                    _snackbarEvent.tryEmit("Ngan hang nhan xet NLPC trong o $useClass - $useSem. Hay them nhan xet cho mon NLPC.")
                    return@launch
                }

                val firstSheet = _sheetHeaders.value.entries.firstOrNull()?.value
                val isRemarkFile = firstSheet?.columns?.any { col ->
                    val nc = ExcelUtils.norm(col.text)
                    nc.contains("nhan xet ve") || nc.contains("nhan xet chung ve")
                } ?: false

                var randomCount = 0
                var skippedCount = 0

                _tableRows.update { rows ->
                    rows.map { row ->
                        val session = sessionGrades[row.studentName] ?: run { skippedCount++; return@map row }
                        val (minGrade, subjectGrades) = session
                        val cells = row.rawCells.toMutableList()

                        if (isRemarkFile) {
                            val opts = remarksByGrade[minGrade].orEmpty()
                            if (opts.isEmpty()) { skippedCount++; return@map row }

                            val targetCols = _sheetHeaders.value[row.sheetName]?.columns?.filter { col ->
                                val nc = ExcelUtils.norm(col.text)
                                nc.contains("nhan xet ve") ||
                                nc.contains("nhan xet chung ve") ||
                                ExcelKeywords.NLPC_SUB_ITEMS.any { nc.contains(it) }
                            } ?: emptyList()

                            if (targetCols.isEmpty()) { skippedCount++; return@map row }

                            val optsList = opts.toList()
                            targetCols.forEach { col ->
                                while (cells.size <= col.index) cells.add("")
                                cells[col.index] = if (optsList.size > 1) optsList.random() else optsList.first()
                            }
                            randomCount++
                            val firstRemarkIdx = targetCols.first().index
                            row.copy(remark = cells.getOrElse(firstRemarkIdx) { "" }, rawCells = cells.toList())
                        } else {
                            val subjectCols = _sheetHeaders.value[row.sheetName]?.columns?.filter { col ->
                                val nc = ExcelUtils.norm(col.text)
                                ExcelKeywords.NLPC_SUB_ITEMS.any { nc.contains(it) }
                            } ?: emptyList()
                            if (subjectCols.isEmpty()) { skippedCount++; return@map row }

                            subjectCols.forEach { col ->
                                val nc = ExcelUtils.norm(col.text)
                                val grade = subjectGrades.entries.firstOrNull { (key, _) ->
                                    val nk = ExcelUtils.norm(key)
                                    nc == nk || nc.contains(nk) || nk.contains(nc)
                                }?.value
                                if (grade != null) {
                                    while (cells.size <= col.index) cells.add("")
                                    cells[col.index] = grade
                                }
                            }
                            randomCount++
                            row.copy(rawCells = cells.toList())
                        }
                    }
                }

                val fileType = if (isRemarkFile) "nhan xet" else "xep loai"
                _snackbarEvent.tryEmit("Da nap $randomCount/${sessionGrades.size} hoc sinh ($fileType, $useClass - $useSem, ${remarks.size} mon NLPC)")
            } catch (e: Exception) {
                Log.e("ExcelViewModel", "Loi random NLPC tu session", e)
                _snackbarEvent.tryEmit("Loi: ${e.message}")
            }
        }
    }

    suspend fun loadNlpcGradeSession(): NlpcGradeSessionJson? = repository.loadNlpcGrades()

    fun deleteNlpcGradeSession() {
        viewModelScope.launch {
            try {
                repository.deleteNlpcGrades()
                _nlpcGradeSessionAvailable.value = false
                _snackbarEvent.tryEmit("Da xoa session xep loai NLPC")
            } catch (e: Exception) {
                Log.e("ExcelViewModel", "Loi xoa session NLPC", e)
                _snackbarEvent.tryEmit("Loi xoa session: ${e.message}")
            }
        }
    }

    fun getSemestersForClass(className: String): List<String> {
        return _remarksByClass.value[className]?.keys?.toList()?.sorted() ?: emptyList()
    }

    fun exportRemarksJson(): String {
        val library = buildRemarksLibrary()
        return AppMoshi.instance.adapter(RemarksLibraryJson::class.java).toJson(library)
    }

    fun importRemarksFromJson(jsonStr: String): Boolean {
        return try {
            val adapter = AppMoshi.instance.adapter(RemarksLibraryJson::class.java)
            val library = adapter.fromJson(jsonStr)
            if (library != null) {
                importRemarks(library)
                true
            } else false
        } catch (e: Exception) {
            Log.e("ExcelViewModel", "Loi import JSON", e)
            false
        }
    }

    fun importRemarks(library: RemarksLibraryJson) {
        try {
            _libraryName.value = library.libraryName

            if (library.classes.isNotEmpty()) {
                _remarksByClass.value = library.classes
                _activeClass.value = library.activeClass.ifBlank { library.classes.keys.firstOrNull() ?: "" }
                _activeSemester.value = library.activeSemester.ifBlank { "HK1" }
                syncActiveRemarks()
            } else {
                _remarksByClass.value = mapOf("Mac dinh" to mapOf("HK1" to emptyMap()))
                _activeClass.value = "Mac dinh"
                _activeSemester.value = "HK1"
                syncActiveRemarks()
            }
        } catch (e: Exception) {
            Log.e("ExcelViewModel", "Loi import remarks", e)
        }
    }
}
