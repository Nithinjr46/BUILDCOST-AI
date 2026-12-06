package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.ConstructionEngine
import com.example.model.ConstructionQuality
import com.example.model.ExpenseRecord
import com.example.model.ProjectRecord
import com.example.model.ProjectStatus
import com.example.ui.components.BuildCostCard
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.ProjectStatusPill
import com.example.ui.components.ProjectThumbnailImage
import com.example.ui.components.skyBackdropBrush
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.ConstructionOrangeSoft
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SkyBlueSoft

private enum class ProjectFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    COMPLETED("Completed")
}

@Composable
fun ProjectsScreen(
    projects: List<ProjectRecord>,
    activeProject: ProjectRecord?,
    activeExpenses: List<ExpenseRecord>,
    isDark: Boolean,
    onSelectProject: (String) -> Unit,
    onCreateNewEstimate: () -> Unit,
    onOpenBoq: () -> Unit,
    onOpenReport: () -> Unit,
    onUpdateProject: (ProjectRecord) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAddExpense: (title: String, category: String, amount: Double, notes: String) -> Unit,
    onDeleteExpense: (ExpenseRecord) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(ProjectFilter.ALL) }
    var editingProject by remember { mutableStateOf<ProjectRecord?>(null) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var confirmingDeleteProject by remember { mutableStateOf<ProjectRecord?>(null) }

    val activeCount = remember(projects) {
        projects.count { ProjectStatus.fromName(it.status) != ProjectStatus.COMPLETED }
    }
    val completedCount = remember(projects) {
        projects.count { ProjectStatus.fromName(it.status) == ProjectStatus.COMPLETED }
    }
    val filteredProjects = remember(projects, selectedFilter) {
        when (selectedFilter) {
            ProjectFilter.ALL -> projects
            ProjectFilter.ACTIVE -> projects.filter { ProjectStatus.fromName(it.status) != ProjectStatus.COMPLETED }
            ProjectFilter.COMPLETED -> projects.filter { ProjectStatus.fromName(it.status) == ProjectStatus.COMPLETED }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(skyBackdropBrush(isDark))
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "My Projects",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Manage estimates, stages & actual expenses",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onCreateNewEstimate,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ConstructionOrange),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("projects_new_estimate_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Filter Pills matching reference screen 9: All (N), Active (N), Completed (N)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProjectFilterPill(
                        text = "All (${projects.size})",
                        selected = selectedFilter == ProjectFilter.ALL,
                        onClick = { selectedFilter = ProjectFilter.ALL },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("filter_all_projects")
                    )
                    ProjectFilterPill(
                        text = "Active ($activeCount)",
                        selected = selectedFilter == ProjectFilter.ACTIVE,
                        onClick = { selectedFilter = ProjectFilter.ACTIVE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("filter_active_projects")
                    )
                    ProjectFilterPill(
                        text = "Completed ($completedCount)",
                        selected = selectedFilter == ProjectFilter.COMPLETED,
                        onClick = { selectedFilter = ProjectFilter.COMPLETED },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("filter_completed_projects")
                    )
                }
            }

            // Project Cards
            items(filteredProjects, key = { it.id }) { project ->
                val isSelected = activeProject?.id == project.id
                val status = ProjectStatus.fromName(project.status)
                val budgetRef = if (project.expectedBudget > 0) project.expectedBudget else project.estimatedTotalCost
                val spentRatio = if (budgetRef > 0) (project.actualSpent / budgetRef).toFloat().coerceIn(0f, 1f) else 0f
                val overBudget = project.actualSpent > budgetRef && budgetRef > 0

                BuildCostCard(
                    borderColor = if (isSelected) ConstructionOrange else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    onClick = { onSelectProject(project.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_card_${project.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProjectThumbnailImage(
                                thumbnailKey = project.thumbnailKey,
                                contentDescription = project.name,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = project.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (project.demoData) {
                                        DemoDataBadge(label = "Demo")
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${ConstructionEngine.formatInrCompact(project.estimatedTotalCost)} • ${project.builtUpAreaSqFt.toInt()} sq ft • ${ConstructionQuality.fromName(project.quality).label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${project.location} • ${project.stage}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ProjectStatusPill(status = status)
                                    if (isSelected) {
                                        Surface(
                                            color = ConstructionOrangeSoft,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "Active Workspace",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ConstructionOrange,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Planned Budget vs Actual Spent Progress
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Spent: ${ConstructionEngine.formatInrCompact(project.actualSpent)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (overBudget) CrimsonError else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Budget: ${ConstructionEngine.formatInrCompact(budgetRef)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { spentRatio },
                            color = if (overBudget) CrimsonError else ConstructionOrange,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSelectProject(project.id)
                                    onOpenBoq()
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.ListAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("BOQ", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSelectProject(project.id)
                                    onOpenReport()
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF", style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(
                                onClick = { editingProject = project },
                                modifier = Modifier.testTag("edit_project_${project.id}")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit project", tint = SkyBlueAccent)
                            }
                            IconButton(
                                onClick = { confirmingDeleteProject = project },
                                modifier = Modifier.testTag("delete_project_${project.id}")
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete project", tint = CrimsonError)
                            }
                        }
                    }
                }
            }

            // Active Project Budget & Actual Expense Tracker Section
            if (activeProject != null) {
                item {
                    val estVsBudgetOverrun = activeProject.expectedBudget > 0 &&
                        activeProject.estimatedTotalCost > activeProject.expectedBudget

                    BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = ConstructionOrange,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Actual Expense Tracker",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = activeProject.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = { showAddExpenseDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("record_expense_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Log Expense", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            if (estVsBudgetOverrun) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = CrimsonSoft,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = CrimsonError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Estimated cost exceeds planned budget by ${ConstructionEngine.formatInr(activeProject.estimatedTotalCost - activeProject.expectedBudget)}. Review finishes or BOQ rates.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CrimsonError
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MiniStat("Planned", ConstructionEngine.formatInrCompact(activeProject.expectedBudget), NavyPrimary)
                                MiniStat("Estimated", ConstructionEngine.formatInrCompact(activeProject.estimatedTotalCost), SkyBlueAccent)
                                MiniStat("Actual Spent", ConstructionEngine.formatInrCompact(activeProject.actualSpent), EmeraldSuccess)
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            if (activeExpenses.isEmpty()) {
                                Text(
                                    text = "No site expenses recorded yet for ${activeProject.name}. Tap 'Log Expense' to record material purchases or labour payouts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                activeExpenses.forEachIndexed { idx, expense ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = expense.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${expense.category} • ${expense.dateLabel}" +
                                                    if (expense.notes.isNotBlank()) " • ${expense.notes}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = ConstructionEngine.formatInr(expense.amount),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = ConstructionOrange
                                            )
                                            IconButton(
                                                onClick = { onDeleteExpense(expense) },
                                                modifier = Modifier.testTag("delete_expense_$idx")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Delete expense",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (idx < activeExpenses.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingProject != null) {
        EditProjectDialog(
            project = editingProject!!,
            onDismiss = { editingProject = null },
            onSave = { updated ->
                onUpdateProject(updated)
                editingProject = null
            }
        )
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            onDismiss = { showAddExpenseDialog = false },
            onSave = { title, category, amount, notes ->
                onAddExpense(title, category, amount, notes)
                showAddExpenseDialog = false
            }
        )
    }

    if (confirmingDeleteProject != null) {
        val target = confirmingDeleteProject!!
        AlertDialog(
            onDismissRequest = { confirmingDeleteProject = null },
            title = { Text("Delete Project?") },
            text = { Text("Remove '${target.name}' from your projects list? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(target.id)
                        confirmingDeleteProject = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDeleteProject = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProjectFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) ConstructionOrange else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(50),
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Surface(
        color = SkyBlueSoft.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun EditProjectDialog(
    project: ProjectRecord,
    onDismiss: () -> Unit,
    onSave: (ProjectRecord) -> Unit
) {
    var name by remember { mutableStateOf(project.name) }
    var stage by remember { mutableStateOf(project.stage) }
    var budget by remember { mutableStateOf(project.expectedBudget.toLong().toString()) }
    var status by remember { mutableStateOf(ProjectStatus.fromName(project.status)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Project", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stage,
                    onValueChange = { stage = it },
                    label = { Text("Construction Stage") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it },
                    label = { Text("Planned Budget (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Project Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProjectStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        project.copy(
                            name = name.trim().ifBlank { project.name },
                            stage = stage.trim().ifBlank { project.stage },
                            expectedBudget = budget.toDoubleOrNull() ?: project.expectedBudget,
                            status = status.name
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ConstructionOrange)
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Materials") }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val categories = listOf("Materials", "Labour", "Machinery", "Approvals", "Finishing")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Site Expense", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Expense Title (e.g., 100 Cement Bags)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.take(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; error = null },
                    label = { Text("Amount Paid (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Bill / Supplier Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (title.isBlank()) {
                        error = "Enter an expense title"
                    } else if (amt <= 0.0) {
                        error = "Enter an amount greater than 0"
                    } else {
                        onSave(title.trim(), category, amt, notes.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ConstructionOrange),
                modifier = Modifier.testTag("expense_save_confirm_button")
            ) {
                Text("Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
