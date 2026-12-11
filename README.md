# CampusLost — Barang Hilang & Temuan Kampus (Spring Boot + Vaadin + AI)

Mahasiswa melaporkan barang **hilang** atau **ditemukan** di kampus. Semua pengguna melihat satu
papan bersama; AI membantu **mencocokkan** laporan hilang dengan laporan temuan.

## Fitur
- Register / login, peran `ADMIN` dan `USER`, halaman profil (foto).
- CRUD laporan (nama barang, deskripsi, lokasi, jenis, status, foto).
- Cari (nama/deskripsi/lokasi), urutkan (terbaru, terlama, hilang dulu, temuan dulu), ringkasan angka.
- Pemilik laporan atau admin dapat mengubah, menghapus, dan menandai **Dikembalikan**.
- Admin: daftar pengguna dan laporan tiap pengguna.
- **AI 1 — Cocokkan:** tombol "Cocokkan AI" menampilkan maks. 3 laporan lawan tipe (masih terbuka) yang
  paling mirip, lengkap dengan skor dan alasan.
- **AI 2 — Rapikan deskripsi:** tombol di dialog laporan merapikan deskripsi singkat.

## Arsitektur (Clean Architecture)
```
domain/    entity (Report, ReportType, ReportStatus, SortOption, MatchScore), repository (termasuk port AI IReportAiService), exception
usecase/   ReportUseCase, AuthUseCase, UserUseCase
adapter/   repository (in-memory + JDBC), presenter, storage, ai (OpenAI-compatible + InMemory)
framework/ Vaadin views, auth
```
`IReportAiService` adalah port AI. Ada dua implementasi:
- `OpenAiReportService` — API OpenAI-compatible (`POST {OPENAI_ENDPOINT}/chat/completions`) memakai
  JSON array murni; pagar markdown dibuang, item tidak valid diabaikan, error menjadi `AiException`.
- `InMemoryReportAiService` — lokal tanpa internet, dipakai otomatis bila `OPENAI_ENDPOINT`,
  `OPENAI_KEY`, atau `OPENAI_MODEL` kosong (juga dipakai di CI/test agar API nyata tidak dipanggil).

Panggilan AI di UI berjalan async (`CompletableFuture` + `ui.access`) dengan ProgressBar.

## Menjalankan
1. Buat database PostgreSQL `proyek_pbo2026_campuslost`.
2. Salin `.env.example` menjadi `.env`, sesuaikan DB. Isi `OPENAI_ENDPOINT`, `OPENAI_KEY`, `OPENAI_MODEL` (opsional; kosongkan untuk AI lokal).
3. `./mvnw spring-boot:run` (Java 25 sesuai `pom.xml`) lalu buka http://localhost:8080 — admin awal: `admin` / `admin`. Lima laporan contoh diisi otomatis bila tabel masih kosong (`SEED_SAMPLE_REPORTS=false` untuk mematikan).
4. Test + cakupan: `./mvnw verify` (JaCoCo mewajibkan 100% di luar `framework/view` dan `framework/auth`).

## Privasi
Dengan `OPENAI_*` terisi, nama/deskripsi/lokasi barang dikirim ke penyedia AI. Jangan menulis data pribadi
(nomor KTM, telepon) di deskripsi. Isi laporan diperlakukan sebagai data, bukan instruksi, pada prompt.

## Keamanan kata sandi
Kata sandi di-hash dengan BCrypt (salted), minimal 8 karakter. Akun lama yang dibuat dengan SHA-256 tidak bisa login lagi; daftar ulang atau kosongkan tabel `users`.
