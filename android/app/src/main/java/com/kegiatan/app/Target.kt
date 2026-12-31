
package com.kegiatan.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import java.util.Calendar

@Composable
fun LayarTarget() {
    val ctx = LocalContext.current
    var tahun by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var segar by remember { mutableIntStateOf(0) }
    var dialogTambah by remember { mutableStateOf(false) }
    val daftar = remember(segar, tahun) { Store.getTarget(ctx, tahun) }

    fun simpan() { Store.saveTarget(ctx, tahun, daftar); segar++ }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Target", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = { tahun-- }) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Tahun sebelumnya")
            }
            Text(tahun.toString(), fontWeight = FontWeight.Bold)
            IconButton(onClick = { tahun++ }) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Tahun berikutnya")
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (daftar.isEmpty()) item {
                Kartu { Text("Belum ada target tahun $tahun. Tambah satu yuk.") }
            }
            items(daftar, key = { it.id }) { t ->
                KartuTarget(t, onBerubah = { simpan() }, onHapus = {
                    daftar.removeAll { it.id == t.id }; simpan()
                })
            }
            item { Spacer(Modifier.height(70.dp)) }
        }
        Button(onClick = { dialogTambah = true },
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp)); Text("Tambah Target")
        }
    }

    if (dialogTambah) {
        var nama by remember { mutableStateOf("") }
        var ukuran by remember { mutableStateOf("checklist") }
        var target by remember { mutableStateOf("") }
        var satuan by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { dialogTambah = false },
            title = { Text("Tambah Target $tahun") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(nama, { nama = it },
                        label = { Text("Nama target") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("checklist" to "Checklist", "angka" to "Angka",
                            "uang" to "Uang").forEach { (nilai, label) ->
                            FilterChip(selected = ukuran == nilai,
                                onClick = { ukuran = nilai },
                                label = { Text(label) })
                        }
                    }
                    if (ukuran != "checklist") {
                        OutlinedTextField(target, { target = it },
                            label = { Text("Target akhir") }, singleLine = true)
                        if (ukuran == "angka") {
                            OutlinedTextField(satuan, { satuan = it },
                                label = { Text("Satuan, contoh kg atau buku") },
                                singleLine = true)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nama.isNotBlank()) {
                        daftar.add(Target(System.currentTimeMillis(), nama.trim(),
                            ukuran, bacaAngka(target),
                            if (ukuran == "uang") "Rp" else satuan.trim()))
                        simpan(); dialogTambah = false
                    }
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { dialogTambah = false }) { Text("Batal") }
            })
    }
}

@Composable
fun KartuTarget(t: Target, onBerubah: () -> Unit, onHapus: () -> Unit) {
    var langkahBaru by remember { mutableStateOf("") }
    var tambahProgress by remember { mutableStateOf("") }
    val persen = when {
        t.selesaiLangsung -> 100
        t.ukuran == "checklist" ->
            if (t.checklist.isEmpty()) 0
            else t.checklist.count { it.sudah } * 100 / t.checklist.size
        t.target > 0 -> (t.progress * 100 / t.target).toInt().coerceIn(0, 100)
        else -> 0
    }
    Kartu {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = t.selesaiLangsung, onCheckedChange = {
                t.selesaiLangsung = it; onBerubah()
            })
            Text(t.nama, fontWeight = FontWeight.Bold,
                textDecoration = if (persen >= 100) TextDecoration.LineThrough else null,
                modifier = Modifier.weight(1f))
            Text("$persen%", fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            IconButton(onClick = onHapus) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus target")
            }
        }
        LinearProgressIndicator(progress = { persen / 100f },
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
        if (t.ukuran == "checklist") {
            t.checklist.forEachIndexed { i, l ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = l.sudah, onCheckedChange = {
                        l.sudah = it; onBerubah()
                    })
                    Text(l.teks, modifier = Modifier.weight(1f),
                        textDecoration = if (l.sudah) TextDecoration.LineThrough else null)
                    IconButton(onClick = { t.checklist.removeAt(i); onBerubah() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Hapus langkah")
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(langkahBaru, { langkahBaru = it },
                    label = { Text("Langkah baru") }, singleLine = true,
                    modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    if (langkahBaru.isNotBlank()) {
                        t.checklist.add(Langkah(langkahBaru.trim(), false))
                        langkahBaru = ""; onBerubah()
                    }
                }) { Text("Tambah") }
            }
        } else {
            val awalan = if (t.ukuran == "uang") "Rp" else ""
            Text("$awalan${angkaRapi(t.progress)} dari $awalan${angkaRapi(t.target)} " +
                t.satuan)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(tambahProgress, { tambahProgress = it },
                    label = { Text("Tambah progress") }, singleLine = true,
                    modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    t.progress += bacaAngka(tambahProgress)
                    tambahProgress = ""; onBerubah()
                }) { Text("Tambah") }
            }
        }
    }
}
