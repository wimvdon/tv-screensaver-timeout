package to.wim.screensavertimeout.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.RadioButtonDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Switch
import androidx.tv.material3.SwitchDefaults
import androidx.tv.material3.Text
import androidx.tv.material3.SelectableSurfaceDefaults
import kotlinx.coroutines.launch
import to.wim.screensavertimeout.R
import to.wim.screensavertimeout.logic.DurationParts
import to.wim.screensavertimeout.logic.ScreenLayout
import to.wim.screensavertimeout.logic.TilePosition
import to.wim.screensavertimeout.logic.Timeouts
import to.wim.screensavertimeout.ui.theme.GroupTile
import to.wim.screensavertimeout.ui.theme.Look

/** Room around the tiles, so a focused tile can grow without being cut off by the scroll area. */
private val Gutter = 12.dp
private val SideWidth = 372.dp

/** The one screen. [resumes] changes each time the app comes to the front. */
@Composable
fun HomeScreen(resumes: Int) {
    val context = LocalContext.current
    val controller = remember { HomeController(context) }
    val scope = rememberCoroutineScope()
    val settings by controller.settings.collectAsState(initial = null)
    var canWrite by remember { mutableStateOf(controller.canWrite()) }
    var currentMs by remember { mutableStateOf(controller.currentMs()) }
    var noSettingsScreen by remember { mutableStateOf(false) }

    fun refresh() {
        canWrite = controller.canWrite()
        currentMs = controller.currentMs()
    }

    fun act(action: suspend () -> Unit) {
        scope.launch {
            action()
            refresh()
        }
    }

    LaunchedEffect(resumes) {
        controller.onShown()
        refresh()
    }

    val current = settings ?: return
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (canWrite) {
            TimeoutContent(
                state = HomeState(canWrite = true, currentMs = currentMs, settings = current),
                onChoose = { ms -> act { controller.choose(ms) } },
                onKeepSet = { keep -> act { controller.setKeepSet(keep) } },
                onRestore = { act { controller.restore() } },
            )
        } else {
            PermissionNeeded(
                packageName = controller.packageName,
                noSettingsScreen = noSettingsScreen,
                onCheckAgain = { act { controller.onShown() } },
                onOpenSettings = { noSettingsScreen = !controller.openPermissionSettings(context) },
            )
        }
    }
}

/**
 * The page: the title, a header card and [side] on the left, [main] on the right. With much larger
 * text the two no longer fit beside each other and everything becomes one scrolling column.
 * 48 × 27 dp stays free around it for TV overscan.
 */
@Composable
private fun Page(
    header: @Composable () -> Unit,
    side: (@Composable () -> Unit)?,
    main: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    if (ScreenLayout.twoColumns(LocalDensity.current.fontScale)) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = 48.dp, top = 27.dp, end = 48.dp - Gutter, bottom = 27.dp),
            horizontalArrangement = Arrangement.spacedBy(44.dp - Gutter),
        ) {
            Column(Modifier.width(SideWidth).fillMaxHeight()) {
                Title()
                Spacer(Modifier.height(24.dp))
                header()
                if (side != null) {
                    Spacer(Modifier.height(14.dp))
                    side()
                }
                Spacer(Modifier.weight(1f))
                Footer()
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(scroll)
                    .padding(start = Gutter, top = 68.dp, end = Gutter, bottom = Gutter),
                content = main,
            )
        }
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 48.dp, vertical = 27.dp)
                .widthIn(max = 720.dp),
        ) {
            Title()
            Spacer(Modifier.height(24.dp))
            header()
            Spacer(Modifier.height(24.dp))
            main()
            if (side != null) {
                Spacer(Modifier.height(24.dp))
                side()
            }
            Spacer(Modifier.height(24.dp))
            Footer()
        }
    }
}

@Composable
private fun Title() {
    Text(
        stringResource(R.string.app_name),
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() },
    )
}

