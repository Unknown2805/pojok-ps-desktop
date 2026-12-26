package ui;

import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import logic.DecisionTreeC45;
import logic.MemberService;
import logic.RentalService;
import logic.UserService;

public class MainFrame extends JFrame {
    private String currentNamaUser;
    private final String peranUser;
    private final RentalService service = new RentalService();
    private final MemberService memberService = new MemberService();
    private final UserService userService = new UserService();
    private final DecisionTreeC45 c45 = new DecisionTreeC45();

    // Navigation & Cards
    private CardLayout cardLayout;
    private JPanel contentCards;
    private final List<JButton> navButtons = new ArrayList<>();

    // Header
    private JLabel lblUserInfo;

    // Tab 1: Dashboard (Compact KPI + Grafik)
    private JLabel lblOmset;
    private JLabel lblOmsetSub;
    private JLabel lblUnitAktif;
    private JLabel lblUnitTersedia;
    private JLabel lblBookingAktif;
    private RevenueBarChartPanel revenueChartPanel;
    private BookingDonutChartPanel donutChartPanel;

    // Tab 2: Billing & Unit
    private JTable tblBilling;
    private JTable tblUnit;
    private JComboBox<String> cbModeSewa;

    // Tab 3: Booking (Terintegrasi Member & C4.5)
    private JTextField txtNama;
    private JTextField txtHp;
    private JTextField txtTanggal;
    private JTextField txtJam;
    private JTextField txtDurasi;
    private JComboBox<String> cbUnit;
    private JComboBox<String> cbMemberBooking;
    private JComboBox<String> cbMetode;
    private JLabel lblMemberDetectInfo;
    private JLabel lblLiveRiskPreview;
    private JTable tblBooking;
    private String lastAutoFilledMemberName = "";

    // Tab 4: Data Member
    private JLabel lblTotalMember;
    private JLabel lblMemberAktif;
    private JLabel lblMemberNonaktif;
    private JTextField txtCariMember;
    private JComboBox<String> cbFilterStatusMember;
    private JTable tblMember;

    // Tab 5: Data Mining C4.5
    private JTextArea txtPohonC45;
    private JLabel lblDatasetCount;
    private JComboBox<String> cbKonsol;
    private JComboBox<String> cbHari;
    private JComboBox<String> cbJam;
    private JComboBox<String> cbDurasi;
    private JComboBox<String> cbMetodeMining;
    private JComboBox<String> cbMember;
    private JLabel lblHasilPrediksi;
    private JLabel lblRekomendasiPrediksi;

    // Tab 6: Laporan
    private JTable tblLaporan;

    // Timer Real-Time Billing
    private Timer billingTimer;

    public MainFrame(String namaUser, String peranUser) {
        this.currentNamaUser = namaUser;
        this.peranUser = peranUser;

        UserService.UserProfile profilAwal = userService.getProfilUser(namaUser, peranUser);
        if (profilAwal != null && profilAwal.namaLengkap != null && !profilAwal.namaLengkap.isBlank()) {
            this.currentNamaUser = profilAwal.namaLengkap;
        }

        initComponents();
        service.sinkronSemuaBookingFinalKeDataset();
        c45.trainModel();
        muatSemuaData();
        mulaiTimerRealtime();
    }

    private void initComponents() {
        setTitle("POJOK PS - Sistem Informasi Rental PlayStation");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 735);
        setMinimumSize(new Dimension(1040, 670));
        setLocationRelativeTo(null);

        Image appIcon = LoginFrame.loadLogoImage();
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        JPanel root = new JPanel(new BorderLayout(12, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                GradientPaint gp = new GradientPaint(0, 0, LoginFrame.BG_CANVAS, getWidth(), getHeight(), LoginFrame.BG_CANVAS_ALT);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        // ================= TOP BAR + MODERN PILL NAVIGATION =================
        JPanel headerWrapper = new JPanel(new BorderLayout(0, 10));
        headerWrapper.setOpaque(false);

        DarkCardPanel topBar = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        topBar.setLayout(new BorderLayout());
        topBar.setBorder(new EmptyBorder(10, 18, 10, 18));

        JPanel brandBox = new JPanel();
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.X_AXIS));
        brandBox.setOpaque(false);

        ImageIcon logoNav = LoginFrame.loadLogoIcon(34, 8);
        if (logoNav != null) {
            JLabel lblLogoNav = new JLabel(logoNav);
            lblLogoNav.setAlignmentY(CENTER_ALIGNMENT);
            brandBox.add(lblLogoNav);
            brandBox.add(Box.createHorizontalStrut(10));
        }

        JLabel lblBrand = new JLabel("POJOK PS");
        lblBrand.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblBrand.setForeground(LoginFrame.TEXT_PRIMARY);
        lblBrand.setAlignmentY(CENTER_ALIGNMENT);
        brandBox.add(lblBrand);

        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        userPanel.setOpaque(false);
        lblUserInfo = new JLabel(currentNamaUser + "  •  " + peranUser);
        lblUserInfo.setForeground(LoginFrame.TEXT_SECONDARY);
        lblUserInfo.setFont(new Font("Segoe UI", Font.BOLD, 12));

        JButton btnProfil = LoginFrame.createGradientButton(
            "Profil & Password",
            new Color(51, 65, 85),
            new Color(30, 41, 59),
            LoginFrame.ACCENT_CYAN,
            10
        );
        btnProfil.addActionListener(e -> dialogEditProfil());

        JButton btnLogout = LoginFrame.createGradientButton(
            "Logout",
            new Color(220, 38, 38),
            new Color(185, 28, 28),
            Color.WHITE,
            10
        );
        btnLogout.addActionListener(e -> {
            if (billingTimer != null) {
                billingTimer.stop();
            }
            LoginFrame login = new LoginFrame();
            login.setBounds(getBounds());
            login.setVisible(true);
            dispose();
        });

        userPanel.add(lblUserInfo);
        userPanel.add(btnProfil);
        userPanel.add(btnLogout);
        topBar.add(brandBox, BorderLayout.WEST);
        topBar.add(userPanel, BorderLayout.EAST);

        // Pill Navigation Bar (6 Tab)
        DarkCardPanel navBar = new DarkCardPanel(14, new Color(17, 25, 44), new Color(14, 21, 38), LoginFrame.BORDER_SUBTLE);
        navBar.setLayout(new FlowLayout(FlowLayout.LEFT, 6, 6));
        navBar.setBorder(new EmptyBorder(2, 6, 2, 6));

        String[] tabNames = {
            "Dashboard & Grafik",
            "Billing & Unit PS",
            "Booking Jadwal",
            "Data Member",
            "Data Mining (C4.5)",
            "Laporan Transaksi"
        };

        navButtons.clear();
        for (int i = 0; i < tabNames.length; i++) {
            final int idx = i;
            JButton navBtn = createNavPillButton(tabNames[i], i == 0);
            navBtn.addActionListener(e -> switchTab(idx));
            navButtons.add(navBtn);
            navBar.add(navBtn);
        }

        headerWrapper.add(topBar, BorderLayout.NORTH);
        headerWrapper.add(navBar, BorderLayout.SOUTH);

        // ================= CONTENT CARDS =================
        cardLayout = new CardLayout();
        contentCards = new JPanel(cardLayout);
        contentCards.setOpaque(false);

        contentCards.add(buildDashboardTab(), "TAB_0");
        contentCards.add(buildBillingTab(), "TAB_1");
        contentCards.add(buildBookingTab(), "TAB_2");
        contentCards.add(buildMemberTab(), "TAB_3");
        contentCards.add(buildDataMiningTab(), "TAB_4");
        contentCards.add(buildLaporanTab(), "TAB_5");

