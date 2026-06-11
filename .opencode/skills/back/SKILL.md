---
name: back
description: Fix navigation back white screen in PreviewScreen. Use when issues relate to back navigation, session delete, or popBackStack in the Excel/Preview flow.
---

# Back Navigation — PreviewScreen Exit Pattern

## Context

`PreviewScreen` (`app/src/main/java/com/quangthe/gvcn/ui/screen/PreviewScreen.kt`) has an early return guard in `NavGraph.kt`:

```kotlin
if (tableRows.isEmpty()) return@composable
```

If `tableRows` becomes empty **before** the composable is popped from the nav stack, the screen renders nothing → **white screen**. User must press back again.

## Root Cause

Calling `viewModel.clearPreviewData()` (which sets `_tableRows = emptyList()`) **before** `navController.popBackStack()` triggers the early `return@composable` guard while the composable is still in the nav stack.

## Fix Pattern — Always popBackStack FIRST

### 1. NavGraph `onBack`

```kotlin
onBack = {
    navController.popBackStack()       // 1. remove composable from stack
    viewModel.clearPreviewData()       // 2. THEN clear data (safe, composable gone)
}
```

### 2. Delete session callback (PreviewScreen top bar)

```kotlin
IconButton(onClick = {
    viewModel.deleteSession()
    onBack()                           // triggers popBackStack via the onBack lambda
}) { ... }
```

### 3. ViewModel `deleteSession()` — synchronous clear

```kotlin
fun deleteSession() {
    _hasSavedSession.value = false     // immediate
    clearPreviewData()                  // immediate (sets StateFlow)
    viewModelScope.launch {
        repository.deleteSession()     // file I/O in background
    }
}
```

Data clearing must be **synchronous** so that by the time `onBack()` → `popBackStack()` runs, the nav is already leaving and the empty-state guard never flashes.

## When This Applies

Trigger | Before (broken) | After (fixed)
---|---|---
Back arrow `←` | `clearPreviewData()` only | `popBackStack()` then `clearPreviewData()`
Hardware back | same | same
Delete session icon | `viewModel.deleteSession()` async | sync clear → `onBack()` → popBackStack
