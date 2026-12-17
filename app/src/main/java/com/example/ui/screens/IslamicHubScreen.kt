package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IslamicContentLibrary
import com.example.ui.theme.AmiriArabicFontFamily
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.viewmodel.MasajidunUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicHubScreen(
    state: MasajidunUiState,
    onBack: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val tabs = listOf(
        "Asmaul Husna",
        "Ayat Pilihan",
        "Hadis Pendek",
        "Doa Harian",
        "Kajian & Kegiatan",
        "Kalender Hijriah"
    )
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        containerColor = palette.backgroundTop,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.backgroundBottom,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.goldAccent
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("islamic_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = {
                    Column {
                        Text("Khazanah Islami", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(state.formattedHijriDate, fontSize = 12.sp, color = palette.goldAccent)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = palette.backgroundBottom,
                contentColor = palette.goldAccent,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == idx) palette.goldAccent else palette.textSecondary
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            placeholder = { Text("Cari Asmaul Husna (nama atau arti)...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        )
                        val filtered = remember(searchQuery) {
                            if (searchQuery.isBlank()) {
                                IslamicContentLibrary.asmaulHusna
                            } else {
                                IslamicContentLibrary.asmaulHusna.filter {
                                    it.latin.contains(searchQuery, ignoreCase = true) ||
                                        it.meaning.contains(searchQuery, ignoreCase = true) ||
                                        it.number.toString() == searchQuery.trim()
                                }
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 155.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(filtered, key = { it.number }) { item ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.surfaceCard)
                                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${item.number}", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(item.arabic, color = palette.goldAccent, fontFamily = AmiriArabicFontFamily, fontSize = 26.sp)
                                    Text(item.latin, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                    Text(item.meaning, color = palette.textSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(IslamicContentLibrary.quranVerses) { verse ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(palette.surfaceCard)
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${verse.surahName} : ${verse.ayatNumber}", color = palette.goldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(verse.themeTag, color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = verse.arabic,
                                    color = palette.textPrimary,
                                    fontFamily = AmiriArabicFontFamily,
                                    fontSize = 24.sp,
                                    lineHeight = 38.sp,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(verse.translation, color = palette.textSecondary, fontSize = 14.sp)
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(IslamicContentLibrary.shortHadiths) { hadith ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(palette.surfaceCard)
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
                                    .padding(16.dp)
                            ) {
                                Text(hadith.title, color = palette.goldAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = hadith.arabic,
                                    color = palette.textPrimary,
                                    fontFamily = AmiriArabicFontFamily,
                                    fontSize = 23.sp,
                                    lineHeight = 36.sp,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(hadith.translation, color = palette.textSecondary, fontSize = 14.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(hadith.narrator, color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                3 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(IslamicContentLibrary.dailyDuas) { dua ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(palette.surfaceCard)
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
                                    .padding(16.dp)
                            ) {
                                Text(dua.title, color = palette.goldAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = dua.arabic,
                                    color = palette.textPrimary,
                                    fontFamily = AmiriArabicFontFamily,
                                    fontSize = 23.sp,
                                    lineHeight = 36.sp,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(dua.latin, color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.height(4.dp))
                                Text(dua.translation, color = palette.textSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                }

                4 -> {
                    val activeAnnouncements = state.announcements.filter { it.isActive }
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeAnnouncements) { ann ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.surfaceCard)
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(ann.category, color = palette.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    if (ann.scheduleText.isNotBlank()) {
                                        Text(ann.scheduleText, color = palette.goldAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(ann.title, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(ann.description, color = palette.textSecondary, fontSize = 13.sp)
                                if (ann.speakerOrOrganizer.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Pemateri: ${ann.speakerOrOrganizer}", color = palette.primary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(palette.surfaceHighlight)
                                    .border(1.5.dp, palette.goldAccent, RoundedCornerShape(18.dp))
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("TANGGAL HIJRIAH HARI INI", color = palette.goldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(state.formattedHijriDate, color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                if (state.formattedHijriArabic.isNotBlank()) {
                                    Text(state.formattedHijriArabic, color = palette.goldAccent, fontFamily = AmiriArabicFontFamily, fontSize = 24.sp)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("${state.formattedDayName}, ${state.formattedGregorianDate}", color = palette.textSecondary, fontSize = 13.sp)
                            }
                        }
                        items(IslamicContentLibrary.hijriMonths.withIndex().toList()) { (idx, pair) ->
                            val isCurrentMonth = state.prayerSchedule?.hijriMonthEn.equals(pair.first, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isCurrentMonth) palette.surfaceHighlight else palette.surfaceCard)
                                    .border(
                                        1.dp,
                                        if (isCurrentMonth) palette.goldAccent else palette.borderSubtle,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${idx + 1}.", color = palette.goldAccent, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                                    Text(pair.first, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                }
                                Text(pair.second, color = palette.goldAccent, fontFamily = AmiriArabicFontFamily, fontSize = 20.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