        root.add(headerWrapper, BorderLayout.NORTH);
        root.add(contentCards, BorderLayout.CENTER);
        setContentPane(root);
    }

    // ==================== CUSTOM PANEL DENGAN CLIPPING SUDUT PRESISI ====================
    private static class DarkCardPanel extends JPanel {
        private final int radius;
        private final Color colorTop;
        private final Color colorBottom;
        private final Color borderColor;
        private Color leftAccent = null;

        public DarkCardPanel(int radius, Color colorTop, Color colorBottom, Color borderColor) {
            this.radius = radius;
            this.colorTop = colorTop;
            this.colorBottom = colorBottom;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        public void setLeftAccent(Color leftAccent) {
            this.leftAccent = leftAccent;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D.Float shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, radius, radius);

            Graphics2D gClip = (Graphics2D) g2.create();
            gClip.setClip(shape);

            GradientPaint gp = new GradientPaint(0, 0, colorTop, 0, h, colorBottom);
            gClip.setPaint(gp);
            gClip.fill(shape);

            if (leftAccent != null) {
                gClip.setColor(leftAccent);
                gClip.fillRect(0, 0, 6, h);
            }
            gClip.dispose();

            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private JButton createNavPillButton(String text, boolean isActive) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean active = Boolean.TRUE.equals(getClientProperty("active"));
                if (active) {
                    GradientPaint gp = new GradientPaint(0, 0, new Color(37, 99, 235), getWidth(), getHeight(), new Color(2, 132, 199));
                    g2.setPaint(gp);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(30, 41, 59));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.putClientProperty("active", isActive);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(isActive ? Color.WHITE : LoginFrame.TEXT_SECONDARY);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setRolloverEnabled(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(7, 12, 7, 12));
        return btn;
    }

    private void switchTab(int index) {
        for (int i = 0; i < navButtons.size(); i++) {
            JButton b = navButtons.get(i);
            boolean active = i == index;
            b.putClientProperty("active", active);
            b.setForeground(active ? Color.WHITE : LoginFrame.TEXT_SECONDARY);
            b.repaint();
        }
        cardLayout.show(contentCards, "TAB_" + index);
        muatSemuaData();
    }

    // ==================== HELPER DARK TABLE, SCROLLBAR, PASSWORD & COMBO ====================
    private void styleDarkTable(JTable table) {
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setBackground(new Color(17, 25, 44));
        table.setForeground(new Color(226, 232, 240));
        table.setGridColor(new Color(30, 41, 59));
        table.setSelectionBackground(new Color(37, 99, 235, 110));
        table.setSelectionForeground(Color.WHITE);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 32));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
                lbl.setBackground(new Color(24, 35, 60));
                lbl.setForeground(LoginFrame.ACCENT_CYAN);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lbl.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, LoginFrame.BORDER_SUBTLE),
                    new EmptyBorder(0, 10, 0, 10)
                ));
                return lbl;
            }
        });

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel, boolean hasFocus, int row, int col) {
                super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                String text = val != null ? val.toString() : "";

                if (isSel) {
                    setBackground(new Color(37, 99, 235, 120));
                    setForeground(Color.WHITE);
                } else {
                    setBackground(row % 2 == 0 ? new Color(17, 25, 44) : new Color(21, 31, 54));
                    setForeground(new Color(226, 232, 240));
                }

                if ("Selesai".equalsIgnoreCase(text) || "Tersedia".equalsIgnoreCase(text)
                        || "BERJALAN".equalsIgnoreCase(text) || "Aktif".equalsIgnoreCase(text)) {
                    setForeground(new Color(52, 211, 153));
                    setFont(getFont().deriveFont(Font.BOLD));
                } else if ("Dibatalkan".equalsIgnoreCase(text) || "Maintenance".equalsIgnoreCase(text)
                        || "Nonaktif".equalsIgnoreCase(text)) {
                    setForeground(new Color(248, 113, 113));
                    setFont(getFont().deriveFont(Font.BOLD));
                } else if ("Tidak Hadir".equalsIgnoreCase(text) || "PAUSED".equalsIgnoreCase(text)
                        || "Menunggu".equalsIgnoreCase(text)) {
                    setForeground(new Color(251, 191, 36));
                    setFont(getFont().deriveFont(Font.BOLD));
                } else if ("Digunakan".equalsIgnoreCase(text) || "Dikonfirmasi".equalsIgnoreCase(text)
                        || "Member".equalsIgnoreCase(text)) {
                    setForeground(LoginFrame.ACCENT_CYAN);
                    setFont(getFont().deriveFont(Font.BOLD));
                }
                return this;
            }
        });
    }

    private JScrollPane wrapDarkScroll(Component comp) {
        JScrollPane sp = new JScrollPane(comp);
        sp.setBorder(BorderFactory.createLineBorder(LoginFrame.BORDER_SUBTLE, 1));
        sp.getViewport().setBackground(new Color(17, 25, 44));
        sp.setBackground(new Color(17, 25, 44));
        styleDarkScrollBars(sp);
        return sp;
    }

    private void styleDarkScrollBars(JScrollPane sp) {
        sp.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new DarkScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 8));
        JPanel corner = new JPanel();
        corner.setBackground(new Color(17, 25, 44));
        sp.setCorner(JScrollPane.LOWER_RIGHT_CORNER, corner);
    }

    private static final class DarkScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            this.trackColor = new Color(13, 20, 36);
            this.thumbColor = new Color(51, 65, 85);
            this.thumbHighlightColor = new Color(71, 85, 105);
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return createZeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return createZeroButton();
        }

        private JButton createZeroButton() {
            JButton btn = new JButton();
            btn.setPreferredSize(new Dimension(0, 0));
            btn.setMinimumSize(new Dimension(0, 0));
            btn.setMaximumSize(new Dimension(0, 0));
            return btn;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            g.setColor(trackColor);
            g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging || isThumbRollover() ? new Color(71, 85, 105) : thumbColor);
            g2.fillRoundRect(thumbBounds.x + 1, thumbBounds.y + 1, thumbBounds.width - 2, thumbBounds.height - 2, 8, 8);
            g2.dispose();
        }
    }

    private void styleDarkCombo(JComboBox<String> combo) {
        LoginFrame.styleDarkComboBox(combo, 32);
    }

    private JPasswordField createDarkPasswordField(int height) {
        JPasswordField pf = new JPasswordField() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(12, 19, 34));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }

            @Override
            protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hasFocus() ? LoginFrame.ACCENT_CYAN : LoginFrame.BORDER_INPUT);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }
        };
        pf.setOpaque(false);
        pf.setForeground(LoginFrame.TEXT_PRIMARY);
        pf.setCaretColor(LoginFrame.ACCENT_CYAN);
        pf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        pf.setBorder(new EmptyBorder(4, 10, 4, 10));
        pf.setPreferredSize(new Dimension(320, height));
        return pf;
    }

    private JLabel makeFormLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(new Color(203, 213, 225));
        return lbl;
    }

    // ==================== TAB 1: DASHBOARD (KPI PROPORTIONAL + GRAFIK) ====================
    private JPanel buildDashboardTab() {
        JPanel panel = new JPanel(new BorderLayout(14, 14));
        panel.setOpaque(false);

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiRow.setOpaque(false);
        kpiRow.setPreferredSize(new Dimension(0, 96));

        lblOmset = buatCompactKpiCard(kpiRow, "TOTAL OMSET (LUNAS)", "Rp 0", new Color(16, 185, 129), true);
        lblUnitAktif = buatCompactKpiCard(kpiRow, "UNIT SEDANG DIPAKAI", "0 / 0 TV", new Color(56, 189, 248), false);
        lblUnitTersedia = buatCompactKpiCard(kpiRow, "UNIT READY", "0 TV", new Color(139, 92, 246), false);
        lblBookingAktif = buatCompactKpiCard(kpiRow, "BOOKING AKTIF", "0 Jadwal", new Color(245, 158, 11), false);

        JPanel chartsGrid = new JPanel(new GridBagLayout());
        chartsGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        DarkCardPanel leftChartCard = new DarkCardPanel(18, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        leftChartCard.setLayout(new BorderLayout(0, 8));
        leftChartCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel leftChartHeader = new JPanel(new BorderLayout());
        leftChartHeader.setOpaque(false);
        JLabel lblChart1 = new JLabel("Grafik Pendapatan per Jenis Konsol");
        lblChart1.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblChart1.setForeground(LoginFrame.TEXT_PRIMARY);
        JLabel lblChart1Sub = new JLabel("Akumulasi transaksi berstatus Lunas");
        lblChart1Sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblChart1Sub.setForeground(LoginFrame.TEXT_SECONDARY);
        leftChartHeader.add(lblChart1, BorderLayout.WEST);
        leftChartHeader.add(lblChart1Sub, BorderLayout.EAST);

        revenueChartPanel = new RevenueBarChartPanel();
        leftChartCard.add(leftChartHeader, BorderLayout.NORTH);
        leftChartCard.add(revenueChartPanel, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.58;
        gbc.insets = new Insets(0, 0, 0, 7);
        chartsGrid.add(leftChartCard, gbc);

        DarkCardPanel rightChartCard = new DarkCardPanel(18, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        rightChartCard.setLayout(new BorderLayout(0, 8));
        rightChartCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel rightChartHeader = new JPanel(new BorderLayout());
        rightChartHeader.setOpaque(false);
        JLabel lblChart2 = new JLabel("Rasio Status Booking (C4.5)");
        lblChart2.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblChart2.setForeground(LoginFrame.TEXT_PRIMARY);
        JLabel lblChart2Sub = new JLabel("Dataset + Booking Selesai");
        lblChart2Sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblChart2Sub.setForeground(LoginFrame.TEXT_SECONDARY);
        rightChartHeader.add(lblChart2, BorderLayout.WEST);
        rightChartHeader.add(lblChart2Sub, BorderLayout.EAST);

        donutChartPanel = new BookingDonutChartPanel();
        rightChartCard.add(rightChartHeader, BorderLayout.NORTH);
        rightChartCard.add(donutChartPanel, BorderLayout.CENTER);

        gbc.gridx = 1;
        gbc.weightx = 0.42;
        gbc.insets = new Insets(0, 7, 0, 0);
        chartsGrid.add(rightChartCard, gbc);

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bottomBar.setOpaque(false);
        JButton btnRefresh = LoginFrame.createGradientButton(
            "Refresh Statistik & Grafik",
            new Color(37, 99, 235),
            new Color(2, 132, 199),
            Color.WHITE,
            10
        );
        btnRefresh.addActionListener(e -> refreshDashboard());
        bottomBar.add(btnRefresh);

        panel.add(kpiRow, BorderLayout.NORTH);
        panel.add(chartsGrid, BorderLayout.CENTER);
        panel.add(bottomBar, BorderLayout.SOUTH);
        return panel;
    }

    private JLabel buatCompactKpiCard(JPanel parent, String judul, String nilaiAwal, Color accent, boolean withSub) {
        DarkCardPanel card = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        card.setLeftAccent(accent);
        card.setLayout(new BorderLayout(0, 4));
        card.setBorder(new EmptyBorder(12, 18, 12, 16));

        JLabel lblTitle = new JLabel(judul);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTitle.setForeground(LoginFrame.TEXT_SECONDARY);

        JLabel lblVal = new JLabel(nilaiAwal);
        lblVal.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblVal.setForeground(LoginFrame.TEXT_PRIMARY);

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(lblVal, BorderLayout.CENTER);

        if (withSub) {
            lblOmsetSub = new JLabel("0 transaksi lunas");
            lblOmsetSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblOmsetSub.setForeground(accent);
            card.add(lblOmsetSub, BorderLayout.SOUTH);
        }

        parent.add(card);
        return lblVal;
    }

    // ==================== CUSTOM JAVA2D CHARTS ====================
    private static class RevenueBarChartPanel extends JPanel {
        private Map<String, Double> data = new LinkedHashMap<>();

        public RevenueBarChartPanel() {
            setOpaque(false);
        }

        public void setData(Map<String, Double> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int padLeft = 68;
            int padRight = 24;
            int padTop = 28;
            int padBottom = 42;

            int chartW = Math.max(100, w - padLeft - padRight);
            int chartH = Math.max(80, h - padTop - padBottom);

            double maxVal = 10000;
            for (double v : data.values()) {
                if (v > maxVal) {
                    maxVal = v;
                }
            }
            maxVal = Math.ceil(maxVal / 20000.0) * 20000.0;

            NumberFormat nf = NumberFormat.getCompactNumberInstance(Locale.forLanguageTag("id-ID"), NumberFormat.Style.SHORT);

            int steps = 4;
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            for (int i = 0; i <= steps; i++) {
                int y = padTop + chartH - (int) (chartH * i / (double) steps);
                g2.setColor(new Color(30, 41, 59));
                g2.drawLine(padLeft, y, padLeft + chartW, y);

                double tickVal = maxVal * i / steps;
                g2.setColor(LoginFrame.TEXT_MUTED);
                String label = "Rp " + nf.format(tickVal);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(label, padLeft - fm.stringWidth(label) - 8, y + 4);
            }

            if (data.isEmpty()) {
                g2.dispose();
                return;
            }

            Color[][] barColors = {
                {new Color(56, 189, 248), new Color(37, 99, 235)},
                {new Color(167, 139, 250), new Color(109, 40, 217)},
                {new Color(52, 211, 153), new Color(5, 150, 105)}
            };

            int count = data.size();
            int slotW = chartW / count;
            int barW = Math.min(72, slotW - 36);
            int idx = 0;

            NumberFormat rpFmt = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
            rpFmt.setMaximumFractionDigits(0);

            for (Map.Entry<String, Double> entry : data.entrySet()) {
                double val = entry.getValue();
                int barH = (int) Math.round(val / maxVal * chartH);
                int x = padLeft + idx * slotW + (slotW - barW) / 2;
                int y = padTop + chartH - barH;

                Color[] pair = barColors[idx % barColors.length];
                if (barH > 0) {
                    GradientPaint gp = new GradientPaint(x, y, pair[0], x, y + barH, pair[1]);
                    g2.setPaint(gp);
                    g2.fillRoundRect(x, y, barW, barH, 12, 12);
                }

                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                g2.setColor(LoginFrame.TEXT_PRIMARY);
                String valText = rpFmt.format(val);
                int textW = g2.getFontMetrics().stringWidth(valText);
                g2.drawString(valText, x + (barW - textW) / 2, Math.max(16, y - 7));

                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.setColor(LoginFrame.TEXT_SECONDARY);
                String keyText = entry.getKey();
                int keyW = g2.getFontMetrics().stringWidth(keyText);
                g2.drawString(keyText, x + (barW - keyW) / 2, padTop + chartH + 22);

                idx++;
            }
            g2.dispose();
        }
    }

    private static class BookingDonutChartPanel extends JPanel {
        private Map<String, Integer> data = new LinkedHashMap<>();

        public BookingDonutChartPanel() {
            setOpaque(false);
        }

        public void setData(Map<String, Integer> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int total = 0;
            for (int v : data.values()) {
                total += v;
            }

            int w = getWidth();
            int h = getHeight();
            int diameter = Math.min(w - 175, h - 30);
            diameter = Math.max(110, Math.min(185, diameter));

            int cx = 18 + diameter / 2;
            int cy = h / 2;
            int x = cx - diameter / 2;
            int y = cy - diameter / 2;

            Color[] sliceColors = {
                new Color(16, 185, 129),
                new Color(239, 68, 68),
                new Color(245, 158, 11)
            };

            if (total == 0) {
                g2.setColor(new Color(30, 41, 59));
                g2.fillOval(x, y, diameter, diameter);
            } else {
                double startAngle = 90.0;
                int idx = 0;
                for (Map.Entry<String, Integer> entry : data.entrySet()) {
                    double angle = entry.getValue() * 360.0 / total;
                    g2.setColor(sliceColors[idx % sliceColors.length]);
                    g2.fill(new Arc2D.Double(x, y, diameter, diameter, startAngle, -angle, Arc2D.PIE));
                    startAngle -= angle;
                    idx++;
                }
            }

            int hole = (int) (diameter * 0.58);
            g2.setColor(LoginFrame.BG_CARD);
            g2.fillOval(cx - hole / 2, cy - hole / 2, hole, hole);

            g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
            g2.setColor(LoginFrame.TEXT_PRIMARY);
            String totStr = String.valueOf(total);
            int tw = g2.getFontMetrics().stringWidth(totStr);
            g2.drawString(totStr, cx - tw / 2, cy + 2);

            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            g2.setColor(LoginFrame.TEXT_SECONDARY);
            String subStr = "Data";
            int sw = g2.getFontMetrics().stringWidth(subStr);
            g2.drawString(subStr, cx - sw / 2, cy + 16);

            int legX = x + diameter + 22;
            int legY = cy - 42;
            int idx = 0;
            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                Color col = sliceColors[idx % sliceColors.length];
                g2.setColor(col);
                g2.fillRoundRect(legX, legY, 12, 12, 4, 4);

                int pct = total > 0 ? (int) Math.round(entry.getValue() * 100.0 / total) : 0;
                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.setColor(LoginFrame.TEXT_PRIMARY);
                g2.drawString(entry.getKey(), legX + 18, legY + 10);

                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                g2.setColor(LoginFrame.TEXT_SECONDARY);
                g2.drawString(entry.getValue() + " data (" + pct + "%)", legX + 18, legY + 24);

                legY += 36;
                idx++;
            }

            g2.dispose();
        }
    }

    // ==================== TAB 2: BILLING & UNIT ====================
    private JPanel buildBillingTab() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 12, 12));
        panel.setOpaque(false);

        DarkCardPanel topBilling = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        topBilling.setLayout(new BorderLayout(8, 8));
        topBilling.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel lblTopTitle = new JLabel("Sesi Billing Berjalan (Real-Time Timer)");
        lblTopTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTopTitle.setForeground(LoginFrame.ACCENT_CYAN);
        topBilling.add(lblTopTitle, BorderLayout.NORTH);

        tblBilling = new JTable();
        styleDarkTable(tblBilling);
        topBilling.add(wrapDarkScroll(tblBilling), BorderLayout.CENTER);

        JPanel barAksiBilling = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        barAksiBilling.setOpaque(false);

        JButton btnPause = LoginFrame.createGradientButton("Pause / Lanjut", new Color(245, 158, 11), new Color(217, 119, 6), Color.WHITE, 9);
        JButton btnSelesai = LoginFrame.createGradientButton("Selesai & Bayar", new Color(16, 185, 129), new Color(5, 150, 105), Color.WHITE, 9);
        JButton btnHapusBilling = LoginFrame.createGradientButton("Batalkan Sesi", new Color(220, 38, 38), new Color(185, 28, 28), Color.WHITE, 9);

        btnPause.addActionListener(e -> aksiPauseBilling());
        btnSelesai.addActionListener(e -> aksiSelesaiBilling());
        btnHapusBilling.addActionListener(e -> aksiHapusBilling());

        barAksiBilling.add(btnPause);
        barAksiBilling.add(btnSelesai);
        barAksiBilling.add(btnHapusBilling);
        topBilling.add(barAksiBilling, BorderLayout.SOUTH);

        DarkCardPanel bottomUnit = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        bottomUnit.setLayout(new BorderLayout(8, 8));
        bottomUnit.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel lblBotTitle = new JLabel("Daftar Unit Konsol PlayStation");
        lblBotTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblBotTitle.setForeground(LoginFrame.ACCENT_CYAN);
        bottomUnit.add(lblBotTitle, BorderLayout.NORTH);

        tblUnit = new JTable();
        styleDarkTable(tblUnit);
        bottomUnit.add(wrapDarkScroll(tblUnit), BorderLayout.CENTER);

        JPanel barAksiUnit = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        barAksiUnit.setOpaque(false);

        JLabel lblMode = makeFormLabel("Mode Sewa:");
        cbModeSewa = new JComboBox<>(new String[]{"Pascabayar", "Prabayar"});
        cbModeSewa.setPreferredSize(new Dimension(130, 32));
        styleDarkCombo(cbModeSewa);

        JButton btnMulai = LoginFrame.createGradientButton("Mulai Billing Unit Terpilih", new Color(37, 99, 235), new Color(2, 132, 199), Color.WHITE, 9);
        JButton btnTambahUnit = LoginFrame.createGradientButton("+ Tambah Unit", new Color(51, 65, 85), new Color(30, 41, 59), Color.WHITE, 9);
        JButton btnEditUnit = LoginFrame.createGradientButton("Edit Unit", new Color(71, 85, 105), new Color(51, 65, 85), Color.WHITE, 9);
        JButton btnHapusUnit = LoginFrame.createGradientButton("Hapus Unit", new Color(220, 38, 38), new Color(185, 28, 28), Color.WHITE, 9);

        btnMulai.addActionListener(e -> aksiMulaiBilling());
        btnTambahUnit.addActionListener(e -> dialogTambahUnit());
        btnEditUnit.addActionListener(e -> dialogEditUnit());
        btnHapusUnit.addActionListener(e -> aksiHapusUnit());

        boolean isAdmin = "Admin".equalsIgnoreCase(peranUser) || "Owner".equalsIgnoreCase(peranUser);
        btnTambahUnit.setEnabled(isAdmin);
        btnEditUnit.setEnabled(isAdmin);
        btnHapusUnit.setEnabled(isAdmin);

        barAksiUnit.add(lblMode);
        barAksiUnit.add(cbModeSewa);
        barAksiUnit.add(btnMulai);
        barAksiUnit.add(btnTambahUnit);
        barAksiUnit.add(btnEditUnit);
        barAksiUnit.add(btnHapusUnit);
        bottomUnit.add(barAksiUnit, BorderLayout.SOUTH);

        panel.add(topBilling);
        panel.add(bottomUnit);
        return panel;
    }

    // ==================== TAB 3: BOOKING (TERINTEGRASI MEMBER & C4.5) ====================
    private JPanel buildBookingTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);

        DarkCardPanel formCard = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        formCard.setLayout(new BorderLayout(0, 8));
        formCard.setPreferredSize(new Dimension(325, 0));
        formCard.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel lblFormTitle = new JLabel("Buat Reservasi Baru");
        lblFormTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblFormTitle.setForeground(LoginFrame.ACCENT_CYAN);
        formCard.add(lblFormTitle, BorderLayout.NORTH);

        JPanel fieldsPanel = new JPanel(new GridBagLayout());
        fieldsPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        txtHp = LoginFrame.createRoundedTextField("", 32, 4);
        txtNama = LoginFrame.createRoundedTextField("", 32, 4);
        cbMemberBooking = new JComboBox<>(new String[]{"non-Member", "Member"});
        styleDarkCombo(cbMemberBooking);
        lblMemberDetectInfo = new JLabel("Ketik No. HP untuk cek status member otomatis");
        lblMemberDetectInfo.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblMemberDetectInfo.setForeground(LoginFrame.TEXT_SECONDARY);

        cbUnit = new JComboBox<>();
        styleDarkCombo(cbUnit);
        txtTanggal = LoginFrame.createRoundedTextField(LocalDate.now().toString(), 32, 4);
        txtJam = LoginFrame.createRoundedTextField(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 32, 4);
        txtDurasi = LoginFrame.createRoundedTextField("2", 32, 4);
        cbMetode = new JComboBox<>(new String[]{"Tunai", "QRIS", "Transfer"});
        styleDarkCombo(cbMetode);

        Component[][] rows = {
            {makeFormLabel("No. HP Pemesan (Auto-Cek Member):"), txtHp},
            {makeFormLabel("Nama Pemesan:"), txtNama},
            {makeFormLabel("Status Keanggotaan:"), cbMemberBooking},
            {lblMemberDetectInfo, null},
            {makeFormLabel("Pilih Unit PS:"), cbUnit},
            {makeFormLabel("Tanggal (YYYY-MM-DD):"), txtTanggal},
            {makeFormLabel("Jam Mulai (HH:MM):"), txtJam},
            {makeFormLabel("Durasi (Jam):"), txtDurasi},
            {makeFormLabel("Metode Pembayaran:"), cbMetode}
        };

        int rowIdx = 0;
        for (Component[] pair : rows) {
            if (pair[1] == null) {
                gbc.gridy = rowIdx;
                rowIdx++;
                gbc.insets = new Insets(0, 2, 4, 0);
                fieldsPanel.add(pair[0], gbc);
            } else {
                gbc.gridy = rowIdx;
                rowIdx++;
                gbc.insets = new Insets(rowIdx == 1 ? 2 : 6, 0, 2, 0);
                fieldsPanel.add(pair[0], gbc);

                gbc.gridy = rowIdx;
                rowIdx++;
                gbc.insets = new Insets(0, 0, 2, 0);
                fieldsPanel.add(pair[1], gbc);
            }
        }

        gbc.gridy = rowIdx;
        gbc.weighty = 1.0;
        fieldsPanel.add(Box.createVerticalGlue(), gbc);

        JScrollPane formScroll = new JScrollPane(fieldsPanel);
        formScroll.setBorder(null);
        formScroll.setOpaque(false);
        formScroll.getViewport().setOpaque(false);
        formScroll.getVerticalScrollBar().setUnitIncrement(12);
        styleDarkScrollBars(formScroll);

        JPanel formBottom = new JPanel(new BorderLayout(0, 8));
        formBottom.setOpaque(false);

        DarkCardPanel riskBanner = new DarkCardPanel(10, new Color(12, 19, 34), new Color(10, 15, 28), LoginFrame.BORDER_INPUT);
        riskBanner.setLayout(new BorderLayout());
        riskBanner.setBorder(new EmptyBorder(7, 10, 7, 10));

        lblLiveRiskPreview = new JLabel("Prediksi C4.5: Selesai", SwingConstants.CENTER);
        lblLiveRiskPreview.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblLiveRiskPreview.setForeground(new Color(52, 211, 153));
        riskBanner.add(lblLiveRiskPreview, BorderLayout.CENTER);

        txtHp.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { cekOtomatisMemberDariHp(); }
            @Override public void removeUpdate(DocumentEvent e) { cekOtomatisMemberDariHp(); }
            @Override public void changedUpdate(DocumentEvent e) { cekOtomatisMemberDariHp(); }
        });

        ActionListener updateLivePreview = e -> perbaruiPreviewRisikoBooking();
        cbMemberBooking.addActionListener(updateLivePreview);
        cbUnit.addActionListener(updateLivePreview);
        cbMetode.addActionListener(updateLivePreview);

        DocumentListener docPreview = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { perbaruiPreviewRisikoBooking(); }
            @Override public void removeUpdate(DocumentEvent e) { perbaruiPreviewRisikoBooking(); }
            @Override public void changedUpdate(DocumentEvent e) { perbaruiPreviewRisikoBooking(); }
        };
        txtTanggal.getDocument().addDocumentListener(docPreview);
        txtJam.getDocument().addDocumentListener(docPreview);
        txtDurasi.getDocument().addDocumentListener(docPreview);

        JButton btnBuatBooking = LoginFrame.createGradientButton(
            "Simpan Booking",
            new Color(37, 99, 235),
            new Color(2, 132, 199),
            Color.WHITE,
            10
        );
        btnBuatBooking.setPreferredSize(new Dimension(0, 36));
        btnBuatBooking.addActionListener(e -> aksiBuatBooking());

        formBottom.add(riskBanner, BorderLayout.NORTH);
        formBottom.add(btnBuatBooking, BorderLayout.SOUTH);

        formCard.add(formScroll, BorderLayout.CENTER);
        formCard.add(formBottom, BorderLayout.SOUTH);

        DarkCardPanel rightPanel = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        rightPanel.setLayout(new BorderLayout(8, 8));
        rightPanel.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel rightHeader = new JPanel(new BorderLayout());
        rightHeader.setOpaque(false);
        JLabel lblTblTitle = new JLabel("Daftar Jadwal Booking & Skor Prediksi C4.5");
        lblTblTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTblTitle.setForeground(LoginFrame.ACCENT_CYAN);
        JLabel lblSyncInfo = new JLabel("Status final otomatis melatih ulang C4.5");
        lblSyncInfo.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSyncInfo.setForeground(LoginFrame.TEXT_SECONDARY);
        rightHeader.add(lblTblTitle, BorderLayout.WEST);
        rightHeader.add(lblSyncInfo, BorderLayout.EAST);
        rightPanel.add(rightHeader, BorderLayout.NORTH);

        tblBooking = new JTable();
        styleDarkTable(tblBooking);
        rightPanel.add(wrapDarkScroll(tblBooking), BorderLayout.CENTER);

        JPanel barBooking = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        barBooking.setOpaque(false);

        JButton btnMulaiDariBooking = LoginFrame.createGradientButton("Mulai Main", new Color(16, 185, 129), new Color(5, 150, 105), Color.WHITE, 9);
        JButton btnKonfirmasiBooking = LoginFrame.createGradientButton("Konfirmasi", new Color(37, 99, 235), new Color(29, 78, 216), Color.WHITE, 9);
        JButton btnTidakHadirBooking = LoginFrame.createGradientButton("Tidak Hadir", new Color(245, 158, 11), new Color(217, 119, 6), Color.WHITE, 9);
        JButton btnBatalBooking = LoginFrame.createGradientButton("Batalkan", new Color(220, 38, 38), new Color(185, 28, 28), Color.WHITE, 9);
        JButton btnAnalisisC45 = LoginFrame.createGradientButton("Cek Rule C4.5 ->", new Color(51, 65, 85), new Color(30, 41, 59), LoginFrame.ACCENT_CYAN, 9);

        for (JButton b : new JButton[]{btnMulaiDariBooking, btnKonfirmasiBooking, btnTidakHadirBooking, btnBatalBooking, btnAnalisisC45}) {
            b.setBorder(new EmptyBorder(7, 11, 7, 11));
        }

        btnMulaiDariBooking.addActionListener(e -> aksiMulaiDariBooking());
        btnKonfirmasiBooking.addActionListener(e -> aksiUbahStatusBooking("Dikonfirmasi"));
        btnTidakHadirBooking.addActionListener(e -> aksiUbahStatusBooking("Tidak Hadir"));
        btnBatalBooking.addActionListener(e -> aksiUbahStatusBooking("Dibatalkan"));
        btnAnalisisC45.addActionListener(e -> aksiKirimBookingKeSimulatorC45());

        barBooking.add(btnMulaiDariBooking);
        barBooking.add(btnKonfirmasiBooking);
        barBooking.add(btnTidakHadirBooking);
        barBooking.add(btnBatalBooking);
        barBooking.add(btnAnalisisC45);
        rightPanel.add(barBooking, BorderLayout.SOUTH);

        panel.add(formCard, BorderLayout.WEST);
        panel.add(rightPanel, BorderLayout.CENTER);
        return panel;
    }

    // ==================== TAB 4: DATA MEMBER ====================
    private JPanel buildMemberTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);

        JPanel kpiMemberRow = new JPanel(new GridLayout(1, 3, 14, 0));
        kpiMemberRow.setOpaque(false);
        kpiMemberRow.setPreferredSize(new Dimension(0, 84));

        lblTotalMember = buatCompactKpiCard(kpiMemberRow, "TOTAL MEMBER TERDAFTAR", "0 Member", new Color(56, 189, 248), false);
        lblMemberAktif = buatCompactKpiCard(kpiMemberRow, "MEMBER AKTIF", "0 Aktif", new Color(16, 185, 129), false);
        lblMemberNonaktif = buatCompactKpiCard(kpiMemberRow, "MEMBER NONAKTIF", "0 Nonaktif", new Color(245, 158, 11), false);

        DarkCardPanel memberCard = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        memberCard.setLayout(new BorderLayout(10, 10));
        memberCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel topControls = new JPanel(new BorderLayout(12, 0));
        topControls.setOpaque(false);

        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBox.setOpaque(false);
        JLabel lblTitle = new JLabel("Daftar Pelanggan Member POJOK PS");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTitle.setForeground(LoginFrame.ACCENT_CYAN);
        JLabel lblSub = new JLabel("Dikelola oleh Admin & Kasir • Otomatis terdeteksi saat input No. HP di tab Booking");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSub.setForeground(LoginFrame.TEXT_SECONDARY);
        titleBox.add(lblTitle);
        titleBox.add(lblSub);

        JPanel filterBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterBox.setOpaque(false);

        txtCariMember = LoginFrame.createRoundedTextField("", 32, 4);
        txtCariMember.setPreferredSize(new Dimension(210, 32));
        txtCariMember.setToolTipText("Cari kode member, nama, atau no. HP...");

        cbFilterStatusMember = new JComboBox<>(new String[]{"Semua Status", "Aktif", "Nonaktif"});
        cbFilterStatusMember.setPreferredSize(new Dimension(135, 32));
        styleDarkCombo(cbFilterStatusMember);

        txtCariMember.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshTabelMember(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshTabelMember(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshTabelMember(); }
        });
        cbFilterStatusMember.addActionListener(e -> refreshTabelMember());

        filterBox.add(makeFormLabel("Cari:"));
        filterBox.add(txtCariMember);
        filterBox.add(cbFilterStatusMember);

        topControls.add(titleBox, BorderLayout.WEST);
        topControls.add(filterBox, BorderLayout.EAST);

        tblMember = new JTable();
        styleDarkTable(tblMember);

        JPanel actionBar = new JPanel(new BorderLayout());
        actionBar.setOpaque(false);

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        leftActions.setOpaque(false);

        JButton btnTambahMember = LoginFrame.createGradientButton("+ Daftarkan Member Baru", new Color(37, 99, 235), new Color(2, 132, 199), Color.WHITE, 9);
        JButton btnEditMember = LoginFrame.createGradientButton("Edit Data Member", new Color(71, 85, 105), new Color(51, 65, 85), Color.WHITE, 9);
        JButton btnHapusMember = LoginFrame.createGradientButton("Hapus Member", new Color(220, 38, 38), new Color(185, 28, 28), Color.WHITE, 9);

        btnTambahMember.addActionListener(e -> dialogTambahMember());
        btnEditMember.addActionListener(e -> dialogEditMember());
        btnHapusMember.addActionListener(e -> aksiHapusMember());

        boolean isAdmin = "Admin".equalsIgnoreCase(peranUser) || "Owner".equalsIgnoreCase(peranUser);
        btnHapusMember.setEnabled(isAdmin);

        leftActions.add(btnTambahMember);
        leftActions.add(btnEditMember);
        leftActions.add(btnHapusMember);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightActions.setOpaque(false);
        JButton btnBookingDariMember = LoginFrame.createGradientButton(
            "Buat Booking untuk Member Terpilih ->",
            new Color(16, 185, 129),
            new Color(5, 150, 105),
            Color.WHITE,
            9
        );
        btnBookingDariMember.addActionListener(e -> aksiGunakanMemberUntukBooking());
        rightActions.add(btnBookingDariMember);

        actionBar.add(leftActions, BorderLayout.WEST);
        actionBar.add(rightActions, BorderLayout.EAST);

        memberCard.add(topControls, BorderLayout.NORTH);
        memberCard.add(wrapDarkScroll(tblMember), BorderLayout.CENTER);
        memberCard.add(actionBar, BorderLayout.SOUTH);

        panel.add(kpiMemberRow, BorderLayout.NORTH);
        panel.add(memberCard, BorderLayout.CENTER);
        return panel;
    }

    // ==================== TAB 5: DATA MINING C4.5 ====================
    private JPanel buildDataMiningTab() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 14, 14));
        panel.setOpaque(false);

        DarkCardPanel leftTree = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        leftTree.setLayout(new BorderLayout(8, 8));
        leftTree.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel treeHeader = new JPanel(new BorderLayout());
        treeHeader.setOpaque(false);
        JLabel lblTreeTitle = new JLabel("Aturan Pohon Keputusan C4.5");
        lblTreeTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTreeTitle.setForeground(LoginFrame.ACCENT_CYAN);

        lblDatasetCount = LoginFrame.createPillLabel("20 Data Latih", new Color(16, 185, 129, 35), new Color(52, 211, 153));
        treeHeader.add(lblTreeTitle, BorderLayout.WEST);
        treeHeader.add(lblDatasetCount, BorderLayout.EAST);

        txtPohonC45 = new JTextArea();
        txtPohonC45.setEditable(false);
        txtPohonC45.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtPohonC45.setBackground(new Color(10, 15, 28));
        txtPohonC45.setForeground(new Color(125, 211, 252));
        txtPohonC45.setBorder(new EmptyBorder(12, 12, 12, 12));

        JButton btnTrain = LoginFrame.createGradientButton(
            "Sinkronkan Booking & Latih Ulang Model C4.5",
            new Color(51, 65, 85),
            new Color(30, 41, 59),
            Color.WHITE,
            10
        );
        btnTrain.addActionListener(e -> {
            int baru = service.sinkronSemuaBookingFinalKeDataset();
            c45.trainModel();
            txtPohonC45.setText(formatTeksPohon(c45.getTreeText()));
            txtPohonC45.setCaretPosition(0);
            lblDatasetCount.setText(c45.getTotalTrainingRows() + " Data Latih");
            if (baru > 0) {
                JOptionPane.showMessageDialog(this, baru + " data booking baru berhasil disinkronkan & model C4.5 diperbarui!");
            }
        });

        leftTree.add(treeHeader, BorderLayout.NORTH);
        leftTree.add(wrapDarkScroll(txtPohonC45), BorderLayout.CENTER);
        leftTree.add(btnTrain, BorderLayout.SOUTH);

        DarkCardPanel rightSim = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        rightSim.setLayout(new BorderLayout(10, 12));
        rightSim.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel lblSimTitle = new JLabel("Simulator Prediksi Risiko Booking");
        lblSimTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSimTitle.setForeground(LoginFrame.ACCENT_CYAN);
        rightSim.add(lblSimTitle, BorderLayout.NORTH);

        cbKonsol = new JComboBox<>(new String[]{"PS5", "PS4", "PS3"});
        cbHari = new JComboBox<>(new String[]{"Weekend", "Weekday"});
        cbJam = new JComboBox<>(new String[]{"Malam", "Sore", "Siang", "Pagi"});
        cbDurasi = new JComboBox<>(new String[]{"Panjang", "Sedang", "Singkat"});
        cbMetodeMining = new JComboBox<>(new String[]{"QRIS", "Transfer", "Tunai"});
        cbMember = new JComboBox<>(new String[]{"Member", "non-Member"});

        styleDarkCombo(cbKonsol);
        styleDarkCombo(cbHari);
        styleDarkCombo(cbJam);
        styleDarkCombo(cbDurasi);
        styleDarkCombo(cbMetodeMining);
        styleDarkCombo(cbMember);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.weightx = 0.5;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        Component[][] simPairs = {
            {makeFormLabel("Jenis Konsol:"), cbKonsol},
            {makeFormLabel("Hari Booking:"), cbHari},
            {makeFormLabel("Kategori Jam:"), cbJam},
            {makeFormLabel("Kategori Durasi:"), cbDurasi},
            {makeFormLabel("Metode Pembayaran:"), cbMetodeMining},
            {makeFormLabel("Status Keanggotaan:"), cbMember}
        };

        for (int i = 0; i < simPairs.length; i++) {
            int col = i % 2;
            int pairRow = i / 2;
            int rightPad = (col == 0) ? 8 : 0;
            int leftPad = (col == 1) ? 8 : 0;

            gbc.gridx = col;
            gbc.gridy = pairRow * 2;
            gbc.insets = new Insets(pairRow == 0 ? 0 : 10, leftPad, 4, rightPad);
            formGrid.add(simPairs[i][0], gbc);

            gbc.gridy = pairRow * 2 + 1;
            gbc.insets = new Insets(0, leftPad, 2, rightPad);
            formGrid.add(simPairs[i][1], gbc);
        }

        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        gbc.weighty = 1.0;
        formGrid.add(Box.createVerticalGlue(), gbc);

        JPanel bottomSim = new JPanel(new BorderLayout(0, 10));
        bottomSim.setOpaque(false);

        JButton btnPrediksi = LoginFrame.createGradientButton(
            "PREDIKSI STATUS BOOKING",
            new Color(37, 99, 235),
            new Color(2, 132, 199),
            Color.WHITE,
            10
        );
        btnPrediksi.setPreferredSize(new Dimension(0, 40));

        DarkCardPanel resultBox = new DarkCardPanel(12, new Color(13, 20, 36), new Color(10, 15, 28), LoginFrame.BORDER_SUBTLE);
        resultBox.setLayout(new GridLayout(2, 1, 0, 2));
        resultBox.setBorder(new EmptyBorder(10, 12, 10, 12));

        lblHasilPrediksi = new JLabel("Hasil Prediksi: -", SwingConstants.CENTER);
        lblHasilPrediksi.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblHasilPrediksi.setForeground(LoginFrame.TEXT_PRIMARY);

        lblRekomendasiPrediksi = new JLabel("Pilih parameter lalu klik tombol prediksi", SwingConstants.CENTER);
        lblRekomendasiPrediksi.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblRekomendasiPrediksi.setForeground(LoginFrame.TEXT_SECONDARY);

        resultBox.add(lblHasilPrediksi);
        resultBox.add(lblRekomendasiPrediksi);

        btnPrediksi.addActionListener(e -> jalankanPrediksiSimulator());

        bottomSim.add(btnPrediksi, BorderLayout.NORTH);
        bottomSim.add(resultBox, BorderLayout.SOUTH);

        rightSim.add(formGrid, BorderLayout.CENTER);
        rightSim.add(bottomSim, BorderLayout.SOUTH);

        panel.add(leftTree);
        panel.add(rightSim);
        return panel;
    }

    // ==================== TAB 6: LAPORAN ====================
    private JPanel buildLaporanTab() {
        DarkCardPanel panel = new DarkCardPanel(16, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel lblLapTitle = new JLabel("Riwayat Transaksi Selesai (Lunas)");
        lblLapTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblLapTitle.setForeground(LoginFrame.ACCENT_CYAN);

        tblLaporan = new JTable();
        styleDarkTable(tblLaporan);

        JButton btnRefreshLap = LoginFrame.createGradientButton(
            "Refresh Laporan Transaksi",
            new Color(37, 99, 235),
            new Color(2, 132, 199),
            Color.WHITE,
            10
        );
        btnRefreshLap.addActionListener(e -> tblLaporan.setModel(service.getTabelLaporan()));

        panel.add(lblLapTitle, BorderLayout.NORTH);
        panel.add(wrapDarkScroll(tblLaporan), BorderLayout.CENTER);
        panel.add(btnRefreshLap, BorderLayout.SOUTH);
        return panel;
    }

    // ==================== LOGIKA & EVENT HANDLER UI ====================
    private void muatSemuaData() {
        refreshDashboard();
        refreshTabelMember();
        tblBilling.setModel(service.getTabelBillingAktif());
        tblUnit.setModel(service.getTabelUnit());
        tblBooking.setModel(service.getTabelBooking(c45));
        tblLaporan.setModel(service.getTabelLaporan());

        txtPohonC45.setText(formatTeksPohon(c45.getTreeText()));
        txtPohonC45.setCaretPosition(0);
        lblDatasetCount.setText(c45.getTotalTrainingRows() + " Data Latih");

        aturLebarKolomTabel();

        Object prevSelected = cbUnit.getSelectedItem();
        cbUnit.removeAllItems();
        for (String item : service.getDaftarUnitCombo()) {
            cbUnit.addItem(item);
        }
        if (prevSelected != null) {
            cbUnit.setSelectedItem(prevSelected);
        }
        perbaruiPreviewRisikoBooking();
    }

    private void refreshTabelMember() {
        if (tblMember == null) {
            return;
        }
        String kw = txtCariMember != null ? txtCariMember.getText() : "";
        String st = (cbFilterStatusMember != null && cbFilterStatusMember.getSelectedItem() != null)
            ? cbFilterStatusMember.getSelectedItem().toString()
            : "Semua Status";
        tblMember.setModel(memberService.getTabelMember(kw, st));

        if (tblMember.getColumnCount() >= 6) {
            tblMember.getColumnModel().getColumn(0).setMaxWidth(45);
            tblMember.getColumnModel().getColumn(1).setPreferredWidth(105);
            tblMember.getColumnModel().getColumn(2).setPreferredWidth(190);
            tblMember.getColumnModel().getColumn(3).setPreferredWidth(130);
            tblMember.getColumnModel().getColumn(4).setPreferredWidth(115);
            tblMember.getColumnModel().getColumn(5).setPreferredWidth(95);
        }

        int[] statMember = memberService.getStatistikMember();
        if (lblTotalMember != null) {
            lblTotalMember.setText(statMember[0] + " Member");
        }
        if (lblMemberAktif != null) {
            lblMemberAktif.setText(statMember[1] + " Aktif");
        }
        if (lblMemberNonaktif != null) {
            lblMemberNonaktif.setText(statMember[2] + " Nonaktif");
        }
    }

    private String formatTeksPohon(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String cleaned = raw.trim();
        if (!cleaned.contains("\n")) {
            return cleaned.replaceAll("(\\s+)(├──|└──)", "\n$1$2");
        }
        return cleaned;
    }

    private void aturLebarKolomTabel() {
        if (tblUnit.getColumnCount() >= 6) {
            tblUnit.getColumnModel().getColumn(0).setMaxWidth(45);
            tblUnit.getColumnModel().getColumn(2).setMaxWidth(70);
            tblUnit.getColumnModel().getColumn(3).setPreferredWidth(105);
            tblUnit.getColumnModel().getColumn(4).setPreferredWidth(95);
            tblUnit.getColumnModel().getColumn(5).setPreferredWidth(310);
        }
        if (tblBooking.getColumnCount() >= 12) {
            tblBooking.getColumnModel().getColumn(0).setMaxWidth(40);
            tblBooking.getColumnModel().getColumn(5).setMaxWidth(55);
            tblBooking.getColumnModel().getColumn(7).setMaxWidth(60);
            tblBooking.getColumnModel().getColumn(8).setMaxWidth(65);
        }
    }

    private void refreshDashboard() {
        String[] stat = service.getStatistikDashboard();
        lblOmset.setText(stat[0]);
        lblUnitAktif.setText(stat[1]);
        lblUnitTersedia.setText(stat[2]);
        lblBookingAktif.setText(stat[3]);
        if (lblOmsetSub != null) {
            lblOmsetSub.setText(stat[4]);
        }
        if (revenueChartPanel != null) {
            revenueChartPanel.setData(service.getOmsetPerKonsol());
        }
        if (donutChartPanel != null) {
            donutChartPanel.setData(service.getDistribusiStatusMining());
        }
    }

    private void mulaiTimerRealtime() {
        billingTimer = new Timer(1000, e -> {
            int selectedRow = tblBilling.getSelectedRow();
            tblBilling.setModel(service.getTabelBillingAktif());
            if (selectedRow >= 0 && selectedRow < tblBilling.getRowCount()) {
                tblBilling.setRowSelectionInterval(selectedRow, selectedRow);
            }
        });
        billingTimer.start();
    }

    private void cekOtomatisMemberDariHp() {
        if (txtHp == null || cbMemberBooking == null || lblMemberDetectInfo == null) {
            return;
        }
        String hpInput = txtHp.getText().trim();
        MemberService.MemberData found = memberService.cariMemberAktifByHp(hpInput);
        if (found != null) {
            cbMemberBooking.setSelectedItem("Member");
            if (txtNama.getText().isBlank() || txtNama.getText().trim().equals(lastAutoFilledMemberName)) {
                txtNama.setText(found.nama);
                lastAutoFilledMemberName = found.nama;
            }
            lblMemberDetectInfo.setText("Terdaftar: " + found.kodeMember + " (" + found.nama + ")");
            lblMemberDetectInfo.setForeground(new Color(52, 211, 153));
        } else {
            if (!lastAutoFilledMemberName.isEmpty() && txtNama.getText().trim().equals(lastAutoFilledMemberName)) {
                txtNama.setText("");
                lastAutoFilledMemberName = "";
            }
            cbMemberBooking.setSelectedItem("non-Member");
            lblMemberDetectInfo.setText(hpInput.isEmpty()
                ? "Ketik No. HP untuk cek status member otomatis"
                : "No. HP belum terdaftar sebagai Member Aktif");
            lblMemberDetectInfo.setForeground(LoginFrame.TEXT_SECONDARY);
        }
        perbaruiPreviewRisikoBooking();
    }

    private void perbaruiPreviewRisikoBooking() {
        if (cbUnit == null || cbUnit.getSelectedItem() == null || lblLiveRiskPreview == null) {
            return;
        }
        String unitStr = cbUnit.getSelectedItem().toString();
        String jenisKonsol = "PS4";
        if (unitStr.contains("[") && unitStr.contains("]")) {
            jenisKonsol = unitStr.substring(unitStr.indexOf('[') + 1, unitStr.indexOf(']'));
        }
        int durasi = 2;
        try {
            durasi = Integer.parseInt(txtDurasi.getText().trim());
        } catch (Exception ignored) {}

        String pred = c45.predictFromRawBooking(
            jenisKonsol,
            txtTanggal.getText().trim(),
            txtJam.getText().trim(),
            durasi,
            cbMetode.getSelectedItem().toString(),
            cbMemberBooking.getSelectedItem().toString()
        );

        lblLiveRiskPreview.setText("Prediksi C4.5: " + pred);
        if ("Selesai".equalsIgnoreCase(pred)) {
            lblLiveRiskPreview.setForeground(new Color(52, 211, 153));
        } else if ("Dibatalkan".equalsIgnoreCase(pred)) {
            lblLiveRiskPreview.setForeground(new Color(248, 113, 113));
        } else {
            lblLiveRiskPreview.setForeground(new Color(251, 191, 36));
        }
    }

    private void jalankanPrediksiSimulator() {
        String hasil = c45.predict(
            cbKonsol.getSelectedItem().toString(),
            cbHari.getSelectedItem().toString(),
            cbJam.getSelectedItem().toString(),
            cbDurasi.getSelectedItem().toString(),
            cbMetodeMining.getSelectedItem().toString(),
            cbMember.getSelectedItem().toString()
        );
        lblHasilPrediksi.setText("Hasil Prediksi: " + hasil);
        if ("Selesai".equalsIgnoreCase(hasil)) {
            lblHasilPrediksi.setForeground(new Color(52, 211, 153));
            lblRekomendasiPrediksi.setText("Risiko rendah — jadwal aman dikonfirmasi.");
        } else if ("Dibatalkan".equalsIgnoreCase(hasil)) {
            lblHasilPrediksi.setForeground(new Color(248, 113, 113));
            lblRekomendasiPrediksi.setText("Risiko batal tinggi — disarankan konfirmasi ulang via WA.");
        } else {
            lblHasilPrediksi.setForeground(new Color(251, 191, 36));
            lblRekomendasiPrediksi.setText("Berpotensi No-Show — disarankan minta DP terlebih dahulu.");
        }
    }

    private void aksiKirimBookingKeSimulatorC45() {
        int row = tblBooking.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu baris jadwal booking terlebih dahulu!");
            return;
        }
        String member = tblBooking.getValueAt(row, 3).toString();
        String jenis = tblBooking.getValueAt(row, 5).toString();
        String tanggal = tblBooking.getValueAt(row, 6).toString();
        String jam = tblBooking.getValueAt(row, 7).toString();
        String durasiStr = tblBooking.getValueAt(row, 8).toString().replaceAll("[^0-9]", "");
        int durasi = durasiStr.isEmpty() ? 2 : Integer.parseInt(durasiStr);
        String metode = tblBooking.getValueAt(row, 9).toString();

        cbKonsol.setSelectedItem(jenis);
        cbHari.setSelectedItem(DecisionTreeC45.toHariBooking(tanggal));
        cbJam.setSelectedItem(DecisionTreeC45.toJamBin(jam));
        cbDurasi.setSelectedItem(DecisionTreeC45.toDurasiBin(durasi));
        cbMetodeMining.setSelectedItem(metode);
        cbMember.setSelectedItem(member);

        switchTab(4);
        jalankanPrediksiSimulator();
    }

    private void aksiMulaiBilling() {
        int row = tblUnit.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih unit konsol di tabel bawah terlebih dahulu!");
            return;
        }
        String status = tblUnit.getValueAt(row, 4).toString();
        if (!"Tersedia".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Unit sedang " + status + ", tidak bisa dimulai!");
            return;
        }
        int unitId = Integer.parseInt(tblUnit.getValueAt(row, 0).toString());
        String mode = cbModeSewa.getSelectedItem().toString();
        if (service.mulaiBilling(unitId, mode, null, currentNamaUser)) {
            muatSemuaData();
        }
    }

    private void aksiPauseBilling() {
        int row = tblBilling.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih sesi billing yang aktif!");
            return;
        }
        int txId = Integer.parseInt(tblBilling.getValueAt(row, 0).toString());
        String msg = service.pauseAtauLanjutBilling(txId);
        JOptionPane.showMessageDialog(this, msg);
        muatSemuaData();
    }

    private void aksiSelesaiBilling() {
        int row = tblBilling.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih sesi billing yang ingin diselesaikan!");
            return;
        }
        int txId = Integer.parseInt(tblBilling.getValueAt(row, 0).toString());
        double total = service.selesaiBilling(txId);
        c45.trainModel();
        JOptionPane.showMessageDialog(this, "Billing selesai!\nTotal Pembayaran: " + service.formatRupiah(total));
        muatSemuaData();
    }

    private void aksiHapusBilling() {
        int row = tblBilling.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih sesi billing yang akan dibatalkan!");
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(this, "Yakin batalkan & hapus sesi ini?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (konfirmasi == JOptionPane.YES_OPTION) {
            int txId = Integer.parseInt(tblBilling.getValueAt(row, 0).toString());
            service.hapusBilling(txId);
            muatSemuaData();
        }
    }

    // ==================== DIALOG EDIT DATA PRIBADI & GANTI PASSWORD OWNER / KASIR ====================
    private void dialogEditProfil() {
        UserService.UserProfile profil = userService.getProfilUser(currentNamaUser, peranUser);
        if (profil == null) {
            JOptionPane.showMessageDialog(this, "Data akun pengguna tidak ditemukan di database!");
            return;
        }

        JTextField fRole = LoginFrame.createRoundedTextField(profil.role != null ? profil.role : peranUser, 34, 4);
        fRole.setEditable(false);
        fRole.setForeground(LoginFrame.ACCENT_CYAN);

        JTextField fNama = LoginFrame.createRoundedTextField(profil.namaLengkap, 34, 4);
        JTextField fUsername = LoginFrame.createRoundedTextField(profil.username, 34, 4);

        JPasswordField fPassLama = createDarkPasswordField(34);
        JPasswordField fPassBaru = createDarkPasswordField(34);
        JPasswordField fPassKonfirm = createDarkPasswordField(34);

        char defaultEcho = fPassLama.getEchoChar();
        JCheckBox chkShowPass = new JCheckBox("Tampilkan karakter password");
        chkShowPass.setOpaque(false);
        chkShowPass.setForeground(LoginFrame.TEXT_SECONDARY);
        chkShowPass.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkShowPass.setFocusPainted(false);
        chkShowPass.addActionListener(e -> {
            char echo = chkShowPass.isSelected() ? (char) 0 : defaultEcho;
            fPassLama.setEchoChar(echo);
            fPassBaru.setEchoChar(echo);
            fPassKonfirm.setEchoChar(echo);
        });

        JLabel lblSectionPass = new JLabel("Ubah Password (kosongkan jika tidak ingin mengganti)");
        lblSectionPass.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblSectionPass.setForeground(LoginFrame.ACCENT_CYAN);
        lblSectionPass.setBorder(new EmptyBorder(6, 0, 2, 0));

        Component[][] rows = {
            {makeFormLabel("Peran / Jabatan:"), fRole},
            {makeFormLabel("Nama Lengkap:"), fNama},
            {makeFormLabel("Username Login:"), fUsername},
            {lblSectionPass, null},
            {makeFormLabel("Password Lama:"), fPassLama},
            {makeFormLabel("Password Baru (min. 4 karakter):"), fPassBaru},
            {makeFormLabel("Konfirmasi Password Baru:"), fPassKonfirm},
            {chkShowPass, null}
        };

        tampilkanDialogDark(
            "Edit Data Pribadi & Password",
            "Perbarui profil akun " + peranUser + " yang sedang login",
            "Simpan Perubahan",
            rows,
            () -> {
                String res = userService.updateProfilDanPassword(
                    profil.id,
                    fNama.getText(),
                    fUsername.getText(),
                    new String(fPassLama.getPassword()),
                    new String(fPassBaru.getPassword()),
                    new String(fPassKonfirm.getPassword())
                );
                JOptionPane.showMessageDialog(this, res);
                if (res.startsWith("BERHASIL")) {
                    currentNamaUser = fNama.getText().trim();
                    lblUserInfo.setText(currentNamaUser + "  •  " + peranUser);
                    return true;
                }
                return false;
            }
        );
    }

    // ==================== DARK MODAL DIALOG REUSABLE ====================
    private boolean tampilkanDialogDark(String title, String subtitle, String confirmText, Component[][] rows, java.util.function.BooleanSupplier onConfirm) {
        final boolean[] confirmed = {false};
        JDialog dlg = new JDialog(this, title, true);
        dlg.setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        DarkCardPanel container = new DarkCardPanel(18, LoginFrame.BG_CARD_TOP, LoginFrame.BG_CARD, LoginFrame.BORDER_SUBTLE);
        container.setLayout(new BorderLayout(0, 12));
        container.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel head = new JPanel(new BorderLayout(0, 3));
        head.setOpaque(false);
        JLabel lblT = new JLabel(title);
        lblT.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblT.setForeground(LoginFrame.ACCENT_CYAN);
        JLabel lblS = new JLabel(subtitle);
        lblS.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblS.setForeground(LoginFrame.TEXT_SECONDARY);
        head.add(lblT, BorderLayout.NORTH);
        head.add(lblS, BorderLayout.SOUTH);

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int r = 0;
        for (Component[] pair : rows) {
            if (pair[1] == null) {
                gbc.gridy = r;
                r++;
                gbc.insets = new Insets(6, 0, 2, 0);
                body.add(pair[0], gbc);
            } else {
                gbc.gridy = r;
                r++;
                gbc.insets = new Insets(r == 1 ? 0 : 7, 0, 3, 0);
                body.add(pair[0], gbc);

                pair[1].setPreferredSize(new Dimension(330, 34));
                gbc.gridy = r;
                r++;
                gbc.insets = new Insets(0, 0, 2, 0);
                body.add(pair[1], gbc);
            }
        }

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        foot.setOpaque(false);
        JButton btnBatal = LoginFrame.createGradientButton("Batal", new Color(51, 65, 85), new Color(30, 41, 59), Color.WHITE, 9);
        JButton btnSimpan = LoginFrame.createGradientButton(confirmText, new Color(37, 99, 235), new Color(2, 132, 199), Color.WHITE, 9);

        btnBatal.addActionListener(e -> dlg.dispose());
        btnSimpan.addActionListener(e -> {
            if (onConfirm.getAsBoolean()) {
                confirmed[0] = true;
                dlg.dispose();
            }
        });

        foot.add(btnBatal);
        foot.add(btnSimpan);

        container.add(head, BorderLayout.NORTH);
        container.add(body, BorderLayout.CENTER);
        container.add(foot, BorderLayout.SOUTH);

        JPanel bgWrap = new JPanel(new BorderLayout());
        bgWrap.setBackground(LoginFrame.BG_CANVAS);
        bgWrap.setBorder(new EmptyBorder(8, 8, 8, 8));
        bgWrap.add(container, BorderLayout.CENTER);

        dlg.setContentPane(bgWrap);
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
        return confirmed[0];
    }

    // ==================== DIALOG & AKSI MEMBER ====================
    private void dialogTambahMember() {
        JTextField fKode = LoginFrame.createRoundedTextField(memberService.generateKodeMember(), 34, 4);
        fKode.setEditable(false);
        JTextField fNama = LoginFrame.createRoundedTextField("", 34, 4);
        JTextField fHp = LoginFrame.createRoundedTextField("", 34, 4);
        JTextField fTgl = LoginFrame.createRoundedTextField(LocalDate.now().toString(), 34, 4);
        JComboBox<String> fStatus = new JComboBox<>(new String[]{"Aktif", "Nonaktif"});
        styleDarkCombo(fStatus);

        Component[][] rows = {
            {makeFormLabel("Kode Member (Otomatis):"), fKode},
            {makeFormLabel("Nama Lengkap Pelanggan:"), fNama},
            {makeFormLabel("Nomor HP (WhatsApp):"), fHp},
            {makeFormLabel("Tanggal Daftar (YYYY-MM-DD):"), fTgl},
            {makeFormLabel("Status Keanggotaan:"), fStatus}
        };

        tampilkanDialogDark("Daftarkan Member Baru", "Input data pelanggan member oleh Kasir / Admin", "Simpan Member", rows, () -> {
            String res = memberService.tambahMember(
                fNama.getText(),
                fHp.getText(),
                fTgl.getText(),
                fStatus.getSelectedItem().toString()
            );
            JOptionPane.showMessageDialog(this, res);
            if (res.startsWith("BERHASIL")) {
                refreshTabelMember();
                cekOtomatisMemberDariHp();
                return true;
            }
            return false;
        });
    }

    private void dialogEditMember() {
        int row = tblMember.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih data member pada tabel terlebih dahulu!");
            return;
        }
        int id = Integer.parseInt(tblMember.getValueAt(row, 0).toString());
        JTextField fKode = LoginFrame.createRoundedTextField(tblMember.getValueAt(row, 1).toString(), 34, 4);
        fKode.setEditable(false);
        JTextField fNama = LoginFrame.createRoundedTextField(tblMember.getValueAt(row, 2).toString(), 34, 4);
        JTextField fHp = LoginFrame.createRoundedTextField(tblMember.getValueAt(row, 3).toString(), 34, 4);
        JComboBox<String> fStatus = new JComboBox<>(new String[]{"Aktif", "Nonaktif"});
        styleDarkCombo(fStatus);
        fStatus.setSelectedItem(tblMember.getValueAt(row, 5).toString());

        Component[][] rows = {
            {makeFormLabel("Kode Member:"), fKode},
            {makeFormLabel("Nama Lengkap:"), fNama},
            {makeFormLabel("Nomor HP:"), fHp},
            {makeFormLabel("Status Keanggotaan:"), fStatus}
        };

        tampilkanDialogDark("Edit Data Member", "Perbarui informasi atau status aktif member", "Update Member", rows, () -> {
            String res = memberService.ubahMember(
                id,
                fNama.getText(),
                fHp.getText(),
                fStatus.getSelectedItem().toString()
            );
            JOptionPane.showMessageDialog(this, res);
            if (res.startsWith("BERHASIL")) {
                refreshTabelMember();
                cekOtomatisMemberDariHp();
                return true;
            }
            return false;
        });
    }

    private void aksiHapusMember() {
        int row = tblMember.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih member yang ingin dihapus!");
            return;
        }
        String namaMbr = tblMember.getValueAt(row, 2).toString();
        int konfirmasi = JOptionPane.showConfirmDialog(
            this,
            "Yakin hapus member \"" + namaMbr + "\"?",
            "Konfirmasi Hapus Member",
            JOptionPane.YES_NO_OPTION
        );
        if (konfirmasi == JOptionPane.YES_OPTION) {
            int id = Integer.parseInt(tblMember.getValueAt(row, 0).toString());
            if (memberService.hapusMember(id)) {
                refreshTabelMember();
            }
        }
    }

    private void aksiGunakanMemberUntukBooking() {
        int row = tblMember.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu member pada tabel terlebih dahulu!");
            return;
        }
        String status = tblMember.getValueAt(row, 5).toString();
        if (!"Aktif".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Member berstatus Nonaktif. Ubah status menjadi Aktif terlebih dahulu jika ingin booking sebagai Member.");
            return;
        }
        String namaMbr = tblMember.getValueAt(row, 2).toString();
        String hpMbr = tblMember.getValueAt(row, 3).toString();

        switchTab(2);
        txtHp.setText(hpMbr);
        txtNama.setText(namaMbr);
        lastAutoFilledMemberName = namaMbr;
        cbMemberBooking.setSelectedItem("Member");
        perbaruiPreviewRisikoBooking();
    }

    // ==================== DIALOG & AKSI UNIT ====================
    private void dialogTambahUnit() {
        JTextField fKode = LoginFrame.createRoundedTextField("", 34, 4);
        JComboBox<String> fJenis = new JComboBox<>(new String[]{"PS5", "PS4", "PS3"});
        styleDarkCombo(fJenis);
        JTextField fTarif = LoginFrame.createRoundedTextField("15000", 34, 4);
        JTextField fGame = LoginFrame.createRoundedTextField("FC 24, PES 2021, GTA V", 34, 4);

        Component[][] rows = {
            {makeFormLabel("Kode Unit (misal TV-07):"), fKode},
            {makeFormLabel("Jenis Konsol:"), fJenis},
            {makeFormLabel("Tarif per Jam (Rp):"), fTarif},
            {makeFormLabel("Daftar Game:"), fGame}
        };

        tampilkanDialogDark("Tambah Unit Konsol", "Lengkapi spesifikasi unit PlayStation baru", "Simpan Unit", rows, () -> {
            if (fKode.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Kode unit wajib diisi!");
                return false;
            }
            try {
                double tarif = Double.parseDouble(fTarif.getText().trim());
                service.tambahUnit(fKode.getText().trim(), fJenis.getSelectedItem().toString(), tarif, "Tersedia", fGame.getText().trim());
                muatSemuaData();
                return true;
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Tarif harus berupa angka!");
                return false;
            }
        });
    }

    private void dialogEditUnit() {
        int row = tblUnit.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih unit yang ingin diedit!");
            return;
        }
        int unitId = Integer.parseInt(tblUnit.getValueAt(row, 0).toString());
        JTextField fKode = LoginFrame.createRoundedTextField(tblUnit.getValueAt(row, 1).toString(), 34, 4);
        JComboBox<String> fJenis = new JComboBox<>(new String[]{"PS5", "PS4", "PS3"});
        styleDarkCombo(fJenis);
        fJenis.setSelectedItem(tblUnit.getValueAt(row, 2).toString());

        String rawTarif = tblUnit.getValueAt(row, 3).toString().replaceAll("[^0-9]", "");
        JTextField fTarif = LoginFrame.createRoundedTextField(rawTarif.isEmpty() ? "10000" : rawTarif, 34, 4);

        JComboBox<String> fStatus = new JComboBox<>(new String[]{"Tersedia", "Maintenance", "Dipesan", "Digunakan"});
        styleDarkCombo(fStatus);
        fStatus.setSelectedItem(tblUnit.getValueAt(row, 4).toString());
        JTextField fGame = LoginFrame.createRoundedTextField(tblUnit.getValueAt(row, 5) != null ? tblUnit.getValueAt(row, 5).toString() : "", 34, 4);

        Component[][] rows = {
            {makeFormLabel("Kode Unit:"), fKode},
            {makeFormLabel("Jenis Konsol:"), fJenis},
            {makeFormLabel("Tarif per Jam (Rp):"), fTarif},
            {makeFormLabel("Status Unit:"), fStatus},
            {makeFormLabel("Daftar Game:"), fGame}
        };

        tampilkanDialogDark("Edit Unit Konsol", "Perbarui tarif, status, atau daftar game unit", "Simpan Unit", rows, () -> {
            if (fKode.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Kode unit wajib diisi!");
                return false;
            }
            try {
                double tarif = Double.parseDouble(fTarif.getText().trim());
                service.ubahUnit(unitId, fKode.getText().trim(), fJenis.getSelectedItem().toString(), tarif, fStatus.getSelectedItem().toString(), fGame.getText().trim());
                muatSemuaData();
                return true;
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Tarif harus berupa angka!");
                return false;
            }
        });
    }

    private void aksiHapusUnit() {
        int row = tblUnit.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih unit yang ingin dihapus!");
            return;
        }
        int unitId = Integer.parseInt(tblUnit.getValueAt(row, 0).toString());
        if (service.hapusUnit(unitId)) {
            muatSemuaData();
        }
    }

    private void aksiBuatBooking() {
        if (txtNama.getText().isBlank() || txtHp.getText().isBlank() || cbUnit.getSelectedItem() == null) {
            JOptionPane.showMessageDialog(this, "Lengkapi nama, no HP, dan pilihan unit!");
            return;
        }
        try {
            String selectedUnit = cbUnit.getSelectedItem().toString();
            int unitId = Integer.parseInt(selectedUnit.split(" - ")[0]);
            int durasi = Integer.parseInt(txtDurasi.getText().trim());

            String hasil = service.buatBooking(
                unitId,
                txtNama.getText(),
                txtHp.getText(),
                cbMemberBooking.getSelectedItem().toString(),
                txtTanggal.getText().trim(),
                txtJam.getText().trim(),
                durasi,
                cbMetode.getSelectedItem().toString()
            );
            JOptionPane.showMessageDialog(this, hasil);
            if (hasil.startsWith("BERHASIL")) {
                lastAutoFilledMemberName = "";
                txtNama.setText("");
                txtHp.setText("");
                muatSemuaData();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Durasi harus angka jam (misal: 2)!");
        }
    }

    private void aksiMulaiDariBooking() {
        int row = tblBooking.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih jadwal booking pada tabel terlebih dahulu!");
            return;
        }
        int bookingId = Integer.parseInt(tblBooking.getValueAt(row, 0).toString());
        String hasil = service.mulaiBillingDariBooking(bookingId, currentNamaUser);
        JOptionPane.showMessageDialog(this, hasil);
        if (hasil.startsWith("BERHASIL")) {
            muatSemuaData();
        }
    }

    private void aksiUbahStatusBooking(String statusBaru) {
        int row = tblBooking.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih jadwal booking pada tabel terlebih dahulu!");
            return;
        }
        int bookingId = Integer.parseInt(tblBooking.getValueAt(row, 0).toString());
        if (service.ubahStatusBooking(bookingId, statusBaru)) {
            c45.trainModel();
            muatSemuaData();
        }
    }
}