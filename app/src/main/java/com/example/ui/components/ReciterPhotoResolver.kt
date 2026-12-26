package com.example.ui.components

import com.example.data.model.Reciter
import java.util.Locale

/**
 * Resolves verified public reciter portrait URLs from Quran Central's artwork CDN
 * for mp3quran.net v3 reciters. Primary lookup uses an HTTP-200-verified map keyed
 * by stable mp3quran.net reciter ID (149 reciters), backed by corrected strict
 * name rules and a clean slug fallback.
 */
object ReciterPhotoResolver {
    private const val BASE = "https://artwork.qurancentral.com/"

    /**
     * Exact mp3quran.net v3 reciter ID -> verified artwork.qurancentral.com filename.
     * Every entry in this table was matched to the real reciter and verified HTTP 200.
     */
    private val verifiedById: Map<Int, String> = mapOf(
        1 to "ibrahim-al-akhdar-300x300.jpg",
        2 to "ibrahim-al-jibreen-300x300.jpg",
        3 to "ibrahim-al-asiri-300x300.jpg",
        4 to "abu-bakr-al-shatri-300x300.jpg",
        5 to "ahmed-al-ajmi-300x300.jpg",
        6 to "ahmad-al-hawashy-300x300.jpg",
        8 to "ahmed-saber-300x300.jpg",
        9 to "ahmad-naina-300x300.jpg",
        10 to "akram-al-aalakmi-300x300.jpg",
        11 to "al-husayni-al-azazi-300x300.jpg",
        12 to "idriss-abkar-300x300.jpg",
        13 to "alzain-mohamed-ahmed-300x300.jpg",
        15 to "al-ashry-omran-300x300.jpg",
        16 to "laayoun-el-kouchi-300x300.jpg",
        17 to "tawfeeq-as-sayegh-300x300.jpg",
        18 to "jamal-shaker-abdullah-300x300.jpg",
        19 to "hamad-al-daghriri-300x300.jpg",
        20 to "khalid-al-jalil-300x300.jpg",
        21 to "khaled-al-qahtani-300x300.jpg",
        22 to "khalid-abdulkafi-300x300.jpg",
        23 to "khalid-al-wahaibi-300x300.jpg",
        24 to "khalifa-al-tunaiji-300x300.jpg",
        25 to "dawood-hamza-300x300.jpg",
        26 to "rachid-ifrad-300x300.jpg",
        30 to "saad-al-ghamdi-300x300.jpg",
        31 to "saud-al-shuraim-300x300.jpg",
        32 to "sahl-yasin-300x300.jpg",
        33 to "zaki-daghistani-300x300.jpg",
        35 to "sami-al-dosari-300x300.jpg",
        37 to "shaban-abdul-aziz-sayyad-300x300.jpg",
        38 to "shirazad-taher.jpg",
        39 to "saber-abdul-hakam-300x300.jpg",
        40 to "saleh-alsahood-300x300.jpg",
        43 to "salah-al-budair-300x300.jpg",
        46 to "salah-bukhatir-300x300.jpg",
        47 to "mukhtar-al-hajj-300x300.jpg",
        48 to "adil-rayane-300x300.jpg",
        49 to "abdulbari-ath-thubaity-300x300.jpg",
        50 to "abdul-bari-mohammed-300x300.jpg",
        51 to "abdul-basit-abd-us-samad-300x300.jpg",
        54 to "abdur-rahman-as-sudais-300x300.jpg",
        55 to "abdel-aziz-al-ahmed-300x300.jpg",
        56 to "abdulaziz-az-zahrani-300x300.jpg",
        58 to "abdullah-al-buajan-300x300.jpg",
        59 to "abdullah-al-matrood-300x300.jpg",
        60 to "abdullah-basfar-300x300.jpg",
        61 to "abdullah-khayat-300x300.jpg",
        62 to "abdullah-awad-al-juhani-300x300.jpg",
        64 to "abdu-rasheed-as-sufi-300x300.jpg",
        66 to "abdulmohsen-al-harthy-300x300.jpg",
        67 to "abdul-muhsin-al-qasim-300x300.jpg",
        68 to "abdulmohsen-al-askar-300x300.jpg",
        70 to "abdulhadi-kanakeri-300x300.jpg",
        71 to "abdul-wadood-haneef-300x300.jpg",
        72 to "abdul-wali-al-arkani-300x300.jpg",
        74 to "ali-abdur-rahman-al-huthaify-300x300.jpg",
        76 to "abdullah-ali-jabir-300x300.jpg",
        78 to "imad-zuhair-hafez-300x300.jpg",
        80 to "omar-al-kazabri-300x300.jpg",
        81 to "fares-abbad-300x300.jpg",
        82 to "fahad-al-otaibi-300x300.jpg",
        83 to "fahd-al-kandari-300x300.jpg",
        84 to "fawaz-al-kaabi-300x300.jpg",
        85 to "lafi-al-oni-300x300.jpg",
        86 to "nasser-al-qatami-300x300.jpg",
        87 to "nabil-ar-rifai-300x300.jpg",
        88 to "neamah-al-hassan-300x300.jpg",
        89 to "hani-ar-rifai-300x300.jpg",
        90 to "walid-al-dulaimi-300x300.jpg",
        91 to "waleed-naehi-300x300.jpg",
        92 to "yasser-al-dossari-300x300.jpg",
        94 to "yasser-al-faylakawi-300x300.jpg",
        95 to "yasser-al-mazroyee-300x300.jpg",
        96 to "yahya-hawwa-300x300.jpg",
        97 to "yousuf-alshoaey-300x300.jpg",
        102 to "maher-al-mueaqly-300x300.jpg",
        106 to "mohamed-tablawi-300x300.jpg",
        107 to "muhammad-al-luhaidan-300x300.jpg",
        109 to "muhammad-ayyub-300x300.jpg",
        110 to "muhammad-saleh-alim-shah-300x300.jpg",
        111 to "muhammad-jibreel-300x300.jpg",
        112 to "muhammad-siddiq-al-minshawi-300x300.jpg",
        118 to "mahmoud-khalil-al-husary-300x300.jpg",
        121 to "mahmoud-ali-al-banna-300x300.jpg",
        123 to "mishary-rashid-alafasy-300x300.jpg",
        125 to "mustafa-ismail-300x300.jpg",
        127 to "mustafa-raad-al-azzawi-300x300.jpg",
        129 to "muftah-alsaltany-300x300.jpg",
        137 to "ahmad-taleb-hameed-300x300.jpg",
        138 to "noreen-muhammad-siddique-al-duri-via-abu-amr-300x300.jpg",
        139 to "majed-al-zamil-300x300.jpg",
        149 to "maher-shakhashiro-300x300.jpg",
        150 to "mohammad-almonshed-300x300.jpg",
        151 to "mahmoud-el-sheimy-300x300.jpg",
        152 to "yasser-salama-300x300.jpg",
        153 to "akhil-abdulhay-rawa-300x300.jpg",
        154 to "ustaz-zamri-300x300.jpg",
        159 to "khalid-al-mohanna-300x300.jpg",
        160 to "adil-kalbani-300x300.jpg",
        161 to "musa-bilal-300x300.jpg",
        162 to "hussein-al-sheikh-300x300.jpg",
        163 to "hatem-fareed-alwaer-300x300.jpg",
        164 to "ibrahim-aljormy-300x300.jpg",
        165 to "mahmood-al-rifai-300x300.jpg",
        166 to "nasser-al-obaid-300x300.jpg",
        167 to "wassel-almethen-300x300.jpg",
        178 to "ibrahim-al-dossari-300x300.jpg",
        181 to "jamaan-alosaimi-300x300.jpg",
        183 to "rodziah-abdulrahman-300x300.jpg",
        184 to "rogayah-sulong-300x300.jpg",
        185 to "sapinah-mamat-300x300.jpg",
        188 to "abdulghani-abdullah-300x300.jpg",
        189 to "abdullah-fahmi-300x300.jpg",
        190 to "muhammad-al-hafiz-300x300.jpg",
        191 to "mohammed-hafas-ali-300x300.jpg",
        193 to "yousuf-bin-noah-ahmad-300x300.jpg",
        194 to "jamal-addeen-alzailaie-300x300.jpg",
        197 to "moeedh-alharthi-300x300.jpg",
        204 to "ibrahem-assadan-300x300.jpg",
        205 to "ahmed-al-hodaifi-300x300.jpg",
        206 to "mohamed-osman-khan-300x300.jpg",
        207 to "youssef-edghouch-300x300.jpg",
        208 to "muhammad-al-aalim-al-dokali-300x300.jpg",
        209 to "wishear-hayder-arbili-300x300.jpg",
        212 to "tareq-abdulgani-daawob-300x300.jpg",
        217 to "bandar-balila-300x300.jpg",
        219 to "wadee-hammadi-al-yamani-300x300.jpg",
        221 to "raad-mohammad-al-kurdi-300x300.jpg",
        225 to "abdul-rahman-jamal-aloosi-300x300.jpg",
        226 to "khalid-al-ghamdi-300x300.jpg",
        231 to "hazza-al-balushi-300x300.jpg",
        236 to "abdul-majid-rahman-300x300.jpg",
        240 to "salman-al-utaybi-300x300.jpg",
        243 to "abdullah-al-musa-300x300.jpg",
        244 to "abdullah-al-khalaf-300x300.jpg",
        245 to "mansour-al-salimi-300x300.jpg",
        253 to "islam-sobhi-300x300.jpg",
        254 to "badr-al-turki-300x300.jpg",
        256 to "ahmad-khalil-shaheen-300x300.jpg",
        259 to "ahmad-alnufais-300x300.jpg",
        260 to "omar-al-darweez-300x300.jpg",
        267 to "abdallah-kamel-300x300.jpg",
        272 to "okasha-kameny-300x300.jpg",
        305 to "hisham-al-haraz-300x300.jpg",
        307 to "abdelaziz-sheim-300x300.jpg",
        21184 to "muhammad-al-faqih-300x300.jpg",
        21199 to "abdelmoujib-benkirane-300x300.jpg",
        21200 to "muhammad-dibirov-300x300.jpg",
        21204 to "mustapha-gharbi-300x300.jpg"
    )

