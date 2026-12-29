package com.example.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.ui.theme.LocalGlassSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberExpressiveSheetClose(sheetState: SheetState): (() -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalGlassSettings.current.reduceMotion
    var closing by remember(sheetState) { mutableStateOf(false) }
    return { action ->
        if (!closing) {
            closing = true
            if (reducedMotion) {
                action()
                closing = false
            } else {
                scope.launch {
                    try {
                        sheetState.hide()
                        if (!sheetState.isVisible) action()
                    } finally {
                        closing = false
                    }
                }
            }
        }
    }
}
