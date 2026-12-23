package com.lockin.app.domain

/**
 * First-Principles Pedagogy & Surgical Hint Engine.
 *
 * Extracted directly from high-clarity mathematical teaching structure:
 * 1) Identify problem archetype + #1 classic exam trap upfront
 * 2) Explain the underlying First Principle (WHY the rule exists)
 * 3) Break solutions into named action steps (Langkah 1..N) with inline anti-mistake warnings
 * 4) Always end with a Verification / Domain Sanity Check step
 *
 * Hints follow the exact same 3-stage scaffolding WITHOUT ever leaking the final answer:
 * - Hint 1: Archetype + First Principle + Constraint/Trap to lock BEFORE computing
 * - Hint 2: Exact first algebraic move + inline anti-slip warning (e.g. (a-b)^2 != a^2-b^2)
 * - Hint 3: Bridge to final solvable form + mandatory verification/filtering check
 */
object FirstPrinciplesPedagogyEngine {

    data class PedagogyEnrichment(
        val firstPrincipleIntro: String,
        val surgicalHints: List<String>,
        val enrichedSolutionSteps: List<String>
    )

    private data class ArchetypeSpec(
        val intro: String,
        val hint1: String,
        val hint2: String,
        val hint3: String,
        val stepTitles: List<String>,
        val closingCheckNote: String
    )

    fun enrich(problem: PracticeProblem): PedagogyEnrichment {
        val spec = matchArchetype(problem)
        val rawSteps = problem.solutionSteps
        val formattedSteps = if (rawSteps.any { it.startsWith("Langkah 1:") }) {
            rawSteps
        } else {
            buildList {
                rawSteps.forEachIndexed { idx, step ->
                    val title = spec.stepTitles.getOrElse(idx) {
                        when (idx) {
                            0 -> "Identifikasi Prinsip & Rumus Inti"
                            rawSteps.lastIndex -> "Selesaikan & Validasi Hasil Akhir"
                            else -> "Sederhanakan Langkah Aljabar"
                        }
                    }
                    add("Langkah ${idx + 1}: $title\n$step")
                }
                if (spec.closingCheckNote.isNotBlank() && rawSteps.size <= 3) {
                    add("Langkah ${rawSteps.size + 1}: Cek Validasi & Anti-Jebakan\n${spec.closingCheckNote}")
                }
            }
        }

        val finalHints = if (problem.hints.size >= 3) {
            problem.hints
        } else {
            listOf(
                "Hint 1 (Prinsip & Jebakan): ${spec.hint1}",
                "Hint 2 (Langkah Pertama): ${spec.hint2}",
                "Hint 3 (Jembatan & Validasi): ${spec.hint3}"
            )
        }

        return PedagogyEnrichment(
            firstPrincipleIntro = spec.intro,
            surgicalHints = finalHints,
            enrichedSolutionSteps = formattedSteps
        )
    }

