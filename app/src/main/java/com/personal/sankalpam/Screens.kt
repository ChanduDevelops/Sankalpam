@file:OptIn(ExperimentalMaterial3Api::class)

package com.personal.sankalpam

import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.style.TextAlign
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** Asks the UI to jump to a tab and optional subtab. */
data class TabRequest(val tab: Int, val remindersTab: Int = 0, val nonce: Long = 0L)

private data class NavItem(val label: String, val icon: ImageVector)

// YouTube website style navigation icons: Notifications bell, Description library, Schedule timer
private val BOTTOM_NAV_ITEMS = listOf(
    NavItem("Reminders", Icons.Outlined.Notifications),
    NavItem("Notes", Icons.Outlined.Description),
    NavItem("Timers", Icons.Outlined.Schedule),
)

private val REMINDER_TABS = listOf("General", "Weekly", "Monthly")

@Composable
fun AppRoot(request: TabRequest?) {
    val ctx = LocalContext.current
    val repo = remember { TodoRepository.get(ctx) }
    val timerManager = remember { TimerManager.get(ctx) }

    val todos by repo.todos.collectAsState()
    val cycles by repo.cycles.collectAsState()
    val timers by timerManager.timers.collectAsState()

    var currentTab by rememberSaveable { mutableStateOf(0) }
    var currentRemindersTab by rememberSaveable { mutableStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(request) {
        if (request != null) {
            currentTab = request.tab
            currentRemindersTab = request.remindersTab
            showSettings = false
        }
    }
    BackHandler(enabled = showSettings) { showSettings = false }

    if (showSettings) {
        SettingsScreen(onBack = { showSettings = false })
    } else {
        HomeScreen(
            currentTab = currentTab,
            onTabSelected = { currentTab = it },
            remindersTab = currentRemindersTab,
            onRemindersTabSelected = { currentRemindersTab = it },
            todos = todos,
            cycles = cycles,
            timers = timers,
            repo = repo,
            timerManager = timerManager,
            onSettings = { showSettings = true },
        )
    }
}

@Composable
fun HomeScreen(
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    remindersTab: Int,
    onRemindersTabSelected: (Int) -> Unit,
    todos: List<Todo>,
    cycles: Cycles,
    timers: List<TimerItem>,
    repo: TodoRepository? = null,
    timerManager: TimerManager? = null,
    onSettings: () -> Unit,
) {
    var editingTodo by remember { mutableStateOf<Todo?>(null) }
    var creatingGeneralReminder by remember { mutableStateOf(false) }
    var creatingWeeklyTodo by remember { mutableStateOf(false) }
    var creatingMonthlyTodo by remember { mutableStateOf(false) }
    var creatingNote by remember { mutableStateOf(false) }
    var creatingTimer by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(2.dp))
                        Text("Sankalpam", fontWeight = FontWeight.SemiBold)
                    }
                },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                BOTTOM_NAV_ITEMS.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = currentTab == index,
                        onClick = { onTabSelected(index) },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
        floatingActionButton = {
            when (currentTab) {
                0 -> {
                    // Reminders destination
                    ExtendedFloatingActionButton(
                        onClick = {
                            when (remindersTab) {
                                0 -> creatingGeneralReminder = true
                                1 -> creatingWeeklyTodo = true
                                else -> creatingMonthlyTodo = true
                            }
                        },
                        shape = RoundedCornerShape(30.dp),
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = {
                            Text(
                                when (remindersTab) {
                                    0 -> "New reminder"
                                    1 -> "New to-do"
                                    else -> "New to-do"
                                }
                            )
                        },
                    )
                }
                1 -> {
                    ExtendedFloatingActionButton(
                        onClick = { creatingNote = true },
                        shape = RoundedCornerShape(30.dp),
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Note") },
                    )
                    }
                2 -> {
                    // Timers destination
                    ExtendedFloatingActionButton(
                        onClick = { creatingTimer = true },
                        shape = RoundedCornerShape(30.dp),
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Add timer") },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (currentTab) {
                0 -> RemindersSection(
                    selectedSubTab = remindersTab,
                    onSubTabSelected = onRemindersTabSelected,
                    todos = todos,
                    cycles = cycles,
                    repo = repo,
                    onPlanWeek = { creatingWeeklyTodo = true },
                    onPlanMonth = { creatingMonthlyTodo = true },
                    onEdit = { editingTodo = it },
                )
                1 -> NotesScreen(todos = todos, repo = repo, onEdit = { editingTodo = it })
                else -> TimersScreen(timers = timers, timerManager = timerManager)
            }
        }
    }

    // --- DIALOGS AND SHEETS ---

    // 1. Editing any existing Todo / Reminder
    editingTodo?.let { todo ->
        if (todo.type == TodoType.GENERAL) {
            GeneralReminderEditorSheet(
                initial = todo,
                onSave = { title, desc, reminderTime ->
                    repo?.update(todo.copy(title = title, details = desc, reminderTime = reminderTime))
                    editingTodo = null
                },
                onDelete = {
                    repo?.delete(todo.id)
                    editingTodo = null
                },
                onDismiss = { editingTodo = null },
            )
        } else {
            EditorSheet(
                initial = todo,
                type = todo.type,
                startAsNote = todo.isNote,
                onSave = { title, details, isNote, reminderTime ->
                    repo?.update(
                        todo.copy(
                            title = title,
                            details = details,
                            isNote = isNote,
                            reminderTime = reminderTime
                        )
                    )
                    editingTodo = null
                },
                onDelete = {
                    repo?.delete(todo.id)
                    editingTodo = null
                },
                onDismiss = { editingTodo = null },
            )
        }
    }

    // 2. Creating a new General Reminder
    if (creatingGeneralReminder) {
        GeneralReminderEditorSheet(
            initial = null,
            onSave = { title, desc, reminderTime ->
                repo?.add(
                    title = title,
                    type = TodoType.GENERAL,
                    details = desc,
                    isNote = false,
                    reminderTime = reminderTime
                )
                creatingGeneralReminder = false
            },
            onDelete = null,
            onDismiss = { creatingGeneralReminder = false },
        )
    }

    // 3. Creating Weekly To-do
    if (creatingWeeklyTodo) {
        EditorSheet(
            initial = null,
            type = TodoType.WEEKLY,
            startAsNote = false,
            onSave = { title, details, isNote, reminderTime ->
                repo?.add(title, TodoType.WEEKLY, details, isNote, reminderTime)
                creatingWeeklyTodo = false
            },
            onDelete = null,
            onDismiss = { creatingWeeklyTodo = false },
        )
    }

    // 4. Creating Monthly To-do
    if (creatingMonthlyTodo) {
        EditorSheet(
            initial = null,
            type = TodoType.MONTHLY,
            startAsNote = false,
            onSave = { title, details, isNote, reminderTime ->
                repo?.add(title, TodoType.MONTHLY, details, isNote, reminderTime)
                creatingMonthlyTodo = false
            },
            onDelete = null,
            onDismiss = { creatingMonthlyTodo = false },
        )
    }

    if (creatingNote) {
        EditorSheet(
            initial = null,
            type = TodoType.REGULAR,
            startAsNote = true,
            onSave = { title, details, isNote, reminderTime ->
                repo?.add(title, TodoType.REGULAR, details, isNote, reminderTime)
                creatingNote = false
            },
            onDelete = null,
            onDismiss = { creatingNote = false },
        )
    }

    // 6. Creating a Timer
    if (creatingTimer) {
        AddTimerSheet(
            onSave = { h, m, s, label ->
                timerManager?.addTimer(h, m, s, label, autoStart = true)
                creatingTimer = false
            },
            onDismiss = { creatingTimer = false },
        )
    }
}

