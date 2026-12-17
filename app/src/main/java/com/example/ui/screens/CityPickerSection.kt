package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CitySearchResult
import com.example.data.model.IndonesiaTimezone
import com.example.data.model.LocationInputMode
import com.example.data.model.MosqueSettings
import com.example.data.model.filterCuratedCities
import com.example.data.model.formatCoordinate
import com.example.data.model.mergeCitySearchResults
import com.example.ui.theme.LocalMasajidunPalette
import java.util.Locale

private const val DEFAULT_VISIBLE_CITY_CHIPS = 16

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CityPickerSection(
    settings: MosqueSettings,
    isOnline: Boolean,
    onlineResults: List<CitySearchResult>,
    isSearching: Boolean,
    searchError: String?,
    selectedTimezone: IndonesiaTimezone,
    onSearchQueryChanged: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onSelectFreeformCity: (city: String, country: String, tz: IndonesiaTimezone) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var query by remember { mutableStateOf("") }
    var tzFilter by remember { mutableStateOf<IndonesiaTimezone?>(null) }
    var showAllCities by remember { mutableStateOf(false) }

    val curatedMatches = remember(query, tzFilter) {
        filterCuratedCities(
            query = query,
            timezoneFilter = if (query.isBlank()) tzFilter else null
        )
    }

    fun submitFreeform(raw: String) {
        val parts = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return
        val cityName = parts.first()
        val countryName = parts.getOrNull(1) ?: "Indonesia"
        onSelectFreeformCity(cityName, countryName, selectedTimezone)
        query = ""
        onSearchQueryChanged("")
    }

    OutlinedTextField(
        value = query,
        onValueChange = { updated ->
            query = updated
            onSearchQueryChanged(updated)
        },
        label = { Text(stringResource(R.string.prayer_city_search_label)) },
        placeholder = { Text(stringResource(R.string.prayer_city_search_placeholder), fontSize = 13.sp) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = if (query.isNotEmpty()) 0.dp else 12.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                        color = palette.goldAccent
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            query = ""
                            onSearchQueryChanged("")
                        },
                        modifier = Modifier.testTag("clear_city_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_clear_text)
                        )
                    }
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                val merged = mergeCitySearchResults(curatedMatches, onlineResults)
                val first = merged.firstOrNull()
                if (first != null) {
                    onSelectCity(first)
                    query = ""
                    onSearchQueryChanged("")
                } else if (query.trim().length >= 3) {
                    submitFreeform(query)
                }
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("input_city_search")
    )

    if (query.isNotBlank()) {
        val mergedResults = remember(curatedMatches, onlineResults) {
            mergeCitySearchResults(curatedMatches, onlineResults, limit = 16)
        }
        if (searchError != null) {
            Text(
                text = searchError,
                color = palette.goldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        if (mergedResults.isEmpty() && !isSearching) {
            Text(
                text = stringResource(R.string.prayer_city_empty),
                color = palette.textSecondary,
                fontSize = 12.sp
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mergedResults.forEachIndexed { index, city ->
                    CityResultRow(
                        city = city,
                        isSelected = settings.locationInputMode == LocationInputMode.CITY &&
                            !settings.useCityEndpoint &&
                            settings.selectedCityName.equals(city.name, ignoreCase = true) &&
                            kotlin.math.abs(settings.latitude - city.latitude) < 0.02,
                        testTag = "city_result_$index",
                        onClick = {
                            onSelectCity(city)
                            query = ""
                            onSearchQueryChanged("")
                        }
                    )
                }
            }
        }

        val trimmedQuery = query.trim()
        val hasExactMatch = mergedResults.any { it.name.equals(trimmedQuery, ignoreCase = true) }
        if (trimmedQuery.length >= 3 && (!hasExactMatch || !isOnline)) {
            val formattedLabel = if (trimmedQuery.contains(",")) trimmedQuery else "$trimmedQuery, Indonesia"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.primary.copy(alpha = 0.14f))
                    .border(1.dp, palette.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable { submitFreeform(trimmedQuery) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("city_direct_api_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.prayer_city_direct_api, formattedLabel),
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.prayer_city_direct_api_sub),
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = tzFilter == null,
                onClick = { tzFilter = null },
                label = { Text(stringResource(R.string.prayer_city_filter_all), fontSize = 12.sp) },
                modifier = Modifier.testTag("city_filter_all")
            )
            IndonesiaTimezone.entries.forEach { tz ->
                FilterChip(
                    selected = tzFilter == tz,
                    onClick = { tzFilter = tz },
                    label = { Text(tz.code, fontSize = 12.sp) },
                    modifier = Modifier.testTag("city_filter_${tz.code.lowercase(Locale.ROOT)}")
                )
            }
        }

        val visibleCities = if (tzFilter == null && !showAllCities) {
            curatedMatches.take(DEFAULT_VISIBLE_CITY_CHIPS)
        } else {
            curatedMatches
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            visibleCities.forEachIndexed { index, city ->
                val isSelected = settings.locationInputMode == LocationInputMode.CITY &&
                    settings.selectedCityName.equals(city.name, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCity(city) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        null
                    },
                    label = { Text(city.name, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.primary.copy(alpha = 0.22f),
                        selectedLabelColor = palette.textPrimary,
                        selectedLeadingIconColor = palette.goldAccent
                    ),
                    modifier = Modifier.testTag("city_preset_$index")
                )
            }
            if (tzFilter == null && curatedMatches.size > DEFAULT_VISIBLE_CITY_CHIPS) {
                AssistChip(
                    onClick = { showAllCities = !showAllCities },
                    label = {
                        Text(
                            text = if (showAllCities) "Lebih sedikit" else "Lihat semua (${curatedMatches.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.goldAccent
                        )
                    },
                    modifier = Modifier.testTag("city_toggle_expand")
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(2.dp))
}

@Composable
private fun CityResultRow(
    city: CitySearchResult,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val subtitle = listOf(city.region, city.country)
        .filter { it.isNotBlank() && !it.equals(city.name, ignoreCase = true) }
        .joinToString(", ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) palette.surfaceHighlight else palette.surfaceElevated)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) palette.goldAccent else palette.borderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (city.isFromOnlineSearch) Icons.Default.Public else Icons.Default.LocationOn,
            contentDescription = null,
            tint = if (isSelected) palette.goldAccent else palette.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = city.name,
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${formatCoordinate(city.latitude)}, ${formatCoordinate(city.longitude)}",
                color = palette.textSecondary.copy(alpha = 0.8f),
                fontSize = 10.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatusPill(
                text = city.timezone.code,
                backgroundColor = palette.primary.copy(alpha = 0.18f),
                textColor = palette.goldAccent
            )
            StatusPill(
                text = stringResource(
                    if (city.isFromOnlineSearch) R.string.prayer_city_online_tag else R.string.prayer_city_local_tag
                ),
                backgroundColor = palette.surfaceCard,
                textColor = palette.textSecondary
            )
        }
    }
}
