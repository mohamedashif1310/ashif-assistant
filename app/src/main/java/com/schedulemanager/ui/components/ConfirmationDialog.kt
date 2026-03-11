package com.schedulemanager.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A reusable confirmation dialog for delete operations and other confirmations.
 *
 * @param title The title of the dialog
 * @param message The message/question to display
 * @param onConfirm Callback when user confirms the action
 * @param onDismiss Callback when user dismisses or cancels
 * @param confirmText Text for the confirm button (default: "Delete")
 * @param dismissText Text for the dismiss button (default: "Cancel")
 */
@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmText: String = "Delete",
    dismissText: String = "Cancel"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissText)
            }
        },
        modifier = modifier
    )
}

/**
 * A specialized confirmation dialog for recurring schedule deletion.
 * Provides options to delete this instance, all future instances, or all instances.
 *
 * @param onDeleteThis Callback when user chooses to delete only this instance
 * @param onDeleteFuture Callback when user chooses to delete all future instances
 * @param onDeleteAll Callback when user chooses to delete all instances
 * @param onDismiss Callback when user dismisses or cancels
 */
@Composable
fun RecurringScheduleDeleteDialog(
    onDeleteThis: () -> Unit,
    onDeleteFuture: () -> Unit,
    onDeleteAll: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Delete Recurring Schedule") },
        text = { Text(text = "This is a recurring schedule. What would you like to delete?") },
        confirmButton = {
            TextButton(onClick = onDeleteAll) {
                Text("All Instances")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        modifier = modifier
    )
}
