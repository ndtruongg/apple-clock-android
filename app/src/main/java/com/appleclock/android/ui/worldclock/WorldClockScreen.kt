package com.appleclock.android.ui.worldclock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appleclock.android.data.WorldCityCatalog
import com.appleclock.android.data.model.WorldCity
import com.appleclock.android.service.AlarmCalculator
import com.appleclock.android.ui.components.AppleMiniAnalogClock
import com.appleclock.android.ui.components.IosDivider
import com.appleclock.android.ui.components.IosModalSheet
import com.appleclock.android.ui.theme.IosColors
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun WorldClockScreen(
    cities: List<WorldCity>,
    nowEpochMs: Long,
    onAddCity: (WorldCity) -> Unit,
    onRemoveCity: (String) -> Unit,
    onMoveCity: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var isEditing by remember { mutableStateOf(false) }
    var showAnalogFaces by remember { mutableStateOf(false) }
    var showAddCitySheet by remember { mutableStateOf(false) }

    val nowInstant = remember(nowEpochMs / 1000L) { Instant.ofEpochMilli(nowEpochMs) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(IosColors.Black)
    ) {
        // iOS Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEditing) "Done" else "Edit",
                color = if (cities.isEmpty()) IosColors.LabelTertiary else IosColors.Orange,
                fontSize = 17.sp,
                fontWeight = if (isEditing) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.clickable(enabled = cities.isNotEmpty()) {
                    isEditing = !isEditing
                }
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showAnalogFaces = !showAnalogFaces },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = "Toggle analog dials",
                        tint = if (showAnalogFaces) IosColors.Orange else IosColors.LabelSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = { showAddCitySheet = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add city",
                        tint = IosColors.Orange,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        Text(
            text = "World Clock",
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))
        IosDivider()

        if (cities.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No World Clocks",
                    color = IosColors.LabelSecondary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(cities, key = { _, item -> item.id }) { index, city ->
                    Column(modifier = Modifier.animateItem()) {
                        WorldCityRow(
                            city = city,
                            nowInstant = nowInstant,
                            isEditing = isEditing,
                            showAnalog = showAnalogFaces,
                            canMoveUp = index > 0,
                            canMoveDown = index < cities.lastIndex,
                            onDelete = { onRemoveCity(city.id) },
                            onMoveUp = { onMoveCity(index, index - 1) },
                            onMoveDown = { onMoveCity(index, index + 1) }
                        )
                        IosDivider(startIndent = 16.dp)
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showAddCitySheet) {
        AddCityBottomSheet(
            existingIds = cities.map { it.id }.toSet(),
            onSelectCity = { city -> onAddCity(city) },
            onDismiss = { showAddCitySheet = false }
        )
    }
}

@Composable
private fun WorldCityRow(
    city: WorldCity,
    nowInstant: Instant,
    isEditing: Boolean,
    showAnalog: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val zone = remember(city.zoneId) {
        runCatching { ZoneId.of(city.zoneId) }.getOrDefault(ZoneId.systemDefault())
    }
    val zdt = remember(nowInstant, zone) { ZonedDateTime.ofInstant(nowInstant, zone) }
    val offsetLine = remember(nowInstant, city.zoneId) {
        WorldCityCatalog.formatRelativeDayAndOffset(city.zoneId, nowInstant)
    }
    val (timeText, periodText) = remember(zdt.hour, zdt.minute) {
        AlarmCalculator.formatTime12Hour(zdt.hour, zdt.minute)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = isEditing,
            enter = expandHorizontally() + fadeIn(),
            exit = shrinkHorizontally() + fadeOut()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(IosColors.Red)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Delete ${city.cityName}",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = offsetLine,
                color = IosColors.LabelSecondary,
                fontSize = 14.sp
            )
            Text(
                text = city.cityName,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.3).sp
            )
        }

        if (isEditing) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "Move up",
                        tint = if (canMoveUp) IosColors.LabelSecondary else IosColors.LabelTertiary
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = "Move down",
                        tint = if (canMoveDown) IosColors.LabelSecondary else IosColors.LabelTertiary
                    )
                }
            }
        } else if (showAnalog) {
            AppleMiniAnalogClock(
                hour24 = zdt.hour,
                minute = zdt.minute,
                second = zdt.second,
                modifier = Modifier.size(56.dp)
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeText,
                    color = Color.White,
                    fontSize = 50.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    letterSpacing = (-1).sp
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = periodText,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(bottom = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun AddCityBottomSheet(
    existingIds: Set<String>,
    onSelectCity: (WorldCity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredCities = remember(query, existingIds) {
        val q = query.trim().lowercase()
        WorldCityCatalog.allCities.filter { city ->
            city.id !in existingIds && (
                q.isEmpty() ||
                    city.cityName.lowercase().contains(q) ||
                    city.countryName.lowercase().contains(q)
                )
        }
    }

    IosModalSheet(
        onDismissRequest = onDismiss,
        heightFraction = 0.92f
    ) { dismissSheet ->
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Choose a City",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 14.dp, bottom = 10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(IosColors.SurfaceElevated)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = IosColors.LabelSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search",
                                color = IosColors.LabelSecondary,
                                fontSize = 16.sp
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                            cursorBrush = SolidColor(IosColors.Orange),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = IosColors.LabelSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { query = "" }
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Cancel",
                    color = IosColors.Orange,
                    fontSize = 17.sp,
                    modifier = Modifier.clickable(onClick = dismissSheet)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            IosDivider()

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filteredCities, key = { it.id }) { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectCity(city)
                                dismissSheet()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${city.cityName}, ${city.countryName}",
                            color = Color.White,
                            fontSize = 17.sp
                        )
                    }
                    IosDivider(startIndent = 16.dp)
                }
            }
        }
    }
}
