package com.spa.appointments.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier  = modifier
    ) { data ->
        Snackbar(
            snackbarData   = data,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor   = Color.White,
            actionColor    = Color.White,
            shape          = RoundedCornerShape(12.dp)
        )
    }
}
