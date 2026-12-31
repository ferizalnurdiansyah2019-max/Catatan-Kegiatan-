
package com.kegiatan.app

import android.app.*
import android.content.*
import android.media.*
import android.os.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import java.util.Calendar

object Alarm {
    const val CHANNEL = "alarm_kegiatan"

    fun buatChannel(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            val ch = NotificationChannel(CHANNEL, "Alarm Kegiatan",
                NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Popup pengingat kegiatan"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
    }

    fun jadwalkanSemua(c: Context) {
        buatChannel(c)
        if (Store.baca(c, "notif_aktif") == "0") return
        for (offset in 0..1) {
            val kunci = Store.keyHari(offset)
            Store.getData(c, offset).forEach { a ->
                if (a.status == "belum") jadwalkanSatu(c, kunci, a)
            }
        }
    }

    private fun kode(kunci: String, id: Long) = (kunci + "_" + id).hashCode()

    private fun jadwalkanSatu(c: Context, kunci: String, a: Agenda) {
        val bagian = kunci.split("-")
        val cal = Calendar.getInstance().apply {
            set(bagian[0].toInt(), bagian[1].toInt() - 1, bagian[2].toInt(),
                Store.keMenit(a.jam) / 60, Store.keMenit(a.jam) % 60, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) return
        val intent = Intent(c, AlarmReceiver::class.java).apply {
            putExtra("kunci", kunci); putExtra("id", a.id)
            putExtra("nama", a.nama); putExtra("jam", a.jam); putExtra("ket", a.ket)
        }
        val pi = PendingIntent.getBroadcast(c, kode(kunci, a.id), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = c.getSystemService(AlarmManager::class.java)
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }

    fun tes(c: Context) {
        buatChannel(c)
        val a = Agenda(999999, Store.jamSekarang(), 10, "Tes Popup", "insidental", "Ini contoh alarm")
        tampilkan(c, Store.keyHari(0), a)
    }

    fun tampilkan(c: Context, kunci: String, a: Agenda) {
        buatChannel(c)
        val intent = Intent(c, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("kunci", kunci); putExtra("id", a.id)
            putExtra("nama", a.nama); putExtra("jam", a.jam); putExtra("ket", a.ket)
        }
        val pi = PendingIntent.getActivity(c, kode(kunci, a.id), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(a.nama)
            .setContentText("${a.jam} - ${a.ket}")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        val nm = c.getSystemService(NotificationManager::class.java)
        try { nm.notify(kode(kunci, a.id), notif) } catch (e: SecurityException) { }
        try { c.startActivity(intent) } catch (e: Exception) { }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        val kunci = intent.getStringExtra("kunci") ?: Store.keyHari(0)
        val id = intent.getLongExtra("id", 0)
        val a = Store.getDataKunci(c, kunci)?.firstOrNull { it.id == id }
            ?: Agenda(id, intent.getStringExtra("jam") ?: "", 30,
                intent.getStringExtra("nama") ?: "Kegiatan", "insidental",
                intent.getStringExtra("ket") ?: "")
        if (a.status == "belum") Alarm.tampilkan(c, kunci, a)
        Alarm.jadwalkanSemua(c)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Alarm.jadwalkanSemua(c)
    }
}

class AlarmActivity : ComponentActivity() {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true); setTurnScreenOn(true)
        }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        mulaiBunyi()
        val kunci = intent.getStringExtra("kunci") ?: Store.keyHari(0)
        val id = intent.getLongExtra("id", 0)
        val nama = intent.getStringExtra("nama") ?: "Kegiatan"
        val jam = intent.getStringExtra("jam") ?: ""
        val ket = intent.getStringExtra("ket") ?: ""
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(jam, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(nama, style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold)
                        if (ket.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp)); Text(ket)
                        }
                        Spacer(Modifier.height(36.dp))
                        Button(onClick = { aksi(kunci, id, "mulai") },
                            modifier = Modifier.fillMaxWidth().height(56.dp)) {
                            Text("Mulai Sekarang", fontSize = 18.sp)
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = { aksi(kunci, id, "selesai") },
                            modifier = Modifier.fillMaxWidth().height(52.dp)) {
                            Text("Sudah Selesai")
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { aksi(kunci, id, "tunda") },
                                modifier = Modifier.weight(1f).height(52.dp)) {
                                Text("Tunda 10 Menit")
                            }
                            OutlinedButton(onClick = { aksi(kunci, id, "lewati") },
                                modifier = Modifier.weight(1f).height(52.dp)) {
                                Text("Lewati")
                            }
                        }
                    }
                }
            }
        }
    }

    private fun aksi(kunci: String, id: Long, jenis: String) {
        val data = Store.getDataKunci(this, kunci)
        val a = data?.firstOrNull { it.id == id }
        if (data != null && a != null) {
            when (jenis) {
                "mulai" -> { a.status = "berlangsung"; a.mulaiJam = Store.jamSekarang() }
                "selesai" -> { a.status = "selesai"; a.ketStatus = "Selesai " + Store.jamSekarang() }
                "tunda" -> { a.jam = Store.keJam(Store.keMenit(Store.jamSekarang()) + 10)
                    a.status = "belum" }
                "lewati" -> { a.status = "batal"; a.ketStatus = "Dilewati" }
            }
            Store.saveDataKunci(this, kunci, data)
        }
        Alarm.jadwalkanSemua(this)
        berhentiBunyi(); finish()
    }

    private fun mulaiBunyi() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                if (Build.VERSION.SDK_INT >= 28) isLooping = true
                play()
            }
        } catch (e: Exception) { }
        try {
            vibrator = if (Build.VERSION.SDK_INT >= 31) {
                (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else @Suppress("DEPRECATION") getSystemService(VIBRATOR_SERVICE) as Vibrator
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
        } catch (e: Exception) { }
    }

    private fun berhentiBunyi() {
        try { ringtone?.stop() } catch (e: Exception) { }
        try { vibrator?.cancel() } catch (e: Exception) { }
    }

    override fun onDestroy() { berhentiBunyi(); super.onDestroy() }
}
