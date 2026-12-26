package logic;

import database.Koneksi;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DecisionTreeC45 {

    public static class Node {
        public boolean isLeaf;
        public String attribute;
        public double gain;
        public double gainRatio;
        public String label;
        public int count;
        public Map<String, Node> children = new LinkedHashMap<>();
    }

    private static final List<String> attributes = Arrays.asList(
        "jenis_konsol", "hari_booking", "jam_bin", "durasi_bin", "metode_pembayaran", "status_keanggotaan"
    );
    private static final String target = "status_booking";
    private Node root;
    private int totalTrainingRows = 0;

    // ==================== HELPER DISKRETISASI (BINNING) ====================
    public static String toHariBooking(String tanggalStr) {
        try {
            LocalDate date = LocalDate.parse(tanggalStr.trim());
            DayOfWeek dow = date.getDayOfWeek();
            return (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) ? "Weekend" : "Weekday";
        } catch (Exception e) {
            return "Weekday";
        }
    }

    public static String toJamBin(String jamStr) {
        try {
            String[] parts = jamStr.trim().split(":");
            int hour = Integer.parseInt(parts[0]);
            if (hour >= 6 && hour < 12) {
                return "Pagi";
            }
            if (hour >= 12 && hour < 15) {
                return "Siang";
            }
            if (hour >= 15 && hour < 18) {
                return "Sore";
            }
            return "Malam";
        } catch (Exception e) {
            return "Malam";
        }
    }

    public static String toDurasiBin(int durasiJam) {
        if (durasiJam <= 1) {
            return "Singkat";
        }
        if (durasiJam <= 3) {
            return "Sedang";
        }
        return "Panjang";
    }

    // ==================== PERHITUNGAN C4.5 (ENTROPY & GAIN RATIO) ====================
    private double entropy(List<Map<String, String>> data) {
        int total = data.size();
        if (total == 0) {
            return 0;
        }

        Map<String, Integer> counts = new HashMap<>();
        for (Map<String, String> row : data) {
            String val = row.get(target);
            if (val != null) {
                counts.put(val, counts.getOrDefault(val, 0) + 1);
            }
        }

        double ent = 0.0;
        for (int c : counts.values()) {
            double p = (double) c / total;
            ent -= p * (Math.log(p) / Math.log(2));
        }
        return ent;
    }

    private double infoGain(List<Map<String, String>> data, String attr) {
        double totalEnt = entropy(data);
        int total = data.size();
        if (total == 0) {
            return 0;
        }

        Map<String, List<Map<String, String>>> splitData = new LinkedHashMap<>();
        for (Map<String, String> row : data) {
            String key = row.getOrDefault(attr, "Unknown");
            splitData.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }

        double subsetEnt = 0.0;
        for (List<Map<String, String>> sub : splitData.values()) {
            double p = (double) sub.size() / total;
            subsetEnt += p * entropy(sub);
        }
        return totalEnt - subsetEnt;
    }

    private double splitInfo(List<Map<String, String>> data, String attr) {
        int total = data.size();
        if (total == 0) {
            return 0;
        }

        Map<String, Integer> counts = new HashMap<>();
        for (Map<String, String> row : data) {
            String key = row.getOrDefault(attr, "Unknown");
            counts.put(key, counts.getOrDefault(key, 0) + 1);
        }

        double sInfo = 0.0;
        for (int c : counts.values()) {
            double p = (double) c / total;
            sInfo -= p * (Math.log(p) / Math.log(2));
        }
        return sInfo;
    }

    private String majorityClass(List<Map<String, String>> data) {
        Map<String, Integer> counts = new HashMap<>();
        for (Map<String, String> row : data) {
            String val = row.get(target);
            if (val != null) {
                counts.put(val, counts.getOrDefault(val, 0) + 1);
            }
        }
        String bestLabel = "Selesai";
        int maxCount = -1;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                bestLabel = entry.getKey();
            }
        }
        return bestLabel;
    }

    private Node buildTree(List<Map<String, String>> data, List<String> attributesLeft) {
        if (data.isEmpty()) {
            Node leaf = new Node();
            leaf.isLeaf = true;
            leaf.label = "Selesai";
            leaf.count = 0;
            return leaf;
        }

        Set<String> uniqueTargets = new HashSet<>();
        for (Map<String, String> row : data) {
            if (row.get(target) != null) {
                uniqueTargets.add(row.get(target));
            }
        }

        if (uniqueTargets.size() == 1) {
            Node leaf = new Node();
            leaf.isLeaf = true;
            leaf.label = uniqueTargets.iterator().next();
            leaf.count = data.size();
            return leaf;
        }

        if (attributesLeft.isEmpty()) {
            Node leaf = new Node();
            leaf.isLeaf = true;
            leaf.label = majorityClass(data);
            leaf.count = data.size();
            return leaf;
        }

        // Hitung Gain semua kandidat atribut
        Map<String, Double> gains = new HashMap<>();
        double sumGain = 0.0;
        for (String attr : attributesLeft) {
            double g = infoGain(data, attr);
            gains.put(attr, g);
            sumGain += g;
        }
        double avgGain = sumGain / attributesLeft.size();

        // Pilih Gain Ratio terbaik di antara atribut dengan Gain >= rata-rata (standar C4.5)
        double bestRatio = -1.0;
        double bestGain = 0.0;
        String bestAttr = null;

        for (String attr : attributesLeft) {
            double g = gains.get(attr);
            if (g <= 0 || g < avgGain - 1e-9) {
                continue;
            }
            double si = splitInfo(data, attr);
            double ratio = (si > 0) ? (g / si) : g;
            if (ratio > bestRatio) {
                bestRatio = ratio;
                bestGain = g;
                bestAttr = attr;
            }
        }

        if (bestAttr == null) {
            Node leaf = new Node();
            leaf.isLeaf = true;
            leaf.label = majorityClass(data);
            leaf.count = data.size();
            return leaf;
        }

        Node node = new Node();
        node.isLeaf = false;
        node.attribute = bestAttr;
        node.gain = Math.round(bestGain * 10000.0) / 10000.0;
        node.gainRatio = Math.round(bestRatio * 10000.0) / 10000.0;

        List<String> nextAttrs = new ArrayList<>(attributesLeft);
        nextAttrs.remove(bestAttr);

        Map<String, List<Map<String, String>>> splitData = new LinkedHashMap<>();
        for (Map<String, String> row : data) {
            String key = row.get(bestAttr);
            if (key == null) {
                key = "Unknown";
            }
            splitData.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }

        for (Map.Entry<String, List<Map<String, String>>> entry : splitData.entrySet()) {
            node.children.put(entry.getKey(), buildTree(entry.getValue(), nextAttrs));
        }

        return node;
    }

    public Node trainModel() {
        List<Map<String, String>> dataset = new ArrayList<>();
        String sql = "SELECT * FROM dataset_booking";
        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, String> row = new HashMap<>();
                for (String attr : attributes) {
                    String val = rs.getString(attr);
                    row.put(attr, val != null ? val : "Unknown");
                }
                String targetVal = rs.getString(target);
                row.put(target, targetVal != null ? targetVal : "Selesai");
                dataset.add(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        this.totalTrainingRows = dataset.size();
        this.root = buildTree(dataset, attributes);
        return this.root;
    }

    public int getTotalTrainingRows() {
        if (root == null) {
            trainModel();
        }
        return totalTrainingRows;
    }

    public String getTreeText() {
        if (root == null) {
            trainModel();
        }
        StringBuilder sb = new StringBuilder();
        renderText(root, 0, sb);
        return sb.toString();
    }

    private void renderText(Node node, int indent, StringBuilder sb) {
        if (node == null) {
            return;
        }
        String pad = "    ".repeat(indent);
        if (node.isLeaf) {
            sb.append(pad).append("└── [HASIL: ").append(node.label)
              .append("] (").append(node.count).append(" data)");
            return;
        }
        sb.append(pad).append("├── [ATRIBUT: ").append(node.attribute)
          .append("] (Gain: ").append(node.gain)
          .append(" | Ratio: ").append(node.gainRatio).append(")");
        for (Map.Entry<String, Node> entry : node.children.entrySet()) {
            sb.append(pad).append("  ├── JIKA ").append(node.attribute)
              .append(" = '").append(entry.getKey()).append("'");
            renderText(entry.getValue(), indent + 1, sb);
        }
    }

    public String predict(String jenisKonsol, String hariBooking, String jamBin,
                          String durasiBin, String metodePembayaran, String statusKeanggotaan) {
        if (root == null) {
            trainModel();
        }
        Map<String, String> sample = new HashMap<>();
        sample.put("jenis_konsol", jenisKonsol);
        sample.put("hari_booking", hariBooking);
        sample.put("jam_bin", jamBin);
        sample.put("durasi_bin", durasiBin);
        sample.put("metode_pembayaran", metodePembayaran);
        sample.put("status_keanggotaan", statusKeanggotaan);
        return predictNode(root, sample);
    }

    public String predictFromRawBooking(String jenisKonsol, String tanggal, String jamMulai,
                                        int durasiJam, String metodePembayaran, String statusKeanggotaan) {
        return predict(
            jenisKonsol,
            toHariBooking(tanggal),
            toJamBin(jamMulai),
            toDurasiBin(durasiJam),
            metodePembayaran,
            statusKeanggotaan
        );
    }

    private String predictNode(Node node, Map<String, String> sample) {
        if (node == null) {
            return "Selesai";
        }
        if (node.isLeaf) {
            return node.label;
        }
        String val = sample.get(node.attribute);
        if (val != null && node.children.containsKey(val)) {
            return predictNode(node.children.get(val), sample);
        }
        return "Selesai";
    }
}