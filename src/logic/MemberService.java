package logic;

import java.util.Locale;
import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.DefaultTableModel;

public class MemberService {
    private final String dbUrl;

    public static class MemberData {
        public final int id;
        public final String kodeMember;
        public final String nama;
        public final String noHp;
        public final String tanggalDaftar;
        public final String statusAktif;

        public MemberData(int id, String kodeMember, String nama, String noHp, String tanggalDaftar, String statusAktif) {
            this.id = id;
            this.kodeMember = kodeMember;
            this.nama = nama;
            this.noHp = noHp;
            this.tanggalDaftar = tanggalDaftar;
            this.statusAktif = statusAktif;
        }
    }

    public MemberService() {
        this.dbUrl = resolveDatabaseUrl();
        initTableAndSeed();
    }

    private String resolveDatabaseUrl() {
        String[] candidates = {
            "pojok_ps.db",
            "pojokps.db",
            "rental_ps.db",
            "database/pojok_ps.db",
            "db/pojok_ps.db"
        };
        for (String path : candidates) {
            File f = new File(path);
            if (f.exists() && f.isFile()) {
                return "jdbc:sqlite:" + path;
            }
        }
        File rootDir = new File(".");
        File[] files = rootDir.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".db") || name.toLowerCase(Locale.ROOT).endsWith(".sqlite"));
        if (files != null && files.length > 0) {
            return "jdbc:sqlite:" + files[0].getName();
        }
        return "jdbc:sqlite:pojok_ps.db";
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(dbUrl);
    }

    private void initTableAndSeed() {
        String sqlCreate = """
            CREATE TABLE IF NOT EXISTS members (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                kode_member TEXT UNIQUE NOT NULL,
                nama TEXT NOT NULL,
                no_hp TEXT UNIQUE NOT NULL,
                tanggal_daftar TEXT NOT NULL,
                status_aktif TEXT NOT NULL DEFAULT 'Aktif'
            )
            """;

        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute(sqlCreate);

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM members")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    seedDefaultMembers(conn);
                }
            }
        } catch (SQLException e) {
            System.err.println("Gagal inisialisasi tabel members: " + e.getMessage());
        }
    }

    private void seedDefaultMembers(Connection conn) throws SQLException {
        String sqlInsert = "INSERT OR IGNORE INTO members (kode_member, nama, no_hp, tanggal_daftar, status_aktif) VALUES (?, ?, ?, ?, ?)";
        String today = LocalDate.now().toString();
        String[][] defaults = {
            {"MBR-001", "Rizky Pratama", "081234567801", today, "Aktif"},
            {"MBR-002", "Dimas Saputra", "081234567802", today, "Aktif"},
            {"MBR-003", "Fajar Nugroho", "081234567803", today, "Aktif"},
            {"MBR-004", "Andi Wijaya", "081234567804", today, "Nonaktif"}
        };
        try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
            for (String[] row : defaults) {
                ps.setString(1, row[0]);
                ps.setString(2, row[1]);
                ps.setString(3, row[2]);
                ps.setString(4, row[3]);
                ps.setString(5, row[4]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public static String normalizeHp(String rawHp) {
        if (rawHp == null) {
            return "";
        }
        String digits = rawHp.replaceAll("[^0-9]", "");
        if (digits.startsWith("62")) {
            digits = "0" + digits.substring(2);
        }
        return digits;
    }

    public String generateKodeMember() {
        String sql = "SELECT COALESCE(MAX(id), 0) + 1 FROM members";
        try (Connection conn = connect(); Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                int nextId = rs.getInt(1);
                return String.format("MBR-%03d", nextId);
            }
        } catch (SQLException e) {
            System.err.println("Gagal generate kode member: " + e.getMessage());
        }
        return "MBR-001";
    }

    public DefaultTableModel getTabelMember(String keyword, String filterStatus) {
        DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Kode Member", "Nama Lengkap", "No. HP", "Tanggal Daftar", "Status"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        String status = filterStatus == null ? "Semua Status" : filterStatus.trim();

        StringBuilder sql = new StringBuilder("SELECT id, kode_member, nama, no_hp, tanggal_daftar, status_aktif FROM members WHERE 1=1");
        List<String> params = new ArrayList<>();

        if (!kw.isEmpty()) {
            sql.append(" AND (LOWER(kode_member) LIKE ? OR LOWER(nama) LIKE ? OR no_hp LIKE ?)");
            String pattern = "%" + kw + "%";
            String hpNorm = normalizeHp(kw);
            params.add(pattern);
            params.add(pattern);
            params.add(hpNorm.isEmpty() ? pattern : "%" + hpNorm + "%");
        }
        if (!"Semua Status".equalsIgnoreCase(status)) {
            sql.append(" AND LOWER(status_aktif) = LOWER(?)");
            params.add(status);
        }
        sql.append(" ORDER BY id DESC");

        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("kode_member"),
                        rs.getString("nama"),
                        rs.getString("no_hp"),
                        rs.getString("tanggal_daftar"),
                        rs.getString("status_aktif")
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("Gagal memuat tabel member: " + e.getMessage());
        }
        return model;
    }

    public int[] getStatistikMember() {
        int total = 0;
        int aktif = 0;
        int nonaktif = 0;
        String sql = "SELECT status_aktif, COUNT(*) AS jml FROM members GROUP BY status_aktif";
        try (Connection conn = connect(); Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String stAktif = rs.getString("status_aktif");
                int jml = rs.getInt("jml");
                total += jml;
                if ("Aktif".equalsIgnoreCase(stAktif)) {
                    aktif += jml;
                } else {
                    nonaktif += jml;
                }
            }
        } catch (SQLException e) {
            System.err.println("Gagal hitung statistik member: " + e.getMessage());
        }
        return new int[]{total, aktif, nonaktif};
    }

    public MemberData cariMemberAktifByHp(String rawHp) {
        String hp = normalizeHp(rawHp);
        if (hp.length() < 8) {
            return null;
        }

        String sql = "SELECT id, kode_member, nama, no_hp, tanggal_daftar, status_aktif FROM members WHERE no_hp = ? AND LOWER(status_aktif) = 'aktif' LIMIT 1";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hp);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new MemberData(
                        rs.getInt("id"),
                        rs.getString("kode_member"),
                        rs.getString("nama"),
                        rs.getString("no_hp"),
                        rs.getString("tanggal_daftar"),
                        rs.getString("status_aktif")
                    );
                }
            }
        } catch (SQLException e) {
            System.err.println("Gagal cek member by HP: " + e.getMessage());
        }
        return null;
    }

    public String tambahMember(String nama, String rawHp, String tanggalDaftar, String statusAktif) {
        String cleanNama = nama == null ? "" : nama.trim();
        String cleanHp = normalizeHp(rawHp);
        String cleanTgl = (tanggalDaftar == null || tanggalDaftar.isBlank()) ? LocalDate.now().toString() : tanggalDaftar.trim();
        String cleanStatus = (statusAktif == null || statusAktif.isBlank()) ? "Aktif" : statusAktif.trim();

        if (cleanNama.isEmpty()) {
            return "GAGAL: Nama member wajib diisi!";
        }
        if (cleanHp.length() < 9 || cleanHp.length() > 15) {
            return "GAGAL: Nomor HP harus 9-15 digit angka!";
        }

        String kode = generateKodeMember();
        String sql = "INSERT INTO members (kode_member, nama, no_hp, tanggal_daftar, status_aktif) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kode);
            ps.setString(2, cleanNama);
            ps.setString(3, cleanHp);
            ps.setString(4, cleanTgl);
            ps.setString(5, cleanStatus);
            ps.executeUpdate();
            return "BERHASIL: Member " + cleanNama + " (" + kode + ") berhasil didaftarkan!";
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase(Locale.ROOT).contains("unique")) {
                return "GAGAL: Nomor HP " + cleanHp + " sudah terdaftar sebagai member!";
            }
            return "GAGAL: " + e.getMessage();
        }
    }

    public String ubahMember(int id, String nama, String rawHp, String statusAktif) {
        String cleanNama = nama == null ? "" : nama.trim();
        String cleanHp = normalizeHp(rawHp);
        String cleanStatus = (statusAktif == null || statusAktif.isBlank()) ? "Aktif" : statusAktif.trim();

        if (cleanNama.isEmpty()) {
            return "GAGAL: Nama member wajib diisi!";
        }
        if (cleanHp.length() < 9 || cleanHp.length() > 15) {
            return "GAGAL: Nomor HP harus 9-15 digit angka!";
        }

        String sql = "UPDATE members SET nama = ?, no_hp = ?, status_aktif = ? WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cleanNama);
            ps.setString(2, cleanHp);
            ps.setString(3, cleanStatus);
            ps.setInt(4, id);
            int affected = ps.executeUpdate();
            if (affected > 0) {
                return "BERHASIL: Data member berhasil diperbarui!";
            }
            return "GAGAL: Data member tidak ditemukan.";
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase(Locale.ROOT).contains("unique")) {
                return "GAGAL: Nomor HP " + cleanHp + " sudah digunakan member lain!";
            }
            return "GAGAL: " + e.getMessage();
        }
    }

    public boolean hapusMember(int id) {
        String sql = "DELETE FROM members WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Gagal hapus member: " + e.getMessage());
            return false;
        }
    }
}