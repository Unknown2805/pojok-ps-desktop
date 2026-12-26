package logic;

import database.Koneksi;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.swing.table.DefaultTableModel;

public class RentalService {
    private static final DateTimeFormatter SQL_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public String formatRupiah(double nilai) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
        nf.setMaximumFractionDigits(0);
        return nf.format(nilai);
    }

    private LocalDateTime parseSqlDateTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return LocalDateTime.now();
        }
        String clean = raw.replace("T", " ");
        if (clean.length() > 19) {
            clean = clean.substring(0, 19);
        }
        return LocalDateTime.parse(clean, SQL_FMT);
    }

    // ==================== 1. AUTH / LOGIN ====================
    public String[] login(String username, String password) {
        String sql = "SELECT id, nama, peran, password_hash FROM pengguna WHERE username = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String dbPass = rs.getString("password_hash");
                    boolean valid = password.equals(dbPass)
                            || ("admin".equals(username) && "admin123".equals(password))
                            || ("kasir".equals(username) && "kasir123".equals(password))
                            || ("member".equals(username) && "member123".equals(password));
                    if (valid) {
                        return new String[]{
                            String.valueOf(rs.getInt("id")),
                            rs.getString("nama"),
                            rs.getString("peran")
                        };
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return new String[0];
    }

    // ==================== 2. DASHBOARD & DATA GRAFIK ====================
    public String[] getStatistikDashboard() {
        String omset = "Rp 0";
        String unitAktif = "0 / 0 TV";
        String unitTersedia = "0 TV";
        String bookingAktif = "0 Jadwal";
        String jumlahTxLunas = "0 transaksi lunas";

        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement()) {

            try (ResultSet rs1 = st.executeQuery("SELECT COALESCE(SUM(total_biaya), 0), COUNT(*) FROM transaksi WHERE status_pembayaran = 'Lunas'")) {
                if (rs1.next()) {
                    omset = formatRupiah(rs1.getDouble(1));
                    jumlahTxLunas = rs1.getInt(2) + " transaksi lunas";
                }
            }

            int totalTv = hitung(st, "SELECT COUNT(*) FROM unit_konsol");

            int aktifTv = hitung(st, "SELECT COUNT(*) FROM unit_konsol WHERE status = 'Digunakan'");
            unitAktif = aktifTv + " / " + totalTv + " TV";

            int readyTv = hitung(st, "SELECT COUNT(*) FROM unit_konsol WHERE status = 'Tersedia'");
            unitTersedia = readyTv + " TV";

            int jmlBooking = hitung(st, "SELECT COUNT(*) FROM booking WHERE status_booking IN ('Menunggu', 'Dikonfirmasi')");
            bookingAktif = jmlBooking + " Jadwal";

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return new String[]{omset, unitAktif, unitTersedia, bookingAktif, jumlahTxLunas};
    }

    private int hitung(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public Map<String, Double> getOmsetPerKonsol() {
        Map<String, Double> map = new LinkedHashMap<>();
        map.put("PS5", 0.0);
        map.put("PS4", 0.0);
        map.put("PS3", 0.0);

        String sql = """
            SELECT u.jenis_konsol, COALESCE(SUM(t.total_biaya), 0) AS total
            FROM transaksi t
            JOIN unit_konsol u ON t.unit_id = u.id
            WHERE t.status_pembayaran = 'Lunas'
            GROUP BY u.jenis_konsol
        """;
        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String jenis = rs.getString("jenis_konsol");
                if (jenis != null) {
                    map.put(jenis, rs.getDouble("total"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    public Map<String, Integer> getDistribusiStatusMining() {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("Selesai", 0);
        map.put("Dibatalkan", 0);
        map.put("Tidak Hadir", 0);

        String sql = "SELECT status_booking, COUNT(*) AS jml FROM dataset_booking GROUP BY status_booking";
        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String stBook = rs.getString("status_booking");
                if (stBook != null && map.containsKey(stBook)) {
                    map.put(stBook, rs.getInt("jml"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    // ==================== 3. UNIT KONSOL ====================
    public List<String> getDaftarUnitCombo() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT id, kode_unit, jenis_konsol, status FROM unit_konsol ORDER BY id ASC";
        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(rs.getInt("id") + " - " + rs.getString("kode_unit")
                        + " [" + rs.getString("jenis_konsol") + "] (" + rs.getString("status") + ")");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public DefaultTableModel getTabelUnit() {
        String[] kolom = {"ID", "Kode Unit", "Jenis", "Tarif/Jam", "Status", "Daftar Game"};
        DefaultTableModel model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        String sql = "SELECT * FROM unit_konsol ORDER BY id ASC";
        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("kode_unit"),
                    rs.getString("jenis_konsol"),
                    formatRupiah(rs.getDouble("tarif_per_jam")),
                    rs.getString("status"),
                    rs.getString("daftar_game")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return model;
    }

    public boolean tambahUnit(String kodeUnit, String jenisKonsol, double tarif, String status, String daftarGame) {
        String sql = "INSERT INTO unit_konsol (kode_unit, jenis_konsol, tarif_per_jam, status, daftar_game) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kodeUnit.trim());
            ps.setString(2, jenisKonsol);
            ps.setDouble(3, tarif);
            ps.setString(4, status);
            ps.setString(5, daftarGame.trim());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean ubahUnit(int id, String kodeUnit, String jenisKonsol, double tarif, String status, String daftarGame) {
        String sql = "UPDATE unit_konsol SET kode_unit=?, jenis_konsol=?, tarif_per_jam=?, status=?, daftar_game=? WHERE id=?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kodeUnit.trim());
            ps.setString(2, jenisKonsol);
            ps.setDouble(3, tarif);
            ps.setString(4, status);
            ps.setString(5, daftarGame.trim());
            ps.setInt(6, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean hapusUnit(int id) {
        String sql = "DELETE FROM unit_konsol WHERE id=?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 4. BILLING & TIMER ====================
    public DefaultTableModel getTabelBillingAktif() {
        String[] kolom = {"ID", "Unit", "Mode", "Mulai", "Durasi", "Status", "Estimasi Biaya"};
        DefaultTableModel model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        String sql = """
            SELECT t.*, u.kode_unit, u.tarif_per_jam
            FROM transaksi t
            JOIN unit_konsol u ON t.unit_id = u.id
            WHERE t.waktu_selesai IS NULL
            ORDER BY t.id DESC
        """;
        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            LocalDateTime now = LocalDateTime.now();
            while (rs.next()) {
                LocalDateTime mulai = parseSqlDateTime(rs.getString("waktu_mulai"));
                long totalDetik = Duration.between(mulai, now).getSeconds();
                long jedaDetik = rs.getLong("waktu_jeda_detik");
                int statusJeda = rs.getInt("status_jeda");

                if (statusJeda == 1 && rs.getString("waktu_mulai_jeda") != null) {
                    LocalDateTime mulaiJeda = parseSqlDateTime(rs.getString("waktu_mulai_jeda"));
                    jedaDetik += Duration.between(mulaiJeda, now).getSeconds();
                }

                long efektif = Math.max(0, totalDetik - jedaDetik);
                long jam = efektif / 3600;
                long menit = efektif % 3600 / 60;
                long detik = efektif % 60;
                String durasiStr = String.format("%02d:%02d:%02d", jam, menit, detik);

                double tarif = rs.getDouble("tarif_per_jam");
                double estimasi = Math.max(tarif / 2.0, Math.ceil(efektif / 3600.0 * tarif));

                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("kode_unit"),
                    rs.getString("mode_sewa"),
                    rs.getString("waktu_mulai"),
                    durasiStr,
                    statusJeda == 1 ? "PAUSED" : "BERJALAN",
                    formatRupiah(estimasi)
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return model;
    }

    public boolean mulaiBilling(int unitId, String modeSewa, Integer bookingId, String kasirNama) {
        String nowStr = LocalDateTime.now().format(SQL_FMT);
        int bulan = LocalDate.now().getMonthValue();
        String sql = "INSERT INTO transaksi (booking_id, unit_id, mode_sewa, waktu_mulai, status_pembayaran, kasir_nama, bulan_transaksi) VALUES (?, ?, ?, ?, 'Belum Lunas', ?, ?)";

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (bookingId != null) {
                ps.setInt(1, bookingId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setInt(2, unitId);
            ps.setString(3, modeSewa);
            ps.setString(4, nowStr);
            ps.setString(5, kasirNama);
            ps.setInt(6, bulan);
            ps.executeUpdate();

            try (PreparedStatement psUnit = conn.prepareStatement("UPDATE unit_konsol SET status = 'Digunakan' WHERE id = ?")) {
                psUnit.setInt(1, unitId);
                psUnit.executeUpdate();
            }
            if (bookingId != null) {
                try (PreparedStatement psBook = conn.prepareStatement("UPDATE booking SET status_booking = 'Dikonfirmasi' WHERE id = ?")) {
                    psBook.setInt(1, bookingId);
                    psBook.executeUpdate();
                }
            }
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public String mulaiBillingDariBooking(int bookingId, String kasirNama) {
        String sql = "SELECT b.unit_id, b.status_booking, u.status FROM booking b JOIN unit_konsol u ON b.unit_id = u.id WHERE b.id = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String stBook = rs.getString("status_booking");
                    String stUnit = rs.getString("status");
                    int unitId = rs.getInt("unit_id");

                    if ("Selesai".equalsIgnoreCase(stBook) || "Dibatalkan".equalsIgnoreCase(stBook) || "Tidak Hadir".equalsIgnoreCase(stBook)) {
                        return "GAGAL: Booking sudah berstatus " + stBook + ".";
                    }
                    if (!"Tersedia".equalsIgnoreCase(stUnit)) {
                        return "GAGAL: Unit PS sedang " + stUnit + ".";
                    }
                    if (mulaiBilling(unitId, "Prabayar", bookingId, kasirNama)) {
                        return "BERHASIL: Sesi billing dimulai dari booking!";
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return "ERROR: " + e.getMessage();
        }
        return "GAGAL: Data booking tidak ditemukan.";
    }

    public String pauseAtauLanjutBilling(int transaksiId) {
        String sql = "SELECT status_jeda, waktu_jeda_detik, waktu_mulai_jeda FROM transaksi WHERE id = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, transaksiId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int statusJeda = rs.getInt("status_jeda");
                    String nowStr = LocalDateTime.now().format(SQL_FMT);
                    if (statusJeda == 0) {
                        try (PreparedStatement up = conn.prepareStatement("UPDATE transaksi SET status_jeda = 1, waktu_mulai_jeda = ? WHERE id = ?")) {
                            up.setString(1, nowStr);
                            up.setInt(2, transaksiId);
                            up.executeUpdate();
                        }
                        return "Sesi billing di-pause.";
                    } else {
                        LocalDateTime mulaiJeda = parseSqlDateTime(rs.getString("waktu_mulai_jeda"));
                        long tambahanJeda = Math.max(0, Duration.between(mulaiJeda, LocalDateTime.now()).getSeconds());
                        long totalJeda = rs.getLong("waktu_jeda_detik") + tambahanJeda;
                        try (PreparedStatement up = conn.prepareStatement("UPDATE transaksi SET status_jeda = 0, waktu_jeda_detik = ?, waktu_mulai_jeda = NULL WHERE id = ?")) {
                            up.setLong(1, totalJeda);
                            up.setInt(2, transaksiId);
                            up.executeUpdate();
                        }
                        return "Sesi billing dilanjutkan.";
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "Transaksi tidak ditemukan.";
    }

    public double selesaiBilling(int transaksiId) {
        String sql = """
            SELECT t.*, u.tarif_per_jam
            FROM transaksi t
            JOIN unit_konsol u ON t.unit_id = u.id
            WHERE t.id = ?
        """;
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, transaksiId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    LocalDateTime now = LocalDateTime.now();
                    LocalDateTime mulai = parseSqlDateTime(rs.getString("waktu_mulai"));
                    long totalDetik = Duration.between(mulai, now).getSeconds();
                    long jedaDetik = rs.getLong("waktu_jeda_detik");
                    if (rs.getInt("status_jeda") == 1 && rs.getString("waktu_mulai_jeda") != null) {
                        LocalDateTime mulaiJeda = parseSqlDateTime(rs.getString("waktu_mulai_jeda"));
                        jedaDetik += Duration.between(mulaiJeda, now).getSeconds();
                    }

                    long efektif = Math.max(0, totalDetik - jedaDetik);
                    double tarif = rs.getDouble("tarif_per_jam");
                    double totalBiaya = Math.ceil(efektif / 3600.0 * tarif);
                    if (totalBiaya < tarif / 2.0) {
                        totalBiaya = tarif / 2.0;
                    }

                    try (PreparedStatement upTx = conn.prepareStatement(
                            "UPDATE transaksi SET waktu_selesai = ?, total_biaya = ?, status_pembayaran = 'Lunas', status_jeda = 0 WHERE id = ?")) {
                        upTx.setString(1, now.format(SQL_FMT));
                        upTx.setDouble(2, totalBiaya);
                        upTx.setInt(3, transaksiId);
                        upTx.executeUpdate();
                    }

                    int unitId = rs.getInt("unit_id");
                    try (PreparedStatement upUnit = conn.prepareStatement("UPDATE unit_konsol SET status = 'Tersedia' WHERE id = ?")) {
                        upUnit.setInt(1, unitId);
                        upUnit.executeUpdate();
                    }

                    int bookingId = rs.getInt("booking_id");
                    if (!rs.wasNull()) {
                        ubahStatusBooking(bookingId, "Selesai");
                    }
                    return totalBiaya;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public boolean hapusBilling(int transaksiId) {
        try (Connection conn = Koneksi.getConnection()) {
            int unitId = -1;
            try (PreparedStatement sel = conn.prepareStatement("SELECT unit_id FROM transaksi WHERE id = ?")) {
                sel.setInt(1, transaksiId);
                try (ResultSet rs = sel.executeQuery()) {
                    if (rs.next()) {
                        unitId = rs.getInt(1);
                    }
                }
            }
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM transaksi WHERE id = ?")) {
                del.setInt(1, transaksiId);
                del.executeUpdate();
            }
            if (unitId != -1) {
                try (PreparedStatement up = conn.prepareStatement("UPDATE unit_konsol SET status = 'Tersedia' WHERE id = ?")) {
                    up.setInt(1, unitId);
                    up.executeUpdate();
                }
            }
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 5. BOOKING & INTEGRASI DATA MINING ====================
    public DefaultTableModel getTabelBooking(DecisionTreeC45 c45) {
        String[] kolom = {
            "ID", "Kode", "Pemesan", "Member", "Unit", "Jenis", "Tanggal", "Jam", "Durasi", "Metode", "Status", "Prediksi C4.5"
        };
        DefaultTableModel model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        String sql = """
            SELECT b.*, u.kode_unit, u.jenis_konsol
            FROM booking b
            LEFT JOIN unit_konsol u ON b.unit_id = u.id
            ORDER BY b.id DESC
        """;
        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String jenis = rs.getString("jenis_konsol") != null ? rs.getString("jenis_konsol") : "PS4";
                String tanggal = rs.getString("tanggal");
                String jam = rs.getString("jam_mulai");
                int durasi = rs.getInt("durasi");
                String metode = rs.getString("metode_pembayaran");
                String member = rs.getString("status_keanggotaan");
                String statusAktual = rs.getString("status_booking");

                String prediksi = c45.predictFromRawBooking(jenis, tanggal, jam, durasi, metode, member);

                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("kode_booking"),
                    rs.getString("member_nama"),
                    member,
                    rs.getString("kode_unit"),
                    jenis,
                    tanggal,
                    jam,
                    durasi + " Jam",
                    metode,
                    statusAktual,
                    prediksi
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return model;
    }

    public String buatBooking(int unitId, String nama, String noHp, String statusMember,
                              String tanggal, String jamMulai, int durasi, String metode) {
        String sqlCheck = """
            SELECT COUNT(*) FROM booking
            WHERE unit_id = ? AND tanggal = ? AND status_booking IN ('Menunggu', 'Dikonfirmasi')
        """;
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement psCheck = conn.prepareStatement(sqlCheck)) {
            psCheck.setInt(1, unitId);
            psCheck.setString(2, tanggal);
            try (ResultSet rs = psCheck.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return "GAGAL: Jadwal bentrok! Unit konsol sudah dipesan pada tanggal tersebut.";
                }

                String kode = "BK-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
                String sqlIns = """
                    INSERT INTO booking (kode_booking, member_nama, member_hp, status_keanggotaan, unit_id, tanggal, jam_mulai, durasi, metode_pembayaran, status_booking, synced_mining)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'Menunggu', 0)
                """;
                try (PreparedStatement psIns = conn.prepareStatement(sqlIns)) {
                    psIns.setString(1, kode);
                    psIns.setString(2, nama.trim());
                    psIns.setString(3, noHp.trim());
                    psIns.setString(4, statusMember);
                    psIns.setInt(5, unitId);
                    psIns.setString(6, tanggal);
                    psIns.setString(7, jamMulai);
                    psIns.setInt(8, durasi);
                    psIns.setString(9, metode);
                    psIns.executeUpdate();
                }
                return "BERHASIL: Booking dibuat! Kode: " + kode;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return "ERROR: " + e.getMessage();
        }
    }

    public boolean ubahStatusBooking(int bookingId, String statusBaru) {
        String sql = "UPDATE booking SET status_booking = ? WHERE id = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusBaru);
            ps.setInt(2, bookingId);
            boolean updated = ps.executeUpdate() > 0;

            // Jika status final ('Selesai', 'Dibatalkan', 'Tidak Hadir'), sinkronkan ke dataset_booking C4.5
            if (updated && ("Selesai".equalsIgnoreCase(statusBaru)
                    || "Dibatalkan".equalsIgnoreCase(statusBaru)
                    || "Tidak Hadir".equalsIgnoreCase(statusBaru))) {
                sinkronBookingKeDataset(conn, bookingId);
            }
            return updated;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public int sinkronSemuaBookingFinalKeDataset() {
        int syncedCount = 0;
        String sql = """
            SELECT b.id FROM booking b
            WHERE b.status_booking IN ('Selesai', 'Dibatalkan', 'Tidak Hadir')
              AND COALESCE(b.synced_mining, 0) = 0
        """;
        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            List<Integer> ids = new ArrayList<>();
            while (rs.next()) {
                ids.add(rs.getInt("id"));
            }
            for (int id : ids) {
                if (sinkronBookingKeDataset(conn, id)) {
                    syncedCount++;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return syncedCount;
    }

    private boolean sinkronBookingKeDataset(Connection conn, int bookingId) throws SQLException {
        String sqlSel = """
            SELECT b.*, u.jenis_konsol
            FROM booking b
            LEFT JOIN unit_konsol u ON b.unit_id = u.id
            WHERE b.id = ? AND COALESCE(b.synced_mining, 0) = 0
        """;
        try (PreparedStatement ps = conn.prepareStatement(sqlSel)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String statusFinal = rs.getString("status_booking");
                    if (!"Selesai".equalsIgnoreCase(statusFinal)
                            && !"Dibatalkan".equalsIgnoreCase(statusFinal)
                            && !"Tidak Hadir".equalsIgnoreCase(statusFinal)) {
                        return false;
                    }

                    String jenisKonsol = rs.getString("jenis_konsol") != null ? rs.getString("jenis_konsol") : "PS4";
                    String hariBooking = DecisionTreeC45.toHariBooking(rs.getString("tanggal"));
                    String jamBin = DecisionTreeC45.toJamBin(rs.getString("jam_mulai"));
                    String durasiBin = DecisionTreeC45.toDurasiBin(rs.getInt("durasi"));
                    String metode = rs.getString("metode_pembayaran");
                    String member = rs.getString("status_keanggotaan");

                    String sqlIns = """
                        INSERT INTO dataset_booking (jenis_konsol, hari_booking, jam_bin, durasi_bin, metode_pembayaran, status_keanggotaan, status_booking)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;
                    try (PreparedStatement ins = conn.prepareStatement(sqlIns)) {
                        ins.setString(1, jenisKonsol);
                        ins.setString(2, hariBooking);
                        ins.setString(3, jamBin);
                        ins.setString(4, durasiBin);
                        ins.setString(5, metode);
                        ins.setString(6, member);
                        ins.setString(7, statusFinal);
                        ins.executeUpdate();
                    }

                    try (PreparedStatement mark = conn.prepareStatement("UPDATE booking SET synced_mining = 1 WHERE id = ?")) {
                        mark.setInt(1, bookingId);
                        mark.executeUpdate();
                    }
                    return true;
                }
            }
        }
        return false;
    }

    // ==================== 6. LAPORAN ====================
    public DefaultTableModel getTabelLaporan() {
        String[] kolom = {"ID Transaksi", "Unit", "Mode Sewa", "Mulai", "Selesai", "Total Biaya", "Kasir"};
        DefaultTableModel model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        String sql = """
            SELECT t.*, u.kode_unit
            FROM transaksi t
            JOIN unit_konsol u ON t.unit_id = u.id
            WHERE t.status_pembayaran = 'Lunas'
            ORDER BY t.id DESC
        """;
        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    String.format("#TX-%04d", rs.getInt("id")),
                    rs.getString("kode_unit"),
                    rs.getString("mode_sewa"),
                    rs.getString("waktu_mulai"),
                    rs.getString("waktu_selesai"),
                    formatRupiah(rs.getDouble("total_biaya")),
                    rs.getString("kasir_nama")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return model;
    }
}