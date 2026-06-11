# EDU_CN — Project Guardrails for AI Agents

> **WARNING**: This is NOT the old "auto nx" project. It has been completely refactored.
> Package: `com.quangthe.gvcn` | App name: `EDU_CN`
> DO NOT reference `com.example.autonx` or `AutoNxTheme` — those no longer exist.

---

## 1. Package Structure — DO NOT MOVE/CREATE FILES ELSEWHERE

```
com.quangthe.gvcn/
├── MainActivity.kt              # Entry point — DON'T add logic here
├── data/
│   ├── Models.kt                # SheetConfig, StudentRow, DetectionLog, FilePreview, SheetInfo
│   ├── ExcelUtils.kt            # norm(), columnLetterToIndex(), getCellText() — STATELESS singleton
│   ├── ExcelKeywords.kt         # Keyword constants for column detection
│   ├── SubjectDetector.kt       # sheetName → subject mapping — STATELESS singleton
│   ├── ExcelParser.kt           # Parse Excel: header detection, grade reading
│   ├── ExcelWriter.kt           # Write Excel: save remarks, export to Downloads
│   ├── LibraryStorage.kt        # CRUD thư viện JSON in internal storage
│   ├── SampleBank.kt            # Hardcoded sample remarks (legacy, will move to assets)
│   └── ExcelRepository.kt       # THIN FACADE (51 lines) — composes all above
├── ui/
│   ├── navigation/
│   │   └── NavGraph.kt          # Navigation Compose — Screen sealed class
│   ├── screen/
│   │   ├── MainScreen.kt        # Library management + file selection + config
│   │   └── PreviewScreen.kt     # Preview table + export + session save/delete
│   ├── viewmodel/
│   │   └── ExcelViewModel.kt    # Single ViewModel (could split later)
│   └── theme/
│       ├── Theme.kt             # GVCNTheme() — DO NOT rename back to AutoNxTheme
│       ├── Color.kt
│       └── Type.kt
```

**🚫 NEVER** create files outside these directories.
**🚫 NEVER** reference `com.example.autonx` or `AutoNxTheme`.

---

## 2. CRITICAL — Data Class Locations

These data classes are **top-level** in `Models.kt`, NOT nested inside `ExcelRepository`:

```kotlin
// CORRECT import:
import com.quangthe.gvcn.data.SheetConfig
import com.quangthe.gvcn.data.StudentRow
import com.quangthe.gvcn.data.DetectionLog
import com.quangthe.gvcn.data.FilePreview
import com.quangthe.gvcn.data.SheetInfo

// WRONG (will NOT compile):
import com.quangthe.gvcn.data.ExcelRepository.SheetConfig  // ← NEVER do this
```

---

## 3. Navigation — DO NOT Use Manual State

The app uses **Navigation Compose** (`NavGraph.kt`), NOT `mutableStateOf`:

```kotlin
// CORRECT: navigate via navController
navController.navigate(Screen.Preview.route)

// WRONG: Never do this
var currentScreen by remember { mutableStateOf("main") }
```

**Routes** (defined in `Screen` sealed class):
- `Screen.Main` → `"main"`
- `Screen.Preview` → `"preview"`

---

## 4. ExcelRepository is a Facade — Don't Duplicate Logic

`ExcelRepository` is intentionally thin. All real logic is in:
- `ExcelParser` — parsing and detection
- `ExcelWriter` — writing and export
- `LibraryStorage` — JSON persistence
- `SampleBank` — sample data
- `SubjectDetector` — subject name mapping
- `ExcelUtils` — shared utility functions

**🚫 NEVER** add business logic directly to `ExcelRepository.kt`.
**🚫 NEVER** duplicate `SubjectDetector.detect()` logic — it exists in ONE place.

---

## 5. Subject Detection — Single Source of Truth

`SubjectDetector.detect(sheetName: String)` is the **ONLY** function for mapping sheet names to subjects.
Older code in `ExcelViewModel.onFileSelected()` used to have its own duplicate — it has been removed.
If you see another `when { n.contains("toan") -> ... }` somewhere, DELETE it and use `SubjectDetector.detect()`.

---

## 6. Keywords — Use ExcelKeywords Constants

Column detection uses constants from `ExcelKeywords.kt`:
- `ExcelKeywords.NAME_COMBINED` — for finding combined name column
- `ExcelKeywords.NAME_FIRST` / `ExcelKeywords.NAME_LAST` — for split name columns
- `ExcelKeywords.GRADE_XL` / `ExcelKeywords.GRADE_SCORE` — for grade/score columns
- `ExcelKeywords.REMARK` — for remark column
- `ExcelKeywords.SCORE_PRIORITIES` — for selecting best score column (CK2 > CK1 > CK > GK2 > GK1)
- `ExcelKeywords.GRADE_VALUES` — `listOf("T", "H", "C")`

**🚫 NEVER** hardcode strings like `"họ tên"`, `"xl"`, `"nx"` directly in parser logic — use `ExcelKeywords`.

---

## 7. Library JSON Format (v2 with Class/Semester)


