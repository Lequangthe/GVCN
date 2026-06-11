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
import com.quangthe.gvcn.data.ExcelUtils
import com.quangthe.gvcn.data.FilePreview
import com.quangthe.gvcn.data.SheetConfig
import com.quangthe.gvcn.data.SheetHeaders
import com.quangthe.gvcn.data.StudentRow
import com.quangthe.gvcn.data.SubjectDetector
import com.quangthe.gvcn.data.detectInputType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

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

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredSubjects: StateFlow<List<String>> = combine(
        _availableSubjects, _searchQuery
    ) { subjects, query ->
        if (query.isBlank()) subjects
        else subjects.filter { it.contains(query, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // === Comment Libraries (NHẬN XÉT NLPC) ===
    private val _commentLibraries = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val commentLibraries: StateFlow<Map<String, List<String>>> = _commentLibraries.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _savedLibraries = MutableStateFlow<List<String>>(emptyList())
    val savedLibraries: StateFlow<List<String>> = _savedLibraries.asStateFlow()

    private val _filePreview = MutableStateFlow<FilePreview?>(null)
    val filePreview: StateFlow<FilePreview?> = _filePreview.asStateFlow()

    private val _tableRows = MutableStateFlow<List<StudentRow>>(emptyList())
    val tableRows: StateFlow<List<StudentRow>> = _tableRows.asStateFlow()

    private val _detectionLogs = MutableStateFlow<List<DetectionLog>>(emptyList())
    val detectionLogs: StateFlow<List<DetectionLog>> = _detectionLogs.asStateFlow()

    private val _sheetHeaders = MutableStateFlow<Map<String, SheetHeaders>>(emptyMap())
    val sheetHeaders: StateFlow<Map<String, SheetHeaders>> = _sheetHeaders.asStateFlow()

    private val _selectedRowIndex = MutableStateFlow<Int?>(null)
    val selectedRowIndex: StateFlow<Int?> = _selectedRowIndex.asStateFlow()

    private val _exportedUri = MutableStateFlow<Uri?>(null)
    val exportedUri: StateFlow<Uri?> = _exportedUri.asStateFlow()

    private val _hasSavedSession = MutableStateFlow(false)
    val hasSavedSession: StateFlow<Boolean> = _hasSavedSession.asStateFlow()

    init {
        refreshSavedLibraries()
        _hasSavedSession.value = repository.hasSession()
        viewModelScope.launch {
            repository.loadLastUsedLibrary()?.let { json ->
                importRemarksFromJson(json)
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
            _uiState.value = ExcelUiState.Error("Lớp \"$name\" đã tồn tại")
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
        val snapshot = exportRemarksJson()
        Log.d("AutoSave", "activeClass=${_activeClass.value}, classes=${_remarksByClass.value.keys}")
        viewModelScope.launch {
            repository.saveCurrentState(snapshot)
        }
    }

    private fun refreshSavedLibraries() {
        viewModelScope.launch {
            _savedLibraries.value = repository.getSavedLibraryNames()
        }
    }

    // === Comment Library CRUD (NHẬN XÉT NLPC tab) ===

    fun selectCategory(name: String?) {
        _selectedCategory.value = name
    }

    fun addCategory(name: String) {
        if (name.isBlank()) return
        if (_commentLibraries.value.containsKey(name)) {
            _uiState.value = ExcelUiState.Error("Thư mục \"$name\" đã tồn tại")
            return
        }
        _commentLibraries.update { it + (name to emptyList()) }
        autoSave()
    }

    fun deleteCategory(name: String) {
        _commentLibraries.update { it - name }
        if (_selectedCategory.value == name) _selectedCategory.value = null
        autoSave()
    }

    fun addCommentToCategory(category: String, content: String) {
        if (content.isBlank()) return
        _commentLibraries.update { data ->
            val comments = data[category]?.toMutableList() ?: return@update data
            comments.add(content.trim())
            data + (category to comments)
        }
        autoSave()
    }

    fun updateCommentInCategory(category: String, index: Int, content: String) {
        _commentLibraries.update { data ->
            val comments = data[category]?.toMutableList() ?: return@update data
            if (index in comments.indices) {
                comments[index] = content.trim()
            }
            data + (category to comments)
        }
        autoSave()
    }

    fun deleteCommentFromCategory(category: String, index: Int) {
        _commentLibraries.update { data ->
            val comments = data[category]?.toMutableList() ?: return@update data
            if (index in comments.indices) {
                comments.removeAt(index)
            }
            data + (category to comments)
        }
        autoSave()
    }

    fun pasteCommentsFromClipboard(category: String, clipboardText: String) {
        val lines = clipboardText.split(Regex("[\\n\\r]+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return
        _commentLibraries.update { data ->
            val comments = (data[category]?.toMutableList() ?: mutableListOf())
            comments.addAll(lines)
            data + (category to comments.distinctBy { it.lowercase() })
        }
        autoSave()
    }

    fun seedCommentLibraries() {
        val systemData = mapOf(
            "Nhận xét về năng lực" to listOf(
                "Có khả năng tự học và tự hoàn thành nhiệm vụ.",
                "Biết phối hợp tốt với bạn bè trong nhóm.",
                "Có tư duy sáng tạo, giải quyết vấn đề nhanh.",
                "Luôn chủ động trong các hoạt động học tập.",
                "Biết cách lập kế hoạch học tập cá nhân hiệu quả.",
                "Nắm vững kiến thức và kỹ năng cơ bản.",
                "Có tiến bộ rõ rệt trong việc tự quản lý thời gian.",
                "Biết chia sẻ và hỗ trợ bạn bè cùng tiến bộ.",
                "Có khả năng trình bày ý kiến rõ ràng, mạch lạc.",
                "Thực hiện tốt các yêu cầu của giáo viên.",
                "Biết tự đánh giá và sửa lỗi trong học tập.",
                "Có tinh thần cầu tiến, ham học hỏi.",
                "Xử lý tình huống linh hoạt trong giờ học.",
                "Biết vận dụng kiến thức vào thực tế cuộc sống.",
                "Có ý thức trách nhiệm cao với nhiệm vụ chung."
            ),
            "Tự chủ và tự học" to listOf(
                "Tự giác hoàn thành bài tập về nhà.",
                "Biết chuẩn bị đầy đủ đồ dùng học tập.",
                "Chủ động tìm kiếm sự trợ giúp khi cần thiết.",
                "Có thói quen tự đọc sách và tìm hiểu thêm.",
                "Biết tự kiểm tra kết quả bài làm của mình.",
                "Kiên trì vượt qua khó khăn trong học tập.",
                "Tự sắp xếp thời gian biểu hợp lý.",
                "Biết đặt mục tiêu học tập cho bản thân.",
                "Chủ động tham gia phát biểu xây dựng bài.",
                "Có ý thức tự rèn luyện các kỹ năng chưa tốt."
            ),
            "Giao tiếp và hợp tác" to listOf(
                "Lắng nghe và tôn trọng ý kiến của bạn.",
                "Biết cách diễn đạt ý tưởng một cách tự tin.",
                "Hòa đồng, thân thiện với tất cả bạn bè.",
                "Biết phân công và thực hiện tốt việc nhóm.",
                "Giao tiếp lịch sự, lễ phép với thầy cô.",
                "Sẵn sàng giúp đỡ bạn khi bạn gặp khó khăn.",
                "Biết thương lượng và giải quyết mâu thuẫn.",
                "Tích cực đóng góp ý kiến cho nhóm.",
                "Có kỹ năng làm việc nhóm rất hiệu quả.",
                "Luôn niềm nở và cởi mở trong giao tiếp."
            ),
            "GQVĐ và sáng tạo" to listOf(
                "Có nhiều ý tưởng mới lạ trong bài làm.",
                "Biết cách giải quyết vấn đề bằng nhiều cách.",
                "Hay đặt câu hỏi thắc mắc về bài học.",
                "Biết áp dụng công thức vào bài toán khó.",
                "Có khả năng quan sát và đúc kết tốt.",
                "Tìm ra cách giải ngắn gọn, thông minh.",
                "Biết liên hệ kiến thức cũ và mới.",
                "Tích cực tham gia các trò chơi trí tuệ.",
                "Có năng khiếu trong việc sáng tạo đồ dùng.",
                "Biết cách làm mới những nội dung quen thuộc."
            ),
            "Nhận xét về năng lực đặc thù" to listOf(
                "Nổi trội ở các môn khoa học và tự nhiên.",
                "Có năng khiếu đặc biệt về âm nhạc, mỹ thuật.",
                "Vận động tốt, tích cực trong giờ thể dục.",
                "Tiếp thu nhanh các kiến thức về công nghệ.",
                "Sử dụng thành thạo các thiết bị học tập.",
                "Có khả năng cảm thụ văn học rất tốt.",
                "Tư duy logic, tính toán chính xác.",
                "Yêu thích khám phá thế giới xung quanh.",
                "Có khả năng quan sát chi tiết rất tốt.",
                "Thực hiện các thao tác thực hành chuẩn xác."
            ),
            "Ngôn ngữ" to listOf(
                "Đọc to, rõ ràng, diễn cảm các bài tập đọc.",
                "Viết chữ đẹp, đúng mẫu, giữ vở sạch.",
                "Biết cách dùng từ đặt câu sinh động.",
                "Vốn từ phong phú, giao tiếp tự tin.",
                "Kể chuyện hay, hấp dẫn người nghe.",
                "Biết tóm tắt nội dung chính của bài.",
                "Viết đoạn văn mạch lạc, đúng ngữ pháp.",
                "Có khả năng ghi nhớ từ mới nhanh.",
                "Biết sử dụng các biện pháp tu từ cơ bản.",
                "Luôn có ý thức rèn luyện kỹ năng viết."
            ),
            "Tính toán" to listOf(
                "Thực hiện các phép tính nhanh và chính xác.",
                "Nắm vững bảng cửu chương và các quy tắc.",
                "Giải bài toán có lời văn mạch lạc.",
                "Có kỹ năng ước lượng kết quả khá tốt.",
                "Nhận biết tốt các hình khối không gian.",
                "Biết cách đọc và phân tích số liệu.",
                "Tính toán cẩn thận, ít sai sót.",
                "Yêu thích các con số và hình học.",
                "Giải được các bài toán đố ở mức độ khó.",
                "Có tư duy nhạy bén trong toán học."
            ),
            "Khoa học" to listOf(
                "Yêu thích khám phá thiên nhiên và vũ trụ.",
                "Nhớ tốt các kiến thức về môi trường sống.",
                "Tích cực tham gia các thí nghiệm khoa học.",
                "Có ý thức bảo vệ môi trường xanh.",
                "Biết quan sát và giải thích các hiện tượng.",
                "Nắm vững các bộ phận của cơ thể người.",
                "Có thói quen vệ sinh cá nhân tốt.",
                "Biết cách chăm sóc cây xanh và vật nuôi.",
                "Hay tìm hiểu về các phát minh khoa học.",
                "Có kiến thức thực tế về thế giới xung quanh."
            ),
            "Thẩm mĩ" to listOf(
                "Vẽ tranh sinh động, phối màu hài hòa.",
                "Hát đúng nhạc, đúng lời, tự tin biểu diễn.",
                "Biết thưởng thức cái đẹp trong cuộc sống.",
                "Sáng tạo trong các bài thủ công, cắt dán.",
                "Yêu thích nghệ thuật và các hoạt động văn hóa.",
                "Có khả năng cảm thụ âm nhạc tốt.",
                "Biết cách trang trí góc học tập đẹp mắt.",
                "Năng nổ tham gia các hội thi văn nghệ.",
                "Có đôi bàn tay khéo léo trong tạo hình.",
                "Biết nhận xét và trân trọng sản phẩm của bạn."
            ),
            "Thể chất" to listOf(
                "Nhanh nhẹn, bền bỉ trong các bài tập.",
                "Thực hiện đúng các động tác thể dục.",
                "Yêu thích vận động và các trò chơi dân gian.",
                "Có tinh thần đồng đội cao trong thi đấu.",
                "Biết cách tự bảo vệ mình khi vận động.",
                "Thể lực tốt, luôn tràn đầy năng lượng.",
                "Tuân thủ nghiêm túc nội quy giờ học.",
                "Có kỹ năng phối hợp tay chân linh hoạt.",
                "Tích cực tham gia các câu lạc bộ thể thao.",
                "Biết rèn luyện thân thể hàng ngày."
            ),
            "Công nghệ" to listOf(
                "Sử dụng dụng cụ học tập an toàn, đúng cách.",
                "Hiểu biết về các loại vật liệu thông dụng.",
                "Tự tay làm được các sản phẩm đơn giản.",
                "Có ý thức tiết kiệm trong thực hành.",
                "Thích tìm hiểu về các máy móc cơ khí.",
                "Lắp ráp mô hình kỹ thuật chính xác.",
                "Biết cách bảo quản đồ dùng cá nhân.",
                "Có tư duy thiết kế và chế tạo tốt.",
                "Ham học hỏi các quy trình công nghệ.",
                "Biết vận dụng kiến thức vào việc nhà."
            ),
            "Tin học" to listOf(
                "Thao tác chuột và bàn phím thành thạo.",
                "Sử dụng được các phần mềm học tập cơ bản.",
                "Có ý thức bảo vệ máy tính và dữ liệu.",
                "Biết cách tìm kiếm thông tin đơn giản.",
                "Tiếp thu nhanh các khái niệm về lập trình.",
                "Yêu thích khám phá các ứng dụng mới.",
                "Thực hiện tốt các bài tập vẽ trên máy.",
                "Biết cách tắt mở máy đúng quy trình.",
                "Có kỹ năng soạn thảo văn bản cơ bản.",
                "Luôn tò mò về sự phát triển của công nghệ."
            ),
            "Nhận xét về phẩm chất" to listOf(
                "Luôn trung thực, thẳng thắn trong học tập.",
                "Lễ phép với người lớn, hòa nhã với bạn.",
                "Có ý thức bảo vệ của công và môi trường.",
                "Biết quan tâm và giúp đỡ mọi người.",
                "Chăm chỉ, chịu khó trong mọi công việc.",
                "Có trách nhiệm cao với nhiệm vụ được giao.",
                "Luôn đúng giờ và chấp hành tốt nội quy.",
                "Có tấm lòng nhân ái, biết sẻ chia.",
                "Yêu gia đình, thầy cô và bạn bè.",
                "Sống giản dị, ngăn nắp và sạch sẽ."
            ),
            "Yêu nước" to listOf(
                "Kính trọng các anh hùng dân tộc.",
                "Yêu quý và tự hào về quê hương mình.",
                "Tích cực tham gia các hoạt động cộng đồng.",
                "Có ý thức bảo vệ danh lam thắng cảnh.",
                "Thuộc lòng các bài hát về tổ quốc.",
                "Thích tìm hiểu về lịch sử văn hóa Việt.",
                "Có hành động thiết thực bảo vệ môi trường.",
                "Tôn trọng quốc kỳ và quốc ca.",
                "Luôn mong muốn đóng góp cho quê hương.",
                "Biết trân trọng các giá trị truyền thống."
            ),
            "Nhân ái" to listOf(
                "Biết tha lỗi và cảm thông cho bạn.",
                "Thường xuyên giúp đỡ người gặp khó khăn.",
                "Tôn trọng sự khác biệt của mỗi người.",
                "Biết lắng nghe và thấu hiểu tâm tư bạn.",
                "Tích cực tham gia các phong trào từ thiện.",
                "Luôn yêu thương và chăm sóc động vật.",
                "Biết nói lời cảm ơn và xin lỗi đúng lúc.",
                "Hành xử lịch thiệp, văn minh.",
                "Luôn mang lại niềm vui cho mọi người xung quanh.",
                "Biết trân trọng tình bạn và tình thầy trò."
            ),
            "Chăm chỉ" to listOf(
                "Cần cù trong học tập và rèn luyện.",
                "Chưa bao giờ bỏ bê bài vở.",
                "Luôn cố gắng hoàn thành việc khó.",
                "Tích cực làm việc nhà giúp cha mẹ.",
                "Chăm sóc tốt cho các đồ dùng cá nhân.",
                "Ham học hỏi và tìm hiểu kiến thức mới.",
                "Kiên trì tập luyện thể dục thể thao.",
                "Tự giác tham gia các hoạt động của trường.",
                "Luôn có ý thức tự vươn lên.",
                "Có thói quen đọc sách mỗi ngày."
            ),
            "Trung thực" to listOf(
                "Không quay cóp, không chép bài bạn.",
                "Biết nhận lỗi khi mình làm sai.",
                "Luôn nói đúng sự thật trong mọi việc.",
                "Không tự ý lấy đồ của người khác.",
                "Sòng phẳng và công bằng với mọi người.",
                "Giữ đúng lời hứa với thầy cô và bạn bè.",
                "Bảo vệ lẽ phải và sự công bằng.",
                "Trả lại đồ rơi cho người bị mất.",
                "Thật thà trong việc tự đánh giá bản thân.",
                "Được mọi người tin tưởng và yêu quý."
            ),
            "Trách nhiệm" to listOf(
                "Hoàn thành tốt nhiệm vụ được giao phó.",
                "Có ý thức bảo vệ vệ sinh lớp học.",
                "Tự giác chấp hành luật giao thông.",
                "Biết tiết kiệm điện, nước trong trường.",
                "Có tinh thần tự quản rất tốt.",
                "Nhắc nhở bạn bè cùng thực hiện nội quy.",
                "Biết bảo quản sách vở và đồ dùng.",
                "Sẵn sàng nhận nhiệm vụ khó khăn.",
                "Có ý thức xây dựng tập thể vững mạnh.",
                "Chịu trách nhiệm về hành vi của bản thân."
            )
        )
        _commentLibraries.value = systemData
        autoSave()
    }

    fun saveLibraryToApp() {
        val name = _libraryName.value.trim()
        if (name.isBlank()) {
            _uiState.value = ExcelUiState.Error("Vui lòng nhập tên thư viện")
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
            _uiState.value = ExcelUiState.Error("Không có nhận xét nào để lưu")
            return
        }
        viewModelScope.launch {
            val existing = repository.getSavedLibraryNames()
            if (name in existing) {
                _uiState.value = ExcelUiState.Error("Thư viện \"$name\" đã tồn tại. Hãy đặt tên khác hoặc xoá thư viện cũ.")
                return@launch
            }
            val json = exportRemarksJson()
            repository.saveLibraryLocally(_libraryName.value, json)
            refreshSavedLibraries()
            _uiState.value = ExcelUiState.Success("Đã lưu thư viện \"$name\"")
        }
    }

    fun loadLibraryFromApp(name: String) {
        viewModelScope.launch {
            val json = repository.loadLibraryLocally(name)
            if (json != null) {
                importRemarksFromJson(json)
                autoSave()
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
    fun updateTeacherName(name: String) { 
        _teacherName.value = name 
        autoSave()
    }

    fun getAvailableSampleSubjects(): List<String> =
        repository.getSampleBank().keys.toList().sorted()

    fun loadSampleSubjects() = loadSampleSubjects(getAvailableSampleSubjects().toSet())

    fun loadSampleSubjects(selectedSubjects: Set<String>) {
        if (selectedSubjects.isEmpty()) {
            _uiState.value = ExcelUiState.Error("Chưa chọn môn nào")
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
            if (count > 0) "${count}môn" else null
        )
        return if (parts.isNotEmpty()) parts.joinToString("_") else _libraryName.value
    }

    fun addSubject(subject: String) {
        if (subject.isBlank()) return
        updateRemarksByClass { data ->
            val clazz = _activeClass.value
            val semester = _activeSemester.value
            if (clazz.isEmpty() || semester.isEmpty()) return@updateRemarksByClass data
            val classData = data[clazz]?.toMutableMap() ?: mutableMapOf()
            val semData = classData[semester]?.toMutableMap() ?: mutableMapOf()
            if (!semData.containsKey(subject)) {
                semData[subject] = ExcelKeywords.GRADE_VALUES.associateWith { "" }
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
            val names = repository.getSheetNames(uri)
            _sheetNames.value = names

            val headers = repository.extractHeaders(uri)
            _sheetHeaders.value = headers.associateBy { it.sheetName }
            headers.forEach { sh ->
                Log.d("Headers", "Sheet [${sh.sheetName}] (row ${sh.headerRow}): ${
                    sh.columns.joinToString(", ") { "${it.letter}:${it.text}" }
                }")
            }

            // Tự động nhận diện cấu hình ban đầu
            val (_, logs) = repository.parseExcelForPreview(uri, emptyMap(), emptyMap())
            _detectionLogs.value = logs

            val initialMapping = names.associateWith { name ->
                val log = logs.find { it.sheetName == name }
                val headerInfo = headers.find { it.sheetName == name }
                val subject = SubjectDetector.detect(name)

                val startRow = log?.headerRow?.let { it + 1 } ?: 8
                
                // Nhận diện cột Score (Điểm) và Grade (Xếp loại)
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
                    raw.contains("họ và tên") || raw.contains("họ tên")
                }?.index ?: -1

                val remarkColIdx = headerInfo?.columns?.firstOrNull { col ->
                    val nc = ExcelUtils.norm(col.text)
                    nc.contains("nhận xét")
                }?.index ?: -1
                
                val scoreCol = if (scoreColIdx >= 0) ExcelUtils.indexToColumnLetter(scoreColIdx) else (log?.ktCol ?: "F")
                val gradeCol = if (gradeColIdx >= 0) ExcelUtils.indexToColumnLetter(gradeColIdx) else (log?.xlCol ?: "G")
                val remarkCol = if (remarkColIdx >= 0) ExcelUtils.indexToColumnLetter(remarkColIdx) else (log?.remarkCol ?: "E")
                val nameCol = if (nameColIdx >= 0) ExcelUtils.indexToColumnLetter(nameColIdx) else (log?.nameCol ?: "C")

                SheetConfig(
                    subject = subject,
                    startRow = startRow,
                    startColumnLetter = scoreCol, // Cột điểm
                    remarkColumnLetter = remarkCol,
                    nameColumnLetter = nameCol,
                    nameColumnIndex = nameColIdx,
                    scoreColumnIndex = scoreColIdx,
                    gradeColumnIndex = gradeColIdx,
                    remarkColumnIndex = remarkColIdx
                )
            }
            _sheetMapping.value = initialMapping
        }
    }

    fun updateSheetSubject(sheetName: String, subject: String) {
        _sheetMapping.update { current ->
            val config = current[sheetName] ?: SheetConfig(subject, 8, "F", "E")
            current + (sheetName to config.copy(subject = subject))
        }
    }

    fun updateSheetConfig(sheetName: String, startRow: Int, startCol: String, remarkCol: String, nameCol: String, name2Col: String = "") {
        _sheetMapping.update { current ->
            val config = current[sheetName] ?: SheetConfig("Toán", 8, "F", "E", "B", "")
            current + (sheetName to config.copy(
                startRow = startRow, 
                startColumnLetter = startCol, 
                remarkColumnLetter = remarkCol,
                nameColumnLetter = nameCol,
                name2ColumnLetter = name2Col
            ))
        }
    }

    fun updateSheetConfigWithIndices(sheetName: String, startRow: Int, nameColIdx: Int, gradeColIdx: Int, remarkColIdx: Int) {
        _sheetMapping.update { current ->
            val config = current[sheetName] ?: SheetConfig("Toán", startRow, "F", "E", "B", "")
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

    fun getAvailableSubjects() = _activeRemarks.value.keys.toList().sorted()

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
                    _uiState.value = ExcelUiState.Error("Không tìm thấy dữ liệu học sinh. Vui lòng kiểm tra lại cấu hình cột/dòng và tên Sheet.")
                } else {
                    _tableRows.value = rows
                    _uiState.value = ExcelUiState.Idle
                }
            } catch (e: Exception) {
                _uiState.value = ExcelUiState.Error("Lỗi khi đọc file: ${e.message}")
                Log.e("ExcelViewModel", "Lỗi parse", e)
            }
        }
    }

    fun randomizeRow(rowIndex: Int, sheetName: String) {
        val currentRow = _tableRows.value.find { it.rowIndex == rowIndex && it.sheetName == sheetName } ?: return
        if (currentRow.grade.isEmpty()) return
        
        val sheetConfig = _sheetMapping.value[sheetName] ?: return
        val subject = sheetConfig.subject
        val subjectBank = _activeRemarks.value[subject]?.mapValues { (_, text) ->
            text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        }
        val remarkList = subjectBank?.get(currentRow.grade)
        if (!remarkList.isNullOrEmpty()) {
            val newRemark = remarkList.random()
            _tableRows.update { rows ->
                rows.map {
                    if (it.rowIndex == rowIndex && it.sheetName == sheetName) {
                        val updatedCells = it.rawCells.toMutableList()
                        val rcIdx = sheetConfig.remarkColumnIndex
                        if (rcIdx in updatedCells.indices) updatedCells[rcIdx] = newRemark
                        it.copy(remark = newRemark, rawCells = updatedCells.toList())
                    } else it
                }
            }
            _selectedRowIndex.value = rowIndex
        }
    }

    fun randomizeAll(sheetName: String? = null) {
        _tableRows.update { rows ->
            rows.map { row ->
                if (sheetName != null && row.sheetName != sheetName) return@map row

                val sheetConfig = _sheetMapping.value[row.sheetName]
                val subject = sheetConfig?.subject
                val subjectBank = _activeRemarks.value[subject]?.mapValues { (_, text) ->
                    text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                }
                val remarkList = subjectBank?.get(row.grade)
                if (!remarkList.isNullOrEmpty()) {
                    val newRemark = remarkList.random()
                    val updatedCells = row.rawCells.toMutableList()
                    val rcIdx = sheetConfig?.remarkColumnIndex ?: -1
                    if (rcIdx in updatedCells.indices) updatedCells[rcIdx] = newRemark
                    row.copy(remark = newRemark, rawCells = updatedCells.toList())
                } else {
                    row
                }
            }
        }
    }

    fun updateStudentGrade(rowIndex: Int, sheetName: String, newGrade: String) {
        _tableRows.update { rows ->
            rows.map { 
                if (it.rowIndex == rowIndex && it.sheetName == sheetName) {
                    // Cập nhật xếp loại mới và tự động random nhận xét luôn
                    val sheetConfig = _sheetMapping.value[sheetName]
                    val subject = sheetConfig?.subject
                    val subjectBank = _activeRemarks.value[subject]?.mapValues { (_, text) ->
                        text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                    }
                    val remarkList = subjectBank?.get(newGrade)
                    val newRemark = remarkList?.randomOrNull() ?: ""
                    it.copy(grade = newGrade, remark = newRemark)
                } else it 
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

                    // Tự động xếp loại khi nhập điểm (SCORE)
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
                            
                            // Tự động điền nhận xét nếu cột nhận xét đang trống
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

    fun pasteColumn(sheetName: String, colIndex: Int, clipboardText: String) {
        val lines = clipboardText.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return
        _tableRows.update { rows ->
            val targetRows = rows.filter { it.sheetName == sheetName }
            rows.map { row ->
                if (row.sheetName != sheetName) return@map row
                val pos = targetRows.indexOfFirst { it.rowIndex == row.rowIndex && it.sheetName == row.sheetName }
                if (pos < 0 || pos >= lines.size) return@map row
                val cells = row.rawCells.toMutableList()
                while (cells.size <= colIndex) cells.add("")
                cells[colIndex] = lines[pos]
                
                val config = _sheetMapping.value[sheetName]
                var updatedGrade = row.grade
                var updatedRemark = row.remark
                if (config?.gradeColumnIndex == colIndex) updatedGrade = cells[colIndex]
                if (config?.remarkColumnIndex == colIndex) updatedRemark = cells[colIndex]
                
                row.copy(grade = updatedGrade, remark = updatedRemark, rawCells = cells.toList())
            }
        }
    }

    fun copyColumnTo(sheetName: String, sourceColIndex: Int, targetColIndices: List<Int>) {
        _tableRows.update { rows ->
            rows.map { row ->
                if (row.sheetName != sheetName) return@map row
                val sourceValue = row.rawCells.getOrElse(sourceColIndex) { "" }
                val cells = row.rawCells.toMutableList()
                targetColIndices.forEach { targetIdx ->
                    while (cells.size <= targetIdx) cells.add("")
                    cells[targetIdx] = sourceValue
                }
                
                val config = _sheetMapping.value[sheetName]
                var updatedGrade = row.grade
                var updatedRemark = row.remark
                if (targetColIndices.contains(config?.gradeColumnIndex)) updatedGrade = sourceValue
                if (targetColIndices.contains(config?.remarkColumnIndex)) updatedRemark = sourceValue
                
                row.copy(grade = updatedGrade, remark = updatedRemark, rawCells = cells.toList())
            }
        }
    }

    fun randomizeColumn(sheetName: String, colIndex: Int) {
        val tag = "RandomizeColumn"
        _tableRows.update { rows ->
            rows.map { row ->
                if (row.sheetName != sheetName) return@map row
                val config = _sheetMapping.value[sheetName] ?: return@map row
                val subject = config.subject
                val grade = row.grade
                if (grade.isBlank()) {
                    Log.d(tag, "Row ${row.rowIndex} - Grade empty, skip")
                    return@map row
                }
                Log.d(tag, "Row ${row.rowIndex} - Grade: $grade, Subject: $subject")
                val bank = _activeRemarks.value[subject]?.get(grade)
                    ?.split("\n")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                Log.d(tag, "Remark list for grade '$grade': $bank")
                if (bank.isNullOrEmpty()) {
                    Log.w(tag, "No remark found for grade '$grade' in subject '$subject'")
                    return@map row
                }
                val cells = row.rawCells.toMutableList()
                while (cells.size <= colIndex) cells.add("")
                val newValue = bank.random()
                cells[colIndex] = newValue
                
                var updatedRemark = row.remark
                var updatedGrade = row.grade
                if (colIndex == config.remarkColumnIndex) updatedRemark = newValue
                if (colIndex == config.gradeColumnIndex) updatedGrade = newValue
                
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
                    _uiState.value = ExcelUiState.Success("Đã xuất file thành công")
                },
                onFailure = { error ->
                    _uiState.value = ExcelUiState.Error(error.message ?: "Đã xảy ra lỗi khi xuất file")
                }
            )
        }
    }

    fun exportToDownloads() {
        viewModelScope.launch {
            val inputUri = _inputUri.value ?: return@launch
            val originalName = _selectedFileName.value ?: "KetQua.xlsx"
            val extension = if (originalName.lowercase().endsWith(".xls")) ".xls" else ".xlsx"
            val baseName = if (originalName.contains(".")) originalName.substringBeforeLast(".") else originalName
            val outputFileName = "${baseName}_da_co_cauNX$extension"

            _uiState.value = ExcelUiState.Loading
            val result = repository.saveToDownloads(
                inputUri,
                outputFileName,
                _sheetMapping.value,
                _tableRows.value
            )
            
            result.fold(
                onSuccess = { uri ->
                    _uiState.value = ExcelUiState.Success("Đã xuất file thành công")
                    _exportedUri.value = uri
                },
                onFailure = { error ->
                    _uiState.value = ExcelUiState.Error(error.message ?: "Lỗi khi lưu file")
                }
            )
        }
    }

    fun clearExportedUri() {
        _exportedUri.value = null
    }

    fun processFile(inputUri: Uri, outputUri: Uri) {
        viewModelScope.launch {
            _uiState.value = ExcelUiState.Loading
            
            val processedRemarks = _activeRemarks.value.mapValues { (_, grades) ->
                grades.mapValues { (_, remarkStr) ->
                    remarkStr.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                }
            }

            Log.d("DEBUG", "=== GỌI processExcelFile ===")
            Log.d("DEBUG", "sheetConfigs: $_sheetMapping.value")
            val result = repository.processExcelFile(
                inputUri, 
                outputUri, 
                _sheetMapping.value,
                processedRemarks,
                _teacherName.value
            )
            result.fold(
                onSuccess = {
                    _uiState.value = ExcelUiState.Success("Xử lý và lưu file thành công!")
                },
                onFailure = { error ->
                    _uiState.value = ExcelUiState.Error(error.message ?: "Đã xảy ra lỗi không xác định")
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
        _selectedRowIndex.value = null
        _filePreview.value = null
    }

    fun clearPreviewData() {
        _tableRows.value = emptyList()
        _selectedRowIndex.value = null
        _uiState.value = ExcelUiState.Idle
        _filePreview.value = null
    }

    fun saveSession() {
        viewModelScope.launch {
            try {
                val root = JSONObject()
                root.put("selectedFileName", _selectedFileName.value ?: "")
                root.put("inputUri", _inputUri.value?.toString() ?: "")

                val rowsArr = org.json.JSONArray()
                _tableRows.value.forEach { row ->
                    val rowObj = JSONObject()
                    rowObj.put("rowIndex", row.rowIndex)
                    rowObj.put("sheetName", row.sheetName)
                    rowObj.put("studentName", row.studentName)
                    rowObj.put("grade", row.grade)
                    rowObj.put("remark", row.remark)
                    val cellsArr = org.json.JSONArray(row.rawCells)
                    rowObj.put("rawCells", cellsArr)
                    rowsArr.put(rowObj)
                }
                root.put("tableRows", rowsArr)

                val namesArr = org.json.JSONArray(_sheetNames.value)
                root.put("sheetNames", namesArr)

                val mappingObj = JSONObject()
                _sheetMapping.value.forEach { (name, config) ->
                    val cfgObj = JSONObject()
                    cfgObj.put("subject", config.subject)
                    cfgObj.put("startRow", config.startRow)
                    cfgObj.put("startColumnLetter", config.startColumnLetter)
                    cfgObj.put("remarkColumnLetter", config.remarkColumnLetter)
                    cfgObj.put("nameColumnLetter", config.nameColumnLetter)
                    cfgObj.put("name2ColumnLetter", config.name2ColumnLetter)
                    cfgObj.put("nameColumnIndex", config.nameColumnIndex)
                    cfgObj.put("scoreColumnIndex", config.scoreColumnIndex)
                    cfgObj.put("gradeColumnIndex", config.gradeColumnIndex)
                    cfgObj.put("remarkColumnIndex", config.remarkColumnIndex)
                    mappingObj.put(name, cfgObj)
                }
                root.put("sheetMapping", mappingObj)

                val headersObj = JSONObject()
                _sheetHeaders.value.forEach { (name, headers) ->
                    val hObj = JSONObject()
                    hObj.put("sheetName", headers.sheetName)
                    hObj.put("headerRow", headers.headerRow)
                    val colsArr = org.json.JSONArray()
                    headers.columns.forEach { col ->
                        val colObj = JSONObject()
                        colObj.put("index", col.index)
                        colObj.put("letter", col.letter)
                        colObj.put("text", col.text)
                        colsArr.put(colObj)
                    }
                    hObj.put("columns", colsArr)
                    headersObj.put(name, hObj)
                }
                root.put("sheetHeaders", headersObj)

                repository.saveSession(root.toString(4))
                _uiState.value = ExcelUiState.Success("Đã lưu phiên làm việc")
                _hasSavedSession.value = true
            } catch (e: Exception) {
                _uiState.value = ExcelUiState.Error("Lỗi khi lưu phiên: ${e.message}")
            }
        }
    }

    suspend fun loadSession() {
        try {
            val jsonStr = repository.loadSession() ?: return
            val root = JSONObject(jsonStr)

            _selectedFileName.value = root.optString("selectedFileName", "")
            val uriStr = root.optString("inputUri", "")
            _inputUri.value = if (uriStr.isNotEmpty()) Uri.parse(uriStr) else null

            val rowsArr = root.getJSONArray("tableRows")
            val rows = mutableListOf<StudentRow>()
            for (i in 0 until rowsArr.length()) {
                val rowObj = rowsArr.getJSONObject(i)
                val cellsArr = rowObj.getJSONArray("rawCells")
                val cells = (0 until cellsArr.length()).map { cellsArr.getString(it) }
                rows.add(StudentRow(
                    rowIndex = rowObj.getInt("rowIndex"),
                    sheetName = rowObj.getString("sheetName"),
                    studentName = rowObj.getString("studentName"),
                    grade = rowObj.optString("grade", ""),
                    remark = rowObj.optString("remark", ""),
                    rawCells = cells
                ))
            }
            _tableRows.value = rows

            val namesArr = root.getJSONArray("sheetNames")
            _sheetNames.value = (0 until namesArr.length()).map { namesArr.getString(it) }

            val mappingObj = root.getJSONObject("sheetMapping")
            val mapping = mutableMapOf<String, SheetConfig>()
            val mapKeys = mappingObj.keys()
            while (mapKeys.hasNext()) {
                val name = mapKeys.next()
                val cfgObj = mappingObj.getJSONObject(name)
                mapping[name] = SheetConfig(
                    subject = cfgObj.optString("subject", ""),
                    startRow = cfgObj.optInt("startRow", 0),
                    startColumnLetter = cfgObj.optString("startColumnLetter", ""),
                    remarkColumnLetter = cfgObj.optString("remarkColumnLetter", ""),
                    nameColumnLetter = cfgObj.optString("nameColumnLetter", ""),
                    name2ColumnLetter = cfgObj.optString("name2ColumnLetter", ""),
                    nameColumnIndex = cfgObj.optInt("nameColumnIndex", -1),
                    scoreColumnIndex = cfgObj.optInt("scoreColumnIndex", -1),
                    gradeColumnIndex = cfgObj.optInt("gradeColumnIndex", -1),
                    remarkColumnIndex = cfgObj.optInt("remarkColumnIndex", -1)
                )
            }
            _sheetMapping.value = mapping

            val headersObj = root.getJSONObject("sheetHeaders")
            val headers = mutableMapOf<String, SheetHeaders>()
            val headerKeys = headersObj.keys()
            while (headerKeys.hasNext()) {
                val name = headerKeys.next()
                val hObj = headersObj.getJSONObject(name)
                val colsArr = hObj.getJSONArray("columns")
                val cols = (0 until colsArr.length()).map { i ->
                    val colObj = colsArr.getJSONObject(i)
                    ColumnHeader(
                        index = colObj.getInt("index"),
                        letter = colObj.getString("letter"),
                        text = colObj.getString("text")
                    )
                }
                headers[name] = SheetHeaders(
                    sheetName = hObj.optString("sheetName", name),
                    headerRow = hObj.optInt("headerRow", 0),
                    columns = cols
                )
            }
            _sheetHeaders.value = headers
            headers.forEach { (name, sh) ->
                Log.d("Headers", "Session load — Sheet [$name] (row ${sh.headerRow}): ${
                    sh.columns.joinToString(", ") { "${it.letter}:${it.text}" }
                }")
            }

            _hasSavedSession.value = true
        } catch (e: Exception) {
            Log.e("ExcelViewModel", "Lỗi khi nạp phiên", e)
            _uiState.value = ExcelUiState.Error("Không thể nạp phiên làm việc")
        }
    }

    fun deleteSession() {
        _hasSavedSession.value = false
        clearPreviewData()
        viewModelScope.launch {
            repository.deleteSession()
        }
    }

    fun exportRemarksJson(): String {
        val root = JSONObject()
        root.put("libraryName", _libraryName.value)

        // Export comment libraries (NHẬN XÉT NLPC)
        val libsObj = JSONObject()
        _commentLibraries.value.forEach { (category, comments) ->
            val arr = org.json.JSONArray(comments)
            libsObj.put(category, arr)
        }
        root.put("commentLibraries", libsObj)

        val classesObj = JSONObject()
        _remarksByClass.value.forEach { (clazz, semesters) ->
            val semestersObj = JSONObject()
            semesters.forEach { (semester, subjects) ->
                val subjectsObj = JSONObject()
                subjects.forEach { (subject, grades) ->
                    val gradesObj = JSONObject()
                    grades.forEach { (grade, text) ->
                        gradesObj.put(grade, text)
                    }
                    subjectsObj.put(subject, gradesObj)
                }
                semestersObj.put(semester, subjectsObj)
            }
            classesObj.put(clazz, semestersObj)
        }
        root.put("classes", classesObj)
        root.put("activeClass", _activeClass.value)
        root.put("activeSemester", _activeSemester.value)
        return root.toString(4)
    }

    fun importRemarksFromJson(jsonStr: String): Boolean {
        return try {
            val root = JSONObject(jsonStr)
            if (root.has("libraryName")) {
                _libraryName.value = root.getString("libraryName")
            }

            // Import comment libraries (NHẬN XÉT NLPC)
            if (root.has("commentLibraries")) {
                val libsObj = root.getJSONObject("commentLibraries")
                val imported = mutableMapOf<String, List<String>>()
                val keys = libsObj.keys()
                while (keys.hasNext()) {
                    val category = keys.next()
                    val arr = libsObj.getJSONArray(category)
                    val comments = (0 until arr.length()).map { arr.getString(it) }
                    imported[category] = comments
                }
                _commentLibraries.value = imported
            }

            if (root.has("classes")) {
                val classesObj = root.getJSONObject("classes")
                val newData = mutableMapOf<String, Map<String, Map<String, Map<String, String>>>>()
                val classNames = classesObj.keys()
                while (classNames.hasNext()) {
                    val clazz = classNames.next()
                    val semestersObj = classesObj.getJSONObject(clazz)
                    val semesters = mutableMapOf<String, Map<String, Map<String, String>>>()
                    val semKeys = semestersObj.keys()
                    while (semKeys.hasNext()) {
                        val semester = semKeys.next()
                        val subjectsObj = semestersObj.getJSONObject(semester)
                        val subjects = mutableMapOf<String, Map<String, String>>()
                        val subKeys = subjectsObj.keys()
                        while (subKeys.hasNext()) {
                            val subject = subKeys.next()
                            val gradesObj = subjectsObj.getJSONObject(subject)
                            val grades = mutableMapOf<String, String>()
                            val gradeKeys = gradesObj.keys()
                            while (gradeKeys.hasNext()) {
                                val grade = gradeKeys.next()
                                grades[grade] = gradesObj.getString(grade)
                            }
                            subjects[subject] = grades
                        }
                        semesters[semester] = subjects
                    }
                    newData[clazz] = semesters
                }
                _remarksByClass.value = newData
                _activeClass.value = root.optString("activeClass", newData.keys.firstOrNull() ?: "")
                _activeSemester.value = root.optString("activeSemester", "HK1")
                syncActiveRemarks()
            } else {
                val remarksRoot = root.getJSONObject("remarks")
                val newActiveRemarks = mutableMapOf<String, Map<String, String>>()
                val subjects = remarksRoot.keys()
                while (subjects.hasNext()) {
                    val subject = subjects.next()
                    val subjectObj = remarksRoot.getJSONObject(subject)
                    val remarksMap = mutableMapOf<String, String>()
                    val grades = subjectObj.keys()
                    while (grades.hasNext()) {
                        val grade = grades.next()
                        remarksMap[grade] = subjectObj.getString(grade)
                    }
                    newActiveRemarks[subject] = remarksMap
                }
                _remarksByClass.value = mapOf("Mặc định" to mapOf("HK1" to newActiveRemarks))
                _activeClass.value = "Mặc định"
                _activeSemester.value = "HK1"
                syncActiveRemarks()
            }
            true
        } catch (e: Exception) {
            Log.e("ExcelViewModel", "Lỗi import JSON", e)
            false
        }
    }
}
