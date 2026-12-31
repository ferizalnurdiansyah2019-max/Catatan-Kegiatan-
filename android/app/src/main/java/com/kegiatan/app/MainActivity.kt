package com.kegiatan.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Alarm.jadwalkanSemua(this)
        setContent {
            val ctx = LocalContext.current
            var temaNama by remember {
                mutableStateOf(Store.baca(ctx, "tema") ?: "Hijau")
            }
            val tema = temaDari(temaNama)
            MaterialTheme(colorScheme = skemaWarna(tema)) {
                Surface(modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background) {
                    Aplikasi(temaNama) { baru ->
                        temaNama = baru; Store.tulis(ctx, "tema", baru)
                    }
                }
            }
        }
    }
}

@Composable
fun Aplikasi(temaNama: String, gantiTema: (String) -> Unit) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val mintaIzin = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            mintaIzin.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val menu = listOf(
        Triple("Kegiatan", Icons.Filled.EventNote, 0),
        Triple("Target", Icons.Filled.Flag, 1),
        Triple("Riwayat", Icons.Filled.CalendarMonth, 2),
        Triple("Badan", Icons.Filled.Favorite, 3),
        Triple("Atur", Icons.Filled.Settings, 4)
    )
    Scaffold(bottomBar = {
        NavigationBar {
            menu.forEach { (label, ikon, i) ->
                NavigationBarItem(
                    selected = tab == i, onClick = { tab = i },
                    icon = { Icon(ikon, contentDescription = label) },
                    label = { Text(label) })
            }
        }
    }) { pad ->
        Box(modifier = Modifier.padding(pad)) {
            when (tab) {
                0 -> LayarKegiatan()
                1 -> LayarTarget()
                2 -> LayarRiwayat()
                3 -> LayarBadan()
                else -> LayarAtur(temaNama, gantiTema)
            }
        }
    }
}

