package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.data.CompanionCard
import com.example.data.EmotionalMood
import com.example.ui.components.CompanionAvatar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MoodPill
import com.example.ui.viewmodel.UiState

@Composable
fun BookingsScreen(
    bookingsState: UiState<List<Booking>>,
    onMarkCompleted: (String) -> Unit,
    onCancelBooking: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = "Hangout Bookings",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Your rented friend & dating sessions",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))

        when (bookingsState) {
            UiState.Loading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Could not load bookings",
                    subtitle = bookingsState.message
                )
            }
            is UiState.Success -> {
                val bookings = bookingsState.data
                if (bookings.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "No hangouts booked yet",
                        subtitle = "Tap Book on any Boy or Girl companion in Discover to plan a coffee date, walk, or hangout."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(bookings, key = { it.id }) { booking ->
                            BookingCard(
                                booking = booking,
                                onMarkCompleted = { onMarkCompleted(booking.id) },
                                onCancelBooking = { onCancelBooking(booking.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingCard(
    booking: Booking,
    onMarkCompleted: () -> Unit,
    onCancelBooking: () -> Unit
) {
    val statusColor = when (booking.status) {
        "CONFIRMED" -> MaterialTheme.colorScheme.tertiary
        "COMPLETED" -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_card_${booking.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                CompanionAvatar(
                    avatarKey = booking.avatarKey,
                    displayName = booking.companionName,
                    gender = booking.companionGender,
                    size = 54.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${booking.companionName} (${booking.companionGender})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            color = statusColor.copy(alpha = 0.14f),
                            contentColor = statusColor,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = booking.status,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = booking.activityType,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${booking.dateLabel} • ${booking.timeSlot} (${booking.durationHours}h)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Rs. ${booking.totalCost}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))
            MoodPill(moodLabel = booking.moodAtBooking)

            if (booking.notes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = booking.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (booking.status == "CONFIRMED") {
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onMarkCompleted,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Complete")
                    }
                    OutlinedButton(
                        onClick = onCancelBooking,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookHangoutSheet(
    companion: CompanionCard,
    defaultMood: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmBooking: (
        activityType: String,
        dateLabel: String,
        timeSlot: String,
        durationHours: Long,
        moodAtBooking: String,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activities = listOf(
        "Coffee & Deep Talk",
        "City Walk",
        "Movie & Boba",
        "Dinner Date",
        "Event Plus-One",
        "Gaming Duo"
    )
    val dates = listOf("Today", "Tomorrow", "This Saturday", "This Sunday")
    val slots = listOf("11:00 AM", "2:30 PM", "5:00 PM", "7:30 PM")

    var selectedActivity by remember { mutableStateOf(activities.first()) }
    var selectedDate by remember { mutableStateOf(dates[1]) }
    var selectedSlot by remember { mutableStateOf(slots[2]) }
    var durationHours by remember { mutableLongStateOf(2L) }
    var selectedMood by remember { mutableStateOf(EmotionalMood.fromLabel(defaultMood)) }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompanionAvatar(
                    avatarKey = companion.avatarKey,
                    displayName = companion.displayName,
                    gender = companion.gender,
                    size = 52.dp
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Book ${companion.displayName}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${companion.gender} Companion • Rs. ${companion.hourlyRate}/hr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text("Activity", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                activities.forEach { activity ->
                    FilterChip(
                        selected = selectedActivity == activity,
                        onClick = { selectedActivity = activity },
                        label = { Text(activity) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text("Day", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dates.forEach { day ->
                    FilterChip(
                        selected = selectedDate == day,
                        onClick = { selectedDate = day },
                        label = { Text(day) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text("Time Slot", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                slots.forEach { slot ->
                    FilterChip(
                        selected = selectedSlot == slot,
                        onClick = { selectedSlot = slot },
                        label = { Text(slot) }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Duration", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (durationHours > 1L) durationHours-- },
                        enabled = durationHours > 1L
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease hours")
                    }
                    Text(
                        text = "$durationHours hr${if (durationHours > 1) "s" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(
                        onClick = { if (durationHours < 6L) durationHours++ },
                        enabled = durationHours < 6L
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase hours")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text("Current Mood for this Hangout", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmotionalMood.entries.forEach { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { selectedMood = mood },
                        label = { Text(mood.label) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Meetup spot or notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    onConfirmBooking(
                        selectedActivity,
                        selectedDate,
                        selectedSlot,
                        durationHours,
                        selectedMood.label,
                        notes
                    )
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_booking_button")
            ) {
                Text(
                    text = "Confirm Hangout • Rs. ${durationHours * companion.hourlyRate}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
