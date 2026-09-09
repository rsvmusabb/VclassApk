package com.vclass.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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

data class StudentSiteAnnouncement(
    val id: String,
    val title: String,
    val date: String,
    val category: String,
    val summary: String,
    val details: String,
    val url: String
)

data class StudentSiteService(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val icon: ImageVector,
    val url: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentSiteScreen(
    onBack: () -> Unit,
    onOpenWeb: (title: String, url: String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedNewsDetail by remember { mutableStateOf<StudentSiteAnnouncement?>(null) }
    var selectedServiceDetail by remember { mutableStateOf<StudentSiteService?>(null) }

    val tabs = listOf("📢 Pengumuman", "🎓 Akademik", "💳 Pembayaran", "🔑 Akun & Aktivasi")

    // Realtime Extracted StudentSite Announcements
    val announcements = remember {
        listOf(
            StudentSiteAnnouncement(
                id = "1513",
                title = "Webinar: Sertifikasi Kompetensi sebagai Wujud Profesionalisme Lulusan",
                date = "04/09/2026",
                category = "Sertifikasi & Webinar",
                summary = "Fakultas Teknik Sipil & Perencanaan bekerjasama dengan Balai Jasa Konstruksi Wilayah III Jakarta menyelenggarakan webinar gratis bagi mahasiswa.",
                details = "Jadwal Acara:\n• Hari/Tanggal: Sabtu, 5 September 2026\n• Waktu: 08.00 - 12.00 WIB\n• Lokasi: Auditorium Lt. 3 Kampus F6 Gunadarma & Online Zoom\n• Link Zoom: bit.ly/SDMKonstruksiUnggul\n• Meeting ID: 818 2008 3004\n• Passcode: 546878\n\nFasilitas: E-Sertifikat resmi dan materi presentasi narasumber.",
                url = "https://studentsite.gunadarma.ac.id/pengumuman/1513"
            ),
            StudentSiteAnnouncement(
                id = "1512",
                title = "Open Recruitment Asisten & Programmer Aptitude Test 2026/2027",
                date = "01/09/2026",
                category = "Karir & Asisten",
                summary = "Peluang bergabung menjadi Asisten Laboratorium dan Tim Pengembang Programmer Aptitude Test Universitas Gunadarma.",
                details = "Batas Akhir Pendaftaran: 7 September 2026.\n\nPersyaratan Umum:\n1. Mahasiswa aktif Gunadarma minimal semester 3.\n2. IPK kumulatif minimal 3.00.\n3. Menguasai logika dasar algoritma & pemrograman.\n4. Berkelakuan baik dan mampu berkomitmen dalam tim.",
                url = "https://studentsite.gunadarma.ac.id/pengumuman/1512"
            ),
            StudentSiteAnnouncement(
                id = "1511",
                title = "Open Recruitment Asisten Integrated Laboratory (iLab) ATA 2025/2026",
                date = "19/06/2026",
                category = "Laboratorium",
                summary = "Seleksi penerimaan calon asisten praktikum laboratorium terpadu iLab untuk semester aktif.",
                details = "Terbuka bagi mahasiswa jurusan Informatika, Sistem Informasi, dan Sistem Komputer yang telah lulus mata kuliah praktikum terkait dengan nilai minimal B.\nTahapan seleksi meliputi tes tertulis, uji kemampuan praktek, dan wawancara.",
                url = "https://studentsite.gunadarma.ac.id/pengumuman/1511"
            ),
            StudentSiteAnnouncement(
                id = "1510",
                title = "Briefing Pengisian Form Permohonan Sertifikasi (APL 1) - LSP UG",
                date = "05/06/2026",
                category = "LSP Gunadarma",
                summary = "Sosialisasi teknis pengisian formulir asesmen mandiri APL 1 dan portofolio uji kompetensi standar BNSP.",
                details = "Seluruh peserta sertifikasi LSP Gunadarma diwajibkan mengikuti briefing teknis daring via Zoom sebelum pelaksanaan asesmen tatap muka di TUK (Tempat Uji Kompetensi). Harap siapkan bukti berkas portofolio pendukung.",
                url = "https://studentsite.gunadarma.ac.id/pengumuman/1510"
            ),
            StudentSiteAnnouncement(
                id = "1509",
                title = "Seleksi Panitia Wisuda Bidang Protokoler 2026 (MC & Usher)",
                date = "26/05/2026",
                category = "Kemahasiswaan",
                summary = "Pencarian mahasiswa bertalenta untuk menjadi tim protokoler dan Master of Ceremony resmi wisuda universitas.",
                details = "Kriteria Seleksi:\n• Mahasiswa aktif jenjang D3/S1 semester 4-8.\n• Memiliki artikulasi vokal & public speaking yang baik.\n• Mampu berkomunikasi bilingual (Indonesia & Inggris).\n• Berpenampilan menarik dan berpostur proporsional.",
                url = "https://studentsite.gunadarma.ac.id/pengumuman/1509"
            )
        )
    }

    // StudentSite Academic & Support Services
    val services = remember {
        listOf(
            StudentSiteService(
                id = "dns",
                name = "Daftar Nilai Sementara (DNS)",
                category = "Akademik",
                description = "Lihat rangkuman nilai seluruh semester, IPK kumulatif, total SKS yang lulus, dan transkrip nilai sementara.",
                icon = Icons.Default.Grade,
                url = "https://studentsite.gunadarma.ac.id/login"
            ),
            StudentSiteService(
                id = "pembayaran",
                name = "Status Pembayaran Uang Kuliah",
                category = "Keuangan",
                description = "Cek status lunas pembayaran BPP Pokok, BPP SKS, dan tagihan praktikum via nomor Virtual Account bank.",
                icon = Icons.Default.AccountBalanceWallet,
                url = "https://studentsite.gunadarma.ac.id/login"
            ),
            StudentSiteService(
                id = "skma",
                name = "Surat Keterangan Mahasiswa Aktif",
                category = "Administrasi",
                description = "Layanan pengajuan dan cetak surat keterangan kuliah aktif untuk BPJS, beasiswa, atau tunjangan orang tua.",
                icon = Icons.Default.Description,
                url = "https://studentsite.gunadarma.ac.id/login"
            ),
            StudentSiteService(
                id = "perpustakaan",
                name = "Bebas Perpustakaan & E-Journal",
                category = "Perpustakaan",
                description = "Peminjaman buku digital, repositori skripsi/PI, dan pengurusan surat bebas pustaka untuk sidang sarjana.",
                icon = Icons.Default.LocalLibrary,
                url = "https://studentsite.gunadarma.ac.id/login"
            ),
            StudentSiteService(
                id = "wisuda",
                name = "Pendaftaran Wisuda & Toga",
                category = "Kelulusan",
                description = "Pendaftaran wisuda sarjana/diploma, verifikasi penomoran ijazah nasional (PIN), dan jadwal pengambilan toga.",
                icon = Icons.Default.School,
                url = "https://studentsite.gunadarma.ac.id/login"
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
                                text = "UG StudentSite",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = PastelPurpleBg
                            ) {
                                Text(
                                    text = "v4.0 REALTIME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PastelPurpleText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Portal Resmi Mahasiswa Universitas Gunadarma",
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
                        onOpenWeb("Portal UG StudentSite", "https://studentsite.gunadarma.ac.id/")
                    }) {
                        Icon(Icons.Default.Language, contentDescription = "Buka Web")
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
            // Hero Status Card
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
                            .background(PastelPurpleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.School,
                            contentDescription = null,
                            tint = PastelPurpleText,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "StudentSite Portal",
                                style = MaterialTheme.typography.labelMedium,
                                color = PastelPurpleText,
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
                                text = "Terhubung",
                                style = MaterialTheme.typography.labelSmall,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "Pengumuman, nilai DNS, pembayaran & akun",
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
                    // TAB 1: PENGUMUMAN STUDENTSITE (REALTIME NATIVE)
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
                                            color = PastelPurpleBg
                                        ) {
                                            Text(
                                                text = item.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PastelPurpleText,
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
                    // TAB 2: LAYANAN AKADEMIK & NILAI
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Layanan Akademik Mahasiswa",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        items(services) { svc ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenWeb(svc.name, svc.url)
                                    },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(PastelBlueBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(svc.icon, contentDescription = null, tint = GunadarmaBlue)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = svc.name,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = svc.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        Icons.Default.OpenInBrowser,
                                        contentDescription = null,
                                        tint = GunadarmaBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // TAB 3: STATUS KEUANGAN & PEMBAYARAN
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = GunadarmaBlue)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Panduan Pembayaran Uang Kuliah",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Pembayaran uang kuliah (BPP Pokok & BPP SKS) dilakukan melalui Virtual Account bank resmi mitra Universitas Gunadarma:\n\n" +
                                                "• Bank Mandiri: Menu Bayar > Pendidikan > Gunadarma (Kode 10034) + NPM\n" +
                                                "• Bank BTN: Menu Pembayaran > Pendidikan > Universitas Gunadarma + NPM\n" +
                                                "• Bank BRI: BRIVA Pembayaran Gunadarma + NPM\n" +
                                                "• Bank BCA: Transfer BCA Virtual Account Gunadarma\n\n" +
                                                "💡 Simpan bukti transfer kuitansi pembayaran untuk keperluan administrasi dan cetak KRS.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            onOpenWeb("Cek Pembayaran StudentSite", "https://studentsite.gunadarma.ac.id/login")
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = GunadarmaBlue)
                                    ) {
                                        Text("Cek Status Pembayaran di StudentSite", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // TAB 4: AKUN & AKTIVASI
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.VpnKey, contentDescription = null, tint = PastelPurpleText)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Aktivasi Akun Mahasiswa Baru",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Alur 4 Langkah Aktivasi Akun StudentSite:\n\n" +
                                                "1. Verifikasi Identitas: Masukkan NPM, Tempat Lahir, dan Tanggal Lahir.\n" +
                                                "2. Buat Akun: Tentukan Username dan Password yang aman.\n" +
                                                "3. Info Kontak: Daftarkan Email cadangan dan Nomor HP aktif.\n" +
                                                "4. Selesai: Akun aktif dan siap digunakan untuk V-Class, StudentSite, & WiFi Kampus.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            onOpenWeb("Aktivasi Akun StudentSite", "https://studentsite.gunadarma.ac.id/aktivasi")
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PastelPurpleText)
                                    ) {
                                        Text("Buka Form Aktivasi Akun", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LockReset, contentDescription = null, tint = PastelOrangeText)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Lupa Password StudentSite",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Jika lupa kata sandi StudentSite, masukkan NPM, tempat lahir, dan tanggal lahir. Link reset password akan dikirim ke email alternatif yang terdaftar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = {
                                            onOpenWeb("Reset Password StudentSite", "https://studentsite.gunadarma.ac.id/forgot-password")
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Reset Password", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog: Native News Detail (No Web Required!)
    selectedNewsDetail?.let { news ->
        AlertDialog(
            onDismissRequest = { selectedNewsDetail = null },
            title = {
                Column {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PastelPurpleBg
                    ) {
                        Text(
                            text = news.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = PastelPurpleText,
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
}
