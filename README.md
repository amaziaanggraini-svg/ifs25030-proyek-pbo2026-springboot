# Art Challenge Generator (ifs25030)

Spring Boot 4 + Vaadin 25 + JDBC PostgreSQL, Clean Architecture, dengan integrasi AI
(port `IPromptGenerator`, adapter OpenAI-compatible + fallback template).

## Fitur
- **Prompt Cepat**: subject, mood, suggested medium, suggested composition, color palette, optional constraint.
  Kunci bagian yang disuka (ikon gembok), tekan *Prompt Baru* untuk mengganti sisanya.
- **Challenge Harian**: 7 sampai 31 hari dari tema (seperti Inktober/Huevember).
- **Dari Deskripsi (AI)**: tulis perasaan atau keinginanmu, AI mengubahnya menjadi satu prompt atau challenge berseri.
- Detail challenge: kunci per hari, ganti prompt, tambah twist, salin, tandai selesai, unggah karya, galeri.

## Menjalankan
1. `CREATE DATABASE pbo2026_artchallenge;`
2. Salin `.env.example` menjadi `.env`, isi `DB_PASSWORD`.
3. Isi `OPENAI_ENDPOINT`, `OPENAI_KEY`, `OPENAI_MODEL` (sama seperti praktikum todolist).
   Kosongkan `OPENAI_KEY` bila ingin memakai generator template saja.
4. `.\mvnw.cmd clean verify` lalu `.\mvnw.cmd spring-boot:run`, buka http://localhost:8080 (login awal `ROOT_USERNAME`/`ROOT_PASSWORD`).

## Pembaruan UI/UX

- **Tema warna** krem `#FFEEB3`, sage `#B4D7CD`, slate `#8EA8C3`, dan oranye `#F47321`
  (`src/main/resources/META-INF/resources/styles.css`). Oranye hanya dipakai sebagai latar dengan teks gelap
  agar kontras tetap >= 4.5:1.
- **Layout**: kartu halaman mengikuti tinggi isi (tidak lagi menimpa kartu statistik dan toolbar),
  tanpa scrollbar horizontal; header memakai chip pengguna (avatar + nama + peran), sidebar hanya berisi menu,
  status AI berupa indikator halus; halaman `/profile` punya kolom ringkasan akun.
- **Generator prompt** menghasilkan prompt naratif (adegan, cahaya sesuai mood, elemen latar, cerita singkat,
  detail tersembunyi untuk tingkat sulit). Chip palet menampilkan swatch, nama, kode HEX, dan bisa diklik untuk menyalin.
- **Galeri**: lightbox dengan tombol/panah keyboard Prev-Next, animasi slide, zoom, dan tombol menuju
  `/challenge/{id}`. Gambar yang gagal dimuat diganti placeholder (`icons/broken-image.svg`).

## Pembaruan terbaru

- **Challenge Manual** kini menjadi tab pertama (dan tab awal), dan istilah "Prompt" pada tab pembuat diganti
  "Challenge" (Challenge Manual, Challenge Cepat, Challenge Baru, Simpan Challenge).
- **Tambah Prompt** di halaman detail challenge: challenge manual bisa ditambah prompt tulisan sendiri
  (palet warna opsional); challenge otomatis bisa ditambah beberapa prompt yang melanjutkan hari terakhir
  (maksimal 31 prompt per challenge). Jumlah hari challenge ikut diperbarui di database.
- **Konfeti** saat menandai selesai dan **cat tumpah** di halaman login kini selalu tampil. Sebelumnya skrip
  berhenti diam-diam bila sistem melaporkan `prefers-reduced-motion` (mis. Windows dengan animation effects mati);
  sekarang versi statis yang memudar dipakai pada kondisi itu.
- Teks login: "Masuk untuk membuka tantangan yang lebih banyak lagi".