/**
 * Reminders Section hosting top tabs: General, Weekly, Monthly.
 */
@Composable
fun RemindersSection(
    selectedSubTab: Int,
    onSubTabSelected: (Int) -> Unit,
    todos: List<Todo>,
    cycles: Cycles,
    onPlanWeek: () -> Unit = {},
    onPlanMonth: () -> Unit = {},
    repo: TodoRepository? = null,
    onEdit: (Todo) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedSubTab,
            modifier = Modifier.fillMaxWidth(),
        ) {
            REMINDER_TABS.forEachIndexed { index, title ->
                Tab(
                    selected = selectedSubTab == index,
                    onClick = { onSubTabSelected(index) },
                    text = { Text(title, fontWeight = if (selectedSubTab == index) FontWeight.SemiBold else FontWeight.Normal) },
                )
            }
        }

        Box(Modifier.weight(1f)) {
            when (selectedSubTab) {
                0 -> GeneralRemindersScreen(todos = todos, repo = repo, onEdit = onEdit)
                1 -> CycleScreen(type = TodoType.WEEKLY, all = todos, cycleKey = cycles.week, repo = repo, onPlanWeek = onPlanWeek, onEdit = onEdit)
                else -> CycleScreen(type = TodoType.MONTHLY, all = todos, cycleKey = cycles.month, repo = repo, onPlanMonth = onPlanMonth, onEdit = onEdit)
            }
        }
    }
}

