
package com.kegiatan.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class Agenda(
    var id: Long, var jam: String, var durasi: Int, var nama: String,
    var jenis: String, var ket: String, var status: String = "belum",
    var ketStatus: String = "", var mulaiJam: String = "", var mendatangId: Long = 0
)

data class Janjian(
    var id: Long, var nama: String, var tanggal: String,
    var jam: String, var durasi: Int, var tempat: String
)

data class Langkah(var teks: String, var sudah: Boolean)

data class Target(
    var id: Long, var nama: String, var ukuran: String = "checklist",
    var target: Double = 0.0, var satuan: String = "", var progress: Double = 0.0,
    var checklist: MutableList<Langkah> = mutableListOf(),
    var selesaiLangsung: Boolean = false
)

data class Makan(var nama: String, var kalori: Int, var jam: String)

data class Olahraga(
    var nama: String, var jarak: Double, var pace: String, var durasi: Double,
    var kalori: Int, var catatan: String, var jam: String
)

data class Sehat(
    var bb: Double? = null, var lingkar: Double? = null,
    var makan: MutableList<Makan> = mutableListOf(),
    var olahraga: MutableList<Olahraga> = mutableListOf()
)

object Store {
    private const val PREF = "catatan_kegiatan"

    fun prefs(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    fun baca(c: Context, k: String): String? = prefs(c).getString(k, null)
    fun tulis(c: Context, k: String, v: String) = prefs(c).edit().putString(k, v).apply()

    fun kunciDari(cal: Calendar): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)

