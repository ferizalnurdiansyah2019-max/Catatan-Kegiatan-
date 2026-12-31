package com.kegiatan.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun LayarRiwayat() {
    val ctx = LocalContext.current
    val sekarang = Calendar.getInstance()
    var tahun by remember { mutableIntStateOf(sekarang.get(Calendar.YEAR)) }
    var bulan by remember { mutableIntStateOf(sekarang.get(Calendar.MONTH)) }
    var terpilih by remember { mutableStateOf(Store.keyHari(0)) }

    val namaBulan = SimpleDateFormat("MMMM yyyy", Locale("in", "ID")).format(
        Calendar.getInstance().apply { set(tahun, bulan, 1) }.time)

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Riwayat", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    if (bulan == 0) { bulan = 11; tahun-- } else bulan--
                }) { Icon(Icons.Filled.ChevronLeft, contentDescription = "Bulan lalu") }
                Text(namaBulan, fontWeight = FontWeight.Bold)
                IconButton(onClick = {
                    if (bulan == 11) { bulan = 0; tahun++ } else bulan++
                }) { Icon(Icons.Filled.ChevronRight, contentDescription = "Bulan depan") }
            }
            Spacer(Modifier.height(8.dp))
            Kartu {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                        .forEach {
                            Text(it, modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold)
                        }
                }
                Spacer(Modifier.height(8.dp))
                val awal = Calendar.getInstance().apply { set(tahun, bulan, 1) }
                val geser = (awal.get(Calendar.DAY_OF_WEEK) + 5) % 7
                val jumlahHari = awal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val sel = List(geser) { 0 } + (1..jumlahHari).toList()
                sel.chunked(7).forEach { minggu ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        minggu.forEach { hari ->
                            if (hari == 0) {
                                Box(modifier = Modifier.weight(1f).height(46.dp))
                            } else {
                                val kunci = String.format(Locale.US, "%04d-%02d-%02d",
                                    tahun, bulan + 1, hari)
                                val adaAgenda = Store.getDataKunci(ctx, kunci) != null
                                val adaSehat = Store.getSehat(ctx, kunci) != null
                                val dipilih = kunci == terpilih
                                val hariIni = kunci == Store.keyHari(0)
                                Column(
                                    modifier = Modifier.weight(1f).height(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(when {
                                            dipilih -> MaterialTheme.colorScheme.primary
                                            hariIni -> MaterialTheme.colorScheme.primary
                                                .copy(alpha = 0.15f)
                                            else -> Color.Transparent
                                        })
                                        .clickable { terpilih = kunci },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(hari.toString(),
                                        color = if (dipilih) Color.White
                                            else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (hariIni || dipilih)
                                            FontWeight.Bold else FontWeight.Normal)
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        if (adaAgenda) Box(Modifier.size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (dipilih) Color.White
                                                else MaterialTheme.colorScheme.primary))
                                        if (adaSehat) Box(Modifier.size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (dipilih) Color.White
                                                else Color(0xFFC23A72)))
                                    }
                                }
                            }
                        }
                        repeat(7 - minggu.size) {
                            Box(modifier = Modifier.weight(1f).height(46.dp))
                        }
                    }
                }
            }
            JudulBagian(Store.formatPanjang(terpilih))
        }

        val agenda = Store.getDataKunci(ctx, terpilih)
        if (agenda.isNullOrEmpty()) {
            item { Kartu { Text("Tidak ada catatan kegiatan di tanggal ini.") } }
        } else {
            items(agenda.sortedBy { it.jam }, key = { it.id }) { a ->
                Kartu {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.jam, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(a.nama, fontWeight = FontWeight.Bold)
                            if (a.ketStatus.isNotEmpty()) Text(a.ketStatus,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        LabelStatus(a.status)
                    }
                }
            }
        }

        val sehat = Store.getSehat(ctx, terpilih)
        if (sehat != null) {
            item {
                JudulBagian("Kesehatan")
                Kartu {
                    sehat.bb?.let { Text("Berat badan: ${angkaRapi(it)} kg") }
                    sehat.lingkar?.let { Text("Lingkar perut: ${angkaRapi(it)} cm") }
                    if (sehat.makan.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Makan (${sehat.makan.sumOf { it.kalori }} kkal)",
                            fontWeight = FontWeight.Bold)
                        sehat.makan.forEach {
                            Text("- ${it.jam} ${it.nama}, ${it.kalori} kkal")
                        }
                    }
                    if (sehat.olahraga.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Olahraga", fontWeight = FontWeight.Bold)
                        sehat.olahraga.forEach {
                            Text("- ${it.jam} ${it.nama}, ${angkaRapi(it.jarak)} km, " +
                                "${angkaRapi(it.durasi)} menit, ${it.kalori} kkal")
                            if (it.catatan.isNotEmpty()) Text("  ${it.catatan}")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(30.dp)) }
    }
}