/**
 * Screen displaying General Reminders (individual date & time adjustable reminders).
 */
@Composable
fun GeneralRemindersScreen(
    todos: List<Todo>,
    repo: TodoRepository? = null,
    onEdit: (Todo) -> Unit,
) {
    val generalItems = todos.filter { it.type == TodoType.GENERAL }
    val pending = generalItems.filter { !it.done }.sortedBy { it.reminderTime ?: Long.MAX_VALUE }
    val done = generalItems.filter { it.done }.sortedByDescending { it.doneAt ?: 0L }
    var showCompleted by rememberSaveable { mutableStateOf(false) }

    val today = LocalDate.now()
    val todayItems = pending.filter {
        it.reminderTime != null &&
                Instant.ofEpochMilli(it.reminderTime).atZone(ZoneId.systemDefault()).toLocalDate() == today
    }
    val upcomingItems = pending.filter {
        it.reminderTime != null &&
                Instant.ofEpochMilli(it.reminderTime).atZone(ZoneId.systemDefault()).toLocalDate() != today
    }
    val todoOnlyItems = pending.filter { it.reminderTime == null }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (generalItems.isEmpty()) {
            item(key = "empty") {
                EmptyHint("No reminders or to-dos yet.\nTap [+ New reminder] below to add one.")
            }
        }

        if (todayItems.isNotEmpty()) {
            item(key = "todayLabel") { SectionLabel("TODAY") }
            items(todayItems, key = { it.id }) { todo ->
                GeneralReminderCard(todo, onToggle = { repo?.toggle(it) }, onEdit = onEdit, modifier = Modifier.animateItem())
            }
        }

        if (upcomingItems.isNotEmpty()) {
            item(key = "upcomingLabel") { SectionLabel("UPCOMING") }
            items(upcomingItems, key = { it.id }) { todo ->
                GeneralReminderCard(todo, onToggle = { repo?.toggle(it) }, onEdit = onEdit, modifier = Modifier.animateItem())
            }
        }

        if (todoOnlyItems.isNotEmpty()) {
            item(key = "todosLabel") { SectionLabel("TO-DOS") }
            items(todoOnlyItems, key = { it.id }) { todo ->
                GeneralReminderCard(todo, onToggle = { repo?.toggle(it) }, onEdit = onEdit, modifier = Modifier.animateItem())
            }
        }

        if (done.isNotEmpty()) {
            item(key = "completedHeader") {
                Card(
                    onClick = { showCompleted = !showCompleted },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Completed · ${done.size}", style = MaterialTheme.typography.titleSmall)
                        Icon(
                            if (showCompleted) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                        )
                    }
                }
            }
            if (showCompleted) {
                items(done, key = { it.id }) { todo ->
                    GeneralReminderCard(todo, onToggle = { repo?.toggle(it) }, onEdit = onEdit, modifier = Modifier.animateItem())
                }
            }
        }
    }
}
/**
 * Weekly and Monthly cycle screen. Input horizontal bar replaced by bottom floating [+ New] button.
 */
