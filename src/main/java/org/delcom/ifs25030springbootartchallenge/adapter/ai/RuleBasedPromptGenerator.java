package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationRequest;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationResult;
import org.delcom.ifs25030springbootartchallenge.domain.generation.IPromptGenerator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Generator template tanpa AI dan tanpa jaringan: cadangan sekaligus alat uji.
 * Prompt singkat dan to the point (satu kalimat): adegan unik + twist sesuai mood.
 * Random dimasukkan lewat konstruktor agar tes bisa memakai seed tetap.
 */
public class RuleBasedPromptGenerator implements IPromptGenerator {

    /** Ide utuh per mood: satu kalimat konkret yang masuk akal dan langsung bisa dibayangkan. */
    private static final Map<String, List<String>> IDEAS = new LinkedHashMap<>();

    static {
        IDEAS.put("tenang", List.of(
                "Secangkir teh mengepul di ambang jendela, dengan hujan gerimis di luar dan tanaman kecil di sampingnya.",
                "Kucing tertidur di tumpukan selimut dekat jendela, disinari cahaya pagi yang lembut.",
                "Perahu kecil terikat di dermaga danau berkabut saat fajar.",
                "Seorang pembaca duduk di bawah pohon rindang, buku terbuka dan daun-daun berguguran pelan di sekitarnya.",
                "Kebun belakang rumah di sore hari, dengan jemuran putih yang bergoyang tertiup angin.",
                "Lampu meja menyala di kamar sunyi, ditemani buku, secangkir kopi, dan bayangan hujan di kaca.",
                "Jalan setapak di tengah sawah saat matahari terbit, dengan embun berkilau di ujung padi.",
                "Bangku taman kosong di bawah lampu jalan, dikelilingi kelopak bunga yang berguguran.",
                "Seekor bebek berenang tenang di kolam yang memantulkan awan sore.",
                "Dapur kecil di pagi hari: roti hangat di meja dan cahaya matahari yang masuk lewat tirai."));
        IDEAS.put("ceria", List.of(
                "Anak-anak berlari membawa layangan warna-warni di lapangan luas pada hari yang cerah.",
                "Pasar bunga yang ramai, dengan penjual tersenyum di antara ember-ember penuh bunga matahari.",
                "Pesta ulang tahun di halaman rumah, lengkap dengan balon, kue bertingkat, dan tawa semua orang.",
                "Sepeda berkeranjang bunga melaju menuruni jalan berbukit di pagi musim semi.",
                "Kedai es krim di tepi pantai dengan payung belang dan antrean pengunjung yang riang.",
                "Piknik keluarga di bawah pohon besar, dengan tikar kotak-kotak dan setumpuk buah segar.",
                "Penari jalanan berkostum cerah menghibur kerumunan di alun-alun kota.",
                "Seekor anjing melompat menangkap gelembung sabun di taman saat sore hari.",
                "Lampion warna-warni digantung di sepanjang gang sempit menjelang perayaan.",
                "Kebun stroberi saat panen, dengan keranjang penuh dan jari-jari yang berwarna merah."));
        IDEAS.put("melankolis", List.of(
                "Payung terlipat di samping bangku halte yang kosong saat hujan sore turun pelan.",
                "Satu kursi kosong di meja makan yang ditata untuk dua orang.",
                "Kereta terakhir meninggalkan stasiun, sementara seorang penumpang menatapnya dari peron.",
                "Surat lama di laci yang terbuka, dengan tulisan tangan yang mulai pudar.",
                "Seorang anak memandangi hujan dari balik jendela bus yang berembun.",
                "Pantai sepi di waktu senja, dengan sepasang jejak kaki yang berhenti di tengah pasir.",
                "Lampu kamar yang masih menyala di apartemen gelap, dilihat dari jalan yang basah.",
                "Boneka usang di bangku taman, ditinggal pemiliknya yang sudah tumbuh dewasa.",
                "Ayunan kosong bergoyang pelan di taman bermain saat kabut turun.",
                "Ruang tamu dengan foto-foto keluarga dan debu tipis yang diterangi sinar sore."));
        IDEAS.put("penuh rasa ingin tahu", List.of(
                "Seorang anak mengintip ke dalam lubang pohon besar yang memancarkan cahaya hangat.",
                "Peta tua terbentang di meja penuh kompas, kaca pembesar, dan secangkir teh yang masih hangat.",
                "Toko barang antik dengan rak-rak berisi benda aneh, dan satu laci yang sedikit terbuka.",
                "Penjelajah cilik membawa senter masuk ke gua penuh kristal yang berpendar.",
                "Pintu kecil di dasar tangga, dengan kunci berbentuk daun tergantung di sebelahnya.",
                "Seekor kucing menatap bayangannya sendiri di cermin besar di loteng yang berdebu.",
                "Teropong di atas bukit mengarah ke langit malam yang penuh bintang jatuh.",
                "Perpustakaan tua dengan tangga geser, dan satu buku yang menonjol dari rak paling atas.",
                "Kapal kertas melaju di selokan hujan, diikuti dua anak berjas hujan kuning yang berlari.",
                "Meja ilmuwan muda penuh tabung warna-warni, tanaman aneh, dan catatan yang berserakan."));
        IDEAS.put("hangat", List.of(
                "Dapur nenek di pagi hari: panci mengepul, roti baru keluar dari oven, dan sinar matahari di lantai.",
                "Keluarga berkumpul mengelilingi meja makan di bawah lampu kuning yang temaram.",
                "Kedai kopi kecil di malam hujan, dengan jendela berembun dan pelanggan yang saling bercakap.",
                "Seekor kucing meringkuk di pangkuan seseorang yang sedang merajut di dekat perapian.",
                "Lampu-lampu kecil menghiasi teras rumah saat senja, dengan dua kursi goyang dan secangkir cokelat panas.",
                "Penjual roti keliling mengayuh sepedanya di gang sempit saat matahari terbit.",
                "Dua sahabat berbagi payung di jalan basah, dengan lampu toko menyala di belakang mereka.",
                "Selimut rajutan dan tumpukan buku di sofa, ditemani lilin yang menyala pelan.",
                "Warung malam di pinggir jalan, dengan uap sup yang naik di bawah lampu bohlam.",
                "Ayah dan anak memasang lampu gantung di pohon halaman menjelang malam."));
        IDEAS.put("misterius", List.of(
                "Rumah tua di ujung gang berkabut, dengan satu jendela atas yang menyala sendirian.",
                "Sosok berjubah berdiri di jembatan batu sambil memegang lentera di tengah kabut pagi.",
                "Hutan pinus di malam hari, dan sepasang mata yang bersinar di balik batang pohon.",
                "Gerbong kereta kosong di stasiun tak bernama, dengan satu koper tertinggal di kursi.",
                "Tangga batu menuju pintu besi di dasar tebing, setengah tertutup lumut.",
                "Penjaga mercusuar menatap cahaya aneh yang bergerak di bawah permukaan laut.",
                "Teater tua dengan tirai merah yang bergerak sendiri dan satu lampu panggung yang menyala.",
                "Taman labirin dengan pagar tinggi, dan jejak sepatu yang berakhir di tengah jalan.",
                "Cermin besar di lorong sepi memantulkan ruangan yang berbeda dari tempat ia berdiri.",
                "Pelabuhan tengah malam, saat kapal tanpa lampu merapat perlahan di antara kabut."));
        IDEAS.put("nostalgia", List.of(
                "Radio tua di meja kayu memutar lagu lawas, dengan foto-foto lama berserakan di sekitarnya.",
                "Sepeda masa kecil bersandar di pagar rumah, ditumbuhi tanaman rambat.",
                "Kamar masa kecil dengan poster pudar, rak mainan, dan sinar sore dari jendela.",
                "Warung kelontong lama dengan toples permen, boks es krim, dan kalender bergambar.",
                "Kaset dan walkman tergeletak di atas buku catatan sekolah yang penuh coretan.",
                "Halaman sekolah dasar saat bubar, dengan tas besar dan sandal yang berderet di depan kelas.",
                "Kereta api tua melaju melewati sawah dengan penumpang yang melambai dari jendela.",
                "Pohon mangga di halaman nenek, dengan ayunan ban yang masih tergantung di dahannya.",
                "Album foto keluarga terbuka di meja, ditemani secangkir teh dan kacamata baca.",
                "Gang kampung tempat bermain layangan, dengan tiang listrik yang penuh layang-layang tersangkut."));
        IDEAS.put("berani", List.of(
                "Pendaki berdiri di puncak berangin dengan bendera kecil, di atas lautan awan.",
                "Perahu kecil menantang ombak besar dengan satu layar yang menggembung penuh angin.",
                "Pemanjat tebing menggapai pijakan terakhir saat matahari terbit di belakangnya.",
                "Pelari di jalan sepi menembus kabut subuh, dengan napas yang terlihat di udara dingin.",
                "Pesepeda melompati tanjakan tanah di tengah hutan, dengan debu beterbangan di belakangnya.",
                "Penabuh drum di panggung terbuka, di bawah lampu sorot dan hujan konfeti.",
                "Burung elang meluncur turun dari tebing menuju lembah yang diterangi cahaya jingga.",
                "Penyelam muda turun ke terumbu karang, berhadapan dengan kawanan ikan yang berputar.",
                "Seorang pelukis berdiri di atas tangga, menggambar mural raksasa di dinding gedung kota.",
                "Kapten cilik memimpin kapal kardus melintasi kolam di halaman, dengan bendera dari sapu tangan."));
    }

