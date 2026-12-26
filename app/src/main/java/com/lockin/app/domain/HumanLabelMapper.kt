package com.lockin.app.domain

/**
 * Single source of truth converting ALL internal enum/database/evaluator codes
 * into concise, natural Indonesian labels suitable for UI display.
 * Guarantees zero raw underscores (_) or cryptic system tokens ever reach the user.
 */
object HumanLabelMapper {

    fun errorTagLabel(raw: String): String {
        val clean = raw.trim().uppercase()
        if (clean.isBlank()) return ""
        return when (clean) {
            "LANCAR" -> "Tepat & Lancar"
            "SALAH_TANDA" -> "Tanda +/- Terbalik"
            "TERBURU_BURU" -> "Terlalu Cepat"
            "SELISIH_HITUNG", "SALAH_HITUNG" -> "Meleset Hitung"
            "FAKTOR_DUA" -> "Faktor 2x Terlewat"
            "TERBALIK_RASIO" -> "Pecahan Terbalik"
            "SALAH_DESIMAL_10X" -> "Koma Desimal Geser"
            "KONSEP_ATURAN", "KONSEP_DASAR" -> "Konsep Belum Kunci"
            "JEBAKAN_KONSEP", "JEBAKAN_KLASIK", "AKAR_PALSU" -> "Terjebak Batas / Akar Palsu"
            "SALAH_DOMAIN" -> "Syarat Domain Terlewat"
            "SALAH_SATUAN" -> "Satuan Belum Sesuai"
            "SALAH_KUADRAN" -> "Salah Kuadran"
            "SALAH_RUMUS", "SALAH_METODE" -> "Metode Kurang Tepat"
            "FORMAT_JAWABAN" -> "Format Jawaban"
            "SLIP_SALIN_CANVAS" -> "Salah Salin Coretan"
            "RAGU_TAPI_BENAR" -> "Benar (Masih Ragu)"
            "BENAR_PAKAI_HINT" -> "Benar Pakai Hint"
            "LAMBAT_TAPI_BENAR" -> "Benar (Tempo Lambat)"
            "BENAR_BANYAK_HAPUS" -> "Benar (Banyak Hapus)"
            "BELUM_TAHU", "BELUM_PERNAH", "NO_CLUE", "KOSONG" -> "Belum Dikuasai"
            "YAKIN_TAPI_SALAH" -> "Miskonsepsi"
            "YAKIN_BENAR" -> "Yakin & Benar"
            "WR_LOW_COMPLEX_SENTENCE", "WR_COMPLEX_SENTENCES" -> "Minim Kalimat Kompleks"
            "WR_NO_CONTRAST_LINK", "WR_COHESION", "WR_COHESION_WEAK" -> "Konektor Kontras Kurang"
            "WR_WORD_REPETITION" -> "Kata Diulang Berlebih"
            "WR_INFORMAL_REGISTER" -> "Gaya Bahasa Informal"
            "WR_PARAGRAPH_STRUCTURE" -> "Struktur Paragraf"
            "WR_NO_HEDGING" -> "Klaim Terlalu Absolut"
            "WR_MECHANICS" -> "Grammar & Mekanik"
            "WR_SOLID" -> "Tulisan Solid"
            "SPK_LONG_PAUSE" -> "Jeda Terlalu Lama"
            "SPK_FILLER_STUMBLE" -> "Banyak Gumaman (Hmm)"
            "SPK_MONOTONE" -> "Intonasi Datar"
            "SPK_DISCOURSE" -> "Isi / Hasil Lisan"
            "SPK_SOLID" -> "Speaking Solid"
            "PAT_SOLID" -> "Pola Kuat"
            "TOO_SHORT" -> "Rekaman Terlalu Pendek"
            else -> titleCaseFallback(raw)
        }
    }

    fun examVerdictLabel(verdict: String): String = when (verdict.trim().uppercase()) {
        "LULUS_KOMPETITIF" -> "Lulus Kompetitif"
        "LULUS_PERBATASAN" -> "Lulus (Perbatasan)"
        "BELUM_LULUS" -> "Belum Lulus"
        else -> titleCaseFallback(verdict)
    }

    fun dnaStatusLabel(status: String): String = when (status.trim().uppercase()) {
        "AKTIF_KRONIS" -> "Sering Terulang"
        "KAMBUH" -> "Kambuh Lagi"
        "MEMBAIK" -> "Mulai Membaik"
        "SEMBUH" -> "Sudah Sembuh"
        else -> titleCaseFallback(status)
    }

    fun crossModalStatusLabel(status: String): String = when (status.trim().uppercase()) {
        "KONTRADIKSI" -> "Perlu Dicek"
        "PERHATIAN" -> "Perlu Poles"
        "KONSISTEN" -> "Konsisten"
        "BELUM_TERUKUR" -> "Belum Terukur"
        else -> titleCaseFallback(status)
    }

    fun masteryStageLabel(stage: String): String = when (stage.trim().uppercase()) {
        "NOT_STARTED" -> "Belum Mulai"
        "LEARNED" -> "Sudah Paham"
        "PRACTICED" -> "Sedang Latihan"
        "PROVEN" -> "Terbukti Siap"
        "KUAT" -> "Kuat"
        "TERKENDALA" -> "Perlu Penguatan"
        "TERKUNCI" -> "Terkunci"
        "CUKUP" -> "Cukup"
        "KURANG" -> "Perlu Latihan"
        "STUCK" -> "Tersendat"
        else -> titleCaseFallback(stage)
    }

    fun pillarLabel(pillar: String): String = when (pillar.trim().uppercase()) {
        "MATH" -> "Matematika"
        "PHYSICS" -> "Fisika"
        "ENGLISH" -> "Bahasa Inggris"
        "JAPANESE" -> "Bahasa Jepang"
        "PROJECT" -> "Proyek"
        "ADMIN" -> "Berkas"
        else -> titleCaseFallback(pillar)
    }

    private fun titleCaseFallback(raw: String): String =
        raw.replace('_', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { w ->
                w.replaceFirstChar { ch -> ch.uppercase() }
            }
}
