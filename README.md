# Shadow Veil

Mod Fabric untuk **Minecraft Java 1.21.1** yang membawa pemain masuk ke **Mode Bayangan** di bawah tanah: tenggelam ke dalam tanah, efek layar/kabut hitam, bisa **morph** jadi makhluk bayangan, animasi khusus saat masuk & keluar dari bawah, serta **sprint dive** ke dalam tanah dengan **sistem stamina**.

## Fitur

- **Mode Bayangan (Shadow Form)** — tekan `V` saat berdiri di atas tanah. Pemain tenggelam **1 blok** ke bawah permukaan dengan animasi khusus, partikel asap/tinta, dan suara.
- **Kamera Third Person** — saat masuk Mode Bayangan dari first person, kamera otomatis pindah ke third person (belakang) supaya morph dan tubuh yang tenggelam terlihat; saat keluar otomatis kembali ke first person. Collision kamera di-skip selama shadowed.
- **Efek Kabut & Penglihatan Normal** — jarak kabut vanilla tidak diubah, hanya warnanya yang digelapkan ke hitam-ungu sehingga kabut terlihat dari atas. Tanpa vignette HUD.
- **Gerak Horizontal** — di Mode Bayangan: `WASD` bergerak menembus blok, `Ctrl` mempercepat (Shadow Sprint, stamina lebih cepat habis). Posisi tubuh selalu tepat **1 blok di bawah permukaan** kolom tempat pemain berada (tidak bisa menyelam lebih dalam).
- **Animasi Masuk & Keluar** — saat masuk pemain tenggelam 1 blok perlahan dengan easing; saat keluar pemain naik kembali ke permukaan dengan animasi terbalik.
- **Morph / Ganti Bentuk** — tekan `G` saat berada di Mode Bayangan untuk berganti wujud:
  - **Bayangan** — siluet pemain gelap transparan
  - **Kelelawar Bayangan** — model kelelawar dengan animasi kepakan sayap
  - **Laba-laba Bayangan** — model laba-laba dengan animasi kaki berjalan
  - **Enderman Bayangan** — model enderman tinggi dengan animasi berjalan
  Semua wujud dirender gelap (ungu-hitam) dan emissive agar terlihat di dalam kegelapan.
- **Sprint Dive + Stamina** — saat berlari (sprint) di permukaan dengan stamina cukup, pemain otomatis menyelam ke dalam tanah (setelah ±0,4 detik sprint). Bisa juga tekan `V` saat sprint untuk menyelam. Stamina berkurang saat menyelam, saat berada di Mode Bayangan, dan lebih cepat lagi saat menahan `Ctrl` (Shadow Sprint). Jika stamina habis, pemain otomatis terlempar keluar dari bayangan dan harus menunggu stamina pulih.
- **Perlindungan Mode Bayangan** — kebal damage (kecuali void & `/kill`), tidak bisa ditargetkan mob, tidak tenggelam/terbakar/tercekik di dalam blok, dan tidak bisa berinteraksi dengan blok/entity selama menjadi bayangan.
- **Multiplayer-friendly** — state disinkronkan lewat vanilla tracked data + payload Fabric, sehingga pemain lain juga melihat bentuk bayangan dan morph Anda (saat terlihat).

## Kontrol

| Tombol | Aksi |
|---|---|
| `V` | Masuk ke Mode Bayangan (butuh stamina ≥ 25) / Keluar dari Mode Bayangan. Saat sprint di permukaan, `V` langsung melakukan Sprint Dive. |
| `G` | Ganti bentuk morph (Bayangan → Kelelawar → Laba-laba → Enderman) saat di Mode Bayangan. |
| `Ctrl` (Sprint) | Di permukaan: otomatis Sprint Dive setelah sprint sebentar. Di Mode Bayangan: Shadow Sprint (stamina lebih cepat habis, suara detak jantung). |

Tombol bisa diubah di **Options → Controls → Shadow Veil**.

## Perintah

Semua perintah memerlukan permission level 0 (pemain biasa) dan hanya untuk pemain:

- `/shadowveil status` — lihat mode, bentuk, stamina, dan status auto dive.
- `/shadowveil enter` / `/shadowveil exit` / `/shadowveil toggle` — paksa masuk/keluar Mode Bayangan (tanpa biaya stamina).
- `/shadowveil morph <player|shadow|bat|spider|enderman>` — atur bentuk bayangan.
- `/shadowveil stamina <0-100>` — atur stamina bayangan.
- `/shadowveil auto <on|off>` — aktif/nonaktifkan sprint dive otomatis.

## Stamina

- Maksimal **100**.
- Masuk ke bayangan (termasuk Sprint Dive): **-25**.
- Di dalam bayangan: **-0,1/tick** (2/detik).
- Shadow Sprint (`Ctrl`): tambahan **-0,35/tick** (7/detik).
- Regenerasi di luar bayangan: **+0,5/tick** (10/detik).
- Stamina habis → otomatis keluar dari bayangan dan cooldown 5 detik sebelum bisa menyelam lagi.

## Build (GitHub Actions)

Repo ini tidak di-build secara lokal. Setiap `push` / `pull request` akan menjalankan workflow **build** di GitHub Actions (`.github/workflows/build.yml`) yang:

1. Checkout repo & validasi Gradle wrapper.
2. Setup JDK 25 (Microsoft OpenJDK) dengan target kompilasi Java 21.
3. Menjalankan `./gradlew build`.
4. Mengunggah hasil build ke artifact **Artifacts** (`build/libs/`).

Cara mengambil jar:

1. Buka tab **Actions** di repo GitHub.
2. Pilih workflow run terakhir yang sukses.
3. Unduh artifact **Artifacts**.
4. Ambil `shadowveil-1.0.0.jar` (bukan `-sources.jar`).
5. Masukkan ke folder `mods/` Minecraft 1.21.1 bersama **Fabric API** (`fabric-api-0.116.19+1.21.1` atau lebih baru untuk 1.21.1).

## Konfigurasi Teknis

- Minecraft `1.21.1`, Fabric Loader `0.20.1`, Fabric API `0.116.19+1.21.1`
- Yarn mappings `1.21.1+build.3`
- Java 21
- Mod ID: `shadowveil`
- Package: `com.nekotopup.shadowveil`