@Composable
fun CycleScreen(
    type: TodoType,
    all: List<Todo>,
    cycleKey: String,
    repo: TodoRepository? = null,
    onPlanWeek: () -> Unit = {},
    onPlanMonth: () -> Unit = {},
    onEdit: (Todo) -> Unit,
) {
    val weekly = type == TodoType.WEEKLY
    val items = all.filter { it.type == type && it.cycleKey == cycleKey }
    val pending = items.filter { !it.done }
    val done = items.filter { it.done }
    val earlier = all
        .filter { it.type == type && it.cycleKey != cycleKey && it.done }
        .sortedByDescending { it.doneAt ?: 0L }
    var showEarlier by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") { CycleHeader(type, done.size, items.size) }

        if (items.isEmpty()) {
            item(key = "empty") {
                if (weekly) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("No to-dos for this week", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Plan your week now. You'll get a review on Saturday.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(onClick = onPlanWeek, shape = RoundedCornerShape(50)) {
                            Text("Plan your week")
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "No to-dos for this month",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Plan your month now. You'll get a review on month end.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(onClick = onPlanMonth, shape = RoundedCornerShape(50)) {
                            Text("Plan your Month")
                        }
                    }
                }
            }
        }

        items(pending, key = { it.id }) { todo ->
            TodoRow(todo, onToggle = { repo?.toggle(it) }, onEdit = onEdit, modifier = Modifier.animateItem())
        }

        if (done.isNotEmpty()) {
            item(key = "doneLabel") { SectionLabel("Completed (${done.size})") }
            items(done, key = { it.id }) { todo ->
                TodoRow(todo, onToggle = { repo?.toggle(it) }, onEdit = onEdit, modifier = Modifier.animateItem())
            }
        }

        if (earlier.isNotEmpty()) {
            item(key = "earlierToggle") {
                TextButton(onClick = { showEarlier = !showEarlier }) {
                    Text(if (showEarlier) "Hide earlier" else "Earlier completed (${earlier.size})")
                }
            }
            if (showEarlier) {
                items(earlier, key = { it.id }) { todo ->
                    TodoRow(todo, onToggle = {}, onEdit = onEdit, modifier = Modifier.animateItem(), readOnly = true)
                }
            }
        }
    }
}

/**
 * Notes screen hosting notes and to-dos (including individual to-dos with reminders).
 * Input horizontal bar replaced by bottom floating [+ New] button.
 */
@Composable
fun NotesScreen(
    todos: List<Todo> = emptyList(),
    repo: TodoRepository? = null,
    onEdit: (Todo) -> Unit = {}
) {
    val ctx = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var viewStyle by remember { mutableStateOf(Prefs.getNoteViewStyle(ctx)) }
    var showStyleMenu by remember { mutableStateOf(false) }

    val notes = todos
        .filter { it.type == TodoType.REGULAR && it.isNote }
        .filter {
            query.isBlank() ||
                    it.title.contains(query, ignoreCase = true) ||
                    it.details.contains(query, ignoreCase = true)
        }
        .sortedByDescending { it.updatedAt }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(if (viewStyle == NoteViewStyle.LIST) 1 else 2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalItemSpacing = 10.dp,
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "search") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Search notes") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                )

                Box {
                    FilledTonalIconButton(
                        onClick = { showStyleMenu = true },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = when (viewStyle) {
                                NoteViewStyle.GRID -> Icons.Outlined.GridView
                                NoteViewStyle.LIST -> Icons.AutoMirrored.Outlined.ViewList
                                NoteViewStyle.WATERFALL -> Icons.Outlined.Dashboard
                            },
                            contentDescription = "Note layout",
                        )
                    }
                    DropdownMenu(
                        expanded = showStyleMenu,
                        onDismissRequest = { showStyleMenu = false },
                    ) {
                        NoteViewStyle.entries.forEach { style ->
                            DropdownMenuItem(
                                text = { Text(style.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (style) {
                                            NoteViewStyle.GRID -> Icons.Outlined.GridView
                                            NoteViewStyle.LIST -> Icons.AutoMirrored.Outlined.ViewList
                                            NoteViewStyle.WATERFALL -> Icons.Outlined.Dashboard
                                        },
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    viewStyle = style
                                    Prefs.setNoteViewStyle(ctx, style)
                                    showStyleMenu = false
                                },
                            )
                        }
                    }
                }
            }
        }

        if (notes.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine, key = "empty") {
                EmptyHint(if (query.isBlank()) "Quick notes live here.\nTap [+ Note] below to add one." else "No matching notes.")
            }
        }

        staggeredItems(notes, key = { it.id }) { todo ->
            NoteCard(
                todo = todo,
                onEdit = onEdit,
                uniformHeight = (viewStyle == NoteViewStyle.GRID),
            )
        }
    }
}
/**
 * Timers screen:
 * - Features the new hand-drawn TimerCard layout with circular countdown ring.
 * - Swipe left to right: Pins timer (pinned timers don't auto-delete after 12 hrs).
 * - Swipe right to left: Deletes timer after asking confirmation.
 * - Delete icon on card also asks confirmation before delete.
 * - Deleting stops any active ringing sound immediately.
 */