    private static final List<String> MOODS = List.copyOf(IDEAS.keySet());

    private static final List<String> COMPOSITIONS = List.of(
            "Garis horizon di sepertiga bawah",
            "Satu bentuk besar, detail kecil di sekelilingnya",
            "Sudut pandang dari atas",
            "Satu sumber cahaya yang jelas",
            "Susunan melingkar yang menuntun mata ke pusat",
            "Sisakan ruang kosong di satu sisi",
            "Subjek di titik temu sepertiga",
            "Tiga lapisan kedalaman: depan gelap, tengah jelas, belakang pucat");
    private static final List<String> CONSTRAINTS = List.of(
            "hanya bentuk geometris", "tanpa garis tepi", "hanya garis putus-putus",
            "gambar dengan tangan non-dominan", "batasi waktu 15 menit",
            "sisipkan satu objek yang tidak pada tempatnya", "pakai tekstur kertas kusut",
            "hanya lima tingkat gelap-terang");
    private static final List<String> DIGITAL = List.of("digital", "digital dengan brush bertekstur");
    private static final List<String> TRADITIONAL = List.of(
            "cat air", "pensil warna", "tinta dan pena", "gouache", "pastel minyak");

    /** Kata kunci pada deskripsi pengguna -> mood. Dicek berurutan. */
    private static final Map<String, String> MOOD_KEYWORDS = new LinkedHashMap<>();

