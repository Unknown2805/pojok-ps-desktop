package ui;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import logic.RentalService;

public class LoginFrame extends JFrame {
    // Palet Dark Mode Modern
    public static final Color BG_CANVAS = new Color(11, 17, 32);
    public static final Color BG_CANVAS_ALT = new Color(17, 24, 39);
    public static final Color BG_CARD = new Color(19, 28, 49);
    public static final Color BG_CARD_TOP = new Color(26, 38, 66);
    public static final Color BG_INPUT = new Color(12, 19, 34);
    public static final Color BORDER_SUBTLE = new Color(38, 52, 77);
    public static final Color BORDER_INPUT = new Color(58, 78, 115);
    public static final Color ACCENT_CYAN = new Color(56, 189, 248);
    public static final Color ACCENT_BLUE = new Color(37, 99, 235);
    public static final Color TEXT_PRIMARY = new Color(248, 250, 252);
    public static final Color TEXT_SECONDARY = new Color(148, 163, 184);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    private JTextField txtUser;
    private JPasswordField txtPass;
    private JCheckBox chkShowPass;
    private final RentalService service = new RentalService();

    public LoginFrame() {
        initComponents();
    }

    private void initComponents() {
        setTitle("POJOK PS - Login Sistem Rental");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1120, 700);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);

        Image appIcon = loadLogoImage();
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        // Background Gradient Dark Canvas
        JPanel root = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, BG_CANVAS, getWidth(), getHeight(), BG_CANVAS_ALT);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());

                // Ambient glow halus di belakang card
                RadialGradientPaint glow = new RadialGradientPaint(
                    new Point(getWidth() / 2, getHeight() / 2),
                    340f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(37, 99, 235, 45), new Color(11, 17, 32, 0)}
                );
                g2.setPaint(glow);
                g2.fillOval(getWidth() / 2 - 340, getHeight() / 2 - 340, 680, 680);
                g2.dispose();
            }
        };

        // Card Login Rounded + Gradient Shading
        RoundedPanel card = new RoundedPanel(22, BG_CARD_TOP, BG_CARD, BORDER_SUBTLE);
        card.setLayout(new BorderLayout(0, 18));
        card.setPreferredSize(new Dimension(440, 540));
        card.setBorder(new EmptyBorder(28, 38, 28, 38));

        // Header Card
        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setOpaque(false);

        ImageIcon logoLogin = loadLogoIcon(96, 16);
        if (logoLogin != null) {
            JLabel lblLogo = new JLabel(logoLogin);
            lblLogo.setAlignmentX(CENTER_ALIGNMENT);
            headerPanel.add(lblLogo);
            headerPanel.add(Box.createVerticalStrut(10));
        }

        JLabel lblPill = createPillLabel("WITH C4.5 SYSTEM", new Color(14, 165, 233, 35), ACCENT_CYAN);
        lblPill.setFont(new Font("Segoe UI", Font.BOLD, 9));
        lblPill.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblTitle = new JLabel("POJOK PS");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTitle.setForeground(TEXT_PRIMARY);
        lblTitle.setAlignmentX(CENTER_ALIGNMENT);

        headerPanel.add(lblTitle);
        headerPanel.add(Box.createVerticalStrut(4));
        headerPanel.add(lblPill);
        headerPanel.add(Box.createVerticalStrut(4));

        // Form Input Rounded
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setOpaque(false);

        JLabel lblUser = new JLabel("Username");
        lblUser.setForeground(new Color(226, 232, 240));
        lblUser.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblUser.setAlignmentX(LEFT_ALIGNMENT);

        txtUser = createRoundedTextField("admin");

        JLabel lblPass = new JLabel("Password");
        lblPass.setForeground(new Color(226, 232, 240));
        lblPass.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblPass.setAlignmentX(LEFT_ALIGNMENT);

        txtPass = createRoundedPasswordField("admin123");
        char defaultEcho = txtPass.getEchoChar();

        chkShowPass = new JCheckBox("Tampilkan password");
        chkShowPass.setOpaque(false);
        chkShowPass.setForeground(TEXT_SECONDARY);
        chkShowPass.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkShowPass.setFocusPainted(false);
        chkShowPass.setCursor(new Cursor(Cursor.HAND_CURSOR));
        chkShowPass.setAlignmentX(LEFT_ALIGNMENT);
        chkShowPass.addActionListener(e -> {
            txtPass.setEchoChar(chkShowPass.isSelected() ? (char) 0 : defaultEcho);
        });

        formPanel.add(lblUser);
        formPanel.add(Box.createVerticalStrut(6));
        formPanel.add(txtUser);
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(lblPass);
        formPanel.add(Box.createVerticalStrut(6));
        formPanel.add(txtPass);
        formPanel.add(Box.createVerticalStrut(10));
        formPanel.add(chkShowPass);

        // Tombol Login Gradient
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 12));
        bottomPanel.setOpaque(false);

        JButton btnLogin = createGradientButton(
            "MASUK KE SISTEM",
            new Color(37, 99, 235),
            new Color(2, 132, 199),
            Color.WHITE,
            12
        );
        btnLogin.setPreferredSize(new Dimension(0, 44));

