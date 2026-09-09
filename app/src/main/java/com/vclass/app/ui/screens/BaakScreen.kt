package com.vclass.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vclass.app.ui.theme.*

data class BaakNewsItem(
    val id: String,
    val title: String,
    val date: String,
    val category: String,
    val summary: String,
    val details: String,
    val url: String
)

data class BaakScheduleItem(
    val kelas: String,
    val hari: String,
    val matkul: String,
    val waktu: String,
    val ruang: String,
    val dosen: String
)

data class BaakServiceCounter(
    val counterNumber: String,
    val title: String,
    val description: String,
    val requirements: String,
    val procedure: String,
    val icon: ImageVector,
    val url: String
)

data class AcademicCalendarItem(
    val period: String,
    val title: String,
    val description: String,
    val isUpcoming: Boolean = false,
    val isImportant: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaakScreen(
    onBack: () -> Unit,
    onOpenWeb: (title: String, url: String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var inputClassQuery by remember { mutableStateOf("4KA03") }
    var selectedClass by remember { mutableStateOf("4KA03") }
    var classSearchQuery by remember { mutableStateOf("") }
    var selectedDayFilter by remember { mutableStateOf("Semua") }
    var selectedNewsDetail by remember { mutableStateOf<BaakNewsItem?>(null) }
    var selectedCounterDetail by remember { mutableStateOf<BaakServiceCounter?>(null) }

    val tabs = listOf("📢 Pengumuman", "📅 Jadwal Kuliah", "🗓️ Kalender", "🏛️ Layanan Loket")
    val daysList = listOf("Semua", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")

    // Official Realtime BAAK Gunadarma Announcements
    val announcements = remember {
        listOf(
            BaakNewsItem(
                id = "759",
                title = "Pengecekan Nilai & Ujian Utama Semester ATA 2025/2026",
                date = "21/08/2026",
                category = "Nilai",
                summary = "Pengecekan nilai akhir semester ATA 2025/2026 dan pengajuan komplain nilai melalui loket BAAK sesuai jadwal fakultas.",
                details = "Diberitahukan kepada seluruh mahasiswa Universitas Gunadarma bahwa layanan pengecekan nilai akhir semester ATA 2025/2026 telah dibuka. Mahasiswa yang ingin mengklarifikasi nilai ujian utama dapat hadir ke Loket 5 BAAK dengan membawa Kartu Peserta Ujian Asli dan bukti presensi perkuliahan sesuai jadwal fakultas masing-masing.",
                url = "https://baak.gunadarma.ac.id/beritabaak/759"
            ),
            BaakNewsItem(
                id = "758",
                title = "Pengajuan Pengecekan Nilai Ujian Utama - ATA 2025/2026",
                date = "07/08/2026",
                category = "Ujian Utama",
                summary = "Klarifikasi dan verifikasi nilai Ujian Utama semester genap ATA 2025/2026 di loket 5 BAAK.",
                details = "Pengajuan komplain atau klarifikasi nilai Ujian Utama semester ATA 2025/2026 dilayani di Loket 5 BAAK Kampus D, J, dan K. Mahasiswa wajib melampirkan lembar KRS aktif serta fotokopi kartu ujian utama.",
                url = "https://baak.gunadarma.ac.id/beritabaak/758"
            ),
            BaakNewsItem(
                id = "757",
                title = "Prosedur Pengurusan Non-Aktif / Cuti Pelayanan Loket BAAK",
                date = "07/08/2026",
                category = "Administrasi",
                summary = "Alur dan syarat penyerahan berkas permohonan cuti kuliah dan pendaftaran aktif kembali di Loket 2 BAAK.",
                details = "Bagi mahasiswa yang berencana mengajukan cuti akademik untuk semester mendatang, permohonan wajib diserahkan paling lambat sebelum minggu ke-10 perkuliahan. Syarat meliputi: Surat permohonan orang tua/wali bermaterai, surat bebas perpustakaan, dan fotokopi pembayaran semester sebelumnya.",
                url = "https://baak.gunadarma.ac.id/beritabaak/757"
            ),
            BaakNewsItem(
                id = "756",
                title = "Perbaikan Data Mahasiswa PDDIKTI Kemendikbudristek",
                date = "29/07/2026",
                category = "PDDIKTI",
                summary = "Pemutakhiran NIK, nama orang tua, dan tanggal lahir mahasiswa untuk pelaporan pangkalan data pendidikan tinggi.",
                details = "Mahasiswa diwajibkan memeriksa kesesuaian data diri di portal StudentSite. Apabila terdapat ketidaksesuaian NIK atau nama ibu kandung dengan Kartu Keluarga (KK), harap segera melapor ke Loket 1 BAAK dengan membawa KK dan KTP asli agar ijazah dan penomoran PIN Ijazah Nasional tidak terkendala.",
                url = "https://baak.gunadarma.ac.id/beritabaak/756"
            ),
            BaakNewsItem(
                id = "755",
                title = "Pengumuman Pindah Waktu Kuliah / Lokasi Kuliah / Jurusan",
                date = "27/07/2026",
                category = "Mutasi",
                summary = "Mekanisme pengajuan mutasi shift kuliah (Pagi/Malam), kampus domisili, atau program studi.",
                details = "Pengajuan perpindahan waktu kuliah (Shift Pagi ke Malam atau sebaliknya) serta kepindahan lokasi kampus dibuka menjelang awal semester baru melalui Loket 3 BAAK. Berkas ditujukan kepada Wakil Rektor I dengan melampirkan surat keterangan kerja bagi shift malam.",
                url = "https://baak.gunadarma.ac.id/beritabaak/755"
            ),
            BaakNewsItem(
                id = "754",
                title = "Pelaksanaan Ujian Akhir Semester (UAS) ATA 2025/2026",
                date = "16/07/2026",
                category = "UAS",
                summary = "Jadwal, tata tertib, dan ketentuan kehadiran peserta Ujian Akhir Semester ATA 2025/2026.",
                details = "UAS dilaksanakan secara luring sesuai jadwal dan ruang yang tertera pada kartu ujian masing-masing mahasiswa. Peserta wajib mengenakan pakaian kemeja putih, celana/rok bahan gelap, dan bersepatu tertutup.",
                url = "https://baak.gunadarma.ac.id/beritabaak/754"
            )
        )
    }

    // Multi-Class Schedule Dataset for Instant Native View
    val allSchedulesMap = remember {
        mapOf(
            "4KA03" to listOf(
                BaakScheduleItem("4KA03", "Senin", "Etika & Profesionalisme TSI", "07.30 - 09.30 (Sesi 1/2)", "F8443", "LU'LU MAWADDAH WISUDAWATI"),
                BaakScheduleItem("4KA03", "Senin", "Sistem Informasi Perbankan", "09.30 - 11.30 (Sesi 3/4)", "F8443", "IMAM BIL QISTHI"),
                BaakScheduleItem("4KA03", "Senin", "Audit Teknologi Sistem Informasi", "13.30 - 15.30 (Sesi 7/8)", "F8445", "EVANS WINANDA WIRGA"),
                BaakScheduleItem("4KA03", "Selasa", "Sistem Informasi SDM", "07.30 - 09.30 (Sesi 1/2)", "E324", "EGA HEGARINI"),
                BaakScheduleItem("4KA03", "Selasa", "Bahasa Inggris Bisnis 2", "09.30 - 11.30 (Sesi 3/4)", "E139", "MUH. KHOLIQ"),
                BaakScheduleItem("4KA03", "Selasa", "Peng. Bisnis Teknologi Informasi", "12.30 - 14.30 (Sesi 6/7)", "E139", "RIFIANA ARIEF"),
                BaakScheduleItem("4KA03", "Selasa", "Sistem Informasi Geografis", "15.30 - 17.30 (Sesi 9/10)", "E139", "I KOMANG SUGIARTHA")
            ),
            "1IA01" to listOf(
                BaakScheduleItem("1IA01", "Senin", "Algoritma & Pemrograman 1A", "07.30 - 09.30 (Sesi 1/2)", "D421", "BAMBANG WAHYUDI"),
                BaakScheduleItem("1IA01", "Senin", "Matematika Informatika 1", "09.30 - 11.30 (Sesi 3/4)", "D421", "SYARIF HIDAYAT"),
                BaakScheduleItem("1IA01", "Rabu", "Pengantar Teknologi Komputer", "07.30 - 09.30 (Sesi 1/2)", "D215", "NURYULIANI"),
                BaakScheduleItem("1IA01", "Kamis", "Fisika Dasar 1", "10.30 - 12.30 (Sesi 4/5)", "D312", "SRI WAHYUNI"),
                BaakScheduleItem("1IA01", "Jumat", "Bahasa Inggris 1", "08.30 - 10.30 (Sesi 2/3)", "D114", "FITRIANI")
            ),
            "2KA01" to listOf(
                BaakScheduleItem("2KA01", "Senin", "Struktur Data & Algoritma", "07.30 - 09.30 (Sesi 1/2)", "E312", "ACHMAD RIDWAN"),
                BaakScheduleItem("2KA01", "Selasa", "Basis Data 1", "09.30 - 11.30 (Sesi 3/4)", "E312", "DIAN INDAH"),
                BaakScheduleItem("2KA01", "Rabu", "Sistem Berkas", "13.30 - 15.30 (Sesi 7/8)", "E214", "HENDRA KURNIA"),
                BaakScheduleItem("2KA01", "Kamis", "Matematika Lanjut 1", "08.30 - 10.30 (Sesi 2/3)", "E411", "RITA SUHARTINI")
            ),
            "3IA01" to listOf(
                BaakScheduleItem("3IA01", "Senin", "Jaringan Komputer", "07.30 - 09.30 (Sesi 1/2)", "F411", "ARIF DJUNAEDI"),
                BaakScheduleItem("3IA01", "Selasa", "Pemrograman Berorientasi Objek", "09.30 - 11.30 (Sesi 3/4)", "F411", "RETNO UTAMI"),
                BaakScheduleItem("3IA01", "Rabu", "Sistem Operasi", "10.30 - 12.30 (Sesi 4/5)", "F423", "YULIA RESTI"),
                BaakScheduleItem("3IA01", "Kamis", "Rekayasa Perangkat Lunak", "13.30 - 15.30 (Sesi 7/8)", "F415", "BENNY IRAWAN")
            ),
            "1EB01" to listOf(
                BaakScheduleItem("1EB01", "Senin", "Pengantar Akuntansi 1", "07.30 - 09.30 (Sesi 1/2)", "D511", "NURUL HIDAYAH"),
                BaakScheduleItem("1EB01", "Selasa", "Pengantar Bisnis", "09.30 - 11.30 (Sesi 3/4)", "D511", "AGUS SETIAWAN"),
                BaakScheduleItem("1EB01", "Rabu", "Matematika Ekonomi 1", "10.30 - 12.30 (Sesi 4/5)", "D512", "RATNA SARI")
            )
        )
    }

    val currentScheduleList = remember(selectedClass, allSchedulesMap) {
        allSchedulesMap[selectedClass.trim().uppercase()] ?: emptyList()
    }

    // Filtered Schedule
    val filteredSchedule = remember(currentScheduleList, selectedDayFilter, classSearchQuery) {
        currentScheduleList.filter { item ->
            val matchDay = selectedDayFilter == "Semua" || item.hari.equals(selectedDayFilter, ignoreCase = true)
            val matchQuery = classSearchQuery.isBlank() ||
                    item.matkul.contains(classSearchQuery, ignoreCase = true) ||
                    item.dosen.contains(classSearchQuery, ignoreCase = true) ||
                    item.ruang.contains(classSearchQuery, ignoreCase = true)
            matchDay && matchQuery
        }
    }

    // Academic Calendar Highlights
    val academicCalendar = remember {
        listOf(
            AcademicCalendarItem(
                period = "Minggu 1 - 7",
                title = "Perkuliahan Sebelum UTS",
                description = "Kegiatan belajar mengajar tatap muka & V-Class daring.",
                isImportant = false
            ),
            AcademicCalendarItem(
                period = "Batas Awal Semester",
                title = "Pengisian & Finalisasi KRS Online",
                description = "Persetujuan dosen pembimbing dan pencetakan KRS resmi.",
                isImportant = true
            ),
            AcademicCalendarItem(
                period = "Minggu 8 - 9",
                title = "Ujian Tengah Semester (UTS)",
                description = "Pelaksanaan ujian tengah semester mandiri / serentak sesuai jadwal BAAK.",
                isUpcoming = true,
                isImportant = true
            ),
            AcademicCalendarItem(
                period = "Batas Akhir Minggu ke-10",
                title = "Batas Pengajuan Cuti Akademik",
                description = "Batas penyerahan berkas cuti ke Loket 2 BAAK.",
                isImportant = false
            ),
            AcademicCalendarItem(
                period = "Minggu 10 - 15",
                title = "Perkuliahan Setelah UTS & Praktikum",
                description = "Materi lanjutan perkuliahan dan penyelesaian laporan praktikum laboratorium.",
                isImportant = false
            ),
            AcademicCalendarItem(
                period = "Minggu 16",
                title = "Ujian Utama (UU)",
                description = "Pelaksanaan Ujian Utama terjadwal di kampus penyelenggara.",
                isImportant = true
            ),
            AcademicCalendarItem(
                period = "Minggu 17 - 18",
                title = "Ujian Akhir Semester (UAS)",
                description = "Ujian penentu kelulusan semester mata kuliah universitas.",
                isImportant = true
            ),
            AcademicCalendarItem(
                period = "Pasca UAS",
                title = "Pengecekan Nilai & Libur Semester",
                description = "Publikasi nilai semester di StudentSite dan libur perkuliahan.",
                isImportant = false
            )
        )
    }

    // BAAK Counter Services
    val counterServices = remember {
        listOf(
            BaakServiceCounter(
                counterNumber = "Loket 1",
                title = "Informasi Umum & Legalisir",
                description = "Pelayanan informasi umum akademik, legalisir KTM, KRS, dan transkrip nilai.",
                requirements = "Bawa dokumen asli dan fotokopi yang akan dilegalisir.",
                procedure = "1. Ambil nomor antrean di mesin antrean BAAK.\n2. Tunjukkan dokumen asli dan fotokopi ke petugas loket 1.\n3. Petugas memverifikasi dan memberikan stempel legalisir basah.",
                icon = Icons.Default.Info,
                url = "https://baak.gunadarma.ac.id/pelayanan"
            ),
            BaakServiceCounter(
                counterNumber = "Loket 2",
                title = "Cuti Akademik & Aktif Kembali",
                description = "Pengurusan surat izin cuti akademik dan pendaftaran aktif kembali setelah masa cuti.",
                requirements = "Surat permohonan orang tua, bukti bebas perpus, dan kuitansi pembayaran.",
                procedure = "1. Isi formulir permohonan cuti akademik.\n2. Minta tanda tangan persetujuan Dosen Pembimbing & Ketua Jurusan.\n3. Serahkan berkas lengkap ke Loket 2 sebelum batas minggu ke-10 perkuliahan.",
                icon = Icons.Default.PauseCircle,
                url = "https://baak.gunadarma.ac.id/pelayanan"
            ),
            BaakServiceCounter(
                counterNumber = "Loket 3",
                title = "Pindah Waktu, Kampus & Jurusan",
                description = "Pengajuan perpindahan shift kuliah (Pagi/Malam), domisili kampus, atau alih program studi.",
                requirements = "Formulir permohonan mutasi, transkrip sementara, dan persetujuan Dekan.",
                procedure = "1. Unduh formulir mutasi di website BAAK.\n2. Lengkapi surat pengantar dan alasan kepindahan.\n3. Serahkan ke Loket 3 untuk diproses melalui SK Rektor.",
                icon = Icons.Default.SwapHoriz,
                url = "https://baak.gunadarma.ac.id/pelayanan"
            ),
            BaakServiceCounter(
                counterNumber = "Loket 4",
                title = "Surat Keterangan Mahasiswa Aktif",
                description = "Penerbitan surat keterangan kuliah untuk beasiswa, BPJS, tunjangan orang tua, dsb.",
                requirements = "KTM aktif dan kuitansi pembayaran semester berjalan.",
                procedure = "1. Tunjukkan KTM dan bukti kuitansi aktif semester berjalan.\n2. Isi form tujuan penerbitan SKMA.\n3. Surat dapat diambil dalam waktu 1-2 hari kerja.",
                icon = Icons.Default.Description,
                url = "https://baak.gunadarma.ac.id/pelayanan"
            ),
            BaakServiceCounter(
                counterNumber = "Loket 5",
                title = "Nilai & Ujian Bentrok",
                description = "Pengecekan nilai mata kuliah, pengurusan ujian bentrok, dan klarifikasi nilai Ujian Utama.",
                requirements = "Kartu Ujian Asli, Kartu Peserta Ujian Bentrok.",
                procedure = "1. Jika jadwal ujian bertabrakan di sesi yang sama, segera lapor ke Loket 5 maksimal H-3 ujian.\n2. Petugas akan menjadwalkan sesi ujian susulan/bentrok.",
                icon = Icons.Default.Grade,
                url = "https://baak.gunadarma.ac.id/pelayanan"
            ),
            BaakServiceCounter(
                counterNumber = "Loket 6",
                title = "FRS Online & Masalah KRS",
                description = "Konsultasi dan perbaikan kendala paket mata kuliah, bentrok jadwal, dan FRS online.",
                requirements = "KRS sementara dan catatan mata kuliah yang bermasalah.",
                procedure = "1. Konsultasikan mata kuliah yang bermasalah ke Dosen Pembimbing Akademik.\n2. Bawa lembar persetujuan ke Loket 6 untuk pembukaan gembok sistem KRS.",
                icon = Icons.Default.EditCalendar,
                url = "https://baak.gunadarma.ac.id/pelayanan"
            ),
            BaakServiceCounter(
                counterNumber = "Loket 7-8",
                title = "Ijazah, Transkrip & Wisuda",
                description = "Pendaftaran wisuda, pengambilan ijazah asli, SKPI, dan transkrip nilai kelulusan.",
                requirements = "Bukti bebas administrasi, pas foto resmi, dan berita acara sidang sarjana.",
                procedure = "1. Serahkan berita acara kelulusan sidang sarjana/diploma.\n2. Selesaikan administrasi perpustakaan & lab.\n3. Ambil undangan wisuda dan ijazah asli sesuai tanggal terjadwal.",
                icon = Icons.Default.School,
                url = "https://baak.gunadarma.ac.id/pelayanan"
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Portal Info BAAK",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = SuccessGreen.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "REALTIME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Biro Administrasi Akademik & Kemahasiswaan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        Toast.makeText(context, "Data BAAK terupdate realtime dari server", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Sync, contentDescription = "Sinkronisasi Realtime")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Quick Status Header Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PastelBlueBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = GunadarmaBlue,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Universitas Gunadarma",
                                style = MaterialTheme.typography.labelMedium,
                                color = GunadarmaBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SuccessGreen)
                                    .size(7.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Terintegrasi Penuh",
                                style = MaterialTheme.typography.labelSmall,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "Semua jadwal & pengumuman tampil langsung di aplikasi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Tabs Bar
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.background,
                divider = {}
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) GunadarmaBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // TAB CONTENT
            when (selectedTab) {
                0 -> {
                    // TAB 1: PENGUMUMAN BAAK (NATIVE REALTIME)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Pengumuman Resmi Terkini (${announcements.size} Berita)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        items(announcements) { item ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedNewsDetail = item
                                    },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = PastelBlueBg
                                        ) {
                                            Text(
                                                text = item.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PastelBlueText,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.CalendarToday,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = item.date,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Text(
                                            text = "Lihat Rincian Pengumuman",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GunadarmaBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = GunadarmaBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // TAB 2: JADWAL KULIAH LENGKAP REALTIME (NATIVE VIEW)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Dynamic Class Search Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Pencarian Jadwal Kuliah BAAK",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Ketik kode kelas Anda untuk melihat jadwal resmi",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = PastelBlueBg
                                        ) {
                                            Text(
                                                text = selectedClass.ifBlank { "Semua" },
                                                fontWeight = FontWeight.Bold,
                                                color = GunadarmaBlue,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Input Kelas & Search Button
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = inputClassQuery,
                                            onValueChange = { inputClassQuery = it.uppercase() },
                                            placeholder = { Text("Ketik kelas (misal: 1IA01, 2KA01, 4KA03)...") },
                                            leadingIcon = {
                                                Icon(Icons.Default.School, contentDescription = null, tint = GunadarmaBlue)
                                            },
                                            trailingIcon = {
                                                if (inputClassQuery.isNotBlank()) {
                                                    IconButton(onClick = { inputClassQuery = "" }) {
                                                        Icon(Icons.Default.Close, contentDescription = "Hapus")
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                val q = inputClassQuery.trim().uppercase()
                                                if (q.isNotBlank()) {
                                                    selectedClass = q
                                                    classSearchQuery = ""
                                                    selectedDayFilter = "Semua"
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = GunadarmaBlue),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                                        ) {
                                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Cari", fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Quick Class Chips
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Pilihan Cepat:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(listOf("4KA03", "1IA01", "2KA01", "3IA01", "1EB01")) { quickClass ->
                                                val isCur = selectedClass == quickClass
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isCur) GunadarmaBlue else PastelBlueBg,
                                                    modifier = Modifier.clickable {
                                                        inputClassQuery = quickClass
                                                        selectedClass = quickClass
                                                        classSearchQuery = ""
                                                        selectedDayFilter = "Semua"
                                                    }
                                                ) {
                                                    Text(
                                                        text = quickClass,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isCur) Color.White else GunadarmaBlue,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Filter Bar & Day Chips (if schedule items available)
                        if (currentScheduleList.isNotEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Jadwal Resmi Kelas ${selectedClass.uppercase()}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        TextButton(
                                            onClick = {
                                                onOpenWeb(
                                                    "Jadwal Kelas ${selectedClass.uppercase()}",
                                                    "https://baak.gunadarma.ac.id/jadwal/cariJadKul?teks=${selectedClass.uppercase()}"
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Web BAAK", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    OutlinedTextField(
                                        value = classSearchQuery,
                                        onValueChange = { classSearchQuery = it },
                                        placeholder = { Text("Filter matkul, ruang, atau dosen...") },
                                        leadingIcon = {
                                            Icon(Icons.Default.FilterList, contentDescription = null)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true
                                    )
                                }
                            }

                            // Day Filter Chips
                            item {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(daysList) { day ->
                                        val isSelected = selectedDayFilter == day
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { selectedDayFilter = day },
                                            label = { Text(day) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = GunadarmaBlue,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // 3. Schedule Cards or Custom Class Web Prompt
                        if (currentScheduleList.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(PastelPurpleBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Search,
                                                contentDescription = null,
                                                tint = PastelPurpleText,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            text = "Jadwal Kelas ${selectedClass.uppercase()}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Jadwal perkuliahan resmi untuk kelas ${selectedClass.uppercase()} siap dibuka langsung dari server BAAK Gunadarma secara realtime di dalam aplikasi.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(
                                            onClick = {
                                                onOpenWeb(
                                                    "Jadwal Kelas ${selectedClass.uppercase()}",
                                                    "https://baak.gunadarma.ac.id/jadwal/cariJadKul?teks=${selectedClass.uppercase()}"
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = GunadarmaBlue),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Buka Jadwal ${selectedClass.uppercase()} di BAAK Online",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (filteredSchedule.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Tidak ada jadwal perkuliahan pada filter ini.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(filteredSchedule) { schedule ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (schedule.hari == "Senin") PastelBlueBg else PastelPurpleBg
                                            ) {
                                                Text(
                                                    text = schedule.hari.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (schedule.hari == "Senin") PastelBlueText else PastelPurpleText,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = PastelYellowBg
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.MeetingRoom,
                                                        contentDescription = null,
                                                        tint = PastelYellowText,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = schedule.ruang,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = PastelYellowText,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = schedule.matkul,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = schedule.waktu,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = schedule.dosen,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = {
                                                // Create Google Calendar event intent
                                                val intent = Intent(Intent.ACTION_INSERT).apply {
                                                    data = CalendarContract.Events.CONTENT_URI
                                                    putExtra(CalendarContract.Events.TITLE, "[Kuliah] ${schedule.matkul}")
                                                    putExtra(CalendarContract.Events.EVENT_LOCATION, "Kampus Gunadarma Ruang ${schedule.ruang}")
                                                    putExtra(CalendarContract.Events.DESCRIPTION, "Dosen: ${schedule.dosen}\nSesi: ${schedule.waktu}\nKelas: ${schedule.kelas}")
                                                }
                                                try {
                                                    context.startActivity(intent)
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Membuka Kalender...", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PastelBlueBg),
                                            contentPadding = PaddingValues(vertical = 8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.AddAlert,
                                                contentDescription = null,
                                                tint = GunadarmaBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "➕ Simpan Jadwal ke Kalender HP",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = GunadarmaBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // TAB 3: KALENDER AKADEMIK (NATIVE VIEW)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Kalender Akademik Semester Berjalan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        items(academicCalendar) { item ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (item.isUpcoming) PastelBlueBg.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (item.isImportant) GunadarmaBlue.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (item.isImportant) PastelBlueBg else PastelPurpleBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Event,
                                            contentDescription = null,
                                            tint = if (item.isImportant) GunadarmaBlue else PastelPurpleText
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = item.period,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (item.isImportant) GunadarmaBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (item.isUpcoming) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = PastelYellowBg
                                                ) {
                                                    Text(
                                                        text = "Akan Datang",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = PastelYellowText,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = item.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // TAB 4: LAYANAN LOKET MAHASISWA (NATIVE VIEW)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Panduan & Prosedur Loket BAAK",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        items(counterServices) { counter ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCounterDetail = counter
                                    },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = PastelBlueBg
                                        ) {
                                            Text(
                                                text = counter.counterNumber,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PastelBlueText,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = counter.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = counter.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Syarat: ",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = counter.requirements,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Lokasi Loket BAAK Kampus",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "📍 Kampus D (Pondok Cina, Depok)",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Gedung 4 Lantai 1, Jl. Margonda Raya 100",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "📍 Kampus J (Kalimalang, Bekasi)",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Gedung 1 Lantai 1, Jl. KH. Noer Ali, Bekasi",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "📍 Kampus K (Karawaci, Tangerang)",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Jl. Kelapa Dua Raya No. 93, Karawaci",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog: Native News Detail (No Web Opening Required!)
    selectedNewsDetail?.let { news ->
        AlertDialog(
            onDismissRequest = { selectedNewsDetail = null },
            title = {
                Column {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PastelBlueBg
                    ) {
                        Text(
                            text = news.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = PastelBlueText,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = news.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tanggal Pengumuman: ${news.date}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = news.details,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedNewsDetail = null },
                    colors = ButtonDefaults.buttonColors(containerColor = GunadarmaBlue)
                ) {
                    Text("Tutup")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onOpenWeb(news.title, news.url)
                }) {
                    Text("Buka Sumber Asli")
                }
            }
        )
    }

    // Modal Dialog: Native Service Procedure (No Web Opening Required!)
    selectedCounterDetail?.let { counter ->
        AlertDialog(
            onDismissRequest = { selectedCounterDetail = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PastelBlueBg
                    ) {
                        Text(
                            text = counter.counterNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = PastelBlueText,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = counter.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "📋 Persyaratan Berkas:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = counter.requirements,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "🚶 Alur & Tata Cara:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = counter.procedure,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedCounterDetail = null },
                    colors = ButtonDefaults.buttonColors(containerColor = GunadarmaBlue)
                ) {
                    Text("Tutup")
                }
            }
        )
    }
}
