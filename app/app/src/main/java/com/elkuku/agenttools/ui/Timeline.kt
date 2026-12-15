package com.elkuku.agenttools.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elkuku.agenttools.R
import com.elkuku.agenttools.data.AgentStatEntry
import com.elkuku.agenttools.data.CustomMedalTier
import com.elkuku.agenttools.data.DoneBanner
import com.elkuku.agenttools.data.LEVEL_NAMES
import com.elkuku.agenttools.data.TimelineEvent
import com.elkuku.agenttools.data.TimelineItem
import com.elkuku.agenttools.data.TimelineKind
import com.elkuku.agenttools.data.TravelEdge
import com.elkuku.agenttools.data.day
import com.elkuku.agenttools.data.filtered
import com.elkuku.agenttools.data.hasSeveralYears
import com.elkuku.agenttools.data.isInTravel
import com.elkuku.agenttools.data.kind
import com.elkuku.agenttools.data.medalFor
import com.elkuku.agenttools.data.overlappingTravel
import com.elkuku.agenttools.data.timeline
import com.elkuku.agenttools.data.uploadDays
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The longest event text, as web's `TimelineEvent::$text`. */
private const val EVENT_TEXT_MAX = 500

/**
 * The timeline on "My stats": its title opens the timeline screen, below the number of uploads,
 * events, travels and banners done with a day.
 */
@Composable
fun TimelineSummary(entries: List<AgentStatEntry>, events: List<TimelineEvent>, banners: List<DoneBanner>, onOpen: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 4.dp),
    ) {
        Text(stringResource(R.string.timeline), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_bi_chevron_right), contentDescription = null, modifier = Modifier.size(16.dp))
    }
    // A travel once, not its end and its start
    val counts = remember(entries, events, banners) {
        timeline(entries, events, banners).filterNot { it is TimelineItem.Event && it.edge == TravelEdge.END }.groupingBy { it.kind }.eachCount()
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            TimelineKind.UPLOAD to R.string.timeline_filter_uploads,
            TimelineKind.EVENT to R.string.timeline_filter_events,
            TimelineKind.TRAVEL to R.string.timeline_filter_travels,
            TimelineKind.BANNER to R.string.timeline_filter_banners,
        ).forEach { (kind, label) -> Count(counts[kind] ?: 0, label, Modifier.weight(1f)) }
    }
}

/**
 * The stats uploads with what changed, the custom [events], the [medals] of ended events and
 * the Bannergress [banners] done
 * with a day, newest first, as web's timeline. With [onEditEvent] (the own timeline) an event
 * opens for editing, [onAddEvent] adds one, [onOpenBanners] opens the Bannergress screen.
 * Without [title] (on its own screen, which has it) only the add button. Below the chart, as
 * web's, the days (a calendar with the days with an upload) zoom the chart and filter the list;
 * with [compare] (the own timeline) a toggle shows what changed between two uploads instead
 * ([StatsComparison]).
 */
