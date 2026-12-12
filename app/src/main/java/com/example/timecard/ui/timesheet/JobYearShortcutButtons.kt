package com.example.timecard.ui.timesheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.timecard.domain.JobValidator
import java.time.LocalDate

@Composable
internal fun JobYearShortcutButtons(
    query: String,
    onQueryChange: (String) -> Unit,
    button: @Composable (suffix: String, enabled: Boolean, onClick: () -> Unit) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (suffix in JobValidator.jobYearSuffixes(LocalDate.now().year)) {
            val updated = JobValidator.withJobYearSuffix(query, suffix)
            button(suffix, updated != null && updated != query) {
                if (updated != null) onQueryChange(updated)
            }
        }
    }
}