@Composable
fun TimersScreen(
    timers: List<TimerItem> = emptyList(),
    timerManager: TimerManager? = null,
) {
    var timerToDelete by remember { mutableStateOf<TimerItem?>(null) }
    val pinned = timers.filter { it.isPinned }
    val unpinned = timers.filter { !it.isPinned }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (timers.isEmpty()) {
            item(key = "empty") {
                EmptyHint("No active timers.\nTap [+ Add timer] below to start a timer.")
            }
        }

        if (pinned.isNotEmpty()) {
            item(key = "pinned_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                ) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = Color(0xFFEFC050),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        "PINNED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(pinned, key = { it.id }) { timer ->
                SwipeableTimerCard(
                    timer = timer,
                    onStart = { timerManager?.startTimer(it) },
                    onPause = { timerManager?.pauseTimer(it) },
                    onReset = { timerManager?.resetTimer(it) },
                    onRequestDelete = { timerToDelete = it },
                    onDismiss = { timerManager?.dismissFinishedTimer(it) },
                    onTogglePin = { timerManager?.togglePinTimer(it) },
                )
            }
        }

        if (unpinned.isNotEmpty()) {
            item(key = "timers_header") {
                Text(
                    "TIMERS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = if (pinned.isNotEmpty()) 8.dp else 4.dp, bottom = 2.dp),
                )
            }
            items(unpinned, key = { it.id }) { timer ->
                SwipeableTimerCard(
                    timer = timer,
                    onStart = { timerManager?.startTimer(it) },
                    onPause = { timerManager?.pauseTimer(it) },
                    onReset = { timerManager?.resetTimer(it) },
                    onRequestDelete = { timerToDelete = it },
                    onDismiss = { timerManager?.dismissFinishedTimer(it) },
                    onTogglePin = { timerManager?.togglePinTimer(it) },
                )
            }
        }
    }

    // Bottom sheet confirmation before deleting timer
    timerToDelete?.let { timer ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val displayName = timer.label.ifBlank { "Timer" }
        val durationText = formatDurationSeconds(timer.totalDurationSeconds)

        ModalBottomSheet(
            onDismissRequest = { timerToDelete = null },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Delete \"$displayName\"?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    "This $durationText timer will be removed. You can't undo this.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { timerToDelete = null },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            timerManager?.deleteTimer(timer.id)
                            timerToDelete = null
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text("Delete")
                    }
                }
            }
        }
    }
}
// -------------------------------------------------------------
// COMPOSE PREVIEWS FOR ANDROID STUDIO DESIGN PANEL
// -------------------------------------------------------------

@Preview(showBackground = true, name = "Reminders Screen - General")
@Composable
private fun RemindersGeneralPreview() {
    val sampleTodos = listOf(
        Todo(1L, "Pick up laundry", "From Cleaners on 5th Ave", TodoType.GENERAL, false, reminderTime = System.currentTimeMillis() + 3600000),
        Todo(2L, "Call electrician", "Fix kitchen light switch", TodoType.GENERAL, false, reminderTime = System.currentTimeMillis() + 7200000),
        Todo(3L, "Submit timesheet", "", TodoType.GENERAL, true, reminderTime = System.currentTimeMillis() - 3600000),
    )
    sankalpamTheme {
        GeneralRemindersScreen(todos = sampleTodos, repo = null, onEdit = {})
    }
}

@Preview(showBackground = true, name = "Notes Screen Preview")
@Composable
private fun NotesScreenPreview() {
    val sampleTodos = listOf(
        Todo(1L, "Call back plumber", "", TodoType.REGULAR, done = false),
        Todo(2L, "Grocery list", "Milk, Eggs, Spinach, Almonds", TodoType.REGULAR, isNote = true),
        Todo(3L, "Pay credit card bill", "Due date is tomorrow", TodoType.REGULAR, done = false, reminderTime = System.currentTimeMillis() + 3600000),
        Todo(4L, "Finished reading chapter 3", "", TodoType.REGULAR, done = true),
    )
    sankalpamTheme {
        NotesScreen(todos = sampleTodos, repo = null, onEdit = {})
    }
}

@Preview(showBackground = true, name = "Timers Screen Preview")
@Composable
private fun TimersScreenPreview() {
    val sampleTimers = listOf(
        TimerItem(1L, "Pasta timer", 600L, 342L, isRunning = true, isFinished = false, isPinned = true),
        TimerItem(2L, "Tea brewing", 180L, 0L, isRunning = false, isFinished = true),
        TimerItem(3L, "Pomodoro Focus", 1500L, 1500L, isRunning = false, isFinished = false),
    )
    sankalpamTheme {
        TimersScreen(timers = sampleTimers, timerManager = null)
    }
}
