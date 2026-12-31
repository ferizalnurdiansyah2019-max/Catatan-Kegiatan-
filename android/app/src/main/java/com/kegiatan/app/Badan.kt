
package com.kegiatan.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun LayarBadan() {
    val ctx = LocalContext.current
    var segar by remember { mutableIntStateOf(0) }
    val sehat = remember(segar) { Store.getSehatHariIni(ctx) }
    var bbTeks by remember(segar) { mutableStateOf(sehat.bb?.let { angkaRapi(it) } ?: "") }
    var lingkarTeks by remember(segar) {
        mutableStateOf(sehat.lingkar?.let { angkaRapi(it) } ?: "")
    }
    var tinggi by remember { mutableStateOf(Store.baca(ctx, "profil_tinggi") ?: "") }
    var umur by remember { mutableStateOf(Store.baca(ctx, "profil_umur") ?: "") }
    var jk by remember { mutableStateOf(Store.baca(ctx, "profil_jk") ?: "L") }
    var aktivitas by remember {
        mutableStateOf(Store.baca(ctx, "profil_aktivitas") ?: "1.375")
    }
    var dialogMakan by remember { mutableStateOf(false) }
    var dialogOlahraga by remember { mutableStateOf(false) }

    fun simpanSehat() { Store.saveSehatHariIni(ctx, sehat); segar++ }
    fun simpanProfil() {
        Store.tulis(ctx, "profil_tinggi", tinggi); Store.tulis(ctx, "profil_umur", umur)
        Store.tulis(ctx, "profil_jk", jk); Store.tulis(ctx, "profil_aktivitas", aktivitas)
        segar++
    }

    val bb = sehat.bb ?: 0.0
    val tb = bacaAngka(tinggi)
    val bmi = if (bb > 0 && tb > 0) bb / ((tb / 100) * (tb / 100)) else 0.0
    val kategoriBmi = when {
        bmi == 0.0 -> "-"
        bmi < 18.5 -> "Kurus"
        bmi < 25 -> "Normal"
        bmi < 30 -> "Gemuk"
        else -> "Obesitas"
    }
    val umurAngka = umur.toIntOrNull() ?: 0
    val bmr = if (bb > 0 && tb > 0 && umurAngka > 0) {
        10 * bb + 6.25 * tb - 5 * umurAngka + if (jk == "L") 5 else -161
    } else 0.0
    val kebutuhan = (bmr * (aktivitas.toDoubleOrNull() ?: 1.375)).roundToInt()
    val kaloriMasuk = sehat.makan.sumOf { it.kalori }
    val kaloriKeluar = sehat.olahraga.sumOf { it.kalori }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Text("Badan", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
            Text(Store.formatPanjang(Store.keyHari(0)),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            JudulBagian("Hari Ini")
            Kartu {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(bbTeks, { bbTeks = it },
                        label = { Text("Berat kg") }, singleLine = true,
                        modifier = Modifier.weight(1f))
                    OutlinedTextField(lingkarTeks, { lingkarTeks = it },
                        label = { Text("Lingkar perut cm") }, singleLine = true,
                        modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = {
                    sehat.bb = bacaAngka(bbTeks).takeIf { it > 0 }
                    sehat.lingkar = bacaAngka(lingkarTeks).takeIf { it > 0 }
                    simpanSehat()
                }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
                if (bmi > 0) {
                    Spacer(Modifier.height(10.dp))
                    Text("BMI: ${angkaRapi(bmi)} ($kategoriBmi)",
                        fontWeight = FontWeight.Bold)
                }
                if (kebutuhan > 0) {
                    Text("Kebutuhan kalori: $kebutuhan kkal per hari")
                    Text("Masuk $kaloriMasuk, keluar $kaloriKeluar, " +
                        "sisa ${kebutuhan - kaloriMasuk + kaloriKeluar} kkal")
                }
            }
            JudulBagian("Profil")
            Kartu {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(tinggi, { tinggi = it },
                        label = { Text("Tinggi cm") }, singleLine = true,
                        modifier = Modifier.weight(1f))
                    OutlinedTextField(umur, { umur = it.filter { c -> c.isDigit() } },
                        label = { Text("Umur") }, singleLine = true,
                        modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = jk == "L", onClick = { jk = "L" },
                        label = { Text("Laki-laki") })
                    FilterChip(selected = jk == "P", onClick = { jk = "P" },
                        label = { Text("Perempuan") })
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1.2" to "Jarang gerak", "1.375" to "Ringan",
                        "1.55" to "Sedang", "1.725" to "Berat").forEach { (nilai, label) ->
                        FilterChip(selected = aktivitas == nilai,
                            onClick = { aktivitas = nilai }, label = { Text(label) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { simpanProfil() },
                    modifier = Modifier.fillMaxWidth()) { Text("Simpan Profil") }
            }
            JudulBagian("Makan, total $kaloriMasuk kkal")
        }
        if (sehat.makan.isEmpty()) {
            item { Kartu { Text("Belum ada catatan makan hari ini.") } }
        } else {
            items(sehat.makan.size) { i ->
                val m = sehat.makan[i]
                Kartu {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.nama, fontWeight = FontWeight.Bold)
                            Text("${m.jam} - ${m.kalori} kkal")
                        }
                        IconButton(onClick = { sehat.makan.removeAt(i); simpanSehat() }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                        }
                    }
                }
            }
        }
        item {
            Button(onClick = { dialogMakan = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text("Tambah Makan")
            }
            JudulBagian("Olahraga, total $kaloriKeluar kkal")
        }
        if (sehat.olahraga.isEmpty()) {
            item { Kartu { Text("Belum ada olahraga hari ini.") } }
        } else {
            items(sehat.olahraga.size) { i ->
                val o = sehat.olahraga[i]
                Kartu {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(o.nama, fontWeight = FontWeight.Bold)
                            Text("${o.jam} - ${angkaRapi(o.jarak)} km, " +
                                "${angkaRapi(o.durasi)} menit, ${o.kalori} kkal")
                            if (o.pace.isNotEmpty()) Text("Pace ${o.pace}")
                            if (o.catatan.isNotEmpty()) Text(o.catatan)
                        }
                        IconButton(onClick = {
                            sehat.olahraga.removeAt(i); simpanSehat()
                        }) { Icon(Icons.Filled.Delete, contentDescription = "Hapus") }
                    }
                }
            }
        }
        item {
            Button(onClick = { dialogOlahraga = true },
                modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text("Tambah Olahraga")
            }
            Spacer(Modifier.height(30.dp))
        }
    }

    if (dialogMakan) {
        var nama by remember { mutableStateOf("") }
        var kalori by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { dialogMakan = false },
            title = { Text("Tambah Makan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(nama, { nama = it },
                        label = { Text("Nama makanan") }, singleLine = true)
                    OutlinedTextField(kalori,
                        { kalori = it.filter { c -> c.isDigit() } },
                        label = { Text("Kalori kkal") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nama.isNotBlank()) {
                        sehat.makan.add(Makan(nama.trim(), kalori.toIntOrNull() ?: 0,
                            Store.jamSekarang()))
                        simpanSehat(); dialogMakan = false
                    }
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { dialogMakan = false }) { Text("Batal") }
            })
    }
    if (dialogOlahraga) {
        var nama by remember { mutableStateOf("") }
        var jarak by remember { mutableStateOf("") }
        var durasi by remember { mutableStateOf("") }
        var kalori by remember { mutableStateOf("") }
        var catatan by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { dialogOlahraga = false },
            title = { Text("Tambah Olahraga") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(nama, { nama = it },
                        label = { Text("Jenis, contoh Lari") }, singleLine = true)
                    OutlinedTextField(jarak, { jarak = it },
                        label = { Text("Jarak km") }, singleLine = true)
                    OutlinedTextField(durasi, { durasi = it },
                        label = { Text("Durasi menit") }, singleLine = true)
                    OutlinedTextField(kalori,
                        { kalori = it.filter { c -> c.isDigit() } },
                        label = { Text("Kalori terbakar") }, singleLine = true)
                    OutlinedTextField(catatan, { catatan = it },
                        label = { Text("Catatan") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nama.isNotBlank()) {
                        val d = bacaAngka(durasi); val j = bacaAngka(jarak)
                        val pace = if (j > 0 && d > 0) {
                            val p = d / j
                            "${p.toInt()}:${String.format("%02d",
                                ((p - p.toInt()) * 60).roundToInt())} /km"
                        } else ""
                        sehat.olahraga.add(Olahraga(nama.trim(), j, pace, d,
                            kalori.toIntOrNull() ?: 0, catatan.trim(),
                            Store.jamSekarang()))
                        simpanSehat(); dialogOlahraga = false
                    }
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { dialogOlahraga = false }) { Text("Batal") }
            })
    }
}