-{
 - "libraryName": "Thư viện của tôi",
 - "classes": {
 -   "4A1": {
 -     "HK1": {
  -      "Toán": { "T": "câu NX...\ncâu NX...", "H": "...", "C": "..." },
  -      "Tiếng Việt": { ... }
   -   },
  -    "HK2": { ... }
 -   }
 -- },
  -"activeClass": "4A1",
 - "activeSemester": "HK1"
# -}


**Backward compatible**: If JSON only has `"remarks"` (v1 format), import automatically wraps it into `"Mặc định" / "HK1"`.

**🚫 NEVER** revert to the old flat format `{ remarks: { subject: { T: ..., H: ..., C: ... } } }`.
**🚫 NEVER** remove the `"classes"` wrapper.

---

## 8. ViewModel State Hierarchy

```
_remarksByClass: Map<Lớp, Map<Học kỳ, Map<Môn, Map<XL, String>>>>
       │
       │  derived from _activeClass + _activeSemester
       ▼
_activeRemarks: Map<Môn, Map<XL, String>>     ← what UI actually uses
       │
       ▼
_availableSubjects: List<String>               ← sorted subject names
       │
       ▼  filtered by _searchQuery
filteredSubjects: StateFlow<List<String>>      ← what FlowRow displays
```

**🚫 NEVER** modify `_activeRemarks` directly — always use `updateRemarksByClass()` or call `syncActiveRemarks()` after changing `_remarksByClass`.

---

## 9. FileProvider — Restricted Scope

`file_paths.xml` only allows:
```xml
<cache-path name="shared_files" path="shared/" />
```

**🚫 NEVER** add `external-path` or widen the path to `"."`. This was a security issue that has been fixed.

---

## 10. Common Mistakes AI Agents Make

| ❌ Don't | ✅ Do |
|---|---|
| Use `mutableStateOf` for navigation | Use Navigation Compose (`NavGraph.kt`) |
| Import `ExcelRepository.SheetConfig` | Import from `Models.kt` directly |
| Duplicate `SubjectDetector.detect()` | Call `SubjectDetector.detect()` |
| Hardcode column keywords | Use `ExcelKeywords` constants |
| Store `e.printStackTrace()` | Use `Log.e(TAG, msg, e)` |
| Write flat library JSON | Write class/semester hierarchy JSON |
| Add logic to `ExcelRepository.kt` | Add to specific sub-class (`ExcelParser`, `ExcelWriter`, etc.) |
| Change `package com.quangthe.gvcn` | Keep package as-is |
| Rename `GVCNTheme` back to `AutoNxTheme` | Keep as `GVCNTheme` |
| Use old `context.packageName` for FileProvider | `${applicationId}.fileprovider` (dynamic, no change needed) |

---

## 11. Build Configuration

| Setting | Value |
|---|---|
| `namespace` | `com.quangthe.gvcn` |
| `applicationId` | `com.quangthe.gvcn` |
| `minSdk` | 26 |
| `targetSdk` | 36 |
| `compileSdk` | 36 |
| Theme style | `Theme.GVCN` (in `themes.xml`) |
| Compose theme | `GVCNTheme()` (in `Theme.kt`) |
| App name | `EDU_CN` (in `strings.xml`) |
| Root project name | `GVCN` (in `settings.gradle.kts`) |

---

## 12. Session Persistence (current_session.json)

`LibraryStorage` provides session save/load/delete:

- `saveSession(json)` — saves to `context.filesDir/current_session.json`
- `loadSession()` — reads the file, returns JSON string
- `deleteSession()` — deletes the file
- `hasSession(): Boolean` — synchronous check (no coroutine needed)

`ExcelViewModel` serializes: `_tableRows`, `_sheetNames`, `_sheetMapping`, `_sheetHeaders`, `_selectedFileName`, `_inputUri`.

`NavGraph` auto-calls `viewModel.loadSession()` when entering Preview if `tableRows` is empty.

**🚫 NEVER** store session data outside `LibraryStorage`.
**🚫 NEVER** change `current_session.json` filename without updating both save and load.

---

## 13. JumpRow — Drag-to-Select (nhấn giữ + rê)

`JumpRow` in `CustomKeyboards.kt` uses `detectDragGesturesAfterLongPress`:
- Single tap → jump to first name in group
- Long press + drag → inline popup below the letter row, finger position highlights item, release selects
- Uses `combinedClickable(onClick = { ... })` + `pointerInput { detectDragGesturesAfterLongPress(...) }` per letter Box
- `LongPressPopupState` data class tracks drag offset and selected index
- Popup rendered inline (below Row, inside Column), NOT as overlay (`Popup` was avoided due to Kotlin 2.2.10 compatibility)

---

## 14. Key Don't-Break Rules

1. **DO NOT** change `package` declarations
2. **DO NOT** rename `GVCNTheme` or `Theme.GVCN`
3. **DO NOT** flatten the class/semester data structure
4. **DO NOT** widen `file_paths.xml`
5. **DO NOT** duplicate subject detection logic
6. **DO NOT** hardcode Vietnamese keywords — use `ExcelKeywords`
7. **DO NOT** add logic to `ExcelRepository.kt` facade
8. **DO NOT** use `e.printStackTrace()` — use `Log.e()`
9. **DO NOT** change `applicationId` / `namespace`
10. **DO NOT** move files outside the defined package structure
