<p align="center">
  <img src="assets/PlaysXbox.png" width="260" alt="PlaysXbox">
</p>

# PlaysXbox

Satu launcher untuk tiga console: **PS2**, **PS3**, dan **Xbox 360**.
Home berupa carousel console, tap untuk buka library game, tap game untuk langsung main lewat emulator pilihanmu.

> PlaysXbox **bukan emulator**. Ini launcher yang memanggil emulator yang sudah terinstall.
> ROM, BIOS, dan firmware **tidak disertakan**. Pakai milik sendiri yang legal.

## Fitur
- Boot video "Welcome to PlaysXbox" saat app dibuka (landscape 1920x1080, tap untuk skip; layar otomatis landscape selama boot), file di `app/src/main/res/raw/boot_intro.mp4`
- Carousel console + grid library per console
- Pilih folder ROM per console (Storage Access Framework, scan sampai 3 level subfolder)
- Pilih emulator per console dari app yang terinstall (auto-detect untuk emulator yang dikenal)
- PS2: boot langsung ke NetherSX2 lewat path ROM
- Link unduh emulator di menu ⚙ tiap console

## Emulator yang didukung

| Console | Emulator | Link |
|---|---|---|
| PS2 | NetherSX2-classic | https://github.com/Trixarian/NetherSX2-classic |
| PS3 | EmuCoreC | https://github.com/sashkinbro/EmuCoreC |
| Xbox 360 | X360 Mobile | https://github.com/Ashnar2602/X360-Mobile---OFFICIAL |

Status launch langsung: PS2 sudah ada handler khusus. PS3 dan Xbox 360 memakai Intent standar,
kalau emulatornya tidak menerima ROM dari app lain maka hanya emulatornya yang terbuka.
Kontribusi handler untuk emulator lain sangat diterima.

## Build
Butuh Android Studio (JDK 17). Buka folder ini, Sync, lalu Run.

Via command line (butuh Gradle 8.9):

```
gradle assembleDebug
```

APK ada di `app/build/outputs/apk/debug/`. GitHub Actions juga otomatis build tiap push;
ambil APK dari tab **Actions** → artifact, atau dari **Releases** kalau kamu push tag `v*`.

## Struktur
- `app/src/main/java/com/playxbox/emu/BootScreen.kt` layar boot
- `app/src/main/java/com/playxbox/emu/MainActivity.kt` Home carousel dan library
- `app/src/main/java/com/playxbox/emu/EmulatorLauncher.kt` logika launch per emulator
- `app/src/main/java/com/playxbox/emu/Console.kt` daftar console, ekstensi ROM, emulator dikenal

Boot video tiap start diatur lewat `BOOT_ONLY_FIRST_RUN` di `BootScreen.kt`. Kalau video gagal diputar, app otomatis pakai animasi cadangan.
Untuk ganti video, timpa `boot_intro.mp4` (disarankan 16:9 landscape, H.264/AAC).

## Lisensi
Kode PlaysXbox memakai lisensi [MIT](LICENSE). Emulator yang dipanggil punya lisensi masing-masing
(misalnya EmuCoreC memakai GPL-2.0) dan tidak ikut di-bundle di repo ini.

## Disclaimer
PlaysXbox tidak berafiliasi dengan Sony, Microsoft, atau pengembang emulator di atas.
PlayStation dan Xbox adalah merek dagang pemiliknya masing-masing. Ikon dan logo dibuat sendiri
dan tidak memakai logo resmi.