@Composable
fun Timeline(
    entries: List<AgentStatEntry>,
    events: List<TimelineEvent>,
    banners: List<DoneBanner> = emptyList(),
    medals: List<CustomMedalTier> = emptyList(),
    onEditEvent: ((TimelineEvent) -> Unit)? = null,
    onAddEvent: (() -> Unit)? = null,
    onOpenBanners: (() -> Unit)? = null,
    title: Boolean = true,
    compare: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (title) {
            Text(stringResource(R.string.timeline), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        } else {
            Spacer(Modifier.weight(1f))
        }
        onAddEvent?.let { add ->
            TextButton(onClick = add) {
                Icon(painterResource(R.drawable.ic_bi_plus_lg), contentDescription = null, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.event_add), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }

    // The days shown (both included), for the chart and the list; null for all
    var from by rememberSaveable { mutableStateOf<String?>(null) }
    var to by rememberSaveable { mutableStateOf<String?>(null) }
    val range = from?.let { start -> to?.let { end -> LocalDate.parse(start)..LocalDate.parse(end) } }

    TimelineChart(entries, events, range)

    // The comparison instead of the list, with the uploads chosen on a day with several
    var comparing by rememberSaveable { mutableStateOf(false) }
    var fromId by rememberSaveable { mutableStateOf<Int?>(null) }
    var toId by rememberSaveable { mutableStateOf<Int?>(null) }
    val days = remember(entries) { uploadDays(entries) }
    RangeRow(
        range,
        days.keys,
        onRange = {
            from = it?.start?.toString()
            to = it?.endInclusive?.toString()
            fromId = null
            toId = null
        },
        comparing = (comparing to { shown: Boolean -> comparing = shown }).takeIf { compare },
    )
    if (compare && comparing) {
        StatsComparison(entries, days, range, fromId to toId) { start, end ->
            fromId = start
            toId = end
        }
        return
    }

    val items = remember(entries, events, banners, medals) { timeline(entries, events, banners, medals) }
    if (items.isEmpty()) {
        Text(stringResource(R.string.no_stats), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    // Filters in one row: what and when (as web's)
    var singleEvents by rememberSaveable { mutableStateOf(true) }
    var travels by rememberSaveable { mutableStateOf(true) }
    var bannersShown by rememberSaveable { mutableStateOf(true) }
    var eventMedalsShown by rememberSaveable { mutableStateOf(true) }
    var medals by rememberSaveable { mutableStateOf(true) }
    var newLevels by rememberSaveable { mutableStateOf(true) }
    TimelineFilters(
        medals = medals to { medals = it },
        newLevels = newLevels to { newLevels = it },
        events = singleEvents to { singleEvents = it },
        travels = travels to { travels = it },
        // Only for those who have them
        banners = (bannersShown to { shown: Boolean -> bannersShown = shown }).takeIf { items.any { it is TimelineItem.Banner } },
        eventMedals = (eventMedalsShown to { shown: Boolean -> eventMedalsShown = shown }).takeIf { items.any { it is TimelineItem.Medal } },
    )

    val kinds = buildSet {
        if (singleEvents) add(TimelineKind.EVENT)
        if (travels) add(TimelineKind.TRAVEL)
        if (bannersShown) add(TimelineKind.BANNER)
        if (eventMedalsShown) add(TimelineKind.MEDAL)
    }
    val shown = items.filtered(kinds, range, medals, newLevels)
    if (shown.isEmpty()) {
        Text(stringResource(R.string.timeline_filter_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    val colors = timelineColors()
    val travelEvents = remember(events) { events.filter { it.isTravel } }
    // The banners done that show their picture (by bannerId); collapsed at first, as web's
    var openBanners by remember { mutableStateOf(emptySet<String>()) }
    // On a timeline over several years (whatever the filters leave) each can be collapsed, as web's:
    // the topmost shown is open, the others are not, until the user opens (true) or collapses them
    val collapsible = remember(items) { items.hasSeveralYears() }
    var chosenYears by rememberSaveable { mutableStateOf(emptyMap<Int, Boolean>()) }
    Column {
        shown.forEachIndexed { index, item ->
            // A year's label before its newest entry, as web's; in a travel over the new year with its line
            val year = item.day.year
            val collapsed = collapsible && !(chosenYears[year] ?: (year == shown.first().day.year))
            if (index == 0 || shown[index - 1].day.year != year) {
                val inTravel = travels && ((item is TimelineItem.Event && item.edge == TravelEdge.START) || item.isInTravel(travelEvents))
                YearRow(
                    year,
                    // A collapsed year has no entries to lead the line to
                    travelLine = TravelLine.THROUGH.takeIf { inTravel && !collapsed },
                    open = !collapsed,
                    onOpen = { open: Boolean -> chosenYears = chosenYears + (year to open) }.takeIf { collapsible },
                )
            }
            if (collapsed) return@forEachIndexed
            // The travel line goes with the travels
            val travelLine = when {
                !travels -> null
                item is TimelineItem.Event && item.edge == TravelEdge.END -> TravelLine.END
                item is TimelineItem.Event && item.edge == TravelEdge.START -> TravelLine.START
                item.isInTravel(travelEvents) -> TravelLine.THROUGH
                else -> null
            }
            when (item) {
                is TimelineItem.Upload -> TimelineRow(dot = colors.ap, last = index == shown.lastIndex, travelLine = travelLine) { UploadItem(item) }
                is TimelineItem.Event -> TimelineRow(
                    dot = if (item.event.isTravel) colors.travel else colors.event,
                    last = index == shown.lastIndex,
                    travelLine = travelLine,
                    modifier = onEditEvent?.let { edit -> Modifier.clickable { edit(item.event) } } ?: Modifier,
                ) { EventItem(item.event, item.edge) }
                is TimelineItem.Banner -> {
                    val open = item.banner.bannerId in openBanners
                    TimelineRow(
                        dot = MaterialTheme.colorScheme.onSurfaceVariant,
                        last = index == shown.lastIndex,
                        travelLine = travelLine,
                        modifier = Modifier.clickable {
                            openBanners = if (open) openBanners - item.banner.bannerId else openBanners + item.banner.bannerId
                        },
                    ) { BannerItem(item.banner, open, onOpenBanners) }
                }
                is TimelineItem.Medal -> TimelineRow(dot = colors.event, last = index == shown.lastIndex, travelLine = travelLine) {
                    MedalItem(item.medal)
                }
            }
        }
    }
}

/** A chip for the uploads with medals and with a new level and per kind of event (on/off and its setter). */
@Composable
private fun TimelineFilters(
    medals: Pair<Boolean, (Boolean) -> Unit>,
    newLevels: Pair<Boolean, (Boolean) -> Unit>,
    events: Pair<Boolean, (Boolean) -> Unit>,
    travels: Pair<Boolean, (Boolean) -> Unit>,
    banners: Pair<Boolean, (Boolean) -> Unit>?,
    eventMedals: Pair<Boolean, (Boolean) -> Unit>?,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            // The uploads with a medal at a higher tier, with a new level (those with a milestone are always there)
            Triple(R.string.timeline_filter_medals, R.drawable.ic_bi_award, medals),
            Triple(R.string.timeline_filter_new_level, R.drawable.ic_bi_graph_up_arrow, newLevels),
            Triple(R.string.timeline_filter_events, R.drawable.ic_bi_flag_fill, events),
            Triple(R.string.timeline_filter_travels, R.drawable.ic_bi_airplane_fill, travels),
            banners?.let { Triple(R.string.timeline_filter_banners, R.drawable.ic_bi_grid_3x3_gap, it) },
            eventMedals?.let { Triple(R.string.timeline_filter_event_medals, R.drawable.ic_bi_award, it) },
        ).filterNotNull().forEach { (label, icon, state) ->
            val (selected, onChange) = state
            FilterChip(
                selected = selected,
                onClick = { onChange(!selected) },
                label = { Text(stringResource(label)) },
                leadingIcon = { Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(14.dp)) },
            )
        }
    }
}

/**
 * The days shown (null: all), chosen in a calendar with only [days] (those with an upload), and
 * with [comparing] (the own timeline: shown and its setter) the toggle between the list and the
 * comparison, as web's row below the chart.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RangeRow(
    range: ClosedRange<LocalDate>?,
    days: Set<LocalDate>,
    onRange: (ClosedRange<LocalDate>?) -> Unit,
    comparing: Pair<Boolean, (Boolean) -> Unit>?,
) {
    var choosingRange by remember { mutableStateOf(false) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = range != null,
            onClick = { choosingRange = true },
            leadingIcon = { Icon(painterResource(R.drawable.ic_bi_calendar3), contentDescription = null, modifier = Modifier.size(14.dp)) },
            // The days in the app's language, as the list's
            label = {
                Text(
                    range?.let {
                        if (it.start == it.endInclusive) localDate(it.start.toString()) else "${localDate(it.start.toString())} – ${localDate(it.endInclusive.toString())}"
                    } ?: stringResource(R.string.timeline_filter_all_dates),
                )
            },
        )
        comparing?.let { (shown, onShown) ->
            SingleChoiceSegmentedButtonRow {
                listOf(false to R.string.timeline, true to R.string.compare_short).forEachIndexed { index, (value, label) ->
                    SegmentedButton(
                        selected = shown == value,
                        onClick = { onShown(value) },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                        icon = {
                            Icon(
                                painterResource(if (value) R.drawable.ic_bi_arrow_left_right else R.drawable.ic_bi_list_ul),
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        },
                    ) { Text(stringResource(label), maxLines = 1) }
                }
            }
        }
    }

    if (choosingRange) {
        DateRangeDialog(
            range,
            days,
            onRange = {
                onRange(it)
                choosingRange = false
            },
            onDismiss = { choosingRange = false },
        )
    }
}

/**
 * Picks the first and the last day, only [days] (with an upload; none: every day); [onRange] gets
 * null for all days. A single day is from and to.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeDialog(range: ClosedRange<LocalDate>?, days: Set<LocalDate>, onRange: (ClosedRange<LocalDate>?) -> Unit, onDismiss: () -> Unit) {
    val millis = { date: LocalDate -> date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
    val date = { millis: Long -> Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate() }
    val years = remember(days) { days.map { it.year }.toSet() }
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = range?.start?.let(millis),
        initialSelectedEndDateMillis = range?.endInclusive?.let(millis),
        // The latest upload's month
        initialDisplayedMonthMillis = (range?.endInclusive ?: days.maxOrNull())?.let(millis),
        yearRange = if (years.isEmpty()) DatePickerDefaults.YearRange else years.min()..years.max(),
        selectableDates = remember(days) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = days.isEmpty() || date(utcTimeMillis) in days

                override fun isSelectableYear(year: Int) = years.isEmpty() || year in years
            }
        },
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedStartDateMillis?.let(date)?.let { start -> onRange(start..(state.selectedEndDateMillis?.let(date) ?: start)) }
                },
                enabled = state.selectedStartDateMillis != null,
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            Row {
                if (range != null) {
                    TextButton(onClick = { onRange(null) }) { Text(stringResource(R.string.timeline_filter_all_dates)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    ) {
        // The toggle types the days: quicker than scrolling back years
        DateRangePicker(state, modifier = Modifier.weight(1f))
    }
}

/** Where a row is on a travel's line beside the timeline: its end (newest first: above), in it, its start. */
private enum class TravelLine { END, THROUGH, START }

/**
 * A year's label on the line (centered on it, as web's), before its newest entry; [travelLine] in
 * a travel over the new year. With [onOpen] a tap collapses the year or opens it again.
 */
@Composable
private fun YearRow(year: Int, travelLine: TravelLine?, open: Boolean, onOpen: ((Boolean) -> Unit)?) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val travel = timelineColors().travel
    val stateText = stringResource(if (open) R.string.timeline_year_open else R.string.timeline_year_collapsed)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                onOpen?.let {
                    Modifier
                        .toggleable(value = open, role = Role.Button, onValueChange = it)
                        .semantics { stateDescription = stateText }
                } ?: Modifier,
            )
            .padding(bottom = 8.dp)
            .drawBehind {
                // As TimelineRow's: the timeline 12 dp left of its 36 dp column's end, the travel line left of it
                drawLine(line, Offset(24.dp.toPx(), 0f), Offset(24.dp.toPx(), size.height + 8.dp.toPx()), strokeWidth = 2.dp.toPx())
                if (travelLine != null) {
                    drawLine(travel, Offset(6.dp.toPx(), 0f), Offset(6.dp.toPx(), size.height + 8.dp.toPx()), strokeWidth = 3.dp.toPx())
                }
            },
    ) {
        // The label's middle on the line, also when it is wider than the column
        Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            Text(
                year.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .wrapContentWidth(unbounded = true)
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
        if (onOpen != null) {
            Icon(
                painterResource(R.drawable.ic_bi_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 14.dp).size(14.dp).rotate(if (open) 90f else 0f),
            )
        }
    }
}

/**
 * An entry next to the line, with its dot; the line ends at the [last] one. On the left of it the
 * [travelLine]: from the end of a travel down to its start, with an elbow to their dots.
 */
@Composable
private fun TimelineRow(dot: Color, last: Boolean, modifier: Modifier = Modifier, travelLine: TravelLine? = null, content: @Composable () -> Unit) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val travel = timelineColors().travel
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .fillMaxHeight()
                .drawBehind {
                    // The timeline in the right 24 dp, the travel line left of it
                    val x = size.width - 12.dp.toPx()
                    val middle = 12.dp.toPx()
                    drawLine(line, Offset(x, 0f), Offset(x, if (last) middle else size.height), strokeWidth = 2.dp.toPx())

                    val travelX = 6.dp.toPx()
                    val radius = 6.dp.toPx()
                    val path = Path()
                    when (travelLine) {
                        TravelLine.END -> path.apply {
                            moveTo(x, middle)
                            lineTo(travelX + radius, middle)
                            quadraticTo(travelX, middle, travelX, middle + radius)
                            lineTo(travelX, size.height)
                        }
                        TravelLine.THROUGH -> path.apply {
                            moveTo(travelX, 0f)
                            lineTo(travelX, size.height)
                        }
                        TravelLine.START -> path.apply {
                            moveTo(travelX, 0f)
                            lineTo(travelX, middle - radius)
                            quadraticTo(travelX, middle, travelX + radius, middle)
                            lineTo(x, middle)
                        }
                        null -> {}
                    }
                    drawPath(path, travel, style = Stroke(width = 3.dp.toPx()))
                },
        ) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(12.dp).background(dot, CircleShape))
        }
        Column(modifier = Modifier.padding(start = 8.dp, bottom = 16.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            content()
        }
    }
}