@Composable
fun LayarKegiatan() {
    val ctx = LocalContext.current
    var mode by remember { mutableIntStateOf(0) }
    var segar by remember { mutableIntStateOf(0) }
    var dialogTambah by remember { mutableStateOf(false) }
    var dialogJanjian by remember { mutableStateOf(false) }
    var editAgenda by remember { mutableStateOf<Agenda?>(null) }
    var pindahAgenda by remember { mutableStateOf<Agenda?>(null) }

    fun simpan(offset: Int, data: MutableList<Agenda>) {
        Store.saveData(ctx, offset, data); Alarm.jadwalkanSemua(ctx); segar++
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Catatan Kegiatan", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text(Store.formatPanjang(Store.keyHari(if (mode == 1) 1 else 0)),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Hari Ini", "Besok", "Mendatang").forEachIndexed { i, label ->
                SegmentedButton(selected = mode == i, onClick = { mode = i },
                    shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(label) }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (mode == 2) {
            val daftar = remember(segar) {
                Store.getMendatang(ctx).sortedWith(compareBy({ it.tanggal }, { it.jam }))
            }
            LazyColumn(modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (daftar.isEmpty()) item {
                    Kartu { Text("Belum ada janjian mendatang.") }
                }
                items(daftar, key = { it.id }) { j ->
                    Kartu {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(j.nama, fontWeight = FontWeight.Bold)
                                Text("${Store.formatPanjang(j.tanggal)} - ${j.jam} " +
                                    "(${j.durasi} menit)")
                                if (j.tempat.isNotEmpty()) Text(j.tempat)
                            }
                            IconButton(onClick = {
                                val semua = Store.getMendatang(ctx)
                                semua.removeAll { it.id == j.id }
                                Store.saveMendatang(ctx, semua)
                                val kunci = j.tanggal
                                Store.getDataKunci(ctx, kunci)?.let { data ->
                                    data.removeAll { it.mendatangId == j.id }
                                    Store.saveDataKunci(ctx, kunci, data)
                                }
                                Alarm.jadwalkanSemua(ctx); segar++
                            }) { Icon(Icons.Filled.Delete, contentDescription = "Hapus") }
                        }
                    }
                }
                item { Spacer(Modifier.height(70.dp)) }
            }
            Button(onClick = { dialogJanjian = true },
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text("Tambah Janjian")
            }
        } else {
            val offset = mode
            val data = remember(segar, mode) {
                Store.getData(ctx, offset).sortedBy { it.jam }.toMutableList()
            }
            val selesai = data.count { it.status == "selesai" }
            if (data.isNotEmpty()) {
                LinearProgressIndicator(
                    progress = { selesai.toFloat() / data.size },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                Text("$selesai dari ${data.size} selesai",
                    style = MaterialTheme.typography.bodySmall)
            }
            LazyColumn(modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(data, key = { it.id }) { a ->
                    KartuAgenda(a,
                        onMulai = {
                            a.status = "berlangsung"; a.mulaiJam = Store.jamSekarang()
                            simpan(offset, data)
                        },
                        onSelesai = {
                            a.status = "selesai"
                            a.ketStatus = "Selesai " + Store.jamSekarang()
                            simpan(offset, data)
                        },
                        onTunda = {
                            a.jam = Store.keJam(Store.keMenit(a.jam) + 10)
                            a.status = "belum"; simpan(offset, data)
                        },
                        onPindah = { pindahAgenda = a },
                        onBatal = {
                            a.status = "batal"; a.ketStatus = "Dibatalkan"
                            simpan(offset, data)
                        },
                        onEdit = { editAgenda = a },
                        onHapus = { data.removeAll { it.id == a.id }; simpan(offset, data) }
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (offset == 0) {
                            OutlinedButton(onClick = {
                                val salin = data.map {
                                    it.copy(status = "belum", ketStatus = "", mulaiJam = "")
                                }.toMutableList()
                                Store.saveData(ctx, 1, salin)
                                Alarm.jadwalkanSemua(ctx); segar++
                            }, modifier = Modifier.weight(1f)) { Text("Salin ke Besok") }
                        }
                        OutlinedButton(onClick = {
                            Store.prefs(ctx).edit()
                                .remove("jadwal_" + Store.keyHari(offset)).apply()
                            Alarm.jadwalkanSemua(ctx); segar++
                        }, modifier = Modifier.weight(1f)) { Text("Atur Ulang") }
                    }
                    Spacer(Modifier.height(70.dp))
                }
            }
            Button(onClick = { dialogTambah = true },
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text("Tambah Kegiatan")
            }
        }
    }

    if (dialogTambah || editAgenda != null) {
        val awal = editAgenda
        DialogAgenda(awal, onTutup = { dialogTambah = false; editAgenda = null },
            onSimpan = { nama, jam, durasi, ket ->
                val data = Store.getData(ctx, mode)
                if (awal == null) {
                    data.add(Agenda(System.currentTimeMillis(), jam, durasi, nama,
                        "insidental", ket))
                } else {
                    data.firstOrNull { it.id == awal.id }?.apply {
                        this.nama = nama; this.jam = jam
                        this.durasi = durasi; this.ket = ket
                    }
                }
                simpan(mode, data); dialogTambah = false; editAgenda = null
            })
    }
    pindahAgenda?.let { a ->
        var jamBaru by remember { mutableStateOf(a.jam) }
        AlertDialog(onDismissRequest = { pindahAgenda = null },
            title = { Text("Pindah Jam") },
            text = {
                OutlinedTextField(jamBaru, { jamBaru = it },
                    label = { Text("Jam baru, contoh 13:30") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (jamBaru.matches(Regex("\\d{1,2}:\\d{2}"))) {
                        val data = Store.getData(ctx, mode)
                        data.firstOrNull { it.id == a.id }?.apply {
                            jam = Store.keJam(Store.keMenit(jamBaru)); status = "belum"
                        }
                        simpan(mode, data)
                    }
                    pindahAgenda = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { pindahAgenda = null }) { Text("Batal") }
            })
    }
    if (dialogJanjian) {
        DialogJanjian(onTutup = { dialogJanjian = false }, onSimpan = { j ->
            val semua = Store.getMendatang(ctx); semua.add(j)
            Store.saveMendatang(ctx, semua)
            val selisih = Store.selisihHari(j.tanggal)
            if (selisih in 0..1) Store.getData(ctx, selisih)
            Alarm.jadwalkanSemua(ctx); segar++; dialogJanjian = false
        })
    }
}

