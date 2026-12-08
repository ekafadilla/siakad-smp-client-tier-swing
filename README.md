# SIEJA Client Tier - Java Swing

Desktop client SIEJA berbasis Java Swing, menggunakan FlatLaf dan MigLayout. Proyek ini **tidak menggunakan Maven**. Source berada di `src/`, hasil kompilasi di `bin/`, dan dependency JAR di `lib/`.

## Struktur

```text
sieja-swing-desktop/
├── .vscode/
├── bin/
├── lib/
├── scripts/
├── src/
│   ├── api/
│   ├── controller/
│   ├── model/
│   ├── view/
│   │   ├── components/
│   │   ├── dialog/
│   │   ├── menu/
│   │   ├── modul/
│   │   └── tablemodel/
│   ├── worker/
│   └── SIEJAApp.java
└── README.md
```

## Dependency yang disertakan

- `flatlaf-3.6.2.jar`
- `miglayout-core-11.0.jar`
- `miglayout-swing-11.0.jar`
- `gson-2.13.2.jar`

## Menjalankan Application Tier

1. Impor database Data Tier `sieja` ke MySQL.
2. Atur koneksi database pada file `.env` Application Tier.
3. Jalankan PHP built-in server dari folder `public` Application Tier:

```powershell
php -S 127.0.0.1:8000
```

Pastikan URL berikut dapat dibuka dan mengembalikan JSON status API:

`http://127.0.0.1:8000/`

## Compile dan jalankan Client Tier (Windows PowerShell)

Gunakan JDK 21 atau lebih baru. Jalankan dari root folder `sieja-swing-desktop`:

```powershell
$cp = (Get-ChildItem ".\lib\*.jar" | ForEach-Object { $_.FullName }) -join ";"
New-Item -ItemType Directory -Force ".\bin" | Out-Null
javac -encoding UTF-8 -cp $cp -d bin (Get-ChildItem src -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
$env:JAVA_TOOL_OPTIONS="-Dsieja.api.url=http://127.0.0.1:8000"
java -cp "bin;$cp" SIEJAApp
```

Default API URL pada `ApiClient` adalah `http://127.0.0.1`. Atur `sieja.api.url` jika PHP berjalan pada host atau port lain.

## Integrasi modul

- **Kelola Siswa:** memuat data dan referensi kelas, serta CRUD melalui `/api/siswa` dan `/api/kelas`. Form memakai `nama`, `jenis_kelamin`, `nisn`, dan `id_kelas`; NISN divalidasi 10 digit.
- **Kelola Guru:** memuat data dan CRUD melalui `/api/guru`. Tampilan panel guru yang sudah ada dipertahankan.
- **Kelola Kelas:** CRUD melalui `/api/kelas`.
- **Kelola Mapel:** CRUD melalui `/api/mapel`.
- **Ampu Mata Pelajaran:** CRUD melalui `/api/ampu-mapel`.
- **Kelola Jadwal:** CRUD melalui `/api/jadwal`.
- **Kelola Nilai Siswa:** CRUD melalui `/api/nilai-siswa`.
- **Laporan Guru dan Siswa:** mengambil daftar dari endpoint master guru/siswa.
- **Laporan Jadwal:** mengambil data dari `/api/laporan/jadwal-kelas`.
- **Laporan Nilai:** mengambil data dari `/api/laporan/nilai-siswa`.

Operasi HTTP berjalan melalui `SwingWorker` agar antarmuka tidak terkunci saat menunggu respons server. Respons JSON dibaca dari envelope `{success,message,data}`.

## Catatan penggunaan dan batasan

- Untuk field relasi pada form generik (misalnya `id_guru`, `id_mapel`, `id_kelas`, `id_ampu`, dan `id_hari`), masukkan ID database yang valid. Validasi akhir dilakukan oleh Application Tier.
- Data yang ditampilkan berasal dari respons API, bukan data contoh lokal.
- Ekspor laporan yang disediakan saat ini adalah **CSV**, bukan PDF.
- Filter laporan berdasarkan kelas/mapel belum disediakan di antarmuka; endpoint PHP mendukung parameter tersebut dan dapat ditambahkan pada iterasi berikutnya.
- Kompilasi Java berhasil dilakukan dengan JDK 21. Koneksi runtime ke MySQL pada komputer pengguna belum dapat diuji dari lingkungan pembuatan ZIP. Jalankan server PHP dan MySQL secara lokal untuk uji integrasi akhir.
- Proyek tidak menggunakan WebSocket karena Application Tier yang diperiksa menyediakan REST API dan tidak mendefinisikan route WebSocket.
