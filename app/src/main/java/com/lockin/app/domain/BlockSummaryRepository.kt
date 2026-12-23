package com.lockin.app.domain

import kotlinx.serialization.Serializable

@Serializable
data class UserBlockNote(
    val id: String,
    val title: String,
    val body: String,
    val createdAtEpoch: Long
)

data class SummarySubTopic(
    val id: String,
    val title: String,
    val examTags: String,
    val firstPrincipleWhy: String,
    val keyFormulas: List<String>,
    val classicTraps: List<String>,
    val workedExampleQuestion: String,
    val workedExampleSteps: List<String>
)

data class BlockSummaryGuide(
    val nodeId: String,
    val blockTitle: String,
    val overviewWhyItMatters: String,
    val subTopics: List<SummarySubTopic>
)

/**
 * Complete First-Principles Study Handbook per Mastery Block (Blok 1-8, Physics, Speaking, Writing).
 * Every sub-topic follows the user's preferred teaching blueprint:
 * Archetype & Classic Trap -> First Principles (WHY) -> Key Formulas -> Step-by-Step Worked Example + Validation.
 */
object BlockSummaryRepository {

    fun guideFor(nodeId: String, fallbackTitle: String = ""): BlockSummaryGuide {
        return allGuides[nodeId] ?: BlockSummaryGuide(
            nodeId = nodeId,
            blockTitle = fallbackTitle.ifBlank { nodeId },
            overviewWhyItMatters = "Rangkuman konsep inti dan pola soal ujian beasiswa untuk blok ini.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "${nodeId}_core",
                    title = "Prinsip Dasar & Strategi Belajar",
                    examTags = "SH Debrecen · MEXT · GKS",
                    firstPrincipleWhy = "Mulai setiap topik dari prinsip dasar (definisi + syarat batas), bukan menghafal rumus jadi.",
                    keyFormulas = listOf("1. Tulis data diketahui & syarat batas", "2. Turunkan langkah simbolik di Canvas", "3. Cek substitusi balik & satuan"),
                    classicTraps = listOf("Langsung memasukkan angka tanpa menulis rumus simbolik"),
                    workedExampleQuestion = "Gunakan bagian Catatan Tambahan di bawah untuk menyimpan pola penting yang kamu temukan.",
                    workedExampleSteps = listOf("Langkah 1: Catat rumus inti beserta kapan rumus itu boleh dipakai.", "Langkah 2: Catat satu contoh kesalahan yang pernah terjadi agar tidak terulang.")
                )
            )
        )
    }

    val allGuides: Map<String, BlockSummaryGuide> = FrontierBlockSummaryCatalog.guides + mapOf(
        "math_b1_algebra" to BlockSummaryGuide(
            nodeId = "math_b1_algebra",
            blockTitle = "Blok 1: Aljabar & Persamaan",
            overviewWhyItMatters = "Fondasi utama 100% ujian masuk CS/Teknik (SH Debrecen mathematics_1_1, MEXT Math B, TU Delft CST). Hampir semua error di Kalkulus & Fisika sebenarnya berawal dari salah tanda, lupa syarat domain akar/log, atau salah menjabarkan (a - b)^2 di blok ini.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "b1_spldv",
                    title = "Persamaan Linear, Pertidaksamaan & SPLDV / SPLTV",
                    examTags = "SH Debrecen CS · MEXT",
                    firstPrincipleWhy = "Persamaan linear ax + b = c menjaga keseimbangan dua timbangan: operasi apa pun yang dilakukan di ruas kiri wajib dilakukan di ruas kanan. Pada sistem dua variabel (SPLDV), dua garis lurus berpotongan tepat di satu titik (x, y) selama gradiennya berbeda; eliminasi/substitusi pada dasarnya menghapus satu variabel agar kembali menjadi persamaan 1 variabel.",
                    keyFormulas = listOf(
                        "Bentuk linear: ax + b = c => x = (c - b) / a",
                        "Aturan pertidaksamaan: dikali/dibagi bilangan NEGATIF => tanda dibalik (< jadi >, <= jadi >=)",
                        "SPLDV: a_1 x + b_1 y = c_1 dan a_2 x + b_2 y = c_2 (eliminasi koefisien sama atau substitusi)"
                    ),
                    classicTraps = listOf(
                        "Lupa membalik tanda pertidaksamaan saat membagi dengan bilangan negatif (mis. -2x <= 6 => x >= -3, BUKAN x <= -3).",
                        "Tanda minus hilang saat mengalikan kurung: -(x - 3) = -x + 3, BUKAN -x - 3."
                    ),
                    workedExampleQuestion = "Selesaikan SPLDV: 2x + y = 11 dan 3x - y = 9.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Pilih Metode Eliminasi Tercepat. Koefisien y sudah berlawanan (+1 dan -1), jadi cukup jumlahkan kedua persamaan.",
                        "Langkah 2: Jumlahkan Ruas Kiri & Kanan: (2x + 3x) + (y - y) = 11 + 9 => 5x = 20 => x = 4.",
                        "Langkah 3: Substitusi ke Persamaan Pertama: 2(4) + y = 11 => 8 + y = 11 => y = 3.",
                        "Langkah 4: Validasi ke Persamaan Kedua: 3(4) - 3 = 12 - 3 = 9 (Cocok!). Solusi: (x, y) = (4, 3)."
                    )
                ),
                SummarySubTopic(
                    id = "b1_quad_vieta",
                    title = "Persamaan Kuadrat, Diskriminan & Teorema Vieta",
                    examTags = "SH Debrecen CS · GKS POSTECH · MEXT",
                    firstPrincipleWhy = "Kurva kuadrat ax^2 + bx + c = 0 berbentuk parabola. Diskriminan D = b^2 - 4ac berada di dalam tanda akar rumus ABC, sehingga langsung menentukan banyaknya akar real. Sementara Teorema Vieta muncul dari membandingkan a(x - x_1)(x - x_2) = ax^2 + bx + c: kita bisa menghitung ekspresi simetri seperti x_1^2 + x_2^2 TANPA pernah mencari nilai x_1 dan x_2!",
                    keyFormulas = listOf(
                        "Rumus ABC: x = (-b +- sqrt(b^2 - 4ac)) / (2a)",
                        "Diskriminan D = b^2 - 4ac (D > 0: 2 akar real; D = 0: 1 akar kembar / menyinggung; D < 0: tidak ada akar real)",
                        "Vieta: x_1 + x_2 = -b/a dan x_1 * x_2 = c/a",
                        "Identitas wajib: x_1^2 + x_2^2 = (x_1 + x_2)^2 - 2*x_1*x_2",
                        "Identitas pangkat 3: x_1^3 + x_2^3 = (x_1 + x_2)^3 - 3*x_1*x_2*(x_1 + x_2)"
                    ),
                    classicTraps = listOf(
                        "Mengira (x_1 + x_2)^2 = x_1^2 + x_2^2 (lupa mengurangi 2*x_1*x_2).",
                        "Salah tanda pada x_1 + x_2 = -b/a: untuk x^2 - 7x + 10 = 0, nilai b = -7 sehingga -b/a = +7."
                    ),
                    workedExampleQuestion = "Jika x_1 dan x_2 akar dari x^2 - 7x + 10 = 0, hitung x_1^2 + x_2^2.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Ekstrak Vieta: a = 1, b = -7, c = 10 => x_1 + x_2 = 7 dan x_1 * x_2 = 10.",
                        "Langkah 2: Tulis Identitas: x_1^2 + x_2^2 = (x_1 + x_2)^2 - 2*x_1*x_2.",
                        "Langkah 3: Substitusi: 7^2 - 2(10) = 49 - 20 = 29.",
                        "Langkah 4: Validasi cepat: akar aslinya 2 dan 5 => 2^2 + 5^2 = 4 + 25 = 29 (Valid!)."
                    )
                ),
                SummarySubTopic(
                    id = "b1_radical",
                    title = "Persamaan Bentuk Akar (Radical Equation) & Akar Palsu",
                    examTags = "MEXT Math B · SH Debrecen CS",
                    firstPrincipleWhy = "Secara prinsip dasar, simbol akar kuadrat sqrt(...) di matematika HANYA menghasilkan bilangan tidak negatif (>= 0). Saat kamu menguadratkan kedua ruas untuk menghilangkan akar, informasi tanda positif/negatif terhapus (karena (-4)^2 dan 4^2 sama-sama 16), sehingga bisa muncul kandidat ilegal bernama akar palsu (extraneous root).",
                    keyFormulas = listOf(
                        "Bentuk umum: sqrt(A(x)) = B(x)",
                        "Syarat Domain Wajib: A(x) >= 0 DAN ruas kanan B(x) >= 0",
                        "Ekspansi kuadrat: (a - b)^2 = a^2 - 2ab + b^2 (BUKAN a^2 - b^2!)"
                    ),
                    classicTraps = listOf(
                        "Berhenti setelah memfaktorkan tanpa menguji balik kandidat ke persamaan awal -> terjebak akar palsu.",
                        "Salah menjabarkan (x - 2)^2 menjadi x^2 - 4 (lupa suku tengah -4x)."
                    ),
                    workedExampleQuestion = "Tentukan x real yang memenuhi sqrt(x + 18) = x - 2.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Kunci Syarat Batas. Karena sqrt(...) >= 0, maka ruas kanan wajib x - 2 >= 0 => x >= 2.",
                        "Langkah 2: Kuadratkan Kedua Ruas: (sqrt(x + 18))^2 = (x - 2)^2 => x + 18 = x^2 - 4x + 4.",
                        "Langkah 3: Ubah ke Kuadrat Standar & Faktorkan: x^2 - 5x - 14 = 0 => (x + 2)(x - 7) = 0 => kandidat x_1 = -2, x_2 = 7.",
                        "Langkah 4: Validasi ke Persamaan Awal. Uji x = -2: sqrt(16) = -4 => 4 = -4 (Salah / Akar Palsu!). Uji x = 7: sqrt(25) = 5 => 5 = 5 (Valid). Jadi x = 7."
                    )
                ),
                SummarySubTopic(
                    id = "b1_abs",
                    title = "Persamaan & Pertidaksamaan Nilai Mutlak",
                    examTags = "SH Debrecen CS · TU Delft CST",
                    firstPrincipleWhy = "Nilai mutlak |u| secara geometris adalah JARAK titik u dari angka 0 di garis bilangan. Karena jarak bisa mengarah ke kanan (+) atau ke kiri (-), persamaan |u| = k (dengan k >= 0) selalu terbelah menjadi dua cabang: u = +k atau u = -k.",
                    keyFormulas = listOf(
                        "|u| = k (k >= 0) <=> u = k ATAU u = -k",
                        "|u| < k <=> -k < u < k (terjepit di antara -k dan k)",
                        "|u| > k <=> u < -k ATAU u > k (keluar menjauhi 0)",
                        "Jika k < 0: |u| = k TIDAK punya solusi real."
                    ),
                    classicTraps = listOf(
                        "Hanya menyelesaikan cabang positif u = +k dan melupakan cabang negatif u = -k.",
                        "Langsung memecah |u| = -5 padahal ruas kanan negatif (seharusnya himpunan kosong)."
                    ),
                    workedExampleQuestion = "Tentukan jumlah semua solusi real dari |2x - 3| = 7.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Cek Syarat k >= 0 (7 >= 0, valid -> pecah 2 cabang).",
                        "Langkah 2: Cabang Positif: 2x - 3 = 7 => 2x = 10 => x_1 = 5.",
                        "Langkah 3: Cabang Negatif: 2x - 3 = -7 => 2x = -4 => x_2 = -2.",
                        "Langkah 4: Validasi & Jumlahkan: |2(5)-3|=7 dan |2(-2)-3|=|-7|=7 (keduanya valid). Jumlah = 5 + (-2) = 3."
                    )
                ),
                SummarySubTopic(
                    id = "b1_exp",
                    title = "Persamaan Eksponensial & Sifat Pangkat",
                    examTags = "SH Debrecen CS · MEXT Math B",
                    firstPrincipleWhy = "Fungsi eksponen f(x) = a^x (dengan a > 0, a != 1) bersifat monoton (selalu naik atau selalu turun, tidak pernah berbalik arah). Akibatnya, dua bilangan berpangkat dengan basis sama hanya bisa bernilai sama jika pangkatnya persis sama: a^u = a^v => u = v.",
                    keyFormulas = listOf(
                        "a^m * a^n = a^(m + n)  |  a^m / a^n = a^(m - n)",
                        "(a^m)^n = a^(m * n)  |  a^(-n) = 1 / a^n  |  a^0 = 1",
                        "Akar sebagai pangkat: sqrt(a) = a^(1/2)",
                        "Aturan persamaan: a^u = a^v (a > 0, a != 1) => u = v"
                    ),
                    classicTraps = listOf(
                        "Mengira a^m * a^n = a^(m*n) (seharusnya pangkat dijumlahkan, bukan dikali).",
                        "Mengira 2^x = -4 punya solusi real (eksponen a^x selalu > 0 untuk semua x real!)."
                    ),
                    workedExampleQuestion = "Selesaikan 2^(2x - 3) = 32.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Samakan Basis Kedua Ruas. Ubah 32 menjadi pangkat basis 2: 32 = 2^5.",
                        "Langkah 2: Samakan Pangkat: 2^(2x - 3) = 2^5 => 2x - 3 = 5.",
                        "Langkah 3: Selesaikan Linear: 2x = 8 => x = 4.",
                        "Langkah 4: Validasi: 2^(2(4) - 3) = 2^5 = 32 (Valid!)."
                    )
                ),
                SummarySubTopic(
                    id = "b1_log",
                    title = "Persamaan Logaritma & Syarat Numerus",
                    examTags = "SH Debrecen CS · MEXT Math B · TU Delft",
                    firstPrincipleWhy = "Logaritma adalah pertanyaan balik dari eksponen: 'log_a(u) = p' bertanya 'basis a dipangkatkan berapa supaya hasilnya u?'. Jawabannya adalah u = a^p. Karena hasil eksponen a^p selalu positif, maka numerus u di dalam log WAJIB > 0!",
                    keyFormulas = listOf(
                        "Definisi inti: log_a(u) = p <=> u = a^p (syarat: a > 0, a != 1, u > 0)",
                        "log_a(x * y) = log_a(x) + log_a(y)",
                        "log_a(x / y) = log_a(x) - log_a(y)",
                        "log_a(x^k) = k * log_a(x)  |  Ganti basis: log_a(b) = ln(b) / ln(a)"
                    ),
                    classicTraps = listOf(
                        "Mengubah log_2(u) = 4 menjadi u = 2 * 4 = 8 (SALAH! Seharusnya 2^4 = 16).",
                        "Lupa menyaring kandidat x yang membuat numerus u <= 0."
                    ),
                    workedExampleQuestion = "Selesaikan untuk x: log_2(2x - 4) = 3.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Kunci Syarat Numerus: 2x - 4 > 0 => x > 2.",
                        "Langkah 2: Ubah Logaritma ke Bentuk Eksponen: 2x - 4 = 2^3 = 8.",
                        "Langkah 3: Isolasi x: 2x = 8 + 4 = 12 => x = 6.",
                        "Langkah 4: Validasi Domain: x = 6 memenuhi x > 2 dan log_2(12 - 4) = log_2(8) = 3 (Valid!)."
                    )
                ),
                SummarySubTopic(
                    id = "b1_poly",
                    title = "Polinomial & Teorema Sisa (Remainder Theorem)",
                    examTags = "MEXT Math B · SH Debrecen CS",
                    firstPrincipleWhy = "Setiap polinomial P(x) yang dibagi (x - a) selalu bisa ditulis P(x) = (x - a)*Q(x) + S. Saat kamu memasukkan x = a, bagian (a - a)*Q(a) otomatis nol, sehingga S = P(a). Kamu menghemat 3 menit dibanding pembagian bersusun!",
                    keyFormulas = listOf(
                        "Teorema Sisa: sisa pembagian P(x) oleh (x - a) adalah S = P(a)",
                        "Teorema Faktor: (x - a) adalah faktor P(x) <=> P(a) = 0",
                        "Pembagi (ax - b): substitusikan x = b / a"
                    ),
                    classicTraps = listOf(
                        "Salah tanda pembuat nol: pembagi (x - 2) memakai x = +2, pembagi (x + 2) memakai x = -2."
                    ),
                    workedExampleQuestion = "Tentukan sisa pembagian P(x) = x^3 - 2x^2 + 3x + 5 oleh (x - 2).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Cari Pembuat Nol Pembagi: x - 2 = 0 => x = 2.",
                        "Langkah 2: Substitusi per Suku: P(2) = 2^3 - 2(2^2) + 3(2) + 5 = 8 - 8 + 6 + 5.",
                        "Langkah 3: Jumlahkan: 0 + 6 + 5 = 11. Sisa pembagian adalah 11."
                    )
                )
            )
        ),
        "math_b2_functions" to BlockSummaryGuide(
            nodeId = "math_b2_functions",
            blockTitle = "Blok 2: Fungsi & Grafik",
            overviewWhyItMatters = "Fungsi adalah bahasa pemodelan sistem fisik dan algoritma. Di ujian Debrecen, MEXT, dan TU Delft CST, soal fungsi menguji domain, fungsi invers, komposisi (f o g), dan optimasi parabola.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "b2_domain",
                    title = "Domain, Range & Syarat Terdefinisi",
                    examTags = "SH Debrecen CS · TU Delft CST",
                    firstPrincipleWhy = "Domain adalah himpunan semua input x yang 'aman' dimasukkan tanpa membuat mesin fungsi error (membagi nol, mengakar bilangan negatif, atau melogaritmakan bilangan <= 0).",
                    keyFormulas = listOf(
                        "Pecahan 1/g(x): syarat g(x) != 0",
                        "Akar genap sqrt(g(x)): syarat g(x) >= 0",
                        "Logaritma log_a(g(x)): syarat g(x) > 0",
                        "Gabungan 1/sqrt(g(x)): syarat ketat g(x) > 0 (tidak boleh 0!)"
                    ),
                    classicTraps = listOf("Lupa bahwa akar di penyebut 1/sqrt(x - 3) butuh x > 3, bukan x >= 3."),
                    workedExampleQuestion = "Tentukan domain f(x) = sqrt(2x - 6) / (x - 5).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Kunci Syarat Akar Pembilang: 2x - 6 >= 0 => x >= 3.",
                        "Langkah 2: Kunci Syarat Penyebut != 0: x - 5 != 0 => x != 5.",
                        "Langkah 3: Gabungkan Kedua Syarat: Domain = {x >= 3, x != 5}."
                    )
                ),
                SummarySubTopic(
                    id = "b2_comp_inv",
                    title = "Fungsi Komposisi (f o g) & Fungsi Invers f^(-1)",
                    examTags = "SH Debrecen CS · MEXT",
                    firstPrincipleWhy = "Komposisi (f o g)(x) = f(g(x)) seperti jalur pabrik berurutan: bahan x masuk mesin g dulu, hasilnya baru masuk mesin f. Sedangkan invers f^(-1) membalik arah mesin: tukar peran x dan y lalu selesaikan untuk y.",
                    keyFormulas = listOf(
                        "(f o g)(x) = f(g(x)) (umumnya f(g(x)) != g(f(x))!)",
                        "Invers: jika y = f(x), maka f^(-1)(y) = x",
                        "Sifat kunci: f(f^(-1)(x)) = x dan (f o g)^(-1) = g^(-1) o f^(-1)"
                    ),
                    classicTraps = listOf("Menukar urutan (f o g)(x) menjadi g(f(x)). Selalu kerjakan fungsi paling kanan (dalam) dulu!"),
                    workedExampleQuestion = "Jika f(x) = 3x + 1 dan g(x) = x^2 - 2, hitung (f o g)(3).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Kerjakan Fungsi Dalam g(3) dulu: g(3) = 3^2 - 2 = 7.",
                        "Langkah 2: Masukkan Hasil ke Fungsi Luar f(7): f(7) = 3(7) + 1 = 22."
                    )
                ),
                SummarySubTopic(
                    id = "b2_vertex",
                    title = "Optimasi Fungsi Kuadrat & Titik Puncak",
                    examTags = "SH Debrecen CS · MEXT · MIT",
                    firstPrincipleWhy = "Parabola f(x) = ax^2 + bx + c simetris tepat di sumbu x_p = -b/(2a). Jika a > 0 parabola membuka ke atas (punya MINIMUM), jika a < 0 membuka ke bawah (punya MAKSIMUM).",
                    keyFormulas = listOf(
                        "Sumbu simetri / x puncak: x_p = -b / (2a)",
                        "Nilai ekstrem: y_p = f(x_p) = -D / (4a)",
                        "Bentuk kuadrat sempurna: f(x) = a(x - x_p)^2 + y_p"
                    ),
                    classicTraps = listOf("Menjawab nilai x_p padahal soal menanyakan nilai maksimum f(x_p)!"),
                    workedExampleQuestion = "Tentukan nilai maksimum dari f(x) = -x^2 + 6x + 4.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Identifikasi a = -1 (< 0, membuka ke bawah -> ada maksimum), b = 6, c = 4.",
                        "Langkah 2: Cari x Puncak: x_p = -6 / (2 * (-1)) = -6 / -2 = 3.",
                        "Langkah 3: Substitusi ke f(3): -(3^2) + 6(3) + 4 = -9 + 18 + 4 = 13. Nilai maksimum = 13."
                    )
                )
            )
        ),
        "math_b3_trig" to BlockSummaryGuide(
            nodeId = "math_b3_trig",
            blockTitle = "Blok 3: Trigonometri",
            overviewWhyItMatters = "Inti rotasi robotika, proyeksi gaya Fisika MEXT, dan geometri analitik Debrecen. Kuasai lingkaran satuan, tanda kuadran, dan Aturan Sinus/Kosinus.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "b3_unit_quad",
                    title = "Lingkaran Satuan, Sudut Istimewa & Tanda Kuadran",
                    examTags = "SH Debrecen CS · MEXT · Robotics",
                    firstPrincipleWhy = "Pada lingkaran berjari-jari 1, titik pada sudut theta punya koordinat (cos theta, sin theta). Maka kuadran langsung menentukan tanda: Kuadran I (semua +), Kuadran II (x-, y+ -> hanya sin +), Kuadran III (x-, y- -> hanya tan +), Kuadran IV (x+, y- -> hanya cos +).",
                    keyFormulas = listOf(
                        "Konversi: 180 deg = pi rad (30 deg = pi/6, 45 deg = pi/4, 60 deg = pi/3, 90 deg = pi/2)",
                        "sin^2(theta) + cos^2(theta) = 1",
                        "1 + tan^2(theta) = sec^2(theta)",
                        "Sudut ganda: sin(2A) = 2 sin A cos A | cos(2A) = cos^2 A - sin^2 A = 1 - 2 sin^2 A"
                    ),
                    classicTraps = listOf("Mengambil akar positif untuk cos(theta) padahal soal menyatakan theta di Kuadran II (harus negatif!)."),
                    workedExampleQuestion = "Jika sin(theta) = 3/5 dan theta di Kuadran II, tentukan cos(theta).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Kunci Tanda Kuadran II: sin positif (+), cos NEGATIF (-).",
                        "Langkah 2: Gunakan Identitas Pythagoras: cos^2(theta) = 1 - (3/5)^2 = 1 - 9/25 = 16/25.",
                        "Langkah 3: Ambil Akar Bertanda Negatif: cos(theta) = -4/5."
                    )
                ),
                SummarySubTopic(
                    id = "b3_sine_cos",
                    title = "Aturan Sinus, Aturan Kosinus & Luas Segitiga",
                    examTags = "SH Debrecen CS · MEXT",
                    firstPrincipleWhy = "Teorema Pythagoras hanya berlaku di sudut 90 derajat. Aturan Kosinus adalah generalisasi Pythagoras untuk SEMUA segitiga dengan suku koreksi -2ab cos C.",
                    keyFormulas = listOf(
                        "Aturan Kosinus: c^2 = a^2 + b^2 - 2ab cos(C)",
                        "Aturan Sinus & Jari-jari Lingkaran Luar R: a / sin A = b / sin B = c / sin C = 2R",
                        "Luas Segitiga: L = 1/2 * a * b * sin(C)"
                    ),
                    classicTraps = listOf("Lupa tanda minus pada -2ab cos(C) atau lupa bahwa cos(120 deg) = -1/2 (minus kali minus jadi plus!)."),
                    workedExampleQuestion = "Segitiga punya sisi a = 6, b = 8, sudut apit C = 60 deg. Hitung sisi c.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Tulis Aturan Kosinus: c^2 = a^2 + b^2 - 2ab cos(60 deg).",
                        "Langkah 2: Substitusi (cos 60 deg = 1/2): c^2 = 36 + 64 - 2(6)(8)(1/2) = 100 - 48 = 52.",
                        "Langkah 3: Tarik Akar: c = sqrt(52) = 2*sqrt(13)."
                    )
                )
            )
        ),
        "math_b4_calculus" to BlockSummaryGuide(
            nodeId = "math_b4_calculus",
            blockTitle = "Blok 4: Kalkulus (Limit, Turunan, Integral)",
            overviewWhyItMatters = "Pilar wajib MEXT Math B, TU Delft CSE CST, dan kontrol PID/optimasi robotika. Memahami makna fisis laju perubahan (turunan) dan akumulasi luas (integral) adalah kunci.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "b4_limit",
                    title = "Limit Bentuk Tak Tentu (0/0 & x -> infinity)",
                    examTags = "MEXT Math B · TU Delft CST · SH Debrecen",
                    firstPrincipleWhy = "Limit menanyakan ke mana f(x) MENUJU saat x sangat dekat dengan a (bukan harus tepat di a). Jika substitusi langsung menghasilkan 0/0, artinya pembilang dan penyebut punya faktor pembuat nol (x - a) yang sama dan harus dicoret dulu!",
                    keyFormulas = listOf(
                        "Bentuk 0/0: faktorkan (x - a) atau kalikan akar sekawan lalu coret",
                        "Bentuk x -> infinity rasional: bagi pembilang & penyebut dengan pangkat tertinggi x^n",
                        "Limit trig dasar: lim(x->0) sin(kx)/(mx) = k / m"
                    ),
                    classicTraps = listOf("Menjawab '0' atau 'tidak terdefinisi' saat bertemu bentuk 0/0 tanpa memfaktorkan dulu."),
                    workedExampleQuestion = "Hitung lim(x->3) (x^2 - 9) / (x - 3).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Tes Substitusi: (9 - 9)/(3 - 3) = 0/0 (bentuk tak tentu -> wajib faktorisasi!).",
                        "Langkah 2: Faktorkan Pembilang: (x - 3)(x + 3) / (x - 3).",
                        "Langkah 3: Coret Pembuat Nol (x - 3) lalu Substitusi x = 3: 3 + 3 = 6."
                    )
                ),
                SummarySubTopic(
                    id = "b4_deriv",
                    title = "Turunan, Aturan Rantai (Chain Rule) & Ekstrem",
                    examTags = "MEXT Math B · TU Delft CST · MIT 18.01",
                    firstPrincipleWhy = "Turunan f'(x) adalah kemiringan (gradien) garis singgung sesaat. Pada fungsi komposisi f(g(x)), perubahan x menggerakkan g(x) dulu, baru g menggerakkan f, sehingga lajunya DIKALIKAN: f'(g(x)) * g'(x).",
                    keyFormulas = listOf(
                        "Aturan pangkat: d/dx (x^n) = n * x^(n - 1)",
                        "Aturan Rantai: d/dx [f(g(x))] = f'(g(x)) * g'(x)",
                        "Aturan Perkalian: (u*v)' = u'v + uv'  |  Pembagian: (u/v)' = (u'v - uv') / v^2",
                        "Titik Stasioner / Ekstrem: f'(x) = 0"
                    ),
                    classicTraps = listOf("Lupa mengalikan turunan dalam g'(x)! Contoh: turunan (3x + 1)^4 adalah 4(3x + 1)^3 * 3 = 12(3x + 1)^3, BUKAN 4(3x + 1)^3."),
                    workedExampleQuestion = "Tentukan f'(1) untuk f(x) = (2x + 1)^3.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Identifikasi Fungsi Luar u^3 dan Fungsi Dalam u = 2x + 1 (u' = 2).",
                        "Langkah 2: Terapkan Aturan Rantai: f'(x) = 3(2x + 1)^2 * 2 = 6(2x + 1)^2.",
                        "Langkah 3: Substitusi x = 1: 6 * (2(1) + 1)^2 = 6 * 9 = 54."
                    )
                ),
                SummarySubTopic(
                    id = "b4_integral",
                    title = "Integral Tentu, Substitusi-u & Luas Antara Kurva",
                    examTags = "MEXT Math B · TU Delft CST",
                    firstPrincipleWhy = "Integral adalah kebalikan turunan sekaligus penjumlahan potongan luas tipis f(x) dx dari batas a sampai b (Teorema Dasar Kalkulus: F(b) - F(a)).",
                    keyFormulas = listOf(
                        "Integral pangkat: int(x^n dx) = x^(n + 1) / (n + 1) + C (n != -1)",
                        "Integral tentu: int_a^b f(x) dx = F(b) - F(a)",
                        "Luas di antara dua kurva: int_a^b (y_atas - y_bawah) dx"
                    ),
                    classicTraps = listOf("Lupa kurung saat mengurangkan F(a) yang punya beberapa suku atau lupa membagi koefisien u' saat substitusi-u."),
                    workedExampleQuestion = "Hitung integral tentu int_0^2 (3x^2 + 2x) dx.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Cari Antiturunan F(x) = x^3 + x^2.",
                        "Langkah 2: Evaluasi F(2) - F(0) = (2^3 + 2^2) - (0 + 0) = (8 + 4) - 0 = 12."
                    )
                )
            )
        ),
        "math_b5_sequences" to BlockSummaryGuide(
            nodeId = "math_b5_sequences",
            blockTitle = "Blok 5: Barisan & Deret",
            overviewWhyItMatters = "Muncul rutin di MEXT Math B (rekurensi & induksi) dan Debrecen CS (aritmetika, geometri, konvergensi deret).",
            subTopics = listOf(
                SummarySubTopic(
                    id = "b5_arith_geo",
                    title = "Barisan & Deret Aritmetika vs Geometri",
                    examTags = "SH Debrecen CS · MEXT Math B",
                    firstPrincipleWhy = "Aritmetika melangkah dengan PENJUMLAHAN tetap (+d), sedangkan geometri melangkah dengan PERKALIAN tetap (*r). Jumlah langkah dari suku ke-1 ke suku ke-n selalu (n - 1) langkah!",
                    keyFormulas = listOf(
                        "Aritmetika: a_n = a_1 + (n - 1)d  |  S_n = (n / 2) * (a_1 + a_n)",
                        "Geometri: a_n = a_1 * r^(n - 1)  |  S_n = a_1 * (r^n - 1) / (r - 1)",
                        "Deret Geometri Tak Hingga (syarat |r| < 1): S_inf = a_1 / (1 - r)"
                    ),
                    classicTraps = listOf(
                        "Memakai pangkat n alih-alih (n - 1).",
                        "Pada rasio negatif r = -1/2: 1 - r = 1 - (-1/2) = 3/2, BUKAN 1/2!"
                    ),
                    workedExampleQuestion = "Hitung jumlah tak hingga deret geometri 12 - 6 + 3 - 1.5 + ...",
                    workedExampleSteps = listOf(
                        "Langkah 1: Identifikasi a_1 = 12 dan r = -6 / 12 = -1/2 (cek |r| = 0.5 < 1 -> konvergen!).",
                        "Langkah 2: Masukkan ke S_inf = a_1 / (1 - r) = 12 / (1 - (-1/2)) = 12 / (3/2) = 8."
                    )
                ),
                SummarySubTopic(
                    id = "b5_rec_tele",
                    title = "Relasi Rekurensi & Deret Teleskopik",
                    examTags = "MEXT Math B · MIT 6.042J",
                    firstPrincipleWhy = "Pada deret teleskopik seperti 1/(k(k+1)) = 1/k - 1/(k+1), suku tengah saling menghabiskan secara beruntun sehingga hanya menyisakan suku paling awal dan paling akhir.",
                    keyFormulas = listOf(
                        "Pecahan parsial teleskopik: 1 / (k(k + 1)) = 1/k - 1/(k + 1)",
                        "Rekurensi linear: a_(n+1) = p*a_n + q (cari titik tetap c = p*c + q lalu geser b_n = a_n - c)"
                    ),
                    classicTraps = listOf("Salah menghentikan batas akhir teleskopik (untuk k = 1..n, hasil 1 - 1/(n+1) = n/(n+1))."),
                    workedExampleQuestion = "Hitung jumlah 1/(1*2) + 1/(2*3) + ... + 1/(9*10).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Pecah tiap suku: (1 - 1/2) + (1/2 - 1/3) + ... + (1/9 - 1/10).",
                        "Langkah 2: Semua suku tengah saling meniadakan -> tersisa 1 - 1/10 = 9/10 = 0.9."
                    )
                )
            )
        ),
        "math_b6_combinatorics" to BlockSummaryGuide(
            nodeId = "math_b6_combinatorics",
            blockTitle = "Blok 6: Kombinatorika, Himpunan & Peluang",
            overviewWhyItMatters = "Materi inti SH Debrecen CS (mathematics_1_1) dan probabilitas sensor fusion di robotika.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "b6_perm_comb",
                    title = "Permutasi, Kombinasi, Komplemen & Teorema Binomial",
                    examTags = "SH Debrecen CS · MIT 6.041",
                    firstPrincipleWhy = "Satu pertanyaan membedakan semuanya: apakah URUTAN mengubah hasil? Ketua/Sekretaris berbeda urutan -> Permutasi P(n,k). Tim 3 orang tanpa jabatan -> Kombinasi C(n,k) (membagi dengan k! untuk membuang urutan kembar).",
                    keyFormulas = listOf(
                        "Permutasi: P(n, k) = n! / (n - k)!",
                        "Kombinasi: C(n, k) = n! / (k! * (n - k)!)",
                        "Prinsip Komplemen: P(minimal 1 terjadi) = 1 - P(tidak ada satupun terjadi)",
                        "Binomial: suku ke-k dari (x + a)^n adalah C(n, k) * x^k * a^(n - k)"
                    ),
                    classicTraps = listOf("Lupa mengalikan a^(n - k) saat mencari koefisien binomial (x + a)^n."),
                    workedExampleQuestion = "2 sensor independen punya peluang gagal 0.2 dan 0.5. Peluang minimal 1 bekerja?",
                    workedExampleSteps = listOf(
                        "Langkah 1: Pakai Komplemen: P(minimal 1 aktif) = 1 - P(keduanya gagal).",
                        "Langkah 2: Hitung P(keduanya gagal) = 0.2 * 0.5 = 0.10.",
                        "Langkah 3: Hasil = 1 - 0.10 = 0.90."
                    )
                ),
                SummarySubTopic(
                    id = "b6_venn_stats",
                    title = "Himpunan (Inklusi-Eksklusi) & Statistika Deskriptif",
                    examTags = "SH Debrecen CS · TU Delft CST",
                    firstPrincipleWhy = "Saat menjumlahkan |A| + |B|, irisan |A n B| terhitung dua kali! Maka kita wajib menguranginya sekali: |A u B| = |A| + |B| - |A n B|.",
                    keyFormulas = listOf(
                        "Inklusi-Eksklusi: |A u B| = |A| + |B| - |A n B|",
                        "Tidak keduanya: Total - |A u B|",
                        "Mean = (jumlah semua data) / n  |  Median = nilai tengah setelah diurutkan"
                    ),
                    classicTraps = listOf("Menjawab |A u B| padahal pertanyaan meminta yang TIDAK masuk keduanya."),
                    workedExampleQuestion = "Dari 40 siswa, 25 bisa Python, 20 bisa C++, 10 bisa keduanya. Berapa yang tidak bisa keduanya?",
                    workedExampleSteps = listOf(
                        "Langkah 1: |Python u C++| = 25 + 20 - 10 = 35 siswa.",
                        "Langkah 2: Tidak keduanya = 40 - 35 = 5 siswa."
                    )
                )
            )
        ),
        "math_b7_matrices_vectors" to BlockSummaryGuide(
            nodeId = "math_b7_matrices_vectors",
            blockTitle = "Blok 7: Matriks & Vektor",
            overviewWhyItMatters = "Tulang punggung Computer Vision, kinematika lengan robot, dan Kalman Filter (transformasi koordinat 2D/3D).",
            subTopics = listOf(
                SummarySubTopic(
                    id = "b7_det_inv",
                    title = "Determinan 2x2 / 3x3, Matriks Singular & Skala det(kA)",
                    examTags = "MEXT Math B · MIT 18.06 · Robotics",
                    firstPrincipleWhy = "Determinan adalah faktor pengali LUAS (2D) atau VOLUME (3D) dari transformasi matriks. Jika det(A) = 0, ruang terlipat gepeng sehingga informasi hilang dan matriks tidak punya invers (singular).",
                    keyFormulas = listOf(
                        "det([[a, b], [c, d]]) = ad - bc",
                        "Matriks singular (tak punya invers) <=> det(A) = 0",
                        "Skala determinan matriks ukuran n x n: det(kA) = k^n * det(A)",
                        "Matriks segitiga (atas/bawah): det = hasil kali diagonal utama",
                        "Trace = jumlah diagonal utama = jumlah semua eigenvalue"
                    ),
                    classicTraps = listOf("Mengira det(kA) = k * det(A) untuk matriks 2x2 (seharusnya k^2 * det(A) karena kedua baris dikali k!)."),
                    workedExampleQuestion = "Jika A matriks 2x2 dengan det(A) = 5, hitung det(3A).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Karena A berukuran 2x2 (n = 2), gunakan det(kA) = k^2 * det(A).",
                        "Langkah 2: det(3A) = 3^2 * 5 = 9 * 5 = 45."
                    )
                ),
                SummarySubTopic(
                    id = "b7_vec_dot",
                    title = "Vektor, Dot Product & Syarat Tegak Lurus (Ortogonal)",
                    examTags = "MEXT Math B · SH Debrecen · Robotics",
                    firstPrincipleWhy = "Dot product u · v = |u||v|cos(theta) mengukur seberapa searah dua vektor. Ketika tegak lurus (90 deg), cos(90 deg) = 0 sehingga dot product PASTI 0!",
                    keyFormulas = listOf(
                        "u · v = u_x*v_x + u_y*v_y + u_z*v_z = |u||v|cos(theta)",
                        "Tegak lurus (ortogonal) <=> u · v = 0",
                        "Panjang (norm): |u| = sqrt(u_x^2 + u_y^2 + u_z^2)"
                    ),
                    classicTraps = listOf("Lupa tanda negatif saat menjumlahkan perkalian komponen vektor."),
                    workedExampleQuestion = "Tentukan k agar vektor u = (2, k) dan v = (3, -6) saling tegak lurus.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Syarat tegak lurus u · v = 0 => (2)(3) + (k)(-6) = 0.",
                        "Langkah 2: 6 - 6k = 0 => 6k = 6 => k = 1."
                    )
                )
            )
        ),
        "math_b8_logic" to BlockSummaryGuide(
            nodeId = "math_b8_logic",
            blockTitle = "Blok 8: Logika Formal & Algoritma CST",
            overviewWhyItMatters = "Pembeda utama di tes masuk Computer Science (SH Debrecen CS, TU Delft CST Systematic Reasoning & Algorithmic Thinking, MIT 6.042J).",
            subTopics = listOf(
                SummarySubTopic(
                    id = "b8_prop",
                    title = "Implikasi, Kontraposisi, De Morgan & Negasi Kuantor",
                    examTags = "SH Debrecen CS · TU Delft CST · MIT 6.042J",
                    firstPrincipleWhy = "Implikasi P -> Q hanya bernilai SALAH bila P benar tetapi Q salah. Karena itu, P -> Q 100% ekuivalen dengan kontraposisinya (~Q -> ~P), BUKAN konvers (Q -> P) maupun invers (~P -> ~Q).",
                    keyFormulas = listOf(
                        "Kontraposisi: (P -> Q) <=> (~Q -> ~P)",
                        "Syarat Cukup vs Perlu: dalam P -> Q, P = syarat CUKUP bagi Q; Q = syarat PERLU bagi P",
                        "Hukum De Morgan: ~(P AND Q) <=> (~P OR ~Q)  |  ~(P OR Q) <=> (~P AND ~Q)",
                        "Negasi Kuantor: ~(for all x, f(x) > 0) <=> (ada x sehingga f(x) <= 0)"
                    ),
                    classicTraps = listOf(
                        "Menegasi '>' menjadi '<' saja (SALAH! Tanda '=' wajib ikut -> '<=').",
                        "Membiarkan kata 'DAN' tetap 'DAN' pada Hukum De Morgan."
                    ),
                    workedExampleQuestion = "Apa negasi dari 'Semua sensor aktif dan tegangan > 5V'?",
                    workedExampleSteps = listOf(
                        "Langkah 1: Ubah kuantor 'Semua' menjadi 'Ada minimal satu'.",
                        "Langkah 2: Terapkan De Morgan: ubah 'DAN' menjadi 'ATAU' dan negasikan kedua klausa.",
                        "Langkah 3: Hasil: 'Ada minimal satu sensor tidak aktif ATAU tegangan <= 5V'."
                    )
                ),
                SummarySubTopic(
                    id = "b8_algo",
                    title = "Modulo, Prinsip Sarang Merpati & Trace Pseudocode / Rekursi",
                    examTags = "TU Delft CSE CST · MIT 6.042J",
                    firstPrincipleWhy = "Komputer mengeksekusi instruksi satu per satu secara deterministik. Untuk trace loop/rekursi, jangan menebak: bangun tabel state kecil dari base case f(1) ke atas, atau hitung berapa iterasi genap vs ganjil.",
                    keyFormulas = listOf(
                        "Tabel kebenaran n variabel: 2^n baris  |  Proper subset: 2^n - 1",
                        "Pigeonhole Principle: k warna, target m sama => minimal k*(m - 1) + 1 pengambilan",
                        "Kongruensi modulo: (a + b) mod m = ((a mod m) + (b mod m)) mod m"
                    ),
                    classicTraps = listOf("Lupa menambah +1 pada skenario terburuk Prinsip Sarang Merpati (off-by-one error)."),
                    workedExampleQuestion = "Jika f(1) = 2 dan f(n) = 2*f(n - 1) + 1, hitung f(4).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Unroll dari base case f(1) = 2.",
                        "Langkah 2: f(2) = 2(2) + 1 = 5; f(3) = 2(5) + 1 = 11.",
                        "Langkah 3: f(4) = 2(11) + 1 = 23."
                    )
                )
            )
        ),
        "phys_mext_core" to BlockSummaryGuide(
            nodeId = "phys_mext_core",
            blockTitle = "Fisika MEXT & Sistem Kontrol",
            overviewWhyItMatters = "Mencakup 5 pilar resmi MEXT Physics Past Papers (Mekanika, Termodinamika, Gelombang/Doppler, Elektromagnetisme, Fisika Modern) + kontrol PID untuk Perception & Autonomy.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "ph_mech",
                    title = "Kinematika, Gerak Parabola, Usaha-Energi & Momentum",
                    examTags = "MEXT Physics · MIT 8.01 · Robotics",
                    firstPrincipleWhy = "Gerak 2D (parabola) dapat dipecah menjadi dua gerak 1D independen: horizontal kecepatan konstan (v_0 cos theta) dan vertikal dipengaruhi gravitasi (v_0 sin theta). Sedangkan hukum kekekalan (energi & momentum) sering mencoret massa m secara otomatis.",
                    keyFormulas = listOf(
                        "Konversi wajib: km/jam dibagi 3.6 = m/s",
                        "GLBB: v = v_0 + a*t  |  s = v_0*t + 1/2 a*t^2  |  v^2 = v_0^2 + 2*a*s",
                        "Usaha-Energi: E_k = 1/2 m v^2  |  Gesekan: d = v_0^2 / (2 * mu * g)",
                        "Momentum tak lenting: m_1 v_1 + m_2 v_2 = (m_1 + m_2) v'",
                        "SHM Pegas: T = 2*pi*sqrt(m / k) (T sebanding dengan sqrt(m))"
                    ),
                    classicTraps = listOf(
                        "Langsung memakai km/jam tanpa dibagi 3.6.",
                        "Memakai v_0 penuh pada tinggi maksimum parabola (seharusnya komponen vertikal v_0*sin(theta)!)."
                    ),
                    workedExampleQuestion = "Proyektil ditembakkan v_0 = 20 m/s sudut 30 deg (g = 10 m/s^2). Hitung tinggi maksimum.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Ambil Komponen Vertikal: v_y = 20 * sin(30 deg) = 20 * 0.5 = 10 m/s.",
                        "Langkah 2: Di puncak v_y = 0 => h_max = v_y^2 / (2g) = 100 / 20 = 5 meter."
                    )
                ),
                SummarySubTopic(
                    id = "ph_em_wave_thermo",
                    title = "Kapasitor & Listrik, Doppler, Termodinamika & Waktu Paruh",
                    examTags = "MEXT Physics Official Past Papers",
                    firstPrincipleWhy = "Di MEXT Physics, empat soal paling sering keluar di luar mekanika adalah: rangkaian kapasitor (kebalikan rumus resistor!), Efek Doppler (sumber mendekat -> frekuensi naik), Hukum I Termo (Delta U = Q - W), dan peluruhan eksponensial waktu paruh.",
                    keyFormulas = listOf(
                        "Resistor: Seri R = R_1 + R_2 | Paralel 1/R = 1/R_1 + 1/R_2",
                        "Kapasitor (KEBALIKAN resistor!): Seri 1/C = 1/C_1 + 1/C_2 | Paralel C = C_1 + C_2 | E = 1/2 C V^2",
                        "Efek Doppler (sumber mendekati pengamat diam): f' = f_0 * v / (v - v_s)",
                        "Hukum I Termo: Delta U = Q - W (memuai = W positif) | Isotermal: P_1 V_1 = P_2 V_2",
                        "Waktu Paruh: N = N_0 * (1/2)^(t / T)"
                    ),
                    classicTraps = listOf(
                        "Menjumlahkan C_1 + C_2 pada kapasitor SERI.",
                        "Memakai (v + v_s) saat sumber bunyi MENDEKATI pengamat (seharusnya dikurangi agar f' membesar!)."
                    ),
                    workedExampleQuestion = "Kapasitor 6 uF dan 3 uF dirangkai seri pada tegangan 10 V. Hitung energi tersimpan (uJ).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Hitung C_eq Seri: 1/C_eq = 1/6 + 1/3 = 3/6 => C_eq = 2 uF.",
                        "Langkah 2: Energi E = 1/2 * C_eq * V^2 = 0.5 * 2 * 100 = 100 uJ."
                    )
                )
            )
        ),
        "eng_oral_math" to BlockSummaryGuide(
            nodeId = "eng_oral_math",
            blockTitle = "Oral Math Defense (Debrecen & POSTECH)",
            overviewWhyItMatters = "Pewawancara Debrecen CS & POSTECH sering meminta kamu menyelesaikan 1 soal di kertas sambil menjelaskan langkahnya dalam bahasa Inggris di depan webcam.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "om_5chain",
                    title = "Rantai 5 Langkah Penjelasan Matematika Lisan",
                    examTags = "SH Debrecen Oral · GKS POSTECH/UNIST",
                    firstPrincipleWhy = "Pewawancara tidak mencari aksen British sempurna; mereka menguji apakah kamu benar-benar paham MENGAPA langkahmu sah (bukan menghafal kunci jawaban).",
                    keyFormulas = listOf(
                        "1. Given: 'Given that sqrt(x + 18) = x - 2, first we lock the domain constraint x >= 2.'",
                        "2. Rule: 'Next, we apply the quadratic formula / chain rule / conservation of momentum.'",
                        "3. Step: 'Substituting the values, we obtain x^2 - 5x - 14 = 0, which factors into (x + 2)(x - 7) = 0.'",
                        "4. Result: 'Therefore, the valid real solution is x = 7.'",
                        "5. Sanity Check: 'Checking x = -2 fails the domain constraint, confirming x = 7 is unique.'"
                    ),
                    classicTraps = listOf("Diam >5 detik atau menggumam 'hmmm/eeee' panjang -> ganti dengan 'Let me verify the constraint first...'"),
                    workedExampleQuestion = "Jelaskan definisi diskriminan D = b^2 - 4ac dalam 20 detik.",
                    workedExampleSteps = listOf(
                        "Langkah 1: 'The discriminant D = b^2 - 4ac sits inside the square root of the quadratic formula.'",
                        "Langkah 2: 'When D < 0, there are no real roots, meaning geometrically the parabola never crosses the x-axis.'"
                    )
                )
            )
        ),
        "eng_interview_academic" to BlockSummaryGuide(
            nodeId = "eng_interview_academic",
            blockTitle = "IELTS Speaking & Wawancara Beasiswa",
            overviewWhyItMatters = "Menyelaraskan 4 kriteria resmi IELTS Speaking (FC, LR, GRA, PR) dengan pola cross-examination GKS-U & Stipendium Hungaricum.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "spk_prep",
                    title = "Kerangka PREP & 4 Kriteria Band 7.0+ IELTS",
                    examTags = "IELTS Speaking · GKS-U · SH Debrecen",
                    firstPrincipleWhy = "Jawaban Band 7.0+ mengalir terstruktur (Point -> Reason -> Example -> Link), memakai klausa kompleks ('Although...', 'Whereas...'), dan bebas rantai monoton 'and then... and then...'.",
                    keyFormulas = listOf(
                        "P (Point): 'From my perspective, the decisive factor is...'",
                        "R (Reason): 'This is primarily because...'",
                        "E (Example): 'For instance, when I tested an IMU sensor filter...'",
                        "P (Link): 'Consequently, this motivates my plan to study at...'"
                    ),
                    classicTraps = listOf("Menjawab klise umum ('I love K-pop / Hungary is beautiful') alih-alih menyebut kurikulum/lab spesifik."),
                    workedExampleQuestion = "Why do you want to study Perception & Autonomy abroad?",
                    workedExampleSteps = listOf(
                        "Langkah 1: Sebut masalah teknis nyata (sensor drift / real-time control).",
                        "Langkah 2: Hubungkan proyek kecilmu ke mata kuliah/lab kampus tujuan."
                    )
                )
            )
        ),
        "eng_academic_writing" to BlockSummaryGuide(
            nodeId = "eng_academic_writing",
            blockTitle = "Academic Writing (IELTS & GKS Study Plan)",
            overviewWhyItMatters = "Melatih penulisan IELTS Task 1/2 Band 7.0+, abstrak riset, serta GKS Personal Statement & Study Plan bebas kesalahan transfer Indonesia-Inggris.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "wr_band7",
                    title = "Arsitektur Paragraf PEEL & Jebakan Transfer Indonesia-Inggris",
                    examTags = "IELTS Academic Writing · GKS Study Plan",
                    firstPrincipleWhy = "Tulisan akademik dinilai dari kejelasan klaim, variasi klausa kompleks (>=40%), kohesi antar-ide, dan ketepatan tata bahasa tanpa terjemahan mentah dari bahasa Indonesia.",
                    keyFormulas = listOf(
                        "Task 1 wajib ada: Paraphrase + Overview ('Overall, ...') + Angka pembanding (tanpa 'I think')",
                        "Task 2 wajib ada: Thesis + Body 1 (PEEL) + Body 2 + Concession ('Although...') + Conclusion",
                        "Hindari transfer error: informations -> information | discuss about -> discuss | in the other hand -> on the other hand | Although..., but -> pakai salah satu"
                    ),
                    classicTraps = listOf(
                        "Memakai kontraksi informal ('don't', 'can't') dan diksi lemah ('very good', 'a lot of', 'stuff').",
                        "Kalimat run-on >32 kata tanpa titik koma atau klausa subordinatif."
                    ),
                    workedExampleQuestion = "Upgrade kalimat: 'Although robots are very good, but we must discuss about many informations.'",
                    workedExampleSteps = listOf(
                        "Langkah 1: Hapus konjungsi ganda ('Although..., but' -> hapus 'but').",
                        "Langkah 2: Upgrade 'very good' -> 'highly effective', hapus 'about' setelah 'discuss', perbaiki 'informations' -> 'data / information'.",
                        "Langkah 3: Hasil Band 7.5: 'Although autonomous robots are highly effective, policymakers must carefully examine substantial safety data.'"
                    )
                )
            )
        ),
        "jp_mext_n5_n4" to BlockSummaryGuide(
            nodeId = "jp_mext_n5_n4",
            blockTitle = "Bahasa Jepang Dasar MEXT (JLPT N5-N4)",
            overviewWhyItMatters = "Panduan resmi MEXT 2027 mewajibkan ujian Bahasa Jepang di samping Matematika B, Fisika, dan Inggris. Menguasai pola partikel SOV dan konjugasi dasar memberi keunggulan nyata.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "jp_particles",
                    title = "Partikel Inti (wa, ga, wo, ni, de, no, kara-made) & Konjugasi -masu / -te",
                    examTags = "MEXT Gakubu · MEXT KOSEN · JLPT N5-N4",
                    firstPrincipleWhy = "Bahasa Jepang berpola Subjek-Objek-Predikat (SOV). Posisi kata bisa berpindah selama partikel di belakang kata benda mengunci perannya.",
                    keyFormulas = listOf(
                        "Objek langsung: [Benda] wo [Kata Kerja]  |  Lokasi aksi: [Tempat] de  |  Tujuan/Keberadaan: [Tempat] ni",
                        "Objek kemampuan (wakarimasu / dekimasu): WAJIB pakai 'ga' (BUKAN 'wo')",
                        "Konjugasi sopan: -masu (sekarang) -> -mashita (lampau) -> -masen (negatif)  |  Keinginan: [stem] + tai"
                    ),
                    classicTraps = listOf(
                        "Memakai partikel 'wo' untuk wakarimasu/suki (seharusnya 'ga').",
                        "Tertukar partikel 'ni' (tujuan/keberadaan diam) dengan 'de' (lokasi aksi aktif)."
                    ),
                    workedExampleQuestion = "Lengkapi: Kenkyuushitsu [___] robotto [___] tsukurimasu.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Kenkyuushitsu (lab) adalah lokasi aksi aktif membuat -> pakai 'de'.",
                        "Langkah 2: Robotto adalah objek langsung dari tsukurimasu -> pakai 'wo'."
                    )
                )
            )
        )
    )
}
