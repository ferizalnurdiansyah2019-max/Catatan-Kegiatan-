package com.kegiatan.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

data class TemaApp(
    val nama: String, val utama: Color, val latar: Color,
    val kartu: Color, val teks: Color, val gelap: Boolean = false
)

val daftarTema = listOf(
    TemaApp("Hijau", Color(0xFF1E7A4F), Color(0xFFF2F7F3), Color.White, Color(0xFF16241B)),
    TemaApp("Biru", Color(0xFF1D5FBF), Color(0xFFF0F5FC), Color.White, Color(0xFF14233A)),
    TemaApp("Ungu", Color(0xFF6D3FC0), Color(0xFFF5F1FC), Color.White, Color(0xFF241737)),
    TemaApp("Oranye", Color(0xFFC25E10), Color(0xFFFDF4EC), Color.White, Color(0xFF33200F)),
    TemaApp("Merah Muda", Color(0xFFC23A72), Color(0xFFFDF1F6), Color.White, Color(0xFF33141F)),
    TemaApp("Gelap", Color(0xFF4CC38A), Color(0xFF101613), Color(0xFF1B241F),
        Color(0xFFE8F0EA), gelap = true)
)

fun temaDari(nama: String?): TemaApp =
    daftarTema.firstOrNull { it.nama == nama } ?: daftarTema[0]

fun skemaWarna(t: TemaApp): ColorScheme =
    if (t.gelap) darkColorScheme(
        primary = t.utama, background = t.latar, surface = t.kartu,
        onBackground = t.teks, onSurface = t.teks
    ) else lightColorScheme(
        primary = t.utama, background = t.latar, surface = t.kartu,
        onBackground = t.teks, onSurface = t.teks
    )

@Composable
fun Kartu(modifier: Modifier = Modifier, isi: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = isi)
    }
}

@Composable
fun JudulBagian(teks: String) {
    Text(teks, style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable
fun LabelStatus(status: String) {
    val (teks, warna) = when (status) {
        "selesai" -> "Selesai" to Color(0xFF1E7A4F)
        "berlangsung" -> "Berlangsung" to Color(0xFFC25E10)
        "batal" -> "Batal" to Color(0xFFB3261E)
        else -> "Belum" to Color(0xFF6B7280)
    }
    Surface(shape = RoundedCornerShape(50), color = warna.copy(alpha = 0.14f)) {
        Text(teks, color = warna, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

fun angkaRapi(v: Double): String =
    if (v == v.toLong().toDouble()) String.format(Locale.US, "%,d", v.toLong())
        .replace(',', '.')
    else String.format(Locale.US, "%.1f", v).replace('.', ',')

fun bacaAngka(s: String): Double =
    s.replace(".", "").replace(',', '.').toDoubleOrNull() ?: 0.0
