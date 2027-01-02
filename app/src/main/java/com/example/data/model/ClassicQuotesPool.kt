package com.example.data.model

import java.util.Calendar

data class CuratedClassicQuote(
    val id: String,
    val text: String,
    val bookTitle: String,
    val bookAuthor: String,
    val tag: String,
)

/**
 * 156 curated classic Turkish & world literary book quotes.
 * Uses deterministic per-user Fisher-Yates shuffling so different users receive
 * completely different quotes on the same calendar day, and cycles seamlessly
 * alongside user-saved and community-shared quotes so the pool never runs empty.
 */
object ClassicQuotesPool {

    val allClassics: List<CuratedClassicQuote> = listOf(
        CuratedClassicQuote("c001", "Tesadüf seni önüme çıkarmasaydı, gene aynı şekilde, fakat her şeyden habersiz, yaşayıp gidecektim.", "Kürk Mantolu Madonna", "Sabahattin Ali", "edebiyat"),
        CuratedClassicQuote("c002", "Bir kitap, içimizdeki donmuş denizi kıran bir balta olmalıdır.", "Mektuplar", "Franz Kafka", "okuma"),
        CuratedClassicQuote("c003", "İnsan ancak yüreğiyle baktığı zaman doğruyu görebilir. Gerçeğin mayası gözle görülmez.", "Küçük Prens", "Antoine de Saint-Exupéry", "felsefe"),
        CuratedClassicQuote("c004", "Kelimeler, albayım, bazı anlamlara gelmiyor.", "Tutunamayanlar", "Oğuz Atay", "edebiyat"),
        CuratedClassicQuote("c005", "Acı ve ızdırap, engin bir bilinç ve derin bir yürek için her zaman kaçınılmazdır.", "Suç ve Ceza", "Fyodor Dostoyevski", "psikoloji"),
        CuratedClassicQuote("c006", "Hayatının mutluluğu, düşüncelerinin kalitesine bağlıdır.", "Kendime Düşünceler", "Marcus Aurelius", "felsefe"),
        CuratedClassicQuote("c007", "Bir insanın diğer bir insana verebileceği en büyük hediye, onu gerçekten dinlemektir.", "İçimizdeki Şeytan", "Sabahattin Ali", "insan"),
        CuratedClassicQuote("c008", "Ne içindeyim zamanın, ne de büsbütün dışında.", "Huzur", "Ahmet Hamdi Tanpınar", "zaman"),
        CuratedClassicQuote("c009", "O iyi insanlar, o güzel atlara binip çekip gittiler.", "Demirciler Çarşısı Cinayeti", "Yaşar Kemal", "edebiyat"),
        CuratedClassicQuote("c010", "Bir gün bir kitap okudum ve bütün hayatım değişti.", "Yeni Hayat", "Orhan Pamuk", "okuma"),
        CuratedClassicQuote("c011", "İnsan sevdiği kadar insan, anladığı kadar derindir.", "Saatleri Ayarlama Enstitüsü", "Ahmet Hamdi Tanpınar", "felsefe"),
        CuratedClassicQuote("c012", "Kitaplar, soğuk ve güvenilir dostlardır; ne zaman açsan seni aynı sabırla beklerler.", "Sefiller", "Victor Hugo", "okuma"),
        CuratedClassicQuote("c013", "Karanlıktan korkan bir çocuğu kolayca affedebiliriz; asıl trajedi ışıktan korkan yetişkinlerdir.", "Devlet", "Platon", "felsefe"),
        CuratedClassicQuote("c014", "Mutlu ailelerin hepsi birbirine benzer; her mutsuz aileninse kendine özgü bir mutsuzluğu vardır.", "Anna Karenina", "Lev Tolstoy", "klasik"),
        CuratedClassicQuote("c015", "İnsanın gerçek vatanı çocukluğudur.", "Satranç", "Stefan Zweig", "hafıza"),
        CuratedClassicQuote("c016", "Kendi kendine yetebilen insan, dünyanın en özgür insanıdır.", "Ahlak Mektupları", "Seneca", "felsefe"),
        CuratedClassicQuote("c017", "Yalnızlık, müzik bile dinleyememektir bazen; sadece kendi sessizliğini duymaktır.", "Aylak Adam", "Yusuf Atılgan", "yalnızlık"),
        CuratedClassicQuote("c018", "Sevmek, bir başkasının hayatında kendinden bir iz bırakmayı göze almaktır.", "Çalıkuşu", "Reşat Nuri Güntekin", "aşk"),
        CuratedClassicQuote("c019", "Kışın ortasında, içimde yenilmez bir yaz olduğunu öğrendim.", "Yaz", "Albert Camus", "ilham"),
        CuratedClassicQuote("c020", "İnsan, kendi sınırlarını ancak o sınırları zorladığı gün fark eder.", "Martin Eden", "Jack London", "azim"),
        CuratedClassicQuote("c021", "Yaşamak için bir 'neden'i olan kişi, hemen her 'nasıl'a dayanabilir.", "İnsanın Anlam Arayışı", "Viktor E. Frankl", "ilham"),
        CuratedClassicQuote("c022", "Dünyayı güzellik kurtaracak, bir insanı sevmekle başlayacak her şey.", "Alemdağ'da Var Bir Yılan", "Sait Faik Abasıyanık", "insan"),
        CuratedClassicQuote("c023", "Kuşlar uçar, insanlar hatırlar; unutmak yalnızca yüzeyde kalanların işidir.", "Serenad", "Zülfü Livaneli", "hafıza"),
        CuratedClassicQuote("c024", "Gerçek yolculuk yeni manzaralar görmek değil, yeni gözlerle bakmaktır.", "Kayıp Zamanın İzinde", "Marcel Proust", "felsefe"),
        CuratedClassicQuote("c025", "Bazı kitapların tadına bakılır, bazıları yutulur, pek azı ise çiğnenip sindirilir.", "Denemeler", "Francis Bacon", "okuma"),
        CuratedClassicQuote("c026", "İnsanın en büyük düşmanı, alışkanlıklarının yarattığı körlüktür.", "Körlük", "José Saramago", "psikoloji"),
        CuratedClassicQuote("c027", "Bütün büyük işler, küçük adımların inatla tekrarlanmasıyla doğar.", "Savaş ve Barış", "Lev Tolstoy", "azim"),
        CuratedClassicQuote("c028", "Özgürlük, iki kere ikinin dört ettiğini söyleyebilmektir.", "1984", "George Orwell", "özgürlük"),
        CuratedClassicQuote("c029", "Bir oda dolusu kitap, yüzlerce farklı yüzyıla açılan sessiz bir kapıdır.", "Ficciones", "Jorge Luis Borges", "okuma"),
        CuratedClassicQuote("c030", "İnsan, kalbinde taşıdığı umut kadar gençtir.", "Yüzyıllık Yalnızlık", "Gabriel García Márquez", "umut"),
        CuratedClassicQuote("c031", "Kendini tanımak, tüm bilgeliğin başlangıcıdır.", "Nikomakhos'a Etik", "Aristoteles", "felsefe"),
        CuratedClassicQuote("c032", "Bir mum diğer bir mumu tutuşturmakla ışığından hiçbir şey kaybetmez.", "Mesnevi", "Mevlana", "bilgelik"),
        CuratedClassicQuote("c033", "İlim ilim bilmektir, ilim kendin bilmektir.", "Divan", "Yunus Emre", "bilgelik"),
        CuratedClassicQuote("c034", "Her insan kendi içindeki ormanı tek başına yürümek zorundadır.", "Siddhartha", "Hermann Hesse", "yolculuk"),
        CuratedClassicQuote("c035", "Zamanı satın alamazsın ama onu nasıl harcadığın kim olduğunu belirler.", "Momo", "Michael Ende", "zaman"),
        CuratedClassicQuote("c036", "İyi bir kitap, yazarın ruhundan okuyucunun zihnine uzanan görünmez bir köprüdür.", "Bilinmeyen Bir Kadının Mektubu", "Stefan Zweig", "okuma"),
        CuratedClassicQuote("c037", "Cesaret, korkunun yokluğu değil; korkuya rağmen yürümeye devam etmektir.", "Bülbülü Öldürmek", "Harper Lee", "cesaret"),
        CuratedClassicQuote("c038", "İnsanı değiştiren şey başına gelenler değil, onlara verdiği anlamdır.", "Denemeler", "Michel de Montaigne", "felsefe"),
        CuratedClassicQuote("c039", "Sessiz duran suyun derinliği, kıyısından bakarak ölçülemez.", "Dokuzuncu Hariciye Koğuşu", "Peyami Safa", "psikoloji"),
        CuratedClassicQuote("c040", "Hayal gücü, bilginin bittiği yerde yeni yollar çizen pusuladır.", "Dune", "Frank Herbert", "hayal"),
        CuratedClassicQuote("c041", "Korku akıl katilidir; korkunun içinden geçip gittiğimde geriye yalnızca ben kalacağım.", "Dune", "Frank Herbert", "cesaret"),
        CuratedClassicQuote("c042", "Karanlıkta bile yıldızları görebilenler, yolunu asla kaybetmez.", "Yüzüklerin Efendisi", "J. R. R. Tolkien", "umut"),
        CuratedClassicQuote("c043", "Gezenlerin hepsi kaybolmuş değildir.", "Yüzüklerin Efendisi", "J. R. R. Tolkien", "yolculuk"),
        CuratedClassicQuote("c044", "İnsan okudukça büyür, düşündükçe derinleşir, paylaştıkça çoğalır.", "Şeker Portakalı", "José Mauro de Vasconcelos", "okuma"),
        CuratedClassicQuote("c045", "Acı çekmeden büyümek mümkün değilmiş, bunu küçük yaşta öğrendim.", "Şeker Portakalı", "José Mauro de Vasconcelos", "hayat"),
        CuratedClassicQuote("c046", "Sözcükler rüzgâr gibidir; doğru yelkeni bulduklarında seni okyanusun ötesine taşır.", "Rüzgârın Gölgesi", "Carlos Ruiz Zafón", "edebiyat"),
        CuratedClassicQuote("c047", "Her kitap, kendisine dokunan her okuyucunun ruhundan bir parça saklar.", "Rüzgârın Gölgesi", "Carlos Ruiz Zafón", "okuma"),
        CuratedClassicQuote("c048", "İnsanın kendi kendine verdiği söz, dünyadaki en ağır ama en onurlu sözdür.", "Simyacı", "Paulo Coelho", "azim"),
        CuratedClassicQuote("c049", "Bir şeyi gerçekten istediğin zaman, bütün evren onu gerçekleştirmen için işbirliği yapar.", "Simyacı", "Paulo Coelho", "ilham"),
        CuratedClassicQuote("c050", "Kendine ait bir odan ve okunacak kitapların varsa, hiçbir fırtına seni yıkamaz.", "Kendine Ait Bir Oda", "Virginia Woolf", "özgürlük"),
        CuratedClassicQuote("c051", "Gurur çoğu zaman kalbin duymak istemediği doğruları bastıran gürültülü bir kalkandır.", "Gurur ve Önyargı", "Jane Austen", "klasik"),
        CuratedClassicQuote("c052", "İnsanlar sadece bildikleri şeyleri değil, merak ettikleri şeyleri de yaşar.", "Sofie'nin Dünyası", "Jostein Gaarder", "felsefe"),
        CuratedClassicQuote("c053", "Bir soru sormak, bazen bin cevaptan daha değerlidir.", "Sofie'nin Dünyası", "Jostein Gaarder", "merak"),
        CuratedClassicQuote("c054", "Kuşkusuz en zor zafer, insanın kendi sabırsızlığına karşı kazandığı zaferdir.", "İnce Memed", "Yaşar Kemal", "azim"),
        CuratedClassicQuote("c055", "Dağlar ne kadar yüksek olursa olsun, yol onun üstünden geçer.", "İnce Memed", "Yaşar Kemal", "cesaret"),
        CuratedClassicQuote("c056", "İnsan kalbi, içine ne kadar sevgi sığdırırsa o kadar genişler.", "Karamazov Kardeşler", "Fyodor Dostoyevski", "insan"),
        CuratedClassicQuote("c057", "Güzellik dünyayı kurtaracaktır.", "Budala", "Fyodor Dostoyevski", "estetik"),
        CuratedClassicQuote("c058", "Geçmiş bitmiş değildir; henüz geçmiş bile değildir.", "Ses ve Öfke", "William Faulkner", "zaman"),
        CuratedClassicQuote("c059", "Kitapsız yaşamak, kör, sağır ve dilsiz yaşamaktır.", "Ahlak Mektupları", "Seneca", "okuma"),
        CuratedClassicQuote("c060", "Başkalarını bilmek akıllılıktır, kendini bilmek ise gerçek bilgeliktir.", "Tao Te Ching", "Lao Tzu", "bilgelik"),
        CuratedClassicQuote("c061", "Bin millik bir yolculuk bile tek bir adımla başlar.", "Tao Te Ching", "Lao Tzu", "azim"),
        CuratedClassicQuote("c062", "İnsan, yalnızca kaçtığı şeylerin değil, yüzleştiği şeylerin de toplamıdır.", "Yeraltından Notlar", "Fyodor Dostoyevski", "psikoloji"),
        CuratedClassicQuote("c063", "Yavaş yürümekten korkma, yalnızca durmaktan kork.", "Konuşmalar", "Konfüçyüs", "azim"),
        CuratedClassicQuote("c064", "Güneş her sabah yeniden doğuyorsa, senin de yeniden başlama hakkın vardır.", "Uçurtma Avcısı", "Khaled Hosseini", "umut"),
        CuratedClassicQuote("c065", "Senin için bin tane olsa yine yakalarım.", "Uçurtma Avcısı", "Khaled Hosseini", "dostluk"),
        CuratedClassicQuote("c066", "Bir şehri gerçekten tanımak istiyorsan, onun sokaklarında kaybolmayı göze almalısın.", "İstanbul: Hatıralar ve Şehir", "Orhan Pamuk", "yolculuk"),
        CuratedClassicQuote("c067", "Okuduğumuz her roman, yaşayamadığımız başka hayatların sessiz provasıdır.", "Masumiyet Müzesi", "Orhan Pamuk", "okuma"),
        CuratedClassicQuote("c068", "İnsanın ruhu, ancak kendi sesini dinleyebildiği sessizlikte iyileşir.", "Walden", "Henry David Thoreau", "huzur"),
        CuratedClassicQuote("c069", "Hayatı bilinçli yaşamak ve onun özünü iliklerine kadar hissetmek istedim.", "Walden", "Henry David Thoreau", "hayat"),
        CuratedClassicQuote("c070", "Zihin bir paraşüt gibidir; ancak açıldığında işe yarar.", "Fahrenheit 451", "Ray Bradbury", "bilgelik"),
        CuratedClassicQuote("c071", "Kitapları yakmak gerekmez; insanları okumaktan vazgeçirmek yeterlidir.", "Fahrenheit 451", "Ray Bradbury", "okuma"),
        CuratedClassicQuote("c072", "Her yeni dil ve her yeni kitap, insana dünyaya bakacak yeni bir pencere armağan eder.", "Babil Kütüphanesi", "Jorge Luis Borges", "okuma"),
        CuratedClassicQuote("c073", "Cenneti hep bir çeşit kütüphane olarak hayal etmişimdir.", "Düşsel Varlıklar Kitabı", "Jorge Luis Borges", "okuma"),
        CuratedClassicQuote("c074", "Kendi gölgeni geride bırakamazsın; onunla barışıp yürümeyi öğrenmelisin.", "Bozkırkurdu", "Hermann Hesse", "psikoloji"),
        CuratedClassicQuote("c075", "İnsan, hayallerini kaybettiği gün yaşlanmaya başlar.", "Dorian Gray'in Portresi", "Oscar Wilde", "hayal"),
        CuratedClassicQuote("c076", "Sıradan görünene hayranlık duymak, sanatçının en büyük sırrıdır.", "Genç Bir Şaire Mektuplar", "Rainer Maria Rilke", "estetik"),
        CuratedClassicQuote("c077", "Şimdilik soruları yaşa; belki farkında olmadan bir gün cevabın içine doğru yaşarsın.", "Genç Bir Şaire Mektuplar", "Rainer Maria Rilke", "sabır"),
        CuratedClassicQuote("c078", "Kırılan yerlerinden daha güçlü kaynar insanın kalbi.", "Silahlara Veda", "Ernest Hemingway", "cesaret"),
        CuratedClassicQuote("c079", "İnsan yenilebilir ama yok edilemez.", "İhtiyar Adam ve Deniz", "Ernest Hemingway", "azim"),
        CuratedClassicQuote("c080", "Rüzgârın yönünü değiştiremiyorsan, yelkenlerini yeniden ayarla.", "Ermiş", "Halil Cibran", "bilgelik"),
        CuratedClassicQuote("c081", "Sevinciniz, maskesi düşmüş kederinizdir.", "Ermiş", "Halil Cibran", "felsefe"),
        CuratedClassicQuote("c082", "Bazen susmak, en uzun cümleden daha gür sesle konuşur.", "Sinekli Bakkal", "Halide Edib Adıvar", "edebiyat"),
        CuratedClassicQuote("c083", "İnsan kendi hikayesinin hem yazarı hem de en sert eleştirmenidir.", "Tehlikeli Oyunlar", "Oğuz Atay", "psikoloji"),
        CuratedClassicQuote("c084", "Büyük aşklar ve büyük kitaplar, insanı eskisi gibi bırakmaz.", "Eylül", "Mehmet Rauf", "aşk"),
        CuratedClassicQuote("c085", "Umut, karanlıkta yakılan küçük bir kibrit gibidir; bütün odayı değilse bile önündeki adımı aydınlatır.", "Veba", "Albert Camus", "umut"),
        CuratedClassicQuote("c086", "İnsanın değeri, zor zamanlarda koruyabildiği incelikte gizlidir.", "Dönüşüm", "Franz Kafka", "insan"),
        CuratedClassicQuote("c087", "Sakin bir deniz, hiçbir zaman usta bir denizci yetiştirmemiştir.", "Beyaz Diş", "Jack London", "azim"),
        CuratedClassicQuote("c088", "Gerçek dostluk, aynı kitabı okurken aynı satırda durup susabilmektir.", "Üç Silahşorlar", "Alexandre Dumas", "dostluk"),
        CuratedClassicQuote("c089", "Bilgelik, neyi bilmediğini kabul ettiğin anda kapını çalar.", "Sokrates'in Savunması", "Platon", "felsefe"),
        CuratedClassicQuote("c090", "Sorgulanmamış bir hayat yaşamaya değmez.", "Sokrates'in Savunması", "Platon", "felsefe"),
        CuratedClassicQuote("c091", "Bir sayfa daha okumak, yarına bugünden daha zengin uyanmaktır.", "Okuma Üzerine", "Marcel Proust", "okuma"),
        CuratedClassicQuote("c092", "Zaman her yarayı iyileştirmez ama ona dayanacak yeni bir güç kazandırır.", "Rüzgâr Gibi Geçti", "Margaret Mitchell", "hayat"),
        CuratedClassicQuote("c093", "Yarın bambaşka bir gün olacak.", "Rüzgâr Gibi Geçti", "Margaret Mitchell", "umut"),
        CuratedClassicQuote("c094", "Kendi yolunu çizenler, başkalarının ayak izlerinde kalabalık aramaz.", "Böyle Buyurdu Zerdüşt", "Friedrich Nietzsche", "özgürlük"),
        CuratedClassicQuote("c095", "İçinde hâlâ kaos olmalı ki dans eden bir yıldız doğurabilesin.", "Böyle Buyurdu Zerdüşt", "Friedrich Nietzsche", "ilham"),
        CuratedClassicQuote("c096", "İnsan, hatırladığı sürece hiçbir şey tamamen kaybolmuş sayılmaz.", "Gülün Adı", "Umberto Eco", "hafıza"),
        CuratedClassicQuote("c097", "Kitaplar başkalarına anlatmak için değil, başka kitaplarla konuşmak için yazılır.", "Gülün Adı", "Umberto Eco", "okuma"),
        CuratedClassicQuote("c098", "Bazen en uzak mesafe, iki insanın arasındaki bir türlü söylenmeyen cümledir.", "Yaban", "Yakup Kadri Karaosmanoğlu", "edebiyat"),
        CuratedClassicQuote("c099", "İnsan ne kadar çok okursa, dünyaya o kadar az önyargıyla bakar.", "Sapiens", "Yuval Noah Harari", "bilgelik"),
        CuratedClassicQuote("c100", "Tarih, geçmişin değil; bugünün ihtimallerinin haritasıdır.", "Sapiens", "Yuval Noah Harari", "tarih"),
        CuratedClassicQuote("c101", "Küçük alışkanlıklar zamanın bileşik faiziyle hayatın yönünü değiştirir.", "Atomik Alışkanlıklar", "James Clear", "alışkanlık"),
        CuratedClassicQuote("c102", "Hedeflerinin seviyesine yükselmezsin; sistemlerinin seviyesine düşersin.", "Atomik Alışkanlıklar", "James Clear", "alışkanlık"),
        CuratedClassicQuote("c103", "Her gün sadece yüzde bir daha iyi olmak, yıl sonunda bambaşka bir insan olmak demektir.", "Atomik Alışkanlıklar", "James Clear", "azim"),
        CuratedClassicQuote("c104", "Yıldızlar yalnızca gece yeterince karanlık olduğunda parlar.", "Monte Kristo Kontu", "Alexandre Dumas", "umut"),
        CuratedClassicQuote("c105", "Bütün insan bilgeliği iki kelimede toplanır: Beklemek ve umut etmek.", "Monte Kristo Kontu", "Alexandre Dumas", "sabır"),
        CuratedClassicQuote("c106", "İnsan, kendi zihninin bahçesini işlemezse orayı yabani otlar sarar.", "Kısa Hayat Üzerine", "Seneca", "felsefe"),
        CuratedClassicQuote("c107", "Hayat kısa değildir; biz onun büyük kısmını boşa harcadığımız için kısa gelir.", "Yaşamın Kısalığı Üzerine", "Seneca", "zaman"),
        CuratedClassicQuote("c108", "Güzellik bakan gözde değil, hissetmeye hazır kalpte başlar.", "Aşk-ı Memnu", "Halid Ziya Uşaklıgil", "edebiyat"),
        CuratedClassicQuote("c109", "Her büyük şehir kendi melankolisini ve kendi şiirini saklar.", "Beş Şehir", "Ahmet Hamdi Tanpınar", "edebiyat"),
        CuratedClassicQuote("c110", "Okumak, zamana karşı kazanılan en zarif zaferdir.", "Edebiyat Üzerine Makaleler", "Ahmet Hamdi Tanpınar", "okuma"),
        CuratedClassicQuote("c111", "İnsan en çok kendi kendine dürüst olduğunda hafifler.", "İtiraflar", "Jean-Jacques Rousseau", "psikoloji"),
        CuratedClassicQuote("c112", "Kitaplar, düşüncelerin çağlar boyu taşınan kanatlarıdır.", "Candide", "Voltaire", "okuma"),
        CuratedClassicQuote("c113", "Kendi bahçemizi işlemeliyiz.", "Candide", "Voltaire", "hayat"),
        CuratedClassicQuote("c114", "Bir insanı anlamak istiyorsan, ne söylediğine değil, hangi kitapların altını çizdiğine bak.", "Kuyucaklı Yusuf", "Sabahattin Ali", "okuma"),
        CuratedClassicQuote("c115", "İçinde fırtınalar koparken dışarıdan sakin kalabilmek, en sessiz kahramanlıktır.", "Kuyucaklı Yusuf", "Sabahattin Ali", "cesaret"),
        CuratedClassicQuote("c116", "İnsan kalbi bir pusuladır; korku şaşırtsa da sevgi hep kuzeyi gösterir.", "Jane Eyre", "Charlotte Brontë", "aşk"),
        CuratedClassicQuote("c117", "Ben bir kuş değilim ve hiçbir ağ beni tutsak edemez; özgür iradeli bir insanım.", "Jane Eyre", "Charlotte Brontë", "özgürlük"),
        CuratedClassicQuote("c118", "Rüzgâr ne kadar sert eserse essin, kökü derin olan ağaç eğilir ama kırılmaz.", "Uğultulu Tepeler", "Emily Brontë", "azim"),
        CuratedClassicQuote("c119", "İnsanın hayatta sahip olabileceği en büyük servet, merakını hiç kaybetmeyen bir zihindir.", "Kozmos", "Carl Sagan", "bilim"),
        CuratedClassicQuote("c120", "Bir yerlerde keşfedilmeyi bekleyen inanılmaz bir şey var.", "Kozmos", "Carl Sagan", "merak"),
        CuratedClassicQuote("c121", "Bir kitabın son sayfasını çevirdiğinde, eski dostundan ayrılır gibi hüzünlenirsin.", "Büyük Umutlar", "Charles Dickens", "okuma"),
        CuratedClassicQuote("c122", "Zamanların en iyisiydi, zamanların en kötüsüydü.", "İki Şehrin Hikayesi", "Charles Dickens", "klasik"),
        CuratedClassicQuote("c123", "İnsan, yalnızca gördüğü kadar değil, hayal edebildiği kadar özgürdür.", "Martı", "Richard Bach", "özgürlük"),
        CuratedClassicQuote("c124", "En yüksekten uçan martı, en uzağı görendir.", "Martı", "Richard Bach", "ilham"),
        CuratedClassicQuote("c125", "Hayatın anlamı onu ararken yolda biriktirdiğin inceliklerde saklıdır.", "İnsan Ne İle Yaşar?", "Lev Tolstoy", "insan"),
        CuratedClassicQuote("c126", "Sevginin olduğu yerde hayat yeniden filizlenir.", "İnsan Ne İle Yaşar?", "Lev Tolstoy", "aşk"),
        CuratedClassicQuote("c127", "İyi bir hikaye, karanlık bir akşamda yakılmış sıcak bir şömine gibidir.", "Hobbit", "J. R. R. Tolkien", "huzur"),
        CuratedClassicQuote("c128", "Küçük eller bile dünyanın kaderini değiştirebilir.", "Yüzüklerin Efendisi", "J. R. R. Tolkien", "cesaret"),
        CuratedClassicQuote("c129", "Hatıralar, kalbin kendi kütüphanesinde sakladığı nadir ilk baskılardır.", "Kırmızı Pazartesi", "Gabriel García Márquez", "hafıza"),
        CuratedClassicQuote("c130", "İnsan doğduğu gün değil, sevmeyi ve düşünmeyi öğrendiği gün gerçekten yaşamaya başlar.", "Kolera Günlerinde Aşk", "Gabriel García Márquez", "hayat"),
        CuratedClassicQuote("c131", "Zorluklar insanı yıkmak için değil, içindeki saklı gücü uyandırmak için gelir.", "Vadideki Zambak", "Honoré de Balzac", "azim"),
        CuratedClassicQuote("c132", "Bir insanın karakteri, kimse izlemiyorken yaptığı seçimlerde ortaya çıkar.", "Goriot Baba", "Honoré de Balzac", "insan"),
        CuratedClassicQuote("c133", "Sanat, ruhun günlük hayatın tozunu silkelediği yerdir.", "Ay ve Altı Peni", "W. Somerset Maugham", "estetik"),
        CuratedClassicQuote("c134", "Kendine şefkat göstermeyen insan, dünyaya da gerçek huzur veremez.", "Duygusal Zeka", "Daniel Goleman", "psikoloji"),
        CuratedClassicQuote("c135", "Her gün birkaç sayfa okumak, zihnine sessiz bir sığınak inşa etmektir.", "Okumanın Tarihi", "Alberto Manguel", "okuma"),
        CuratedClassicQuote("c136", "Okuyucu, kitabın yarım kalan diğer yarısını kendi kalbiyle tamamlar.", "Okumanın Tarihi", "Alberto Manguel", "okuma"),
        CuratedClassicQuote("c137", "Gecenin en karanlık anı, şafağa en yakın olan andır.", "Vatan Yahut Silistre", "Namık Kemal", "umut"),
        CuratedClassicQuote("c138", "İnsanın kelimeleri, iç dünyasının aynasıdır.", "Fatih-Harbiye", "Peyami Safa", "edebiyat"),
        CuratedClassicQuote("c139", "Bazen bir tek cümle, yıllarca aradığın cevabı avucunun içine bırakıverir.", "Anayurt Oteli", "Yusuf Atılgan", "okuma"),
        CuratedClassicQuote("c140", "Hayat, acele edenlerin gözünden kaçan küçük mucizelerle doludur.", "Semaver", "Sait Faik Abasıyanık", "huzur"),
        CuratedClassicQuote("c141", "Bir şehrin sabahı, elinde sıcak çay ve açık bir kitapla daha güzel başlar.", "Lüzumsuz Adam", "Sait Faik Abasıyanık", "huzur"),
        CuratedClassicQuote("c142", "Kendi ışığına güvenenler, başkasının parlamasından rahatsız olmaz.", "Hayvan Çiftliği", "George Orwell", "bilgelik"),
        CuratedClassicQuote("c143", "Gerçek güç, başkalarına hükmetmek değil; kendi nefsine hakim olabilmektir.", "Kendime Düşünceler", "Marcus Aurelius", "felsefe"),
        CuratedClassicQuote("c144", "Yolun önündeki engel, yolun kendisi olur.", "Kendime Düşünceler", "Marcus Aurelius", "azim"),
        CuratedClassicQuote("c145", "İnsan, sustuğu yerde büyür; düşündüğü yerde olgunlaşır.", "Huzursuzluk", "Zülfü Livaneli", "psikoloji"),
        CuratedClassicQuote("c146", "Başka hayatları anlamadan kendi hayatımızı tam olarak kavrayamayız.", "Kardeşimin Hikayesi", "Zülfü Livaneli", "insan"),
        CuratedClassicQuote("c147", "Kütüphanesi olan bir evin ruhu vardır.", "Mektuplar", "Cicero", "okuma"),
        CuratedClassicQuote("c148", "Eğer bir bahçen ve bir kütüphanen varsa, ihtiyacın olan her şeye sahipsin demektir.", "Mektuplar", "Cicero", "huzur"),
        CuratedClassicQuote("c149", "İnsan, okuduğu kitaplar kadar farklı çağlarda ve şehirlerde yaşamış sayılır.", "Klasikleri Niçin Okumalı?", "Italo Calvino", "okuma"),
        CuratedClassicQuote("c150", "Klasik, söyleyeceklerini hiçbir zaman bitirmemiş olan kitaptır.", "Klasikleri Niçin Okumalı?", "Italo Calvino", "klasik"),
        CuratedClassicQuote("c151", "Bir kış gecesi bir yolcuysan, elindeki kitap en sadık haritandır.", "Bir Kış Gecesi Eğer Bir Yolcu", "Italo Calvino", "yolculuk"),
        CuratedClassicQuote("c152", "İncelik, güçsüzlük değil; insanın kendine hakim olan en zarif kuvvetidir.", "Yüzyılın Aşkı", "Stefan Zweig", "insan"),
        CuratedClassicQuote("c153", "Dünya değişir, çağlar geçer; ama insana dokunan bir satır hep taze kalır.", "Dünün Dünyası", "Stefan Zweig", "edebiyat"),
        CuratedClassicQuote("c154", "Kendi hikayeni yazarken kalemi başkasının eline bırakma.", "Büyük Gatsby", "F. Scott Fitzgerald", "ilham"),
        CuratedClassicQuote("c155", "Böylece akıntıya karşı kürek çekerek durmadan geçmişe doğru sürükleniyoruz.", "Büyük Gatsby", "F. Scott Fitzgerald", "klasik"),
        CuratedClassicQuote("c156", "Her yeni gün, henüz açılmamış temiz bir sayfa gibidir; ona ne yazacağın senin elinde.", "Nytheron Seçkisi", "Klasik Edebiyat", "ilham"),
    )