/** A day (yyyy-MM-dd) of the list in the app's language, without the time, as web's (Oct 22, 2026 / 22.10.2026). */
@Composable
private fun localDate(day: String): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    return runCatching { LocalDate.parse(day).format(format) }.getOrDefault(day)
}

@Composable
private fun UploadItem(item: TimelineItem.Upload) {
    val result = item.result

    // Level and AP are in the chart; the list shows only what changed
    Text(localDate(result.entry.datetime.take(10)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (result.isFirstImport) {
        Text(stringResource(R.string.first_upload), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    result.newLevel?.let { Text(stringResource(R.string.new_level, it), fontWeight = FontWeight.Bold) }
    result.recursions?.let {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Image(painterResource(R.drawable.unique_badge_simulacrum), contentDescription = null, modifier = Modifier.size(32.dp))
            Text(stringResource(R.string.timeline_recursion, it))
        }
    }
    if (result.medalUps.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            result.medalUps.forEach { (column, level) ->
                medalBadge(column, level)?.let { badge ->
                    Image(
                        painterResource(badge),
                        contentDescription = "${medalFor(column)?.name}: ${LEVEL_NAMES[level - 1]}",
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EventItem(event: TimelineEvent, edge: TravelEdge?) {
    val colors = timelineColors()
    // A travel's end and start each with its day
    Text(
        when (edge) {
            TravelEdge.END -> "${localDate(event.endDate.orEmpty())} · ${stringResource(R.string.timeline_travel_end)}"
            TravelEdge.START -> "${localDate(event.date)} · ${stringResource(R.string.timeline_travel_start)}"
            null -> localDate(event.date)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            painterResource(if (event.isTravel) R.drawable.ic_bi_airplane_fill else R.drawable.ic_bi_flag_fill),
            contentDescription = stringResource(if (event.isTravel) R.string.chart_travel else R.string.chart_event),
            tint = if (event.isTravel) colors.travel else colors.event,
            modifier = Modifier.padding(top = 3.dp).size(16.dp),
        )
        Text(event.text)
    }
}

/** The medal of an event that ended on its day, as earned. */
@Composable
private fun MedalItem(medal: CustomMedalTier) {
    Column {
        Text(localDate(medal.medal.endDate.orEmpty()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssetMedal(medal.imageName, medal.label, size = 40.dp)
            Text(medal.label)
        }
    }
}

/**
 * A banner done: its day and title; [open] (a tap) also its picture (the missions' medals) and,
 * with [onOpenBanners] (the own timeline), a button to My banners.
 */
@Composable
private fun BannerItem(banner: DoneBanner, open: Boolean, onOpenBanners: (() -> Unit)?) {
    Text(localDate(banner.doneAt.orEmpty()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            painterResource(R.drawable.ic_bi_grid_3x3_gap),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 3.dp).size(16.dp),
        )
        Text(stringResource(R.string.bannergress_timeline_done, banner.title), modifier = Modifier.weight(1f))
        Icon(
            painterResource(R.drawable.ic_bi_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 3.dp).size(14.dp).rotate(if (open) 90f else 0f),
        )
    }
    if (open) {
        banner.banner.pictureUrl?.let { BannerPicture(it) }
        onOpenBanners?.let { openBanners ->
            TextButton(onClick = openBanners, contentPadding = PaddingValues(0.dp)) { Text(stringResource(R.string.my_banners)) }
        }
    }
}

/**
 * Adds or changes a custom event: a date (today for a new one), an optional end date (an event
 * over several days, e.g. a travel; it must not overlap another of the [events]' travels, as web
 * checks) and a text. [onDelete] for a saved event; [onSave] gets the event with the changes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineEventDialog(
    event: TimelineEvent?,
    events: List<TimelineEvent>,
    onSave: (TimelineEvent) -> Unit,
    onDelete: ((TimelineEvent) -> Unit)?,
    onDismiss: () -> Unit,
) {
    var date by rememberSaveable { mutableStateOf(event?.date ?: LocalDate.now().toString()) }
    var endDate by rememberSaveable { mutableStateOf(event?.endDate) }
    var text by rememberSaveable { mutableStateOf(event?.text.orEmpty()) }
    // Which date the picker sets: the date or the end date; null when closed
    var picking by rememberSaveable { mutableStateOf<Boolean?>(null) }
    // ISO dates compare as text
    val endBeforeStart = endDate?.let { it < date } ?: false
    val overlapping = if (endBeforeStart) null else overlappingTravel(TimelineEvent(event?.id, date, text, endDate), events)

    picking?.let { pickingEnd ->
        val initial = (if (pickingEnd) endDate ?: date else date)
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = LocalDate.parse(initial).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        val picked = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        if (pickingEnd) endDate = picked else date = picked
                    }
                    picking = null
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(pickerState) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (event?.id == null) R.string.event_add else R.string.event_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.event_date), modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { picking = false }) { Text(date) }
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.event_end_date), modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { picking = true }) { Text(endDate ?: stringResource(R.string.event_end_date_none)) }
                        if (endDate != null) {
                            IconButton(onClick = { endDate = null }) {
                                Icon(painterResource(R.drawable.ic_bi_x_lg), contentDescription = stringResource(R.string.event_end_date_clear), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Text(
                        when {
                            endBeforeStart -> stringResource(R.string.event_end_date_invalid)
                            overlapping != null -> stringResource(
                                R.string.event_travels_overlap,
                                overlapping.text.lineSequence().first(),
                                overlapping.date,
                                overlapping.endDate.orEmpty(),
                            )
                            else -> stringResource(R.string.event_end_date_hint)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (endBeforeStart || overlapping != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(EVENT_TEXT_MAX) },
                    label = { Text(stringResource(R.string.event_text)) },
                    supportingText = { Text(stringResource(R.string.event_text_hint)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(TimelineEvent(event?.id, date, text.trim(), endDate)) }, enabled = text.isNotBlank() && !endBeforeStart && overlapping == null) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            Row {
                if (event?.id != null && onDelete != null) {
                    TextButton(onClick = { onDelete(event) }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}
