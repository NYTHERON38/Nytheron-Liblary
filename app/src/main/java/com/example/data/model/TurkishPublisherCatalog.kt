package com.example.data.model

import java.util.Locale

enum class TurkishPublisher(
    val id: String,
    val displayName: String,
    val shortName: String,
    val taglineTr: String,
    val googlePublisherQueries: List<String>,
    val openLibraryQuery: String,
    val appleSearchTerm: String,
    val matchAliases: List<String>,
) {
    IS_BANKASI(
        id = "is_bankasi",
        displayName = "Türkiye İş Bankası Kültür Yayınları",
        shortName = "İş Bankası",
        taglineTr = "Modern Klasikler, Hasan Âli Yücel ve Türk Edebiyatı",
        googlePublisherQueries = listOf(
            "inpublisher:\"Türkiye İş Bankası Kültür Yayınları\"",
            "inpublisher:\"İş Bankası Kültür Yayınları\"",
            "inpublisher:\"Is Bankasi Kultur Yayinlari\"",
            "inpublisher:\"Türkiye İş Bankası\"",
        ),
        openLibraryQuery = "publisher:\"Türkiye İş Bankası Kültür Yayınları\" OR publisher:\"İş Bankası Kültür Yayınları\" OR publisher:\"Türkiye İş Bankası\"",
        appleSearchTerm = "Türkiye İş Bankası Kültür Yayınları",
        matchAliases = listOf(
            "türkiye iş bankası",
            "turkiye is bankasi",
            "iş bankası kültür",
            "is bankasi kultur",
            "iş bankası",
            "is bankasi",
        ),
    ),
    PEGASUS(
        id = "pegasus",
        displayName = "Pegasus Yayınları",
        shortName = "Pegasus",
        taglineTr = "Fantastik, Bilim Kurgu, Çok Satanlar ve Gerilim",
        googlePublisherQueries = listOf(
            "inpublisher:\"Pegasus Yayınları\"",
            "inpublisher:\"Pegasus Yayinlari\"",
            "inpublisher:\"Pegasus\"",
        ),
        openLibraryQuery = "publisher:\"Pegasus Yayınları\" OR publisher:\"Pegasus Yayinlari\" OR publisher:\"Pegasus\"",
        appleSearchTerm = "Pegasus Yayınları",
        matchAliases = listOf(
            "pegasus yayınları",
            "pegasus yayinlari",
            "pegasus yayınevi",
            "pegasus yayinevi",
            "pegasus",
        ),
    ),
    EPSILON(
        id = "epsilon",
        displayName = "Epsilon Yayınevi",
        shortName = "Epsilon",
        taglineTr = "Fantastik Seriler, Gençlik, Roman ve Modern Klasikler",
        googlePublisherQueries = listOf(
            "inpublisher:\"Epsilon Yayınevi\"",
            "inpublisher:\"Epsilon Yayinevi\"",
            "inpublisher:\"Epsilon Yayınları\"",
            "inpublisher:\"Epsilon\"",
        ),
        openLibraryQuery = "publisher:\"Epsilon Yayınevi\" OR publisher:\"Epsilon Yayinevi\" OR publisher:\"Epsilon Yayınları\" OR publisher:\"Epsilon\"",
        appleSearchTerm = "Epsilon Yayınevi",
        matchAliases = listOf(
            "epsilon yayınevi",
            "epsilon yayinevi",
            "epsilon yayınları",
            "epsilon yayinlari",
            "epsilon",
        ),
    ),
    EPHESUS(
        id = "ephesus",
        displayName = "Ephesus Yayınları",
        shortName = "Ephesus",
        taglineTr = "Popüler Türk Gençlik, Romantik ve Kurgu Serileri",
        googlePublisherQueries = listOf(
            "inpublisher:\"Ephesus Yayınları\"",
            "inpublisher:\"Ephesus Yayinlari\"",
            "inpublisher:\"Ephesus Yayınevi\"",
            "inpublisher:\"Ephesus\"",
        ),
        openLibraryQuery = "publisher:\"Ephesus Yayınları\" OR publisher:\"Ephesus Yayinlari\" OR publisher:\"Ephesus Yayınevi\" OR publisher:\"Ephesus\"",
        appleSearchTerm = "Ephesus Yayınları",
        matchAliases = listOf(
            "ephesus yayınları",
            "ephesus yayinlari",
            "ephesus yayınevi",
            "ephesus yayinevi",
            "ephesus",
        ),
    );

    fun matchesPublisherName(rawPublisher: String?): Boolean {
        if (rawPublisher.isNullOrBlank()) return false
        val normalized = normalizeTr(rawPublisher)
        return matchAliases.any { normalized.contains(normalizeTr(it)) }
    }

    companion object {
        private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

        fun fromId(id: String?): TurkishPublisher? =
            entries.firstOrNull { it.id == id }

        /**
         * Detects when a user types a publisher name directly in the main Explore search bar
         * (e.g., "epsilon yayınevi", "pegasus", "türkiye iş bankası", "pegasus fantastik").
         * Returns the matched publisher and any remaining sub-query text.
         */
        fun detectFromQuery(rawQuery: String): Pair<TurkishPublisher, String>? {
            val cleaned = rawQuery.trim()
            if (cleaned.length < 4) return null
            val folded = normalizeTr(cleaned)
            for (publisher in entries) {
                for (alias in publisher.matchAliases) {
                    val foldedAlias = normalizeTr(alias)
                    if (folded == foldedAlias) {
                        return publisher to ""
                    }
                    if (folded.startsWith("$foldedAlias ") || folded.endsWith(" $foldedAlias")) {
                        val remainder = folded
                            .replace(foldedAlias, "")
                            .replace("kitaplari", "")
                            .replace("kitap", "")
                            .replace("yayinlari", "")
                            .replace("yayinevi", "")
                            .trim()
                        return publisher to remainder
                    }
                }
            }
            return null
        }

        internal fun normalizeTr(input: String): String = input
            .lowercase(TR_LOCALE)
            .replace('ı', 'i')
            .replace('İ', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace('â', 'a')
            .replace('î', 'i')
            .replace('û', 'u')
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}

private data class SeedPublisherBook(
    val title: String,
    val author: String,
    val year: Int? = null,
    val pages: Int? = null,
    val subjects: List<String> = emptyList(),
)

/**
 * Curated verified flagship catalog for Türkiye İş Bankası Kültür Yayınları, Pegasus Yayınları,
 * and Epsilon Yayınevi. Used as an instant Page 1 foundation and instant local search index
 * alongside live multi-page Google Books (`inpublisher:`), Open Library (`publisher:`),
 * and Apple Books TR fetching for full publisher coverage.
 */
object TurkishPublisherCatalog {

    private fun buildCatalogBooks(
        publisher: TurkishPublisher,
        seeds: List<SeedPublisherBook>,
    ): List<CatalogBook> = seeds.mapIndexed { idx, seed ->
        val slug = TurkishPublisher.normalizeTr("${seed.title}_${seed.author}")
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
        val id = sanitizeBookId("pub_${publisher.id}_${idx}_${slug}")
        CatalogBook(
            bookId = id,
            workKey = "publisher:${publisher.id}:$slug",
            title = seed.title,
            author = seed.author,
            publishYear = seed.year,
            pageCount = seed.pages,
            subjects = seed.subjects,
            publisher = publisher.displayName,
            sourceLabel = publisher.shortName,
        )
    }

    private val isBankasiBooks: List<CatalogBook> by lazy {
        buildCatalogBooks(
            TurkishPublisher.IS_BANKASI,
            listOf(
                // Modern Klasikler & Stefan Zweig
                SeedPublisherBook("Satranç", "Stefan Zweig", 2012, 83, listOf("Modern Klasikler", "Psikolojik")),
                SeedPublisherBook("Bilinmeyen Bir Kadının Mektubu", "Stefan Zweig", 2012, 68, listOf("Modern Klasikler")),
                SeedPublisherBook("Olağanüstü Bir Gece", "Stefan Zweig", 2015, 76, listOf("Modern Klasikler")),
                SeedPublisherBook("Korku", "Stefan Zweig", 2015, 72, listOf("Modern Klasikler")),
                SeedPublisherBook("Amok Koşucusu", "Stefan Zweig", 2016, 70, listOf("Modern Klasikler")),
                SeedPublisherBook("Bir Kadının Yaşamından Yirmi Dört Saat", "Stefan Zweig", 2016, 92, listOf("Modern Klasikler")),
                SeedPublisherBook("Bir Çöküşün Öyküsü", "Stefan Zweig", 2017, 64, listOf("Modern Klasikler")),
                SeedPublisherBook("Yakıcı Sır", "Stefan Zweig", 2017, 88, listOf("Modern Klasikler")),
                SeedPublisherBook("Sabırsız Yürek", "Stefan Zweig", 2018, 412, listOf("Modern Klasikler")),
                SeedPublisherBook("İnsanlığın Yıldızının Parladığı Anlar", "Stefan Zweig", 2018, 288, listOf("Tarih", "Modern Klasikler")),
                SeedPublisherBook("Dünün Dünyası", "Stefan Zweig", 2019, 448, listOf("Anı", "Modern Klasikler")),
                SeedPublisherBook("Mecburiyet", "Stefan Zweig", 2018, 56, listOf("Modern Klasikler")),
                SeedPublisherBook("Clarissa", "Stefan Zweig", 2019, 196, listOf("Modern Klasikler")),
                // Rus Klasikleri — Hasan Âli Yücel Klasikleri
                SeedPublisherBook("Suç ve Ceza", "Fyodor Mihayloviç Dostoyevski", 2006, 687, listOf("Hasan Âli Yücel Klasikleri", "Roman")),
                SeedPublisherBook("Karamazov Kardeşler", "Fyodor Mihayloviç Dostoyevski", 2007, 1020, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Yeraltından Notlar", "Fyodor Mihayloviç Dostoyevski", 2008, 148, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Budala", "Fyodor Mihayloviç Dostoyevski", 2009, 760, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Kumarbaz", "Fyodor Mihayloviç Dostoyevski", 2010, 192, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Beyaz Geceler", "Fyodor Mihayloviç Dostoyevski", 2011, 104, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("İnsancıklar", "Fyodor Mihayloviç Dostoyevski", 2012, 168, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Ecinniler", "Fyodor Mihayloviç Dostoyevski", 2013, 812, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Ölüler Evinden Anılar", "Fyodor Mihayloviç Dostoyevski", 2014, 384, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Savaş ve Barış", "Lev Nikolayeviç Tolstoy", 2010, 1480, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Anna Karenina", "Lev Nikolayeviç Tolstoy", 2011, 1062, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("İnsan Ne İle Yaşar?", "Lev Nikolayeviç Tolstoy", 2012, 112, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("İvan İlyiç'in Ölümü", "Lev Nikolayeviç Tolstoy", 2013, 96, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Diriliş", "Lev Nikolayeviç Tolstoy", 2014, 592, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Kreutzer Sonat", "Lev Nikolayeviç Tolstoy", 2015, 136, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Hacı Murat", "Lev Nikolayeviç Tolstoy", 2016, 176, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Palto", "Nikolay Vasilyeviç Gogol", 2012, 80, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Ölü Canlar", "Nikolay Vasilyeviç Gogol", 2014, 480, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Bir Delinin Hatıra Defteri", "Nikolay Vasilyeviç Gogol", 2015, 96, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Altıncı Koğuş", "Anton Pavloviç Çehov", 2017, 72, listOf("Modern Klasikler")),
                SeedPublisherBook("Vişne Bahçesi", "Anton Pavloviç Çehov", 2014, 88, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Babalar ve Oğullar", "İvan Sergeyeviç Turgenyev", 2011, 272, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Ana", "Maksim Gorki", 2013, 416, listOf("Hasan Âli Yücel Klasikleri")),
                // Batı ve Modern Klasikler
                SeedPublisherBook("Sefiller", "Victor Hugo", 2015, 1724, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Bir İdam Mahkûmunun Son Günü", "Victor Hugo", 2012, 136, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Notre Dame'ın Kamburu", "Victor Hugo", 2014, 624, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Dönüşüm", "Franz Kafka", 2013, 74, listOf("Modern Klasikler")),
                SeedPublisherBook("Dava", "Franz Kafka", 2016, 240, listOf("Modern Klasikler")),
                SeedPublisherBook("Şato", "Franz Kafka", 2017, 368, listOf("Modern Klasikler")),
                SeedPublisherBook("Babaya Mektup", "Franz Kafka", 2018, 84, listOf("Modern Klasikler")),
                SeedPublisherBook("Martin Eden", "Jack London", 2014, 520, listOf("Modern Klasikler")),
                SeedPublisherBook("Beyaz Diş", "Jack London", 2012, 260, listOf("Modern Klasikler")),
                SeedPublisherBook("Vahşetin Çağrısı", "Jack London", 2013, 128, listOf("Modern Klasikler")),
                SeedPublisherBook("Demir Ökçe", "Jack London", 2016, 336, listOf("Modern Klasikler")),
                SeedPublisherBook("Kızıl Veba", "Jack London", 2018, 88, listOf("Modern Klasikler")),
                SeedPublisherBook("Sineklerin Tanrısı", "William Golding", 2006, 262, listOf("Modern Klasikler")),
                SeedPublisherBook("Otomatik Portakal", "Anthony Burgess", 2009, 171, listOf("Modern Klasikler")),
                SeedPublisherBook("Gurur ve Önyargı", "Jane Austen", 2006, 424, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Emma", "Jane Austen", 2014, 528, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Uğultulu Tepeler", "Emily Brontë", 2010, 412, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Jane Eyre", "Charlotte Brontë", 2012, 608, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Muhteşem Gatsby", "F. Scott Fitzgerald", 2016, 176, listOf("Modern Klasikler")),
                SeedPublisherBook("Genç Werther'in Acıları", "Johann Wolfgang von Goethe", 2012, 160, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Faust", "Johann Wolfgang von Goethe", 2013, 560, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Monte Kristo Kontu", "Alexandre Dumas", 2017, 1528, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Üç Silahşor", "Alexandre Dumas", 2016, 768, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("İki Şehrin Hikâyesi", "Charles Dickens", 2012, 464, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Büyük Umutlar", "Charles Dickens", 2014, 624, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Oliver Twist", "Charles Dickens", 2015, 528, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Goriot Baba", "Honoré de Balzac", 2010, 320, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Vadideki Zambak", "Honoré de Balzac", 2012, 352, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Madame Bovary", "Gustave Flaubert", 2011, 392, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Kırmızı ve Siyah", "Stendhal", 2013, 616, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Dorian Gray'in Portresi", "Oscar Wilde", 2014, 272, listOf("Modern Klasikler")),
                SeedPublisherBook("Frankenstein", "Mary Shelley", 2015, 256, listOf("Modern Klasikler")),
                SeedPublisherBook("Dr. Jekyll ile Bay Hyde", "Robert Louis Stevenson", 2015, 96, listOf("Modern Klasikler")),
                SeedPublisherBook("Zaman Makinesi", "H. G. Wells", 2017, 128, listOf("Modern Klasikler", "Bilim Kurgu")),
                SeedPublisherBook("Görünmez Adam", "H. G. Wells", 2018, 200, listOf("Modern Klasikler", "Bilim Kurgu")),
                SeedPublisherBook("Denizler Altında Yirmi Bin Fersah", "Jules Verne", 2014, 496, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Seksen Günde Devriâlem", "Jules Verne", 2015, 264, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Dünyanın Merkezine Yolculuk", "Jules Verne", 2016, 288, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Don Kişot", "Miguel de Cervantes", 2013, 980, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("İlyada", "Homeros", 2014, 640, listOf("Hasan Âli Yücel Klasikleri")),
                SeedPublisherBook("Odysseia", "Homeros", 2014, 480, listOf("Hasan Âli Yücel Klasikleri")),
                // Felsefe & Düşünce Klasikleri
                SeedPublisherBook("Devlet", "Platon", 2006, 368, listOf("Hasan Âli Yücel Klasikleri", "Felsefe")),
                SeedPublisherBook("Sokrates'in Savunması", "Platon", 2007, 64, listOf("Hasan Âli Yücel Klasikleri", "Felsefe")),
                SeedPublisherBook("Kendime Düşünceler", "Marcus Aurelius", 2018, 192, listOf("Hasan Âli Yücel Klasikleri", "Felsefe")),
                SeedPublisherBook("Savaş Sanatı", "Sun Tzu", 2014, 88, listOf("Hasan Âli Yücel Klasikleri", "Tarih")),
                SeedPublisherBook("Prens", "Niccolò Machiavelli", 2008, 144, listOf("Hasan Âli Yücel Klasikleri", "Felsefe")),
                SeedPublisherBook("Böyle Buyurdu Zerdüşt", "Friedrich Nietzsche", 2011, 360, listOf("Hasan Âli Yücel Klasikleri", "Felsefe")),
                // Türk Edebiyatı Klasikleri
                SeedPublisherBook("Semaver", "Sait Faik Abasıyanık", 2012, 128, listOf("Türk Edebiyatı")),
                SeedPublisherBook("Lüzumsuz Adam", "Sait Faik Abasıyanık", 2012, 112, listOf("Türk Edebiyatı")),
                SeedPublisherBook("Son Kuşlar", "Sait Faik Abasıyanık", 2013, 136, listOf("Türk Edebiyatı")),
                SeedPublisherBook("Alemdağ'da Var Bir Yılan", "Sait Faik Abasıyanık", 2013, 120, listOf("Türk Edebiyatı")),
                SeedPublisherBook("Aşk-ı Memnu", "Halit Ziya Uşaklıgil", 2018, 496, listOf("Türk Edebiyatı Klasikleri")),
                SeedPublisherBook("Mai ve Siyah", "Halit Ziya Uşaklıgil", 2018, 336, listOf("Türk Edebiyatı Klasikleri")),
                SeedPublisherBook("Araba Sevdası", "Recaizade Mahmut Ekrem", 2019, 256, listOf("Türk Edebiyatı Klasikleri")),
                SeedPublisherBook("Kaşağı", "Ömer Seyfettin", 2018, 112, listOf("Türk Edebiyatı Klasikleri")),
            ),
        )
    }

    private val pegasusBooks: List<CatalogBook> by lazy {
        buildCatalogBooks(
            TurkishPublisher.PEGASUS,
            listOf(
                // Açlık Oyunları Serisi
                SeedPublisherBook("Açlık Oyunları", "Suzanne Collins", 2009, 384, listOf("Distopya", "Fantastik")),
                SeedPublisherBook("Ateşi Yakalamak", "Suzanne Collins", 2010, 408, listOf("Distopya", "Fantastik")),
                SeedPublisherBook("Alaycı Kuş", "Suzanne Collins", 2011, 416, listOf("Distopya", "Fantastik")),
                SeedPublisherBook("Kuşların ve Yılanların Şarkısı", "Suzanne Collins", 2020, 560, listOf("Distopya", "Fantastik")),
                // Kişisel Gelişim
                SeedPublisherBook("Atomik Alışkanlıklar", "James Clear", 2020, 352, listOf("Kişisel Gelişim", "Psikoloji")),
                // Labirent Serisi
                SeedPublisherBook("Labirent: Ölümcül Kaçış", "James Dashner", 2013, 408, listOf("Distopya", "Bilim Kurgu")),
                SeedPublisherBook("Labirent: Alev Deneyleri", "James Dashner", 2014, 416, listOf("Distopya", "Bilim Kurgu")),
                SeedPublisherBook("Labirent: Son İsyan", "James Dashner", 2014, 368, listOf("Distopya", "Bilim Kurgu")),
                SeedPublisherBook("Labirent: Ölüm Emri", "James Dashner", 2015, 384, listOf("Distopya", "Bilim Kurgu")),
                // Rebecca Yarros — Empyrean Serisi
                SeedPublisherBook("Dördüncü Kanat", "Rebecca Yarros", 2023, 544, listOf("Fantastik", "Romantizm")),
                SeedPublisherBook("Demir Alev", "Rebecca Yarros", 2024, 688, listOf("Fantastik", "Romantizm")),
                // Sarah J. Maas — Cam Şato & ACOTAR & Hilal Şehir
                SeedPublisherBook("Cam Şato", "Sarah J. Maas", 2015, 448, listOf("Fantastik")),
                SeedPublisherBook("Karanlık Taç", "Sarah J. Maas", 2016, 464, listOf("Fantastik")),
                SeedPublisherBook("Ateşin Varisi", "Sarah J. Maas", 2017, 624, listOf("Fantastik")),
                SeedPublisherBook("Gölgeler Kraliçesi", "Sarah J. Maas", 2018, 704, listOf("Fantastik")),
                SeedPublisherBook("Fırtınalar İmparatorluğu", "Sarah J. Maas", 2019, 752, listOf("Fantastik")),
                SeedPublisherBook("Dikenler ve Güller Sarayı", "Sarah J. Maas", 2016, 464, listOf("Fantastik", "Romantizm")),
                SeedPublisherBook("Sis ve Öfke Sarayı", "Sarah J. Maas", 2017, 672, listOf("Fantastik", "Romantizm")),
                SeedPublisherBook("Kanatlar ve Küller Sarayı", "Sarah J. Maas", 2018, 752, listOf("Fantastik", "Romantizm")),
                SeedPublisherBook("Hilal Şehir: Toprak ve Kan Evi", "Sarah J. Maas", 2021, 832, listOf("Fantastik")),
                // Pierce Brown — Kızıl Yükseliş Serisi
                SeedPublisherBook("Kızıl Yükseliş", "Pierce Brown", 2015, 448, listOf("Bilim Kurgu", "Distopya")),
                SeedPublisherBook("Altın Oğul", "Pierce Brown", 2016, 512, listOf("Bilim Kurgu", "Distopya")),
                SeedPublisherBook("Sabah Yıldızı", "Pierce Brown", 2017, 576, listOf("Bilim Kurgu", "Distopya")),
                SeedPublisherBook("Demir Altın", "Pierce Brown", 2019, 640, listOf("Bilim Kurgu")),
                SeedPublisherBook("Karanlık Çağ", "Pierce Brown", 2021, 832, listOf("Bilim Kurgu")),
                // Leigh Bardugo — Grishaverse
                SeedPublisherBook("Gölge ve Kemik", "Leigh Bardugo", 2014, 384, listOf("Fantastik")),
                SeedPublisherBook("Kuşatma ve Fırtına", "Leigh Bardugo", 2015, 448, listOf("Fantastik")),
                SeedPublisherBook("Çöküş ve Yükseliş", "Leigh Bardugo", 2016, 432, listOf("Fantastik")),
                SeedPublisherBook("Kargalar Meclisi", "Leigh Bardugo", 2017, 512, listOf("Fantastik")),
                SeedPublisherBook("Sahtekarlar Krallığı", "Leigh Bardugo", 2018, 576, listOf("Fantastik")),
                // John Green
                SeedPublisherBook("Aynı Yıldızın Altında", "John Green", 2013, 320, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Kağıttan Kentler", "John Green", 2014, 368, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Alaska'nın Peşinde", "John Green", 2015, 288, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Kaplumbağalar Hep Aşağıya Doğru", "John Green", 2018, 304, listOf("Gençlik", "Roman")),
                // Jojo Moyes
                SeedPublisherBook("Senden Önce Ben", "Jojo Moyes", 2013, 480, listOf("Roman", "Romantizm")),
                SeedPublisherBook("Senden Sonra Ben", "Jojo Moyes", 2016, 432, listOf("Roman", "Romantizm")),
                SeedPublisherBook("Sensiz Ben", "Jojo Moyes", 2018, 448, listOf("Roman", "Romantizm")),
                // Kristin Hannah
                SeedPublisherBook("Bülbül", "Kristin Hannah", 2016, 544, listOf("Tarihi Roman")),
                SeedPublisherBook("Büyük Yalnızlık", "Kristin Hannah", 2019, 528, listOf("Roman")),
                SeedPublisherBook("Dört Rüzgar", "Kristin Hannah", 2022, 544, listOf("Tarihi Roman")),
                SeedPublisherBook("Ateşböceği Yolu", "Kristin Hannah", 2014, 512, listOf("Roman")),
                SeedPublisherBook("Kış Bahçesi", "Kristin Hannah", 2012, 464, listOf("Roman")),
                // Colleen Hoover
                SeedPublisherBook("Bizimle Başladı Bizimle Bitti", "Colleen Hoover", 2018, 384, listOf("Roman", "Romantizm")),
                SeedPublisherBook("Çirkin Aşk", "Colleen Hoover", 2016, 352, listOf("Roman", "Romantizm")),
                SeedPublisherBook("Verity", "Colleen Hoover", 2022, 336, listOf("Gerilim", "Roman")),
                SeedPublisherBook("9 Kasım", "Colleen Hoover", 2017, 320, listOf("Roman", "Romantizm")),
                // Tess Gerritsen — Rizzoli & Isles Polisiye
                SeedPublisherBook("Cerrah", "Tess Gerritsen", 2010, 352, listOf("Polisiye", "Gerilim")),
                SeedPublisherBook("Çırak", "Tess Gerritsen", 2010, 368, listOf("Polisiye", "Gerilim")),
                SeedPublisherBook("Günahkâr", "Tess Gerritsen", 2011, 384, listOf("Polisiye", "Gerilim")),
                SeedPublisherBook("İkiz Bedenler", "Tess Gerritsen", 2012, 368, listOf("Polisiye", "Gerilim")),
                SeedPublisherBook("Siliniş", "Tess Gerritsen", 2012, 384, listOf("Polisiye", "Gerilim")),
                SeedPublisherBook("Mefisto Kulübü", "Tess Gerritsen", 2013, 400, listOf("Polisiye", "Gerilim")),
                SeedPublisherBook("Ruh Koleksiyoncusu", "Tess Gerritsen", 2014, 352, listOf("Polisiye", "Gerilim")),
                SeedPublisherBook("Sessiz Kız", "Tess Gerritsen", 2015, 368, listOf("Polisiye", "Gerilim")),
                // Wulf Dorn — Psikolojik Gerilim
                SeedPublisherBook("Psikiyatrist", "Wulf Dorn", 2011, 416, listOf("Psikolojik Gerilim", "Polisiye")),
                SeedPublisherBook("Şizofren", "Wulf Dorn", 2012, 432, listOf("Psikolojik Gerilim")),
                SeedPublisherBook("Oyunbaz", "Wulf Dorn", 2013, 448, listOf("Psikolojik Gerilim")),
                SeedPublisherBook("Fobi", "Wulf Dorn", 2014, 416, listOf("Psikolojik Gerilim")),
                SeedPublisherBook("Karanlıkta Fısıldayan", "Wulf Dorn", 2016, 400, listOf("Psikolojik Gerilim")),
                // Rupi Kaur & Gece Evi
                SeedPublisherBook("Süt ve Bal", "Rupi Kaur", 2018, 208, listOf("Şiir")),
                SeedPublisherBook("Güneş ve Onun Çiçekleri", "Rupi Kaur", 2019, 256, listOf("Şiir")),
                SeedPublisherBook("İşaret (Gece Evi 1)", "P. C. Cast, Kristin Cast", 2010, 352, listOf("Fantastik", "Gençlik")),
            ),
        )
    }

    private val epsilonBooks: List<CatalogBook> by lazy {
        buildCatalogBooks(
            TurkishPublisher.EPSILON,
            listOf(
                // George R. R. Martin — Buz ve Ateşin Şarkısı
                SeedPublisherBook("Taht Oyunları", "George R. R. Martin", 2011, 848, listOf("Fantastik", "Epik")),
                SeedPublisherBook("Kralların Çarpışması", "George R. R. Martin", 2012, 928, listOf("Fantastik", "Epik")),
                SeedPublisherBook("Kılıçların Fırtınası", "George R. R. Martin", 2013, 1120, listOf("Fantastik", "Epik")),
                SeedPublisherBook("Kargaların Ziyafeti", "George R. R. Martin", 2014, 864, listOf("Fantastik", "Epik")),
                SeedPublisherBook("Ejderhaların Dansı", "George R. R. Martin", 2015, 1152, listOf("Fantastik", "Epik")),
                SeedPublisherBook("Ateş ve Kan", "George R. R. Martin", 2019, 736, listOf("Fantastik", "Epik")),
                SeedPublisherBook("Yedi Krallık Şövalyesi", "George R. R. Martin", 2016, 368, listOf("Fantastik", "Epik")),
                // Harper Lee
                SeedPublisherBook("Bülbülü Öldürmek", "Harper Lee", 2014, 356, listOf("Klasik", "Roman")),
                SeedPublisherBook("Tespih Ağacının Gölgesinde", "Harper Lee", 2015, 296, listOf("Klasik", "Roman")),
                // Stephenie Meyer — Alacakaranlık Serisi
                SeedPublisherBook("Alacakaranlık", "Stephenie Meyer", 2008, 432, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Yeni Ay", "Stephenie Meyer", 2008, 480, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Tutulma", "Stephenie Meyer", 2009, 544, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Şafak Vakti", "Stephenie Meyer", 2009, 672, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Geceyarısı Güneşi", "Stephenie Meyer", 2020, 768, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Göçebe", "Stephenie Meyer", 2009, 624, listOf("Bilim Kurgu", "Roman")),
                // Büşra Yılmaz
                SeedPublisherBook("4N1K", "Büşra Yılmaz", 2015, 448, listOf("Gençlik", "Türk Edebiyatı")),
                SeedPublisherBook("4N1K 2: On İkiden Sonra", "Büşra Yılmaz", 2018, 496, listOf("Gençlik", "Türk Edebiyatı")),
                SeedPublisherBook("Ölüme Fısıldayan Adam", "Büşra Yılmaz", 2016, 480, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Kibrit Çöpü Mezarlığı", "Büşra Yılmaz", 2019, 464, listOf("Gençlik", "Roman")),
                // Büşra Küçük — Kötü Çocuk Serisi
                SeedPublisherBook("Kötü Çocuk", "Büşra Küçük", 2015, 448, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Kötü Çocuk 2", "Büşra Küçük", 2015, 464, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Kötü Çocuk 3", "Büşra Küçük", 2016, 480, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Kötü Çocuk 4", "Büşra Küçük", 2017, 464, listOf("Gençlik", "Roman")),
                // Zeynep Sey — Solucan Serisi
                SeedPublisherBook("Solucan 1: Umut", "Zeynep Sey", 2016, 432, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Solucan 2: Acı", "Zeynep Sey", 2016, 448, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Solucan 3: Veda", "Zeynep Sey", 2017, 464, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Solucan 4: İz", "Zeynep Sey", 2018, 480, listOf("Gençlik", "Roman")),
                // Koray Yersüren & Gençlik
                SeedPublisherBook("Gözlük", "Koray Yersüren", 2016, 368, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Gözlük 2", "Koray Yersüren", 2018, 384, listOf("Gençlik", "Roman")),
                // Nicholas Sparks
                SeedPublisherBook("Not Defteri", "Nicholas Sparks", 2013, 224, listOf("Roman", "Romantizm")),
                SeedPublisherBook("Sevgili John", "Nicholas Sparks", 2012, 336, listOf("Roman", "Romantizm")),
                SeedPublisherBook("Uzaktaki Anılar", "Nicholas Sparks", 2014, 240, listOf("Roman", "Romantizm")),
                // Valerio Massimo Manfredi — Büyük İskender Üçlemesi
                SeedPublisherBook("Büyük İskender 1: Rüyanın Oğlu", "Valerio Massimo Manfredi", 2012, 416, listOf("Tarihi Roman")),
                SeedPublisherBook("Büyük İskender 2: Amon'un Kumları", "Valerio Massimo Manfredi", 2012, 432, listOf("Tarihi Roman")),
                SeedPublisherBook("Büyük İskender 3: Dünyanın Sonu", "Valerio Massimo Manfredi", 2013, 448, listOf("Tarihi Roman")),
            ),
        )
    }

    private val ephesusBooks: List<CatalogBook> by lazy {
        buildCatalogBooks(
            TurkishPublisher.EPHESUS,
            listOf(
                // Emine Tavuz — Çürük Vişne Serisi
                SeedPublisherBook("Çürük Vişne 1", "Emine Tavuz", 2018, 496, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Çürük Vişne 2", "Emine Tavuz", 2019, 512, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Çürük Vişne 3", "Emine Tavuz", 2020, 528, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Kırık Papatya", "Emine Tavuz", 2021, 448, listOf("Gençlik", "Roman")),
                // Sümeyye Koç — Siyah Kuğu Serisi
                SeedPublisherBook("Siyah Kuğu 1", "Sümeyye Koç", 2017, 464, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Siyah Kuğu 2", "Sümeyye Koç", 2018, 480, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Siyah Kuğu 3", "Sümeyye Koç", 2019, 496, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Siyah Kuğu 4", "Sümeyye Koç", 2020, 512, listOf("Fantastik", "Gençlik")),
                // Dilara Keskin — Düşman Okullar Serisi
                SeedPublisherBook("Düşman Okullar 1", "Dilara Keskin", 2017, 432, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Düşman Okullar 2", "Dilara Keskin", 2018, 448, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Düşman Okullar 3", "Dilara Keskin", 2019, 464, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Düşman Okullar: Yapboz", "Dilara Keskin", 2020, 480, listOf("Gençlik", "Roman")),
                // Filiz Puluç — Veliaht Serisi
                SeedPublisherBook("Veliaht 1", "Filiz Puluç", 2018, 496, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Veliaht 2", "Filiz Puluç", 2019, 512, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Veliaht 3", "Filiz Puluç", 2020, 528, listOf("Gençlik", "Roman")),
                // Maral Atmaca — Yaralasar Serisi
                SeedPublisherBook("Yaralasar 1", "Maral Atmaca", 2021, 512, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Yaralasar 2", "Maral Atmaca", 2022, 528, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Yaralasar 3", "Maral Atmaca", 2023, 544, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Saka ve Sanrı", "Maral Atmaca", 2022, 480, listOf("Roman", "Gerilim")),
                // Loresima — Bülbül Kapanı Serisi
                SeedPublisherBook("Bülbül Kapanı 1", "Loresima", 2022, 512, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Bülbül Kapanı 2", "Loresima", 2023, 528, listOf("Gençlik", "Roman")),
                // N. G. Kabal
                SeedPublisherBook("Karanlık Lise 1", "N. G. Kabal", 2017, 448, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Karanlık Lise 2", "N. G. Kabal", 2018, 464, listOf("Fantastik", "Gençlik")),
                SeedPublisherBook("Piyon", "N. G. Kabal", 2019, 432, listOf("Roman", "Gerilim")),
                SeedPublisherBook("Vezir", "N. G. Kabal", 2020, 448, listOf("Roman", "Gerilim")),
                // Binnur Şafak Nigiz
                SeedPublisherBook("Kül 1", "Binnur Şafak Nigiz", 2019, 496, listOf("Roman", "Gençlik")),
                SeedPublisherBook("Kül 2", "Binnur Şafak Nigiz", 2020, 512, listOf("Roman", "Gençlik")),
                SeedPublisherBook("Yalancı 1", "Binnur Şafak Nigiz", 2021, 480, listOf("Roman", "Gençlik")),
                SeedPublisherBook("Yalancı 2", "Binnur Şafak Nigiz", 2022, 496, listOf("Roman", "Gençlik")),
                // Merve Akıncı
                SeedPublisherBook("Senli 1", "Merve Akıncı", 2018, 432, listOf("Gençlik", "Roman")),
                SeedPublisherBook("Senli 2", "Merve Akıncı", 2019, 448, listOf("Gençlik", "Roman")),
            ),
        )
    }

    fun curatedBooksFor(publisher: TurkishPublisher): List<CatalogBook> = when (publisher) {
        TurkishPublisher.IS_BANKASI -> isBankasiBooks
        TurkishPublisher.PEGASUS -> pegasusBooks
        TurkishPublisher.EPSILON -> epsilonBooks
        TurkishPublisher.EPHESUS -> ephesusBooks
    }

    fun allCuratedBooks(): List<CatalogBook> = isBankasiBooks + pegasusBooks + epsilonBooks + ephesusBooks

    fun searchCurated(
        query: String,
        publisher: TurkishPublisher? = null,
    ): List<CatalogBook> {
        val pool = if (publisher != null) curatedBooksFor(publisher) else allCuratedBooks()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return pool
        val tokens = TurkishPublisher.normalizeTr(trimmed).split(" ").filter { it.length >= 2 }
        if (tokens.isEmpty()) return pool
        return pool.filter { book ->
            val haystack = TurkishPublisher.normalizeTr(
                "${book.title} ${book.author} ${book.publisher.orEmpty()} ${book.subjects.joinToString(" ")}"
            )
            tokens.all { token -> haystack.contains(token) }
        }
    }
}