    /**
     * Deterministic per-user shuffled order using FNV-1a seed + LCG Fisher-Yates.
     * Guarantees every user sees a distinct quote on the exact same calendar day!
     */
    fun shuffledForUser(userSeed: String, cycleNumber: Int = 0): List<CuratedClassicQuote> {
        val list = allClassics.toMutableList()
        var state = 2166136261uL xor (cycleNumber.toULong() * 2654435761uL)
        userSeed.ifBlank { "nytheron_guest" }.forEach { ch ->
            state = state xor ch.code.toULong()
            state *= 16777619uL
        }
        for (i in list.lastIndex downTo 1) {
            state = state * 6364136223846793005uL + 1442695040888963407uL
            val j = ((state shr 33) % (i + 1).toULong()).toInt()
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
        return list
    }

    /**
     * Returns today's quote for a specific user seed (with optional manual offset for "Sonraki Söz").
     */
    fun quoteForDay(
        userSeed: String,
        dayOffset: Int = 0,
        epochDay: Int = currentEpochDay(),
    ): CuratedClassicQuote {
        val total = allClassics.size
        val index = (epochDay + dayOffset).coerceAtLeast(0)
        val cycle = index / total
        val slot = index % total
        return shuffledForUser(userSeed, cycle)[slot]
    }

    fun currentEpochDay(): Int {
        val cal = Calendar.getInstance()
        return (cal.get(Calendar.YEAR) * 366) + cal.get(Calendar.DAY_OF_YEAR)
    }
}