    static {
        MOOD_KEYWORDS.put("sedih", "melankolis");
        MOOD_KEYWORDS.put("galau", "melankolis");
        MOOD_KEYWORDS.put("rindu", "nostalgia");
        MOOD_KEYWORDS.put("kangen", "nostalgia");
        MOOD_KEYWORDS.put("senang", "ceria");
        MOOD_KEYWORDS.put("bahagia", "ceria");
        MOOD_KEYWORDS.put("semangat", "berani");
        MOOD_KEYWORDS.put("marah", "berani");
        MOOD_KEYWORDS.put("capek", "tenang");
        MOOD_KEYWORDS.put("lelah", "tenang");
        MOOD_KEYWORDS.put("tenang", "tenang");
        MOOD_KEYWORDS.put("takut", "misterius");
        MOOD_KEYWORDS.put("penasaran", "penuh rasa ingin tahu");
    }

    private final Random random;

    public RuleBasedPromptGenerator() {
        this(new Random());
    }

    public RuleBasedPromptGenerator(Random random) {
        this.random = random;
    }

    @Override
    public GenerationResult generate(GenerationRequest request) {
        String fixedMood = moodFromDescription(request.description());
        List<String[]> pool = ideaPool(fixedMood);

        List<GeneratedPrompt> prompts = new ArrayList<>();
        java.util.Set<String> usedPalettes = new java.util.HashSet<>();
        for (int day = 1; day <= request.days(); day++) {
            String[] idea = pool.get((day - 1) % pool.size());
            String mood = fixedMood != null ? fixedMood : idea[0];
            GeneratedPrompt prompt = new GeneratedPrompt(
                    day,
                    narrative(request, idea[1]),
                    mood,
                    mediumFor(request.medium()),
                    pick(COMPOSITIONS),
                    uniquePalette(usedPalettes),
                    constraintFor(request.difficulty()));
            prompts.add(request.locked().applyTo(prompt));
        }
        return new GenerationResult(prompts, GenerationSource.TEMPLATE);
    }