    private fun matchArchetype(p: PracticeProblem): ArchetypeSpec {
        val id = p.id.lowercase()
        val q = p.question.lowercase()

        return when {
            p.nodeId == "math_b8_logic" -> ArchetypeSpec(
                intro = "Ini adalah soal Logika Formal & Berpikir Algoritmik (inti tes masuk CS Debrecen & TU Delft CST). Prinsip dasarnya: logika dinilai dari nilai kebenaran tabelnya. Implikasi P -> Q ekuivalen dengan kontraposisi ~Q -> ~P (bukan konvers Q -> P), De Morgan membalik DAN <-> ATAU, dan trace pseudocode harus dijalankan teliti iterasi demi iterasi.",
                hint1 = "Tipe: Logika / Algoritma CST. Prinsip dasar: untuk ekuivalensi proposisi, fokus pada arah panah & pembalikan operator; untuk pseudocode/rekursi, buat tabel kecil (i, acc) atau unroll dari base case f(1).",
                hint2 = "Tuliskan bentuk simbolik atau tabel iterasi kecil di Canvas (jangan hanya dibayangkan di kepala agar tidak meleset 1 langkah / off-by-one).",
                hint3 = "Cek jebakan klasik: negasi '>' adalah '<=' (tanda sama dengan masuk), proper subset dikurangi 1, Pigeonhole ditambah +1 dari skenario terburuk, dan De Morgan wajib mengubah DAN menjadi ATAU.",
                stepTitles = listOf("Identifikasi Aturan Logika / Base Case Algoritma", "Terapkan Transformasi / Trace Iterasi", "Cek Jebakan Batas (Off-by-One / Negasi)"),
                closingCheckNote = "Verifikasi ulang arah implikasi, operator DAN/ATAU, atau nilai iterasi terakhir loop/rekursi."
            )
            p.nodeId == "jp_mext_n5_n4" -> ArchetypeSpec(
                intro = "Ini adalah soal Bahasa Jepang Dasar MEXT (JLPT N5-N4). Prinsip dasarnya: bahasa Jepang berpola SOV (Subjek - Objek - Predikat) di mana partikel (wa, ga, wo, ni, de, kara, made) mengunci fungsi kata benda secara eksak.",
                hint1 = "Tipe: Tata Bahasa & Pola Jepang MEXT. Identifikasi dulu apakah kata kerja membutuhkan objek langsung (wo), lokasi aksi (de), atau tujuan/waktu (ni).",
                hint2 = "Perhatikan konjugasi sopan (-masu / -mashita / -masen) dan bentuk sambung (-te) sebelum memilih jawaban akhir.",
                hint3 = "Baca ulang seluruh kalimat dari belakang (predikat/kata kerja) ke depan untuk memastikan partikel dan tenses cocok.",
                stepTitles = listOf("Identifikasi Predikat & Pola Partikel", "Cocokkan Konjugasi / Kosakata", "Uji Baca Kalimat Utuh"),
                closingCheckNote = "Pastikan tidak tertukar antara partikel lokasi diam/tujuan (ni) dan lokasi aksi (de)."
            )
            ResearchEngineeringProblemGenerator.isFrontierNode(p.nodeId) -> ArchetypeSpec(
                intro = "Ini adalah soal Riset & Principal Engineering (${p.topicLabel}). Prinsip dasarnya: kunci dulu model matematis/fisis utamanya, periksa konsistensi dimensi dan batas stabilitas (mis. probabilitas [0,1], Nyquist >= 2*f_max, |z| < 1, atau satuan nm/ms), lalu selesaikan secara presisi.",
                hint1 = "Tipe: ${p.topicLabel}. Kunci rumus inti, satuan target, dan syarat batas sistem sebelum memasukkan angka.",
                hint2 = "Tuliskan persamaan simbolik langkah pertama di baris 1 Canvas (jaga presisi pecahan/desimal sebelum pembulatan akhir).",
                hint3 = "Lakukan sanity check orde besar & dimensi fisis/matematis sebelum mengirim hasil akhir.",
                stepTitles = listOf("Kunci Model Matematis & Batas Sistem", "Susun Persamaan Simbolik & Hitung Presisi", "Validasi Dimensi & Orde Besar"),
                closingCheckNote = "Pastikan hasil akhir memenuhi syarat batas fisis/probabilistik dan satuan yang diminta soal."
            )
            id.contains("rad") || (q.contains("sqrt(") && q.contains("= x")) -> ArchetypeSpec(
                intro = "Ini adalah persamaan bentuk akar (radical equation) dengan satu jebakan klasik yang paling sering menggugurkan peserta tes: akar palsu (extraneous root). Secara prinsip dasar, simbol akar kuadrat sqrt(...) hanya menghasilkan bilangan tidak negatif (>= 0), sedangkan proses menguadratkan kedua ruas menghapus informasi tanda positif/negatif.",
                hint1 = "Tipe: Persamaan Bentuk Akar. Prinsip dasar: hasil akar kuadrat tidak pernah negatif (>= 0). Sebelum menguadratkan, kunci dulu syarat batas ruas kanan >= 0 agar akar palsu otomatis tersaring di akhir.",
                hint2 = "Kuadratkan kedua ruas untuk membebaskan variabel dari dalam akar. Hati-hati saat menjabarkan bentuk (x - b)^2: jangan lupa suku tengah -2bx (bukan sekadar x^2 - b^2!).",
                hint3 = "Pindahkan seluruh suku ke satu sisi membentuk persamaan kuadrat standar ax^2 + bx + c = 0 lalu faktorkan. Wajib uji kedua kandidat x ke persamaan awal dan buang kandidat yang membuat ruas kanan negatif.",
                stepTitles = listOf("Kunci Syarat Batas (Domain Constraint)", "Hilangkan Akar dengan Menguadratkan Kedua Ruas", "Ubah ke Persamaan Kuadrat & Faktorkan", "Validasi ke Persamaan Awal (Saring Akar Palsu)"),
                closingCheckNote = "Pastikan kandidat yang kamu pilih memenuhi syarat batas ruas kanan >= 0 dan membuat ruas kiri = ruas kanan saat disubstitusi balik."
            )
            id.contains("vieta") || id.contains("alg1_quad") || id.contains("alg4_recip") || id.contains("alg4_cubes") -> ArchetypeSpec(
                intro = "Ini adalah soal simetri akar kuadrat berbasis Teorema Vieta. Prinsip dasarnya: kamu TIDAK perlu mencari x_1 dan x_2 satu per satu memakai rumus ABC. Cukup pakai jumlah akar (x_1 + x_2 = -b/a) dan hasil kali akar (x_1 * x_2 = c/a).",
                hint1 = "Tipe: Identitas Simetri Akar (Vieta). Prinsip dasar: hindari mencari akar satu per satu yang rawan bilangan irasional. Ekstrak langsung nilai (x_1 + x_2) dan (x_1 * x_2) dari koefisien persamaan.",
                hint2 = "Tulis identitas aljabarnya dulu: x_1^2 + x_2^2 = (x_1 + x_2)^2 - 2*x_1*x_2 (atau untuk pangkat tiga: (x_1 + x_2)^3 - 3*x_1*x_2*(x_1 + x_2)). Hati-hati lupa faktor pengali 2 atau 3!",
                hint3 = "Substitusikan nilai jumlah akar dan hasil kali akar ke identitas tadi, lalu cek ulang tanda minus pada -b/a (jika persamaannya x^2 - sx + p = 0, maka x_1 + x_2 = +s).",
                stepTitles = listOf("Ekstrak Jumlah & Hasil Kali Akar (Vieta)", "Tulis Identitas Aljabar Target", "Substitusi & Hitung Teliti"),
                closingCheckNote = "Cek kembali tanda -b/a dan pastikan suku pengurang (2*x_1*x_2 atau 3*x_1*x_2*(x_1+x_2)) tidak tertinggal."
            )
            id.contains("abs") || q.contains("|") && p.nodeId == "math_b1_algebra" -> ArchetypeSpec(
                intro = "Ini adalah persamaan nilai mutlak |u| = k. Secara prinsip dasar, nilai mutlak mengukur jarak dari nol sehingga ada dua arah cabang: isi di dalam mutlak bisa bernilai positif (+k) atau negatif (-k).",
                hint1 = "Tipe: Nilai Mutlak. Prinsip dasar: |u| = k (dengan k >= 0) selalu pecah menjadi DUA kasus terpisah: u = +k ATAU u = -k.",
                hint2 = "Selesaikan masing-masing cabang secara terpisah di dua baris Canvas: cabang pertama u = +k, cabang kedua u = -k. Jangan membuang cabang negatif!",
                hint3 = "Perhatikan apa yang diminta kalimat terakhir soal (apakah jumlah semua solusi, selisih, atau nilai x terbesar), lalu substitusi balik keduanya untuk memastikan benar.",
                stepTitles = listOf("Pecah Menjadi Dua Cabang (+k dan -k)", "Selesaikan Masing-Masing Cabang", "Gabungkan Sesuai Permintaan Soal"),
                closingCheckNote = "Uji kedua nilai x kembali ke |...| untuk memastikan keduanya memang menghasilkan nilai ruas kanan yang sama."
            )
            id.contains("log") || q.contains("log_") -> ArchetypeSpec(
                intro = "Ini adalah persamaan logaritma. Secara prinsip dasar, logaritma adalah invers dari eksponen: log_a(u) = p berarti a^p = u, dengan syarat domain ketat numerus u > 0.",
                hint1 = "Tipe: Persamaan Logaritma. Prinsip dasar: log_a(u) = p sama artinya dengan menanyakan 'a pangkat berapa menghasilkan u?', jadi u = a^p (BUKAN a * p!).",
                hint2 = "Ubah bentuk logaritma menjadi bentuk eksponen di baris pertama Canvas, lalu isolasi variabel x seperti persamaan linear biasa.",
                hint3 = "Setelah menemukan x, wajib cek syarat numerus > 0 pada persamaan logaritma awal agar tidak terjebak solusi di luar domain.",
                stepTitles = listOf("Ubah Logaritma ke Bentuk Eksponen (a^p = u)", "Isolasi Variabel x", "Validasi Syarat Numerus > 0"),
                closingCheckNote = "Pastikan kamu menghitung pangkat a^p (bukan perkalian a * p) dan numerus di dalam log bernilai positif."
            )
            id.contains("expsub") -> ArchetypeSpec(
                intro = "Ini adalah persamaan eksponensial kuadratik (seperti 4^x - a*2^x + b = 0). Prinsip dasarnya: kenali bahwa 4^x = (2^x)^2, lalu pakai substitusi u = 2^x (dengan syarat u > 0) untuk mengubahnya menjadi persamaan kuadrat standar.",
                hint1 = "Tipe: Eksponensial Bentuk Kuadrat. Prinsip dasar: misalkan u = 2^x (atau u = 3^x) dengan syarat u > 0 karena fungsi eksponen selalu positif.",
                hint2 = "Ubah 4^x menjadi u^2 sehingga terbentuk u^2 - s*u + p = 0, lalu faktorkan untuk mencari u_1 dan u_2.",
                hint3 = "Kembalikan ke x lewat 2^x = u_1 dan 2^x = u_2 (buang jika ada u <= 0), lalu jumlahkan atau pilih sesuai permintaan soal.",
                stepTitles = listOf("Substitusi u = a^x (Syarat u > 0)", "Faktorkan Persamaan Kuadrat dalam u", "Kembalikan ke x & Uji Balik"),
                closingCheckNote = "Pastikan kamu mencari nilai x (pangkatnya), bukan berhenti di nilai u = 2^x!"
            )
            id.contains("exp") || (q.contains("^(") && p.nodeId == "math_b1_algebra") -> ArchetypeSpec(
                intro = "Ini adalah persamaan eksponensial. Prinsip dasarnya adalah sifat satu-ke-satu fungsi eksponen: jika basis kedua ruas sudah sama (a^u = a^v dengan a > 0, a != 1), maka pangkatnya pasti sama (u = v).",
                hint1 = "Tipe: Persamaan Eksponensial. Prinsip dasar: samakan dulu bilangan pokok (basis) di ruas kiri dan kanan sebelum menyamakan pangkatnya.",
                hint2 = "Ubah angka konstanta di ruas kanan menjadi bentuk pangkat dari basis ruas kiri (mis. 8 = 2^3, 27 = 3^3), lalu tulis persamaan pangkat u = v.",
                hint3 = "Selesaikan persamaan linear pada pangkat tersebut, cek tanda minus saat pindah ruas, lalu substitusi balik x ke pangkat awal.",
                stepTitles = listOf("Samakan Basis Kedua Ruas", "Samakan Pangkat (u = v)", "Selesaikan & Uji Balik"),
                closingCheckNote = "Substitusikan kembali nilai x ke pangkat ruas kiri dan pastikan hasilnya sama persis dengan nilai ruas kanan."
            )
            id.contains("disc") || q.contains("menyinggung") || q.contains("akar kembar") -> ArchetypeSpec(
                intro = "Ini adalah soal kondisi akar kembar / garis singgung memakai Diskriminan. Prinsip dasarnya: kurva kuadrat ax^2 + bx + c = 0 hanya punya tepat satu solusi real (menyinggung) saat diskriminan D = b^2 - 4ac tepat bernilai 0.",
                hint1 = "Tipe: Diskriminan & Syarat Singgung. Prinsip dasar: jumlah akar real ditentukan oleh D = b^2 - 4ac. Tepat satu akar / menyinggung artinya D = 0.",
                hint2 = "Identifikasi koefisien a, b, dan c dengan teliti (termasuk tanda minusnya!), lalu masukkan ke persamaan b^2 - 4ac = 0.",
                hint3 = "Selesaikan untuk parameter yang dicari, dan perhatikan syarat tambahan soal (mis. k > 0 atau k bilangan bulat positif).",
                stepTitles = listOf("Identifikasi Koefisien a, b, c", "Terapkan Syarat Diskriminan D = b^2 - 4ac = 0", "Selesaikan & Cek Syarat Parameter"),
                closingCheckNote = "Masukkan kembali parameter ke b^2 - 4ac untuk memastikan hasilnya tepat 0 dan sesuai syarat tanda di soal."
            )
            p.nodeId == "math_b7_matrices_vectors" -> ArchetypeSpec(
                intro = "Ini adalah soal Matriks & Vektor (fondasi langsung Robotika & Computer Vision). Prinsip dasarnya: determinan 2x2 mengukur faktor skala luas (ad - bc, matriks singular saat det = 0), trace = jumlah eigenvalue, sedangkan dot product u . v = |u||v|cos(theta) bernilai 0 tepat saat dua vektor saling tegak lurus.",
                hint1 = "Tipe: Matriks & Vektor. Prinsip dasar: determinan 2x2 adalah ad - bc; tegak lurus artinya dot product = 0; jumlah semua eigenvalue sama dengan Trace(A); untuk det(kA) matriks nxn, skala keluar menjadi k^n.",
                hint2 = "Tulis komponen elemen matriks/vektor rapi sejajar baris demi baris agar perkalian silang atau penjumlahan komponen x, y, z tidak tertukar.",
                hint3 = "Hati-hati tanda minus ganda pada ad - bc (mengurangi bilangan negatif berarti menambah!) dan cek dimensi matriks saat menarik skalar k keluar dari determinan.",
                stepTitles = listOf("Tulis Aturan Matriks / Trace / Dot Product", "Hitung Perkalian Elemen per Elemen", "Cek Tanda Minus & Hasil Akhir"),
                closingCheckNote = "Periksa ulang operasi pengurangan ad - bc dan pastikan tidak menjumlahkan ad + bc."
            )
            id.contains("rem") || q.contains("teorema sisa") || q.contains("polinomial") -> ArchetypeSpec(
                intro = "Ini adalah soal Teorema Sisa Polinomial. Prinsip dasarnya: jika polinomial P(x) dibagi (x - a), maka P(x) = (x - a)Q(x) + S. Saat x = a, suku (x - a)Q(x) lenyap menjadi 0 sehingga sisa pembagiannya langsung sama dengan P(a).",
                hint1 = "Tipe: Teorema Sisa Polinomial. Prinsip dasar: kamu tidak perlu melakukan pembagian bersusun panjang. Cukup cari pembuat nol pembagi (x - a = 0 -> x = a).",
                hint2 = "Hati-hati tanda pembuat nol: pembagi (x - a) punya akar x = +a (bukan -a), sedangkan pembagi (x + a) punya akar x = -a. Substitusikan ke P(x).",
                hint3 = "Hitung pangkat tiap suku satu per satu di baris terpisah (x^3, lalu x^2, lalu x) agar tidak terjadi salah tanda atau salah urutan operasi.",
                stepTitles = listOf("Cari Pembuat Nol Pembagi", "Substitusi ke P(x) per Suku", "Jumlahkan untuk Mendapat Sisa"),
                closingCheckNote = "Cek ulang tanda pembuat nol pembagi dan pastikan pemangkatan dikerjakan sebelum perkalian koefisien."
            )
            p.nodeId == "math_b2_functions" -> ArchetypeSpec(
                intro = "Ini adalah soal Fungsi & Grafik. Prinsip dasarnya: setiap fungsi memetakan input domain secara berurutan (untuk komposisi (f o g)(x), kerjakan fungsi dalam g(x) dulu baru masukkan hasilnya ke fungsi luar f; untuk kuadrat ax^2 + bx + c, puncak selalu di x = -b/(2a)).",
                hint1 = "Tipe: Fungsi & Grafik. Prinsip dasar: baca urutan operasi dari dalam ke luar, dan cek apakah soal menanyakan koordinat x puncak, nilai maksimum/minimum f(x), atau syarat domain.",
                hint2 = "Tulis dulu rumus/aturan fungsinya secara simbolik di baris 1 Canvas (mis. x_puncak = -b/(2a) atau y = f(g(x))) sebelum memasukkan angka.",
                hint3 = "Perhatikan tanda negatif pada -b/(2a), cek apakah penyebut != 0 atau isi akar >= 0, lalu verifikasi nilai akhir ke persamaan fungsi awal.",
                stepTitles = listOf("Tentukan Aturan / Urutan Fungsi", "Substitusi Nilai Input dengan Hati-Hati", "Sederhanakan & Cek Permintaan Soal"),
                closingCheckNote = "Cek apakah soal meminta nilai x atau nilai y = f(x), dan pastikan tanda koefisien b sudah benar."
            )
            p.nodeId == "math_b3_trig" -> ArchetypeSpec(
                intro = "Ini adalah soal Trigonometri. Prinsip dasarnya: seluruh rasio trigonometri berasal dari lingkaran satuan (cos = koordinat x, sin = koordinat y, identitas sin^2(theta) + cos^2(theta) = 1). Jebakan nomor satu di ujian beasiswa adalah tanda (+/-) berdasarkan kuadran.",
                hint1 = "Tipe: Trigonometri. Prinsip dasar: kunci dulu kuadran sudutnya (Kuadran I semua +, Kuadran II hanya sin +, Kuadran III hanya tan +, Kuadran IV hanya cos +) atau cek apakah pakai Aturan Sinus/Kosinus.",
                hint2 = "Tulis identitas inti (sin^2 + cos^2 = 1, c^2 = a^2 + b^2 - 2ab cos C, atau a/sin A = 2R) di baris 1 Canvas sebelum menghitung.",
                hint3 = "Setelah mendapat magnitudo akar atau sudut, tempelkan tanda (+/-) sesuai kuadran soal dan pastikan tidak tertukar antara sin dan cos.",
                stepTitles = listOf("Identifikasi Kuadran & Identitas Inti", "Substitusi ke Rumus Trigonometri", "Tentukan Tanda Kuadran & Hasil Akhir"),
                closingCheckNote = "Cek ulang tanda (+/-) sesuai kuadran dan pastikan satuan sudut (derajat vs radian) cocok dengan permintaan soal."
            )
            p.nodeId == "math_b4_calculus" -> ArchetypeSpec(
                intro = "Ini adalah soal Kalkulus (Limit, Turunan, atau Integral). Prinsip dasarnya: limit memeriksa perilaku mendekati titik (bentuk tak tentu 0/0 harus difaktorkan dulu untuk mencoret pembuat nol), turunan mengukur laju perubahan sesaat (aturan rantai wajib dikali turunan dalam!), dan integral menghitung akumulasi luas bersih.",
                hint1 = "Tipe: Kalkulus. Prinsip dasar: jika limit menghasilkan 0/0, itu bukan jawabannya melainkan sinyal ada faktor pembuat nol yang harus dicoret. Jika turunan komposisi f(g(x)), wajib pakai Aturan Rantai.",
                hint2 = "Tulis hasil penyederhanaan simbolik dulu (faktorisasi limit, fungsi turunan f'(x), atau antiturunan F(x)) SEBELUM memasukkan angka batas x.",
                hint3 = "Evaluasi nilai batas dengan teliti (untuk integral tentu: F(batas atas) - F(batas bawah), hati-hati tanda kurung saat mengurangkan batas bawah!).",
                stepTitles = listOf("Tentukan Teknik Kalkulus (Faktor / Rantai / Antiturunan)", "Lakukan Operasi Simbolik Dulu", "Substitusi Nilai / Batas dengan Teliti"),
                closingCheckNote = "Cek ulang koefisien pangkat turunan/integral (n atau 1/(n+1)) dan pastikan turunan dalam aturan rantai tidak terlupa."
            )
            p.nodeId == "math_b5_sequences" -> ArchetypeSpec(
                intro = "Ini adalah soal Barisan & Deret. Prinsip dasarnya: bedakan pola selisih tetap (aritmetika: a_n = a_1 + (n-1)d) dengan pola rasio tetap (geometri: a_n = a_1 * r^(n-1), dan deret tak hingga konvergen hanya jika |r| < 1 dengan S_inf = a_1 / (1 - r)).",
                hint1 = "Tipe: Barisan & Deret. Prinsip dasar: tentukan dulu suku pertama a_1, lalu cek apakah antar suku bedanya tetap (d) atau rasionya tetap (r) termasuk tanda negatifnya.",
                hint2 = "Tulis rumus indeksnya secara tepat (hati-hati: pangkat atau pengali beda adalah (n - 1), BUKAN n!). Untuk deret teleskopik, pecah pecahan lalu lihat suku yang saling coret.",
                hint3 = "Jika rasio r negatif pada deret tak hingga, ingat bahwa 1 - (-|r|) = 1 + |r| di penyebut! Cek kembali apakah soal menanyakan suku ke-n (a_n) atau jumlah n suku (S_n).",
                stepTitles = listOf("Identifikasi Suku Awal & Pola Beda/Rasio", "Terapkan Rumus Barisan/Deret", "Hitung & Cek Indeks/Tanda"),
                closingCheckNote = "Pastikan tidak tertukar antara suku ke-n (a_n) dan jumlah suku (S_n), serta cek tanda 1 - r saat r bernilai negatif."
            )
            p.nodeId == "math_b6_combinatorics" -> ArchetypeSpec(
                intro = "Ini adalah soal Kombinatorika, Statistika, atau Peluang. Prinsip dasarnya: tanyakan satu pertanyaan kunci sebelum menghitung, apakah URUTAN berpengaruh? Jika tidak -> Kombinasi C(n,k); jika ya -> Permutasi P(n,k); jika ada kata 'minimal satu' -> hampir selalu jauh lebih cepat memakai Komplemen (Total - Kasus Larangan).",
                hint1 = "Tipe: Kombinatorika / Peluang / Himpunan. Prinsip dasar: cek apakah urutan penting (Permutasi vs Kombinasi), atau apakah bisa diselesaikan lewat komplemen (1 - P(semua gagal)) atau Inklusi-Eksklusi |A u B| = |A| + |B| - |A n B|.",
                hint2 = "Tuliskan formula simboliknya dulu di baris 1 Canvas (C(n,k), P(n,k), Teorema Binomial C(n,k)*a^(n-k), atau komplemen) sebelum mengalikan angka.",
                hint3 = "Baca lagi kata kunci jebakan di kalimat terakhir: 'minimal 1', 'tidak keduanya', atau 'wajib masuk' (kurangi 1 dari n dan 1 dari k).",
                stepTitles = listOf("Identifikasi Struktur Hitung (Urutan / Komplemen / Venn)", "Susun Formula Hitung", "Sederhanakan & Verifikasi Syarat"),
                closingCheckNote = "Cek apakah jawabanmu masih berupa komplemen (mis. P(keduanya gagal) alih-alih 1 - P(keduanya gagal))."
            )
            p.nodeId == "math_b1_algebra" -> ArchetypeSpec(
                intro = "Ini adalah soal Aljabar & Persamaan Dasar (Blok 1). Prinsip dasarnya: setiap operasi yang dilakukan di ruas kiri wajib dilakukan seimbang di ruas kanan; untuk SPLDV/SPLTV, eliminasi satu variabel dulu agar turun menjadi persamaan 1 variabel.",
                hint1 = "Tipe: Aljabar & Persamaan. Prinsip dasar: kelompokkan suku bervariabel di satu ruas dan konstanta di ruas lainnya dengan membalik tanda (+/-) secara teliti.",
                hint2 = "Tulis langkah isolasi variabel baris demi baris di Canvas (jika SPLDV, kalikan persamaan agar koefisien satu variabel sama lalu kurangkan/jumlahkan).",
                hint3 = "Substitusikan kembali nilai x (dan y) yang didapat ke persamaan asli untuk memastikan ruas kiri tepat sama dengan ruas kanan.",
                stepTitles = listOf("Identifikasi Variabel & Keseimbangan Ruas", "Isolasi / Eliminasi Variabel Bertahap", "Substitusi Balik untuk Validasi"),
                closingCheckNote = "Cek ulang tanda minus saat pindah ruas dan pastikan pembagian koefisien tidak meleset."
            )
            else -> ArchetypeSpec(
                intro = "Ini adalah soal Fisika & Sistem Kontrol (gaya MEXT / MIT 8.01). Prinsip dasarnya: selalu mulai dari hukum kekekalan atau hukum dasar (Newton, Usaha-Energi, Momentum, Ohm/Kirchhoff, Hukum I Termo, Doppler) dalam satuan SI murni, karena massa sering saling meniadakan jika rumus ditulis simbolik dulu!",
                hint1 = "Tipe: Fisika & Kontrol. Prinsip dasar: ubah SEMUA besaran ke satuan SI (m, s, kg, N, J, Hz, Volt) dulu, lalu pilih hukum fisika utamanya (kekekalan energi/momentum, rangkaian seri/paralel, atau kinematika).",
                hint2 = "Tulis persamaan simboliknya dulu di baris 1 Canvas (mis. 1/2 m v^2 = mu m g d, atau 1/C_eq = 1/C1 + 1/C2) sebelum memasukkan angka agar variabel yang sama bisa dicoret.",
                hint3 = "Cek jebakan klasik fisika: konversi km/jam dibagi 3.6 = m/s, kapasitor seri memakai 1/C (kebalikan resistor!), Doppler mendekati pakai (v - vs), dan gerak parabola memakai komponen vertikal v0*sin(theta).",
                stepTitles = listOf("Kunci Satuan SI & Hukum Fisika Utama", "Susun Persamaan Simbolik & Substitusi", "Hitung & Cek Dimensi/Satuan Akhir"),
                closingCheckNote = "Pastikan satuan hasil akhir persis sama dengan yang diminta soal (m/s, Joule, Hz, uJ, atau detik) dan arah tanda (+/-) masuk akal secara fisis."
            )
        }
    }
}
