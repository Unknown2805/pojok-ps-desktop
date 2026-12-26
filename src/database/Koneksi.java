package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

public final class Koneksi {
    private static final String DB_URL = "jdbc:sqlite:pojok_ps.sqlite";

    private Koneksi() {
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver SQLite JDBC tidak ditemukan! Tambahkan sqlite-jdbc.jar ke Libraries.", e);
        }
        Connection conn = DriverManager.getConnection(DB_URL);
        initDatabase(conn);
        return conn;
    }

    private static void initDatabase(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS pengguna (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    password_hash TEXT NOT NULL,
                    nama TEXT NOT NULL,
                    no_hp TEXT NOT NULL,
                    peran TEXT CHECK (peran IN ('Admin', 'Kasir', 'Member')),
                    status_keanggotaan TEXT DEFAULT 'non-Member',
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
                );
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS unit_konsol (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    kode_unit TEXT UNIQUE NOT NULL,
                    jenis_konsol TEXT CHECK (jenis_konsol IN ('PS3', 'PS4', 'PS5')),
                    tarif_per_jam REAL NOT NULL,
                    status TEXT DEFAULT 'Tersedia' CHECK (status IN ('Tersedia', 'Dipesan', 'Digunakan', 'Maintenance')),
                    daftar_game TEXT
                );
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS booking (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    kode_booking TEXT UNIQUE NOT NULL,
                    member_nama TEXT NOT NULL,
                    member_hp TEXT NOT NULL,
                    status_keanggotaan TEXT DEFAULT 'non-Member',
                    unit_id INTEGER REFERENCES unit_konsol(id),
                    tanggal DATE NOT NULL,
                    jam_mulai TIME NOT NULL,
                    durasi INTEGER NOT NULL,
                    metode_pembayaran TEXT CHECK (metode_pembayaran IN ('Tunai', 'Transfer', 'QRIS')),
                    status_booking TEXT DEFAULT 'Menunggu' CHECK (status_booking IN ('Menunggu', 'Dikonfirmasi', 'Dibatalkan', 'Tidak Hadir', 'Selesai')),
                    synced_mining INTEGER DEFAULT 0,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
                );
            """);

            // Migrasi aman jika database lama belum punya kolom synced_mining
            try {
                stmt.execute("ALTER TABLE booking ADD COLUMN synced_mining INTEGER DEFAULT 0");
            } catch (SQLException ignored) {}

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS transaksi (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    booking_id INTEGER REFERENCES booking(id),
                    unit_id INTEGER REFERENCES unit_konsol(id),
                    mode_sewa TEXT CHECK (mode_sewa IN ('Prabayar', 'Pascabayar')),
                    waktu_mulai DATETIME NOT NULL,
                    waktu_selesai DATETIME,
                    waktu_jeda_detik INTEGER DEFAULT 0,
                    status_jeda INTEGER DEFAULT 0,
                    waktu_mulai_jeda DATETIME,
                    total_biaya REAL DEFAULT 0.0,
                    status_pembayaran TEXT DEFAULT 'Belum Lunas',
                    kasir_nama TEXT,
                    bulan_transaksi INTEGER DEFAULT 1
                );
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS dataset_booking (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    jenis_konsol TEXT,
                    hari_booking TEXT,
                    jam_bin TEXT,
                    durasi_bin TEXT,
                    metode_pembayaran TEXT,
                    status_keanggotaan TEXT,
                    status_booking TEXT
                );
            """);

            // Seed Pengguna
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM pengguna")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("""
                        INSERT INTO pengguna (username, password_hash, nama, no_hp, peran, status_keanggotaan) VALUES
                        ('admin', 'admin123', 'Nur Ali (Owner)', '081234567890', 'Admin', 'Member'),
                        ('kasir', 'kasir123', 'Debry Ramadhani', '081298765432', 'Kasir', 'non-Member'),
                        ('member', 'member123', 'Daniel Christian', '081311223344', 'Member', 'Member');
                    """);
                }
            }

            // Seed Unit Konsol
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM unit_konsol")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("""
                        INSERT INTO unit_konsol (kode_unit, jenis_konsol, tarif_per_jam, status, daftar_game) VALUES
                        ('TV-01 (VIP)', 'PS5', 20000, 'Tersedia', 'FC 24, GTA V, Spiderman 2, God of War'),
                        ('TV-02 (Reguler)', 'PS5', 18000, 'Tersedia', 'FC 24, eFootball 2024, Mortal Kombat 11'),
                        ('TV-03 (Reguler)', 'PS4', 12000, 'Tersedia', 'PES 2021, FIFA 23, TEKKEN 7'),
                        ('TV-04 (Reguler)', 'PS4', 12000, 'Tersedia', 'PES 2021, Need for Speed, Naruto Storm 4'),
                        ('TV-05 (Hemat)', 'PS3', 8000, 'Tersedia', 'GTA San Andreas, PES 2013, Downhill'),
                        ('TV-06 (Hemat)', 'PS3', 8000, 'Maintenance', 'Dalam Perbaikan Stik');
                    """);
                }
            }

            // Seed Transaksi Awal (agar grafik omset dashboard langsung informatif saat pertama dibuka)
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM transaksi")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    String today = LocalDate.now().toString();
                    int bulan = LocalDate.now().getMonthValue();
                    stmt.execute(String.format("""
                        INSERT INTO transaksi (unit_id, mode_sewa, waktu_mulai, waktu_selesai, total_biaya, status_pembayaran, kasir_nama, bulan_transaksi) VALUES
                        (1, 'Prabayar', '%s 13:00:00', '%s 16:00:00', 60000, 'Lunas', 'Nur Ali (Owner)', %d),
                        (2, 'Pascabayar', '%s 16:00:00', '%s 18:30:00', 45000, 'Lunas', 'Debry Ramadhani', %d),
                        (3, 'Prabayar', '%s 14:00:00', '%s 17:00:00', 36000, 'Lunas', 'Debry Ramadhani', %d),
                        (5, 'Pascabayar', '%s 10:00:00', '%s 12:00:00', 16000, 'Lunas', 'Nur Ali (Owner)', %d);
                    """, today, today, bulan, today, today, bulan, today, today, bulan, today, today, bulan));
                }
            }

            // Seed Dataset C4.5
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM dataset_booking")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("""
                        INSERT INTO dataset_booking (jenis_konsol, hari_booking, jam_bin, durasi_bin, metode_pembayaran, status_keanggotaan, status_booking) VALUES
                        ('PS5','Weekend','Malam','Sedang','QRIS','Member','Selesai'),
                        ('PS5','Weekend','Malam','Panjang','Transfer','Member','Selesai'),
                        ('PS4','Weekday','Siang','Singkat','Tunai','non-Member','Dibatalkan'),
                        ('PS3','Weekday','Pagi','Singkat','Tunai','non-Member','Tidak Hadir'),
                        ('PS5','Weekend','Sore','Sedang','QRIS','Member','Selesai'),
                        ('PS4','Weekend','Malam','Panjang','Tunai','Member','Selesai'),
                        ('PS5','Weekday','Pagi','Singkat','Transfer','non-Member','Tidak Hadir'),
                        ('PS4','Weekday','Sore','Sedang','QRIS','non-Member','Dibatalkan'),
                        ('PS3','Weekend','Siang','Sedang','Tunai','Member','Selesai'),
                        ('PS5','Weekday','Malam','Panjang','QRIS','Member','Selesai'),
                        ('PS4','Weekday','Pagi','Singkat','Tunai','non-Member','Tidak Hadir'),
                        ('PS5','Weekend','Malam','Panjang','Transfer','Member','Selesai'),
                        ('PS4','Weekend','Sore','Sedang','Tunai','non-Member','Dibatalkan'),
                        ('PS3','Weekday','Sore','Singkat','Tunai','non-Member','Selesai'),
                        ('PS5','Weekend','Siang','Sedang','QRIS','Member','Selesai'),
                        ('PS5','Weekday','Malam','Sedang','Transfer','Member','Selesai'),
                        ('PS4','Weekday','Malam','Panjang','Tunai','non-Member','Dibatalkan'),
                        ('PS3','Weekend','Pagi','Singkat','Tunai','non-Member','Tidak Hadir'),
                        ('PS5','Weekend','Malam','Sedang','QRIS','Member','Selesai'),
                        ('PS4','Weekend','Siang','Panjang','QRIS','Member','Selesai');
                    """);
                }
            }
        }
    }
}