    @Override
    public String twistFor(String promptText, Difficulty difficulty) {
        return pick(CONSTRAINTS);
    }

    private String moodFromDescription(String description) {
        if (description == null) {
            return null;
        }
        String lower = description.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> entry : MOOD_KEYWORDS.entrySet()) {
            if (lower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String constraintFor(Difficulty difficulty) {
        boolean wants = difficulty == Difficulty.HARD
                || (difficulty == Difficulty.MEDIUM && random.nextBoolean());
        return wants ? pick(CONSTRAINTS) : null;
    }

    private String mediumFor(Medium medium) {
        return switch (medium) {
            case DIGITAL -> pick(DIGITAL);
            case TRADITIONAL -> pick(TRADITIONAL);
            case ANY -> random.nextBoolean() ? pick(DIGITAL) : pick(TRADITIONAL);
        };
    }

    /**
     * Daftar ide teracak. Bila mood tertentu diminta, ide bermood itu didahulukan
     * (sisanya menyusul agar seri panjang tidak berulang).
     */
    private List<String[]> ideaPool(String preferredMood) {
        List<String[]> preferred = new ArrayList<>();
        List<String[]> others = new ArrayList<>();
        IDEAS.forEach((mood, list) -> list.forEach(text ->
                (mood.equals(preferredMood) ? preferred : others).add(new String[]{mood, text})));
        Collections.shuffle(preferred, random);
        Collections.shuffle(others, random);
        preferred.addAll(others);
        return preferred;
    }

    /** Satu kalimat ide; tema (bila diketik pengguna) hanya sebagai awalan singkat. */
    private String narrative(GenerationRequest request, String idea) {
        boolean useTheme = !request.hasDescription() && !"bebas".equals(request.theme());
        return useTheme ? "Tema " + request.theme() + ": " + Character.toLowerCase(idea.charAt(0)) + idea.substring(1) : idea;
    }

    /** Palet yang belum dipakai pada seri ini (mencoba beberapa kali, lalu menerima apa adanya). */
    private List<PaletteColor> uniquePalette(java.util.Set<String> used) {
        List<PaletteColor> palette = PaletteBank.random(random);
        for (int attempt = 0; attempt < 8 && used.contains(palette.toString()); attempt++) {
            palette = PaletteBank.random(random);
        }
        used.add(palette.toString());
        return palette;
    }

    private <T> T pick(List<T> items) {
        return items.get(random.nextInt(items.size()));
    }
}
