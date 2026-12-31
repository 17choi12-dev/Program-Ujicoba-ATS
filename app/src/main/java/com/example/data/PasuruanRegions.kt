package com.example.data

/**
 * Official administrative divisions of Kota Pasuruan, Jawa Timur:
 * 4 Kecamatan and 34 Kelurahan.
 */
object PasuruanRegions {
    const val DINAS_ADMIN_EMAIL = "mochanam72@guru.smp.belajar.id"

    val kecamatanList: List<String> = listOf(
        "Bugul Kidul",
        "Gadingrejo",
        "Panggungrejo",
        "Purworejo"
    )

    val kelurahanByKecamatan: Map<String, List<String>> = mapOf(
        "Bugul Kidul" to listOf(
            "Bakalan",
            "Blandongan",
            "Bugul Kidul",
            "Kepel",
            "Krampyangan",
            "Tapaan"
        ),
        "Gadingrejo" to listOf(
            "Bukir",
            "Gadingrejo",
            "Gentong",
            "Karangketug",
            "Krapyakrejo",
            "Petahunan",
            "Randusari",
            "Sebani"
        ),
        "Panggungrejo" to listOf(
            "Bangilan",
            "Bugul Lor",
            "Kandangsapi",
            "Karanganyar",
            "Kebonsari",
            "Mandaranrejo",
            "Mayangan",
            "Ngemplakrejo",
            "Panggungrejo",
            "Pekuncen",
            "Petamanan",
            "Tambaan",
            "Trajeng"
        ),
        "Purworejo" to listOf(
            "Kebonagung",
            "Pohjentrek",
            "Purutrejo",
            "Purworejo",
            "Sekargadung",
            "Tembokrejo",
            "Wirogunan"
        )
    )

    fun kelurahanFor(kecamatan: String): List<String> =
        kelurahanByKecamatan[kecamatan].orEmpty()

    val allKelurahan: List<String> = kecamatanList.flatMap { kelurahanFor(it) }

    val defaultSemesters: List<String> = listOf(
        "2025/2026 Ganjil",
        "2025/2026 Genap",
        "2026/2027 Ganjil",
        "2026/2027 Genap"
    )

    val currentDefaultSemester: String = "2026/2027 Ganjil"

    val atsReasons: List<String> = listOf(
        "Ekonomi",
        "Keluarga",
        "Lingkungan",
        "Kesehatan",
        "Bekerja",
        "Menikah Dini",
        "Pindah Domisili",
        "Lainnya"
    )

    val gradeOptions: List<String> = listOf(
        "Belum Sekolah",
        "Kelas 1 SD",
        "Kelas 2 SD",
        "Kelas 3 SD",
        "Kelas 4 SD",
        "Kelas 5 SD",
        "Kelas 6 SD",
        "Lulus SD",
        "Kelas 7 SMP",
        "Kelas 8 SMP",
        "Kelas 9 SMP",
        "Lulus SMP"
    )

    fun semesterDocId(semester: String): String =
        semester.lowercase()
            .replace("/", "_")
            .replace(" ", "_")
            .replace(Regex("[^a-z0-9_\\-]"), "")
}