    fun keyHari(offset: Int): String {
        val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, offset)
        return kunciDari(cal)
    }

    fun tanggalOffset(offset: Int): Calendar {
        val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, offset); return cal
    }

    fun jamSekarang(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Calendar.getInstance().time)

    fun keMenit(j: String): Int {
        val a = j.split(":"); return (a.getOrNull(0)?.toIntOrNull() ?: 0) * 60 +
            (a.getOrNull(1)?.toIntOrNull() ?: 0)
    }

    fun keJam(m: Int): String {
        val x = ((m % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", x / 60, x % 60)
    }

    fun formatPanjang(kunci: String): String {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(kunci) ?: return kunci
        return SimpleDateFormat("EEEE, d MMMM yyyy", Locale("in", "ID")).format(d)
    }

    fun selisihHari(kunci: String): Int {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val a = fmt.parse(kunci)?.time ?: return 0
        val b = fmt.parse(keyHari(0))?.time ?: return 0
        return ((a - b) / 86400000).toInt()
    }

    private fun template(cal: Calendar): MutableList<Agenda> {
        val jumat = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
        return mutableListOf(
            Agenda(1, "04:15", 20, "Sholat Subuh", "wajib", "Wajib"),
            Agenda(2, "11:45", 20, if (jumat) "Sholat Jumat" else "Sholat Dzuhur", "wajib", "Wajib"),
            Agenda(3, "15:10", 20, "Sholat Ashar", "wajib", "Wajib"),
            Agenda(4, "17:55", 20, "Sholat Maghrib", "wajib", "Wajib"),
            Agenda(5, "19:10", 20, "Sholat Isya", "wajib", "Wajib")
        )
    }

    private fun agendaDariJson(o: JSONObject) = Agenda(
        o.optLong("id"), o.optString("jam", "10:00"), o.optInt("durasi", 30),
        o.optString("nama"), o.optString("jenis", "insidental"), o.optString("ket"),
        o.optString("status", "belum"), o.optString("ketStatus"),
        o.optString("mulaiJam"), o.optLong("mendatangId")
    )

    private fun agendaKeJson(a: Agenda) = JSONObject().apply {
        put("id", a.id); put("jam", a.jam); put("durasi", a.durasi)
        put("nama", a.nama); put("jenis", a.jenis); put("ket", a.ket)
        put("status", a.status); put("ketStatus", a.ketStatus)
        put("mulaiJam", a.mulaiJam)
        if (a.mendatangId != 0L) put("mendatangId", a.mendatangId)
    }

    fun getMendatang(c: Context): MutableList<Janjian> {
        val arr = try { JSONArray(baca(c, "agenda_mendatang") ?: "[]") } catch (e: Exception) { JSONArray() }
        return MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Janjian(o.optLong("id"), o.optString("nama"), o.optString("tanggal"),
                o.optString("jam", "10:00"), o.optInt("durasi", 60), o.optString("tempat"))
        }
    }

    fun saveMendatang(c: Context, list: List<Janjian>) {
        val arr = JSONArray()
        list.forEach { j -> arr.put(JSONObject().apply {
            put("id", j.id); put("nama", j.nama); put("tanggal", j.tanggal)
            put("jam", j.jam); put("durasi", j.durasi); put("tempat", j.tempat)
        }) }
        tulis(c, "agenda_mendatang", arr.toString())
    }

    fun getData(c: Context, offset: Int): MutableList<Agenda> {
        val kunci = keyHari(offset)
        val mentah = baca(c, "jadwal_$kunci")
        var data: MutableList<Agenda>
        if (mentah == null) {
            val adaJanjian = getMendatang(c).any { it.tanggal == kunci }
            if (offset != 0 && !adaJanjian) return template(tanggalOffset(offset))
            data = template(tanggalOffset(offset))
        } else {
            val arr = try { JSONArray(mentah) } catch (e: Exception) { JSONArray() }
            data = MutableList(arr.length()) { agendaDariJson(arr.getJSONObject(it)) }
        }
        val jumat = tanggalOffset(offset).get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
        data.forEach {
            if (jumat && it.nama == "Sholat Dzuhur") it.nama = "Sholat Jumat"
            if (!jumat && it.nama == "Sholat Jumat") it.nama = "Sholat Dzuhur"
        }
        var berubah = mentah == null && offset == 0
        getMendatang(c).forEach { j ->
            if (j.tanggal == kunci && data.none { it.mendatangId == j.id }) {
                data.add(Agenda(j.id + 7, j.jam, j.durasi, j.nama, "mendatang",
                    j.tempat.ifEmpty { "Janjian" }, mendatangId = j.id))
                berubah = true
            }
        }
        if (berubah) saveData(c, offset, data)
        return data
    }

    fun saveData(c: Context, offset: Int, data: List<Agenda>) =
        saveDataKunci(c, keyHari(offset), data)

    fun saveDataKunci(c: Context, kunci: String, data: List<Agenda>) {
        val arr = JSONArray(); data.forEach { arr.put(agendaKeJson(it)) }
        tulis(c, "jadwal_$kunci", arr.toString())
    }

    fun getDataKunci(c: Context, kunci: String): MutableList<Agenda>? {
        val mentah = baca(c, "jadwal_$kunci") ?: return null
        val arr = try { JSONArray(mentah) } catch (e: Exception) { return null }
        return MutableList(arr.length()) { agendaDariJson(arr.getJSONObject(it)) }
    }

    fun getTarget(c: Context, tahun: Int): MutableList<Target> {
        val arr = try { JSONArray(baca(c, "target_$tahun") ?: "[]") } catch (e: Exception) { JSONArray() }
        return MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val cek = o.optJSONArray("checklist") ?: JSONArray()
            Target(
                o.optLong("id"), o.optString("nama"),
                o.optString("ukuran", if (o.optDouble("target", 0.0) > 0) "angka" else "checklist"),
                o.optDouble("target", 0.0), o.optString("satuan"),
                o.optDouble("progress", 0.0),
                MutableList(cek.length()) { j ->
                    val x = cek.getJSONObject(j)
                    Langkah(x.optString("teks"), x.optBoolean("sudah"))
                },
                o.optBoolean("selesaiLangsung")
            )
        }
    }

    fun saveTarget(c: Context, tahun: Int, list: List<Target>) {
        val arr = JSONArray()
        list.forEach { t ->
            val cek = JSONArray()
            t.checklist.forEach { cek.put(JSONObject().apply {
                put("teks", it.teks); put("sudah", it.sudah) }) }
            arr.put(JSONObject().apply {
                put("id", t.id); put("nama", t.nama); put("ukuran", t.ukuran)
                put("target", t.target); put("satuan", t.satuan)
                put("progress", t.progress); put("checklist", cek)
                put("selesaiLangsung", t.selesaiLangsung)
            })
        }
        tulis(c, "target_$tahun", arr.toString())
    }

    fun getSehat(c: Context, kunci: String): Sehat? {
        val mentah = baca(c, "sehat_$kunci") ?: return null
        val o = try { JSONObject(mentah) } catch (e: Exception) { return null }
        return sehatDariJson(o)
    }

    fun getSehatHariIni(c: Context): Sehat = getSehat(c, keyHari(0)) ?: Sehat()

    private fun sehatDariJson(o: JSONObject): Sehat {
        val makanArr = o.optJSONArray("makan") ?: JSONArray()
        val olArr = o.optJSONArray("olahraga") ?: JSONArray()
        return Sehat(
            if (o.has("bb") && !o.isNull("bb")) o.optDouble("bb") else null,
            if (o.has("lingkar") && !o.isNull("lingkar")) o.optDouble("lingkar") else null,
            MutableList(makanArr.length()) { i ->
                val m = makanArr.getJSONObject(i)
                Makan(m.optString("nama"), m.optInt("kalori"), m.optString("jam"))
            },
            MutableList(olArr.length()) { i ->
                val x = olArr.getJSONObject(i)
                Olahraga(x.optString("nama"), x.optDouble("jarak", 0.0), x.optString("pace"),
                    if (x.has("durasi")) x.optDouble("durasi", 0.0) else x.optDouble("menit", 0.0),
                    x.optInt("kalori"), x.optString("catatan"), x.optString("jam"))
            }
        )
    }

    fun saveSehatHariIni(c: Context, s: Sehat) {
        val makanArr = JSONArray()
        s.makan.forEach { makanArr.put(JSONObject().apply {
            put("nama", it.nama); put("kalori", it.kalori); put("jam", it.jam) }) }
        val olArr = JSONArray()
        s.olahraga.forEach { olArr.put(JSONObject().apply {
            put("nama", it.nama); put("jarak", it.jarak); put("pace", it.pace)
            put("durasi", it.durasi); put("kalori", it.kalori)
            put("catatan", it.catatan); put("jam", it.jam) }) }
        val o = JSONObject().apply {
            s.bb?.let { put("bb", it) }; s.lingkar?.let { put("lingkar", it) }
            put("makan", makanArr); put("olahraga", olArr)
        }
        tulis(c, "sehat_" + keyHari(0), o.toString())
    }
}