/** The illustrated card at the top of the left column. */
@Composable
private fun HeaderCard(
    illustration: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .background(Look.Tile, Look.Card)
            .padding(22.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(illustration),
            contentDescription = null,
            modifier = Modifier.width(104.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
}

@Composable
private fun TimeoutContent(
    state: HomeState,
    onChoose: (Int) -> Unit,
    onKeepSet: (Boolean) -> Unit,
    onRestore: () -> Unit,
) {
    val first = remember { FocusRequester() }
    val settings = state.settings
    val now = durationText(state.currentMs)
    val nowSentence = if (now == null) stringResource(R.string.current_unknown) else stringResource(R.string.now_starts_after, now)
    Page(
        header = {
            // Read out as one sentence; shown as a label with the time large below it.
            HeaderCard(
                R.drawable.ill_tv_moon,
                Modifier.clearAndSetSemantics { contentDescription = nowSentence },
            ) {
                if (now == null) {
                    Text(nowSentence, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        stringResource(R.string.now_starts_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(now, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        // Right from the switch always lands on the first choice, wherever the switch sits.
        side = {
            KeepSetPill(
                checked = settings.keepSet,
                onChange = onKeepSet,
                modifier = Modifier.focusProperties { right = first },
            )
        },
    ) {
        SectionHeader(stringResource(R.string.section_start_after))
        Column(verticalArrangement = Arrangement.spacedBy(Look.TileGap)) {
            Timeouts.choices.forEachIndexed { index, ms ->
                val selected = settings.targetMs == ms
                GroupTile(
                    position = TilePosition.of(index, Timeouts.choices.size),
                    selected = selected,
                    onClick = { onChoose(ms) },
                    headline = { Text(durationText(ms).orEmpty()) },
                    trailing = { focused ->
                        val onTile = if (focused) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        RadioButton(
                            selected = selected,
                            onClick = null,
                            colors =
                                RadioButtonDefaults.colors(
                                    selectedColor = onTile,
                                    unselectedColor = if (focused) onTile else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                        )
                    },
                    modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                )
            }
        }
        Text(
            stringResource(R.string.philips_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, top = 10.dp, end = 16.dp),
        )
        val original = settings.originalMs
        if (original != null) {
            Spacer(Modifier.height(24.dp))
            GroupTile(
                position = TilePosition.Only,
                onClick = onRestore,
                headline = { Text(stringResource(R.string.restore_title)) },
                supporting = { Text(stringResource(R.string.restore_summary, durationText(original).orEmpty())) },
                leading = {
                    Icon(
                        painterResource(R.drawable.ic_restore),
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.Center).size(24.dp),
                    )
                },
            )
        }
    }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    // "Restore" disappears when it is used, while it has the focus: give the focus to the choices.
    val canRestore = settings.originalMs != null
    LaunchedEffect(canRestore) { if (!canRestore) runCatching { first.requestFocus() } }
}

/** The app's main switch, as a coloured pill: filled while on, and primary while it has the focus. */
@Composable
private fun KeepSetPill(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = checked,
        onClick = { onChange(!checked) },
        modifier =
            modifier.fillMaxWidth().semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
            },
        interactionSource = interactions,
        shape = SelectableSurfaceDefaults.shape(shape = Look.Pill),
        colors =
            SelectableSurfaceDefaults.colors(
                containerColor = Look.Tile,
                contentColor = scheme.onSurface,
                focusedContainerColor = scheme.primary,
                focusedContentColor = scheme.onPrimary,
                pressedContainerColor = scheme.primary,
                pressedContentColor = scheme.onPrimary,
                selectedContainerColor = scheme.primaryContainer,
                selectedContentColor = scheme.onPrimaryContainer,
                focusedSelectedContainerColor = scheme.primary,
                focusedSelectedContentColor = scheme.onPrimary,
                pressedSelectedContainerColor = scheme.primary,
                pressedSelectedContentColor = scheme.onPrimary,
            ),
        scale =
            SelectableSurfaceDefaults.scale(
                focusedScale = Look.FOCUS_SCALE,
                focusedSelectedScale = Look.FOCUS_SCALE,
            ),
    ) {
        Row(
            Modifier.padding(start = 26.dp, top = 14.dp, end = 22.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.keep_set_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(stringResource(R.string.keep_set_summary), style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors =
                    if (focused) {
                        SwitchDefaults.colors(
                            checkedThumbColor = scheme.primary,
                            checkedTrackColor = scheme.onPrimary,
                            uncheckedThumbColor = scheme.onPrimary,
                            uncheckedTrackColor = scheme.primary,
                            uncheckedBorderColor = scheme.onPrimary,
                        )
                    } else {
                        SwitchDefaults.colors(
                            checkedThumbColor = scheme.onPrimary,
                            checkedTrackColor = scheme.primary,
                        )
                    },
            )
        }
    }
}

/** Setup-needed state: the screen can't work yet. Same page, with the steps on the right. */
@Composable
private fun PermissionNeeded(
    packageName: String,
    noSettingsScreen: Boolean,
    onCheckAgain: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val first = remember { FocusRequester() }
    Page(
        header = {
            HeaderCard(R.drawable.ill_tv_lock) {
                Text(
                    stringResource(R.string.setup_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() },
                )
            }
        },
        side = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Look.Tile, RoundedCornerShape(Look.GroupCorner))
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.setup_body), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.adb_command, packageName),
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
            )
            if (noSettingsScreen) {
                Text(
                    stringResource(R.string.no_settings_screen),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            Modifier.padding(start = 4.dp, top = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SetupButton(stringResource(R.string.action_check_again), onCheckAgain, Modifier.focusRequester(first))
            if (!noSettingsScreen) {
                SetupButton(stringResource(R.string.action_open_settings), onOpenSettings)
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
}

/** A tonal button that takes the primary colour while it has the focus, like the tiles. */
@Composable
private fun SetupButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier,
        colors =
            ButtonDefaults.colors(
                containerColor = scheme.surfaceVariant,
                contentColor = scheme.onSurface,
                focusedContainerColor = scheme.primary,
                focusedContentColor = scheme.onPrimary,
                pressedContainerColor = scheme.primary,
                pressedContentColor = scheme.onPrimary,
            ),
    ) {
        Text(text)
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, bottom = 10.dp).semantics { heading() },
    )
}

@Composable
private fun Footer() {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    Text(
        stringResource(R.string.footer, stringResource(R.string.app_name), version),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp),
    )
}

/** "1 minute", "30 seconds", or null when the TV reports no value. */
@Composable
private fun durationText(ms: Int?): String? =
    when (val parts = DurationParts.of(ms)) {
        is DurationParts.Minutes -> pluralStringResource(R.plurals.duration_minutes, parts.count, parts.count)
        is DurationParts.Seconds -> pluralStringResource(R.plurals.duration_seconds, parts.count, parts.count)
        DurationParts.Unknown -> null
    }