@Composable
fun KartuAgenda(
    a: Agenda, onMulai: () -> Unit, onSelesai: () -> Unit, onTunda: () -> Unit,
    onPindah: () -> Unit, onBatal: () -> Unit, onEdit: () -> Unit, onHapus: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Kartu {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(a.jam, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium)
                Text("${a.durasi} mnt", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(a.nama, fontWeight = FontWeight.Bold)
                if (a.ket.isNotEmpty()) Text(a.ket,
                    style = MaterialTheme.typography.bodySmall)
                if (a.ketStatus.isNotEmpty()) Text(a.ketStatus,
                    style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp)); LabelStatus(a.status)
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Pilihan")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Mulai") },
                        onClick = { menu = false; onMulai() })
                    DropdownMenuItem(text = { Text("Selesai") },
                        onClick = { menu = false; onSelesai() })
                    DropdownMenuItem(text = { Text("Tunda 10 Menit") },
                        onClick = { menu = false; onTunda() })
                    DropdownMenuItem(text = { Text("Pindah Jam") },
                        onClick = { menu = false; onPindah() })
                    DropdownMenuItem(text = { Text("Edit") },
                        onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text("Batalkan") },
                        onClick = { menu = false; onBatal() })
                    DropdownMenuItem(text = { Text("Hapus") },
                        onClick = { menu = false; onHapus() })
                }
            }
        }
        if (a.status == "belum" || a.status == "berlangsung") {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (a.status == "belum") {
                    Button(onClick = onMulai, modifier = Modifier.weight(1f)) {
                        Text("Mulai")
                    }
                }
                OutlinedButton(onClick = onSelesai, modifier = Modifier.weight(1f)) {
                    Text("Selesai")
                }
                OutlinedButton(onClick = onTunda, modifier = Modifier.weight(1f)) {
                    Text("Tunda")
                }
            }
        }
    }
}

@Composable
fun DialogAgenda(awal: Agenda?, onTutup: () -> Unit,
    onSimpan: (String, String, Int, String) -> Unit) {
    var nama by remember { mutableStateOf(awal?.nama ?: "") }
    var jam by remember { mutableStateOf(awal?.jam ?: Store.jamSekarang()) }
    var durasi by remember { mutableStateOf((awal?.durasi ?: 30).toString()) }
    var ket by remember { mutableStateOf(awal?.ket ?: "") }
    AlertDialog(onDismissRequest = onTutup,
        title = { Text(if (awal == null) "Tambah Kegiatan" else "Edit Kegiatan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(nama, { nama = it }, label = { Text("Nama kegiatan") },
                    singleLine = true)
                OutlinedTextField(jam, { jam = it },
                    label = { Text("Jam, contoh 09:30") }, singleLine = true)
                OutlinedTextField(durasi, { durasi = it.filter { c -> c.isDigit() } },
                    label = { Text("Durasi menit") }, singleLine = true)
                OutlinedTextField(ket, { ket = it }, label = { Text("Keterangan") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (nama.isNotBlank() && jam.matches(Regex("\\d{1,2}:\\d{2}"))) {
                    onSimpan(nama.trim(), Store.keJam(Store.keMenit(jam)),
                        durasi.toIntOrNull() ?: 30, ket.trim())
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onTutup) { Text("Batal") } })
}

@Composable
fun DialogJanjian(onTutup: () -> Unit, onSimpan: (Janjian) -> Unit) {
    var nama by remember { mutableStateOf("") }
    var tanggal by remember { mutableStateOf(Store.keyHari(2)) }
    var jam by remember { mutableStateOf("10:00") }
    var durasi by remember { mutableStateOf("60") }
    var tempat by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onTutup,
        title = { Text("Tambah Janjian") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(nama, { nama = it }, label = { Text("Nama janjian") },
                    singleLine = true)
                OutlinedTextField(tanggal, { tanggal = it },
                    label = { Text("Tanggal, contoh 2026-01-15") }, singleLine = true)
                OutlinedTextField(jam, { jam = it },
                    label = { Text("Jam, contoh 10:00") }, singleLine = true)
                OutlinedTextField(durasi, { durasi = it.filter { c -> c.isDigit() } },
                    label = { Text("Durasi menit") }, singleLine = true)
                OutlinedTextField(tempat, { tempat = it }, label = { Text("Tempat") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (nama.isNotBlank() &&
                    tanggal.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
                    jam.matches(Regex("\\d{1,2}:\\d{2}"))) {
                    onSimpan(Janjian(System.currentTimeMillis(), nama.trim(), tanggal,
                        Store.keJam(Store.keMenit(jam)), durasi.toIntOrNull() ?: 60,
                        tempat.trim()))
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onTutup) { Text("Batal") } })
}
