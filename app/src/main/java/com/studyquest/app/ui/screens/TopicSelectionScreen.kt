package com.studyquest.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyquest.app.model.CourseDungeon
import com.studyquest.app.model.DocumentSection
import com.studyquest.app.model.PendingDocumentImport
import com.studyquest.app.ui.theme.RpgBackground
import com.studyquest.app.ui.theme.RpgEmerald
import com.studyquest.app.ui.theme.RpgGold
import com.studyquest.app.ui.theme.RpgPurple
import com.studyquest.app.ui.theme.RpgSurface
import com.studyquest.app.ui.theme.RpgSurfaceVariant
import com.studyquest.app.ui.theme.RpgTextPrimary
import com.studyquest.app.ui.theme.RpgTextSecondary

/**
 * Topic Checklist Screen shown immediately after scanning a PDF / PPT / DOC file.
 * Lets students check ONLY the topics taught in class / included in exams before generating a Floor!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicSelectionScreen(
    pending: PendingDocumentImport,
    dungeons: List<CourseDungeon>,
    aiEnabled: Boolean,
    aiModelId: String,
    onCancel: () -> Unit,
    onConfirm: (selectedSections: List<DocumentSection>, targetDungeonId: String?, newCourseName: String, floorTitle: String) -> Unit
) {
    val sections = pending.document.sections
    val checkedList = remember(pending) {
        mutableStateListOf<Boolean>().apply { repeat(sections.size) { add(true) } }
    }
    var selectedDungeonId by remember(pending) {
        mutableStateOf(pending.targetDungeonId ?: dungeons.firstOrNull()?.id)
    }
    var createNewDungeon by remember(pending) { mutableStateOf(dungeons.isEmpty()) }
    var newCourseName by remember(pending) { mutableStateOf(pending.document.title) }
    var floorTitle by remember(pending) { mutableStateOf(pending.document.title) }

    val selectedCount = checkedList.count { it }

    Scaffold(
        containerColor = RpgBackground,
        topBar = {
            TopAppBar(
                title = { Text("Pilih Materi yang Diambil", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Batal")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RpgSurface,
                    titleContentColor = RpgGold,
                    navigationIconContentColor = RpgTextPrimary
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = RpgSurface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "File: ${pending.fileName} (${pending.document.type.label})",
                            fontWeight = FontWeight.Bold,
                            color = RpgGold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Centang hanya topik/slide yang diajarkan di kelas atau masuk ujian. Bagian yang tidak dicentang akan dilewati.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RpgTextSecondary
                        )

                        Text("Masukkan ke Dungeon Mata Kuliah:", style = MaterialTheme.typography.labelMedium, color = RpgTextPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(dungeons) { d ->
                                FilterChip(
                                    selected = !createNewDungeon && selectedDungeonId == d.id,
                                    onClick = {
                                        createNewDungeon = false
                                        selectedDungeonId = d.id
                                    },
                                    label = { Text(d.courseName) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = createNewDungeon,
                                    onClick = { createNewDungeon = true },
                                    label = { Text("+ Dungeon Baru") }
                                )
                            }
                        }

                        if (createNewDungeon) {
                            OutlinedTextField(
                                value = newCourseName,
                                onValueChange = { newCourseName = it },
                                label = { Text("Nama Mata Kuliah (Dungeon Baru)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }

                        OutlinedTextField(
                            value = floorTitle,
                            onValueChange = { floorTitle = it },
                            label = { Text("Judul Floor / Pertemuan") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daftar Materi Ditemukan ($selectedCount/${sections.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = RpgTextPrimary
                    )
                    Row {
                        TextButton(onClick = { for (i in checkedList.indices) checkedList[i] = true }) {
                            Text("Pilih Semua", fontSize = 12.sp, color = RpgEmerald)
                        }
                        TextButton(onClick = { for (i in checkedList.indices) checkedList[i] = false }) {
                            Text("Hapus Semua", fontSize = 12.sp, color = RpgTextSecondary)
                        }
                    }
                }
            }

            itemsIndexed(sections) { index, section ->
                val isChecked = checkedList.getOrElse(index) { false }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { checkedList[index] = !isChecked },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isChecked) RpgEmerald.copy(alpha = 0.65f) else RpgSurfaceVariant
                    ),
                    colors = CardDefaults.cardColors(containerColor = RpgSurface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checkedList[index] = it },
                            colors = CheckboxDefaults.colors(checkedColor = RpgEmerald)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(6.dp), color = RpgPurple.copy(alpha = 0.25f)) {
                                    Text(
                                        text = "Bagian ${section.pageOrSlideNumber}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RpgGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = RpgTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = section.content.replace('\n', ' '),
                                style = MaterialTheme.typography.bodySmall,
                                color = RpgTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        val chosen = sections.filterIndexed { i, _ -> checkedList.getOrElse(i) { false } }
                        onConfirm(
                            chosen,
                            if (createNewDungeon) null else selectedDungeonId,
                            newCourseName,
                            floorTitle
                        )
                    },
                    enabled = selectedCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RpgGold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (aiEnabled) {
                            "Generate via AI ($aiModelId) • $selectedCount Topik"
                        } else {
                            "Generate Floor Offline • $selectedCount Topik"
                        },
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
