package com.kegiatan.app

import android.app.AlarmManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

@Composable
fun LayarAtur(temaNama: String, gantiTema: (String) -> Unit) {
    val ctx = LocalContext.current
    var notif by remember { mutableStateOf(Store.baca(ctx, "notif_aktif") != "0") }
    var teksCadangan by remember { mutableStateOf("") }
    var pesan by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Text("Atur", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
            JudulBagian("Tema")
            Kartu {
                daftarTema.chunked(3).forEach { baris ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly) {
                        baris.forEach { t ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { gantiTema(t.nama) }
                                    .padding(6.dp)) {
                                Box(modifier = Modifier.size(44.dp).clip(CircleShape)
                                    .background(t.utama),
                                    contentAlignment = Alignment.Center) {
                                    if (t.nama == temaNama) {
                                        Text("v", color = androidx.compose.ui.graphics.Color.White,
                                            fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(t.nama, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            JudulBagian("Notifikasi dan Alarm")
            Kartu {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alarm kegiatan", fontWeight = FontWeight.Bold)
                        Text("Popup layar penuh pas jam kegiatan",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = notif, onCheckedChange = {
                        notif = it
                        Store.tulis(ctx, "notif_aktif", if (it) "1" else "0")
                        if (it) Alarm.jadwalkanSemua(ctx)
                    })
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = { Alarm.tes(ctx) },
                    modifier = Modifier.fillMaxWidth()) { Text("Tes Popup Sekarang") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    if (Build.VERSION.SDK_INT >= 31) {
                        val am = ctx.getSystemService(AlarmManager::class.java)
                        if (!am.canScheduleExactAlarms()) {
                            try {
                                ctx.startActivity(Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:" + ctx.packageName)))
                            } catch (e: Exception) { }
                        } else pesan = "Izin alarm tepat waktu sudah aktif."
                    } else pesan = "HP ini tidak butuh izin khusus."
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Izin Alarm Tepat Waktu")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    try {
                        ctx.startActivity(Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + ctx.packageName)))
                    } catch (e: Exception) { }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Pengaturan Aplikasi di HP")
                }
                Text("Kalau popup tidak muncul, di pengaturan HP izinkan " +
                    "notifikasi layar penuh dan jangan batasi baterai aplikasi ini.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp))
            }
            JudulBagian("Cadangkan dan Pulihkan")
            Kartu {
                Text("Tombol Cadangkan menyalin semua data. Simpan teksnya di " +
                    "tempat aman. Buat memulihkan, tempel teksnya di kotak " +
                    "bawah lalu ketuk Pulihkan.",
                    style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                Button(onClick = {
                    val semua = Store.prefs(ctx).all
                    val o = JSONObject()
                    semua.forEach { (k, v) -> if (v is String) o.put(k, v) }
                    teksCadangan = o.toString()
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE)
                        as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("cadangan", teksCadangan))
                    pesan = "Data sudah disalin. Tempel dan simpan di catatan ya."
                }, modifier = Modifier.fillMaxWidth()) { Text("Cadangkan, Salin Data") }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(teksCadangan, { teksCadangan = it },
                    label = { Text("Teks cadangan") },
                    modifier = Modifier.fillMaxWidth().height(120.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = {
                    try {
                        val o = JSONObject(teksCadangan.trim())
                        val editor = Store.prefs(ctx).edit()
                        o.keys().forEach { k -> editor.putString(k, o.optString(k)) }
                        editor.apply()
                        Alarm.jadwalkanSemua(ctx)
                        pesan = "Data berhasil dipulihkan. Tutup lalu buka lagi " +
                            "aplikasinya ya."
                    } catch (e: Exception) {
                        pesan = "Teksnya tidak terbaca, cek lagi tempelannya."
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Pulihkan dari Teks di Atas") }
                if (pesan.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(pesan, color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