//        JLabel lblHint = new JLabel("Akun Demo: admin / admin123  •  kasir / kasir123", SwingConstants.CENTER);
//        lblHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
//        lblHint.setForeground(TEXT_MUTED);

        btnLogin.addActionListener(e -> prosesLogin());
        txtUser.addActionListener(e -> txtPass.requestFocus());
        txtPass.addActionListener(e -> prosesLogin());

        bottomPanel.add(btnLogin, BorderLayout.CENTER);
//        bottomPanel.add(lblHint, BorderLayout.SOUTH);

        card.add(headerPanel, BorderLayout.NORTH);
        card.add(formPanel, BorderLayout.CENTER);
        card.add(bottomPanel, BorderLayout.SOUTH);

        root.add(card);
        setContentPane(root);
    }

    // ==================== KOMPONEN UI CUSTOM MODERN ====================
    public static Image loadLogoImage() {
        String[] resourcePaths = {"/Assets/logo.png", "/Assets/logo.jpg", "/Assets/logo.jpeg", "/assets/logo.png", "/assets/logo.jpg", "/assets/logo.jpeg"};
        for (String path : resourcePaths) {
            try {
                URL url = LoginFrame.class.getResource(path);
                if (url != null) {
                    BufferedImage img = ImageIO.read(url);
                    if (img != null) {
                        return img;
                    }
                }
            } catch (Exception ignored) {}
        }

        String[] filePaths = {"/Assets/logo.png", "/Assets/logo.jpg", "/Assets/logo.jpeg", "/assets/logo.png", "/assets/logo.jpg", "/assets/logo.jpeg"};
        for (String path : filePaths) {
            File file = new File(path);
            if (file.exists() && file.isFile()) {
                try {
                    BufferedImage img = ImageIO.read(file);
                    if (img != null) {
                        return img;
                    }
                } catch (Exception ignored) {}
            }
        }
        return null;
    }

    public static ImageIcon loadLogoIcon(int maxSize, int cornerRadius) {
        Image raw = loadLogoImage();
        if (raw == null) {
            return null;
        }

        int srcW = raw.getWidth(null);
        int srcH = raw.getHeight(null);
        if (srcW <= 0 || srcH <= 0) {
            return null;
        }

        double scale = Math.min((double) maxSize / srcW, (double) maxSize / srcH);
        int dstW = Math.max(1, (int) Math.round(srcW * scale));
        int dstH = Math.max(1, (int) Math.round(srcH * scale));

        BufferedImage resized = new BufferedImage(dstW, dstH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = resized.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (cornerRadius > 0) {
            g2.setClip(new RoundRectangle2D.Float(0, 0, dstW, dstH, cornerRadius, cornerRadius));
        }
        g2.drawImage(raw, 0, 0, dstW, dstH, null);
        g2.dispose();

        return new ImageIcon(resized);
    }

    public static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color colorTop;
        private final Color colorBottom;
        private final Color borderColor;
        private Color leftAccent = null;

        public RoundedPanel(int radius, Color colorTop, Color colorBottom, Color borderColor) {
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

            GradientPaint gp = new GradientPaint(0, 0, colorTop, 0, h, colorBottom);
            g2.setPaint(gp);
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);

            if (leftAccent != null) {
                g2.setColor(leftAccent);
                g2.fillRoundRect(0, 0, 6, h - 1, 6, 6);
            }

            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static JLabel createPillLabel(String text, Color bg, Color fg) {
        JLabel lbl = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lbl.setForeground(fg);
        lbl.setOpaque(false);
        lbl.setBorder(new EmptyBorder(4, 12, 4, 12));
        return lbl;
    }

    public static JTextField createRoundedTextField(String initialText) {
        return createRoundedTextField(initialText, 38, 6);
    }

    public static JTextField createRoundedTextField(String initialText, int height, int padY) {
        final boolean[] focused = {false};
        JTextField field = new JTextField(initialText) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_INPUT);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(focused[0] ? ACCENT_CYAN : BORDER_INPUT);
                g2.setStroke(new BasicStroke(focused[0] ? 1.5f : 1.1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        field.setOpaque(false);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(ACCENT_CYAN);
        field.setSelectionColor(ACCENT_BLUE);
        field.setSelectedTextColor(Color.WHITE);
        field.setBorder(new EmptyBorder(padY, 11, padY, 11));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        field.setPreferredSize(new Dimension(0, height));
        field.setMinimumSize(new Dimension(60, height));
        field.setAlignmentX(LEFT_ALIGNMENT);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) { focused[0] = true; field.repaint(); }
            @Override
            public void focusLost(FocusEvent e) { focused[0] = false; field.repaint(); }
        });
        return field;
    }

    public static JPasswordField createRoundedPasswordField(String initialText) {
        final boolean[] focused = {false};
        JPasswordField field = new JPasswordField(initialText) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_INPUT);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(focused[0] ? ACCENT_CYAN : BORDER_INPUT);
                g2.setStroke(new BasicStroke(focused[0] ? 1.5f : 1.1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        field.setOpaque(false);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(ACCENT_CYAN);
        field.setSelectionColor(ACCENT_BLUE);
        field.setSelectedTextColor(Color.WHITE);
        field.setBorder(new EmptyBorder(6, 11, 6, 11));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.setPreferredSize(new Dimension(0, 38));
        field.setAlignmentX(LEFT_ALIGNMENT);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) { focused[0] = true; field.repaint(); }
            @Override
            public void focusLost(FocusEvent e) { focused[0] = false; field.repaint(); }
        });
        return field;
    }

    public static void styleDarkComboBox(JComboBox<String> combo, int height) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBackground(BG_INPUT);
        combo.setForeground(TEXT_PRIMARY);
        combo.setFocusable(false);
        combo.setOpaque(false);
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, height));
        combo.setMinimumSize(new Dimension(80, height));
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        combo.setBorder(new EmptyBorder(0, 6, 0, 4));

        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        int w = getWidth();
                        int h = getHeight();
                        g2.setColor(ACCENT_CYAN);
                        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        int cx = w / 2;
                        int cy = h / 2;
                        g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                        g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                        g2.dispose();
                    }
                };
                arrow.setContentAreaFilled(false);
                arrow.setBorderPainted(false);
                arrow.setFocusPainted(false);
                arrow.setOpaque(false);
                arrow.setCursor(new Cursor(Cursor.HAND_CURSOR));
                arrow.setPreferredSize(new Dimension(26, height));
                return arrow;
            }

            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_INPUT);
                g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
                g2.setColor(combo.isPopupVisible() ? ACCENT_CYAN : BORDER_INPUT);
                g2.setStroke(new BasicStroke(combo.isPopupVisible() ? 1.5f : 1.1f));
                g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
                g2.dispose();
                super.paint(g, c);
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                // Jangan timpa background dengan warna putih bawaan Windows L&F
            }

            @Override
            protected ComboPopup createPopup() {
                BasicComboPopup popup = new BasicComboPopup(comboBox) {
                    @Override
                    protected JScrollPane createScroller() {
                        JScrollPane sp = super.createScroller();
                        sp.getViewport().setBackground(BG_INPUT);
                        sp.setBackground(BG_INPUT);
                        sp.setBorder(null);
                        return sp;
                    }
                };
                popup.setBorder(BorderFactory.createLineBorder(BORDER_INPUT, 1));
                return popup;
            }
        });

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setFont(new Font("Segoe UI", Font.PLAIN, 13));
                if (index == -1) {
                    // Tampilan nilai terpilih di dalam kotak tertutup
                    setOpaque(false);
                    setBackground(new Color(0, 0, 0, 0));
                    setForeground(TEXT_PRIMARY);
                    setBorder(new EmptyBorder(0, 6, 0, 4));
                } else {
                    // Tampilan item saat dropdown terbuka
                    setOpaque(true);
                    setBorder(new EmptyBorder(6, 10, 6, 10));
                    if (isSelected) {
                        setBackground(ACCENT_BLUE);
                        setForeground(Color.WHITE);
                    } else {
                        setBackground(BG_INPUT);
                        setForeground(TEXT_PRIMARY);
                    }
                }
                return this;
            }
        });
    }

    public static JButton createGradientButton(String text, Color c1, Color c2, Color fg, int radius) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color start = c1;
                Color end = c2;
                if (!isEnabled()) {
                    start = new Color(51, 65, 85);
                    end = new Color(30, 41, 59);
                } else if (getModel().isPressed()) {
                    start = c1.darker();
                    end = c2.darker();
                } else if (getModel().isRollover()) {
                    start = c1.brighter();
                    end = c2.brighter();
                }

                GradientPaint gp = new GradientPaint(0, 0, start, getWidth(), getHeight(), end);
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setRolloverEnabled(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { btn.repaint(); }
            @Override
            public void mouseExited(MouseEvent e) { btn.repaint(); }
        });
        return btn;
    }

    private void prosesLogin() {
        String user = txtUser.getText();
        String pass = new String(txtPass.getPassword());

        if (user.isBlank() || pass.isBlank()) {
            JOptionPane.showMessageDialog(this, "Username dan password wajib diisi!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String[] akun = service.login(user, pass);
        if (akun.length > 0) {
            MainFrame main = new MainFrame(akun[1], akun[2]);
            main.setBounds(getBounds());
            main.setVisible(true);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Username atau password salah!", "Login Gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}