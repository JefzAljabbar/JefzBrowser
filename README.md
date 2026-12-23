# Jefz Browser

Browser Android (Kotlin + Jetpack Compose + WebView).

## Build & rilis APK
1. Buat repo GitHub, upload seluruh isi folder ini (branch `main`).
2. Tab **Actions** -> workflow "Build & Release APK" jalan otomatis tiap push.
3. APK muncul di **Releases** (nama: `JefzBrowser-v1.0.N.apk`).

Keystore rilis (`app/jefz-release.jks`) sudah disertakan supaya APK antar-build bisa saling update.
Ganti dengan keystore sendiri bila ingin dipublikasikan luas.

## Fitur
- Tab berjejer di atas ala Opera, tab view dengan swipe-to-delete, select, clear, undo/redo, pin tab
- Downloader sendiri: multi-koneksi (4/8/16), resume, retry otomatis, foreground service
- Blokir iklan stealth: respons kosong 200 (bukan error), stub variabel/elemen pancingan, popup/tab/redirect otomatis diblokir
- Tombol menu di sebelah bintang: Download, Setting, Theme, History, Bookmark, Pin tab, Password, WhatsApp Web / Instagram / Facebook
- Tarik untuk refresh, status bar otomatis sembunyi, mode desktop penuh, warna hasil pencarian mengikuti tema
- Tema Black (accent berubah acak halus, selalu terang), Dark, White
- Password tersimpan terenkripsi (Android Keystore) + kunci layar untuk membukanya