    private data class ReciterSlugRule(
        val file: String,
        val match: (String) -> Boolean
    )

    private val strictRules: List<ReciterSlugRule> = listOf(
        ReciterSlugRule("mishary-rashid-alafasy-300x300.jpg") {
            it.contains("alafasy") || it.contains("alafasi") || it.contains("afasy") ||
                (it.contains("mishary") && it.contains("rashid"))
        },
        ReciterSlugRule("abdur-rahman-as-sudais-300x300.jpg") {
            it.contains("sudais") || it.contains("sudaes")
        },
        ReciterSlugRule("saad-al-ghamdi-300x300.jpg") {
            it.contains("saad") && (it.contains("ghamdi") || it.contains("ghamidi"))
        },
        ReciterSlugRule("maher-al-mueaqly-300x300.jpg") {
            it.contains("muaiqly") || it.contains("mueaqly") || it.contains("muaqly") || it.contains("meaqli")
        },
        ReciterSlugRule("saud-al-shuraim-300x300.jpg") {
            it.contains("shuraim") || it.contains("shuraym")
        },
        ReciterSlugRule("abu-bakr-al-shatri-300x300.jpg") {
            it.contains("shatri")
        },
        ReciterSlugRule("mahmoud-khalil-al-husary-300x300.jpg") {
            it.contains("husary") || it.contains("hussary") || it.contains("hosary")
        },
        ReciterSlugRule("muhammad-siddiq-al-minshawi-300x300.jpg") {
            it.contains("minshawi") || it.contains("menshawi")
        },
        ReciterSlugRule("abdul-basit-abd-us-samad-300x300.jpg") {
            it.contains("abdulbasit") || it.contains("abdul basit") || it.contains("abdelbasset") ||
                (it.contains("abdulsamad") && it.contains("basit"))
        },
        ReciterSlugRule("hani-ar-rifai-300x300.jpg") {
            it.contains("rifai") && it.contains("hani")
        },
        ReciterSlugRule("yasser-al-dossari-300x300.jpg") {
            (it.contains("yasser") || it.contains("yaser")) &&
                (it.contains("dosari") || it.contains("dossari") || it.contains("dossary"))
        },
        ReciterSlugRule("ibrahim-al-dossari-300x300.jpg") {
            it.contains("ibrahim") &&
                (it.contains("dosari") || it.contains("dossari") || it.contains("dossary"))
        },
        ReciterSlugRule("nasser-al-qatami-300x300.jpg") {
            it.contains("qatami") || it.contains("alqatami")
        },
        ReciterSlugRule("ahmed-al-ajmi-300x300.jpg") {
            it.contains("ajmi") || it.contains("ajmy") || it.contains("ajamy")
        },
        ReciterSlugRule("fares-abbad-300x300.jpg") {
            it.contains("fares") && it.contains("abbad")
        },
        ReciterSlugRule("abdullah-ali-jabir-300x300.jpg") {
            it.contains("ali") && (it.contains("jaber") || it.contains("jabir"))
        },
        ReciterSlugRule("muhammad-jibreel-300x300.jpg") {
            (it.contains("muhammad") || it.contains("mohammed") || it.contains("mohamed")) &&
                (it.contains("jibril") || it.contains("jibreel") || it.contains("jebril"))
        },
        ReciterSlugRule("abdullah-al-matrood-300x300.jpg") {
            it.contains("matrood") || it.contains("matroud") || it.contains("mattrod")
        },
        ReciterSlugRule("abdullah-awad-al-juhani-300x300.jpg") {
            it.contains("juhany") || it.contains("johany") || it.contains("juhani")
        },
        ReciterSlugRule("bandar-balila-300x300.jpg") {
            it.contains("baleela") || it.contains("balila") || it.contains("balilah")
        },
        ReciterSlugRule("salah-bukhatir-300x300.jpg") {
            it.contains("bukhatir")
        },
        ReciterSlugRule("muhammad-al-luhaidan-300x300.jpg") {
            it.contains("luhaidan") || it.contains("luhaydan")
        },
        ReciterSlugRule("idriss-abkar-300x300.jpg") {
            it.contains("abkar") || it.contains("abkr")
        },
        ReciterSlugRule("hazza-al-balushi-300x300.jpg") {
            it.contains("balushi") && it.contains("hazza")
        },
        ReciterSlugRule("khalid-al-jalil-300x300.jpg") {
            (it.contains("khalid") || it.contains("khaled")) &&
                (it.contains("jalil") || it.contains("jaleel") || it.contains("jileel"))
        },
        ReciterSlugRule("khaled-al-qahtani-300x300.jpg") {
            (it.contains("khalid") || it.contains("khaled")) && it.contains("qahtani")
        },
        ReciterSlugRule("islam-sobhi-300x300.jpg") {
            it.contains("islam") && it.contains("sobhi")
        },
        ReciterSlugRule("mansour-al-salimi-300x300.jpg") {
            (it.contains("salimi") || it.contains("salemi")) && it.contains("mansour")
        },
        ReciterSlugRule("wadee-hammadi-al-yamani-300x300.jpg") {
            it.contains("yamani") && (it.contains("wadi") || it.contains("wadih") || it.contains("wadee"))
        },
        ReciterSlugRule("abdullah-basfar-300x300.jpg") {
            it.contains("basfar") || it.contains("basfer")
        },
        ReciterSlugRule("abdullah-khayat-300x300.jpg") {
            it.contains("khayyat") || it.contains("khayat")
        },
        ReciterSlugRule("ali-abdur-rahman-al-huthaify-300x300.jpg") {
            it.contains("ali") && (it.contains("hudhaifi") || it.contains("hudaifi") || it.contains("huthaify") || it.contains("huthaifi"))
        },
        ReciterSlugRule("mohamed-tablawi-300x300.jpg") {
            it.contains("tablawi") || it.contains("tablawy") || it.contains("tablaway")
        },
        ReciterSlugRule("muhammad-ayyub-300x300.jpg") {
            (it.contains("muhammad") || it.contains("mohammed") || it.contains("mohamed")) &&
                (it.contains("ayyub") || it.contains("ayoub"))
        },
        ReciterSlugRule("khalifa-al-tunaiji-300x300.jpg") {
            it.contains("tunaiji") || it.contains("taneiji")
        },
        ReciterSlugRule("muhammad-anwar-shahat-300x300.jpg") {
            it.contains("shahat") && it.contains("anwar")
        },
        ReciterSlugRule("mahmoud-ali-al-banna-300x300.jpg") {
            it.contains("mahmoud") && it.contains("banna")
        },
        ReciterSlugRule("salah-al-budair-300x300.jpg") {
            it.contains("budair")
        },
        ReciterSlugRule("ibrahim-al-akhdar-300x300.jpg") {
            (it.contains("akhdar") || it.contains("akdar")) && it.contains("ibrahim")
        },
        ReciterSlugRule("ibrahim-al-jibreen-300x300.jpg") {
            it.contains("ibrahim") && (it.contains("jibrin") || it.contains("jibreen") || it.contains("jebreen"))
        },
        ReciterSlugRule("mustafa-ismail-300x300.jpg") {
            it.contains("mustafa") && it.contains("ismail")
        },
        ReciterSlugRule("raad-mohammad-al-kurdi-300x300.jpg") {
            it.contains("kurdi") && (it.contains("raad") || it.contains("ra'ad"))
        },
        ReciterSlugRule("noreen-muhammad-siddique-al-duri-via-abu-amr-300x300.jpg") {
            (it.contains("noreen") || it.contains("nourin")) && it.contains("siddiq")
        },
        ReciterSlugRule("shaban-abdul-aziz-sayyad-300x300.jpg") {
            it.contains("shaban") && (it.contains("sayyad") || it.contains("sayiaad"))
        },
        ReciterSlugRule("abdu-rasheed-as-sufi-300x300.jpg") {
            (it.contains("rashid") || it.contains("rasheed")) && (it.contains("sufi") || it.contains("soufi"))
        },
        ReciterSlugRule("abdul-muhsin-al-qasim-300x300.jpg") {
            (it.contains("muhsin") || it.contains("mohsen")) && it.contains("qasim")
        },
        ReciterSlugRule("tawfeeq-as-sayegh-300x300.jpg") {
            (it.contains("tawfeeq") || it.contains("tawfiq")) && it.contains("sayegh")
        },
        ReciterSlugRule("abdallah-kamel-300x300.jpg") {
            (it.contains("abdallah") || it.contains("abdullah")) && it.contains("kamel")
        },
        ReciterSlugRule("omar-al-kazabri-300x300.jpg") {
            it.contains("qazabri") || it.contains("kazabri")
        },
        ReciterSlugRule("adil-kalbani-300x300.jpg") {
            it.contains("kalbani") || it.contains("khalbany")
        },
        ReciterSlugRule("ahmad-naina-300x300.jpg") {
            it.contains("naina") || it.contains("nauina")
        },
        ReciterSlugRule("maher-shakhashiro-300x300.jpg") {
            it.contains("shakhashiro") || it.contains("shakhashero")
        },
        ReciterSlugRule("laayoun-el-kouchi-300x300.jpg") {
            it.contains("koshi") || it.contains("kouchi")
        }
    )

    fun resolvePhotoUrl(reciter: Reciter): String {
        verifiedById[reciter.id]?.let { filename ->
            return "$BASE$filename"
        }
        val lower = reciter.name.lowercase(Locale.US)
        for (rule in strictRules) {
            if (rule.match(lower)) {
                return "$BASE${rule.file}"
            }
        }
        val slug = lower
            .replace("sheikh", "")
            .replace("shaik", "")
            .replace("qari", "")
            .replace("'", "")
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
        return "${BASE}${slug}-300x300.jpg"
    }

    fun initials(name: String): String {
        val cleaned = name
            .replace("Al-", "", ignoreCase = true)
            .replace("As-", "", ignoreCase = true)
            .replace("Ar-", "", ignoreCase = true)
            .replace("El-", "", ignoreCase = true)
            .trim()
        val parts = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> "QR"
        }
    }
}
