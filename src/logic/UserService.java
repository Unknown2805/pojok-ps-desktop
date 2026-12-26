package logic;

import java.util.Locale;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UserService {
    private final String dbUrl;
    private String idCol = "id";
    private String usernameCol = "username";
    private String passwordCol = "password";
    private String namaCol = "nama_lengkap";
    private String roleCol = "role";

    public static class UserProfile {
        public final int id;
        public final String username;
        public final String namaLengkap;
        public final String role;

        public UserProfile(int id, String username, String namaLengkap, String role) {
            this.id = id;
            this.username = username;
            this.namaLengkap = namaLengkap;
            this.role = role;
        }
    }

    public UserService() {
        this.dbUrl = resolveDatabaseUrl();
        detectOrInitUsersTable();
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

    private void detectOrInitUsersTable() {
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            Set<String> cols = new HashSet<>();
            try (ResultSet rs = st.executeQuery("PRAGMA table_info(users)")) {
                while (rs.next()) {
                    cols.add(rs.getString("name").toLowerCase(Locale.ROOT));
                }
            }

            if (cols.isEmpty()) {
                st.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT UNIQUE NOT NULL,
                        password TEXT NOT NULL,
                        nama_lengkap TEXT NOT NULL,
                        role TEXT NOT NULL
                    )
                    """);
                st.execute("""
                    INSERT OR IGNORE INTO users (username, password, nama_lengkap, role) VALUES
                    ('admin', 'admin123', 'Owner Pojok PS', 'Admin'),
                    ('kasir', 'kasir123', 'Kasir Shift 1', 'Kasir')
                    """);
                return;
            }

            if (cols.contains("id")) {
                idCol = "id";
            } else if (cols.contains("user_id")) {
                idCol = "user_id";
            }

            if (cols.contains("username")) {
                usernameCol = "username";
            } else if (cols.contains("user")) {
                usernameCol = "user";
            }

            if (cols.contains("password")) {
                passwordCol = "password";
            } else if (cols.contains("pass")) {
                passwordCol = "pass";
            } else if (cols.contains("password_hash")) {
                passwordCol = "password_hash";
            }

            if (cols.contains("nama_lengkap")) {
                namaCol = "nama_lengkap";
            } else if (cols.contains("nama")) {
                namaCol = "nama";
            } else if (cols.contains("full_name")) {
                namaCol = "full_name";
            } else {
                namaCol = null;
            }

            if (cols.contains("role")) {
                roleCol = "role";
            } else if (cols.contains("peran")) {
                roleCol = "peran";
            } else if (cols.contains("level")) {
                roleCol = "level";
            } else {
                roleCol = null;
            }

        } catch (SQLException e) {
            System.err.println("Gagal deteksi tabel users: " + e.getMessage());
        }
    }

    public UserProfile getProfilUser(String namaAtauUsername, String peran) {
        String key = namaAtauUsername == null ? "" : namaAtauUsername.trim();
        String roleFilter = peran == null ? "" : peran.trim();

        String selectNama = (namaCol != null) ? namaCol : usernameCol;
        String selectRole = (roleCol != null) ? roleCol : "'" + roleFilter.replace("'", "''") + "'";

        String baseSelect = "SELECT " + idCol + " AS uid, " + usernameCol + " AS uname, "
                + selectNama + " AS full_nama, " + selectRole + " AS urole FROM users ";

        if (!key.isEmpty() && roleCol != null && !roleFilter.isEmpty()) {
            String sqlExact = baseSelect + "WHERE (LOWER(" + selectNama + ") = LOWER(?) OR LOWER(" + usernameCol + ") = LOWER(?)) "
                    + "AND LOWER(" + roleCol + ") = LOWER(?) LIMIT 1";
            try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sqlExact)) {
                ps.setString(1, key);
                ps.setString(2, key);
                ps.setString(3, roleFilter);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return new UserProfile(
                            rs.getInt("uid"),
                            rs.getString("uname"),
                            rs.getString("full_nama"),
                            rs.getString("urole")
                        );
                    }
                }
            } catch (SQLException ignored) {}
        }

        if (!key.isEmpty()) {
            String sqlName = baseSelect + "WHERE LOWER(" + selectNama + ") = LOWER(?) OR LOWER(" + usernameCol + ") = LOWER(?) LIMIT 1";
            try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sqlName)) {
                ps.setString(1, key);
                ps.setString(2, key);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return new UserProfile(
                            rs.getInt("uid"),
                            rs.getString("uname"),
                            rs.getString("full_nama"),
                            rs.getString("urole")
                        );
                    }
                }
            } catch (SQLException ignored) {}
        }

        if (roleCol != null && !roleFilter.isEmpty()) {
            String sqlRole = baseSelect + "WHERE LOWER(" + roleCol + ") = LOWER(?) ORDER BY " + idCol + " ASC LIMIT 1";
            try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sqlRole)) {
                ps.setString(1, roleFilter);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return new UserProfile(
                            rs.getInt("uid"),
                            rs.getString("uname"),
                            rs.getString("full_nama"),
                            rs.getString("urole")
                        );
                    }
                }
            } catch (SQLException ignored) {}
        }

        return null;
    }

    public String updateProfilDanPassword(
            int userId,
            String namaBaru,
            String usernameBaru,
            String passwordLama,
            String passwordBaru,
            String konfirmasiPassword) {

        String cleanNama = namaBaru == null ? "" : namaBaru.trim();
        String cleanUser = usernameBaru == null ? "" : usernameBaru.trim();
        String oldPass = passwordLama == null ? "" : passwordLama;
        String newPass = passwordBaru == null ? "" : passwordBaru;
        String confPass = konfirmasiPassword == null ? "" : konfirmasiPassword;

        if (cleanNama.isEmpty()) {
            return "GAGAL: Nama lengkap tidak boleh kosong!";
        }
        if (cleanUser.isEmpty() || cleanUser.contains(" ")) {
            return "GAGAL: Username wajib diisi dan tidak boleh mengandung spasi!";
        }

        try (Connection conn = connect()) {
            String sqlCheckUser = "SELECT COUNT(*) FROM users WHERE LOWER(" + usernameCol + ") = LOWER(?) AND " + idCol + " <> ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlCheckUser)) {
                ps.setString(1, cleanUser);
                ps.setInt(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        return "GAGAL: Username \"" + cleanUser + "\" sudah digunakan akun lain!";
                    }
                }
            }

            String storedPass = null;
            String sqlGetPass = "SELECT " + passwordCol + " FROM users WHERE " + idCol + " = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlGetPass)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        storedPass = rs.getString(1);
                    }
                }
            }

            if (storedPass == null) {
                return "GAGAL: Data akun tidak ditemukan di database.";
            }

            boolean inginGantiPassword = !newPass.isEmpty() || !confPass.isEmpty() || !oldPass.isEmpty();
            String passwordFinalToSave = null;

            if (inginGantiPassword) {
                if (oldPass.isEmpty()) {
                    return "GAGAL: Masukkan Password Lama untuk mengganti password!";
                }
                if (!cocokkanPassword(oldPass, storedPass)) {
                    return "GAGAL: Password Lama tidak sesuai!";
                }
                if (newPass.length() < 4) {
                    return "GAGAL: Password Baru minimal 4 karakter!";
                }
                if (!newPass.equals(confPass)) {
                    return "GAGAL: Konfirmasi Password Baru tidak cocok!";
                }
                passwordFinalToSave = isSha256Hex(storedPass) ? sha256Hex(newPass) : newPass;
            }

            List<String> setClauses = new ArrayList<>();
            List<Object> params = new ArrayList<>();

            setClauses.add(usernameCol + " = ?");
            params.add(cleanUser);

            if (namaCol != null) {
                setClauses.add(namaCol + " = ?");
                params.add(cleanNama);
            }

            if (passwordFinalToSave != null) {
                setClauses.add(passwordCol + " = ?");
                params.add(passwordFinalToSave);
            }

            String sqlUpdate = "UPDATE users SET " + String.join(", ", setClauses) + " WHERE " + idCol + " = ?";
            params.add(userId);

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                int updated = ps.executeUpdate();
                if (updated > 0) {
                    return inginGantiPassword
                        ? "BERHASIL: Data pribadi dan password berhasil diperbarui!"
                        : "BERHASIL: Data pribadi akun berhasil diperbarui!";
                }
            }
            return "GAGAL: Tidak ada perubahan yang disimpan.";
        } catch (SQLException e) {
            return "GAGAL: " + e.getMessage();
        }
    }

    private boolean cocokkanPassword(String inputPlain, String storedValue) {
        if (storedValue == null) {
            return false;
        }
        return storedValue.equals(inputPlain)
                || isSha256Hex(storedValue) && storedValue.equalsIgnoreCase(sha256Hex(inputPlain));
    }

    private boolean isSha256Hex(String val) {
        return val != null && val.matches("^[0-9a-fA-F]{64}$");
    }

    private String sha256Hex(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return raw;
        }
    }
}