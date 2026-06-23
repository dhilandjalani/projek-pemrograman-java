import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.*;
import java.sql.*;
import java.util.ArrayList;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// ===== MODEL CLASS =====
class Barang {
    int id; String nama; double harga; int stok;
    Barang(int id, String nama, double harga, int stok) {
        this.id = id; this.nama = nama; this.harga = harga; this.stok = stok;
    }
    @Override public String toString() { return nama; }
}

class ItemKeranjang {
    int idBarang; String nama; double harga; int qty; double subtotal;
    ItemKeranjang(int idBarang, String nama, double harga, int qty, double subtotal) {
        this.idBarang = idBarang; this.nama = nama; this.harga = harga; this.qty = qty; this.subtotal = subtotal;
    }
}

public class AplikasiTokoBerkahJaya extends JFrame {

    Connection con; Statement stat; ResultSet rs;

    private DefaultTableModel modelBarang, modelTransaksi, modelKeranjang, modelLaporan;
    private JTable tabelBarang, tabelTransaksi, tabelKeranjang, tabelLaporan;

    private JTextField txtNamaBarang, txtHargaBarang, txtStokBarang;
    private JTextField txtQty, txtBayar, txtKembalian;
    private JTextField txtNamaCust, txtKontakCust, txtAlamatCust;
    private JComboBox<String> cbPilihCust;
    private JComboBox<Barang> cbPilihBarang;

    private JLabel lblErrNama, lblErrKontak, lblErrAlamat;
    private JLabel lblTotalBelanja, lblSaldoPemasukan;
    private JLabel lblStatusLogin;

    private JComboBox<String> cbFilterJam, cbFilterTanggal, cbFilterBulan, cbFilterTahun;
    private JTextField txtCariNama, txtCariKontak, txtCariAlamat;
    private JLabel lblTotalLaporan;

    private JButton btnAdd, btnEdit, btnDel, btnSimpanCust;
    private JButton btnHapusLaporan;

    private JPanel cardPanel;
    private CardLayout cl = new CardLayout();
    private ArrayList<ItemKeranjang> listKeranjang = new ArrayList<>();
    private double totalBelanjaan = 0;
    private String roleUserSekarang = "";
    private String usernameSekarang = "";

    private final Color PRIMER     = new Color(238, 77, 45);
    private final Color HIJAU      = new Color(39, 174, 96);
    private final Color BIRU       = new Color(41, 128, 185);
    private final Color BG_APP     = new Color(248, 249, 250);
    private final Color BG_CARD    = Color.WHITE;
    private final Color TXT_MUTED  = new Color(100, 100, 110);
    private final Color TXT_BLACK  = new Color(30, 30, 30);
    private final Color BORDER_CLR = new Color(220, 220, 228);
    private final Color ABU        = new Color(108, 117, 125);
    private final Color MERAH_ERR  = new Color(220, 53, 69);
    private final Color UNGU       = new Color(142, 68, 173);

    private final Font FONT_TITLE  = new Font("SansSerif", Font.BOLD, 22);
    private final Font FONT_HEADER = new Font("SansSerif", Font.BOLD, 13);
    private final Font FONT_BODY   = new Font("SansSerif", Font.PLAIN, 13);
    private final Font FONT_MONO   = new Font("Monospaced", Font.BOLD, 16);
    private final Font FONT_ERR    = new Font("SansSerif", Font.ITALIC, 11);

    private NumberFormat rupiahFmt = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    public AplikasiTokoBerkahJaya() {
        koneksi();
        applyGlobalLAF();
        setTitle("Sistem Kasir — Toko Berkah Jaya");
        setSize(1400, 880);
        setMinimumSize(new Dimension(1100, 700));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        btnAdd        = buatTombol("Simpan Barang",       HIJAU,  Color.WHITE);
        btnEdit       = buatTombol("Ubah Barang",         BIRU,   Color.WHITE);
        btnDel        = buatTombol("Hapus Barang",        PRIMER, Color.WHITE);
        btnSimpanCust = buatTombol("Daftarkan Pelanggan", HIJAU,  Color.WHITE);

        cardPanel = new JPanel(cl);
        initAuthPanels();
        initMainApp();
        add(cardPanel);
        cl.show(cardPanel, "login");
    }

    // ===== KONEKSI =====
    private void koneksi() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con  = DriverManager.getConnection("jdbc:mysql://localhost/toko_berkah_jaya", "root", "");
            stat = con.createStatement();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                "Gagal konek ke database!\nPastikan XAMPP Apache & MySQL sudah aktif.",
                "Koneksi Gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void applyGlobalLAF() {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        UIManager.put("Table.font",       FONT_BODY);
        UIManager.put("Table.foreground", TXT_BLACK);
        UIManager.put("TableHeader.font", FONT_HEADER);
        UIManager.put("Button.font",      FONT_BODY);
        UIManager.put("Label.font",       FONT_BODY);
        UIManager.put("TextField.font",   FONT_BODY);
        UIManager.put("ComboBox.font",    FONT_BODY);
    }

    private JButton buatTombol(String teks, Color bg, Color fg) {
        JButton b = new JButton(teks);
        b.setBackground(bg); b.setForeground(fg);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setOpaque(true);
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(bg.darker()); }
            public void mouseExited(MouseEvent e)  { b.setBackground(bg); }
        });
        return b;
    }

    private JPanel buatCard(String judul) {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBackground(BG_CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_CLR, 1, true),
            new EmptyBorder(14, 14, 14, 14)));
        if (judul != null && !judul.isEmpty()) {
            JLabel lbl = new JLabel(judul);
            lbl.setFont(FONT_HEADER);
            lbl.setForeground(PRIMER);
            lbl.setBorder(new EmptyBorder(0, 0, 10, 0));
            p.add(lbl, BorderLayout.NORTH);
        }
        return p;
    }

    private void rapikanTabel(JTable t) {
        t.setRowHeight(30);
        t.setFont(new Font("SansSerif", Font.PLAIN, 13));
        t.setForeground(new Color(20, 20, 20));
        t.setGridColor(BORDER_CLR);
        t.setShowVerticalLines(false);
        t.setBackground(Color.WHITE);
        t.setSelectionBackground(new Color(255, 225, 215));
        t.setSelectionForeground(new Color(20, 20, 20));
        t.setFillsViewportHeight(true);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setForeground(new Color(20, 20, 20));
                c.setBackground(isSelected ? new Color(255, 225, 215) : (row % 2 == 0 ? Color.WHITE : new Color(252, 252, 254)));
                return c;
            }
        };
        for (int i = 0; i < t.getColumnCount(); i++)
            t.getColumnModel().getColumn(i).setCellRenderer(renderer);

        JTableHeader header = t.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 13));
        header.setBackground(PRIMER);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setBackground(PRIMER); c.setForeground(Color.WHITE);
                c.setFont(new Font("SansSerif", Font.BOLD, 13));
                return c;
            }
        };
        header.setDefaultRenderer(headerRenderer);
    }

    private JPanel buatInputRow(String label, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(8, 4));
        row.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(FONT_BODY); lbl.setForeground(TXT_MUTED);
        lbl.setPreferredSize(new Dimension(160, 26));
        row.add(lbl, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private JLabel buatLabelError(String teks) {
        JLabel lbl = new JLabel("  ⚠ " + teks);
        lbl.setFont(FONT_ERR); lbl.setForeground(MERAH_ERR);
        lbl.setVisible(false);
        return lbl;
    }

    private void setFieldError(JTextField field, boolean error) {
        if (error) {
            field.setBorder(BorderFactory.createLineBorder(MERAH_ERR, 2));
            field.setBackground(new Color(255, 245, 245));
        } else {
            field.setBorder(UIManager.getBorder("TextField.border"));
            field.setBackground(Color.WHITE);
        }
    }

    private boolean isDuplikatPelanggan(String nama, String kontak) {
        try {
            ResultSet cek = stat.executeQuery(
                "SELECT COUNT(*) AS c FROM pelanggan WHERE nama_pelanggan='" + nama + "' AND kontak='" + kontak + "'");
            if (cek.next()) return cek.getInt("c") > 0;
        } catch (Exception ignored) {}
        return false;
    }

    // ===== AUTH =====
    private void initAuthPanels() {
        cardPanel.add(buatAuthUI(true),  "login");
        cardPanel.add(buatAuthUI(false), "register");
    }

    private JPanel buatAuthUI(boolean isLogin) {
        JPanel bg = new JPanel(new GridBagLayout());
        bg.setBackground(PRIMER);

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(new EmptyBorder(40, 40, 40, 40));
        box.setBackground(BG_CARD);
        box.setPreferredSize(new Dimension(380, isLogin ? 410 : 470));

        JLabel logo = new JLabel("🏪 TOKO BERKAH JAYA", SwingConstants.CENTER);
        logo.setAlignmentX(CENTER_ALIGNMENT);
        logo.setFont(new Font("SansSerif", Font.BOLD, 22));
        logo.setForeground(PRIMER);

        JLabel sub = new JLabel(isLogin ? "Masuk ke Sistem" : "Buat Akun Baru", SwingConstants.CENTER);
        sub.setAlignmentX(CENTER_ALIGNMENT);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 13));
        sub.setForeground(TXT_MUTED);

        JTextField fUser = new JTextField();
        fUser.setMaximumSize(new Dimension(300, 40));
        fUser.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(BorderFactory.createLineBorder(BORDER_CLR), "Username"),
            new EmptyBorder(2, 4, 2, 4)));

        JPasswordField fPass = new JPasswordField();
        fPass.setMaximumSize(new Dimension(300, 40));
        fPass.setEchoChar('●');
        fPass.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(BorderFactory.createLineBorder(BORDER_CLR), "Password"),
            new EmptyBorder(2, 4, 2, 4)));

        JComboBox<String> cbRole = new JComboBox<>(new String[]{"Admin", "Kasir"});
        cbRole.setMaximumSize(new Dimension(300, 40));
        cbRole.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(BORDER_CLR), "Jabatan / Role"));
        cbRole.setVisible(!isLogin);

        JCheckBox showPw = new JCheckBox("Tampilkan password");
        showPw.setAlignmentX(CENTER_ALIGNMENT);
        showPw.setBackground(BG_CARD);
        showPw.setFont(new Font("SansSerif", Font.PLAIN, 12));
        showPw.addActionListener(e -> fPass.setEchoChar(showPw.isSelected() ? (char) 0 : '●'));

        JButton btnAksi = buatTombol(isLogin ? "MASUK" : "DAFTAR", PRIMER, Color.WHITE);
        btnAksi.setAlignmentX(CENTER_ALIGNMENT);
        btnAksi.setMaximumSize(new Dimension(300, 44));

        JButton btnSwitch = new JButton(isLogin ? "Belum punya akun? Daftar di sini" : "Sudah punya akun? Login");
        btnSwitch.setAlignmentX(CENTER_ALIGNMENT);
        btnSwitch.setContentAreaFilled(false); btnSwitch.setBorderPainted(false);
        btnSwitch.setForeground(PRIMER);
        btnSwitch.setFont(new Font("SansSerif", Font.PLAIN, 12));
        btnSwitch.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        box.add(logo); box.add(Box.createRigidArea(new Dimension(0, 4)));
        box.add(sub);  box.add(Box.createRigidArea(new Dimension(0, 28)));
        box.add(fUser); box.add(Box.createRigidArea(new Dimension(0, 12)));
        box.add(fPass);
        if (!isLogin) { box.add(Box.createRigidArea(new Dimension(0, 12))); box.add(cbRole); }
        box.add(Box.createRigidArea(new Dimension(0, 6)));
        box.add(showPw); box.add(Box.createRigidArea(new Dimension(0, 20)));
        box.add(btnAksi); box.add(Box.createRigidArea(new Dimension(0, 10)));
        box.add(btnSwitch);
        bg.add(box);

        btnAksi.addActionListener(e -> {
            String u = fUser.getText().trim();
            String p = new String(fPass.getPassword());
            if (u.isEmpty() || p.isEmpty()) {
                JOptionPane.showMessageDialog(null, "Username & Password wajib diisi!", "Perhatian", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                if (isLogin) {
                    rs = stat.executeQuery("SELECT * FROM users WHERE username='" + u + "' AND password='" + p + "'");
                    if (rs.next()) {
                        roleUserSekarang    = rs.getString("role");
                        usernameSekarang    = u;
                        cl.show(cardPanel, "main");
                        updateUI();
                        terapkanHakAkses();
                        if (lblStatusLogin != null)
                            lblStatusLogin.setText("Login sebagai: " + u + "  |  Role: " + roleUserSekarang + "  ");
                    } else {
                        JOptionPane.showMessageDialog(null, "Username atau password salah!", "Login Gagal", JOptionPane.ERROR_MESSAGE);
                    }
                } else {
                    String role = cbRole.getSelectedItem().toString();
                    stat.executeUpdate("INSERT INTO users (username, password, role) VALUES ('" + u + "','" + p + "','" + role + "')");
                    JOptionPane.showMessageDialog(null, "Akun berhasil dibuat! Silakan login.", "Sukses", JOptionPane.INFORMATION_MESSAGE);
                    cl.show(cardPanel, "login");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, "Username sudah dipakai atau terjadi error database.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        btnSwitch.addActionListener(e -> cl.show(cardPanel, isLogin ? "register" : "login"));
        return bg;
    }

    private void terapkanHakAkses() {
        boolean isAdmin = roleUserSekarang.equalsIgnoreCase("Admin");
        txtNamaBarang.setEnabled(isAdmin); txtHargaBarang.setEnabled(isAdmin); txtStokBarang.setEnabled(isAdmin);
        btnAdd.setEnabled(isAdmin); btnEdit.setEnabled(isAdmin); btnDel.setEnabled(isAdmin);
        if (btnHapusLaporan != null) { btnHapusLaporan.setEnabled(isAdmin); btnHapusLaporan.setVisible(isAdmin); }
    }

    // ===== MAIN APP =====
    private void initMainApp() {
        JPanel mainContainer = new JPanel(new BorderLayout(0, 0));
        mainContainer.setBackground(BG_APP);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMER);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel lblTitle = new JLabel("🏪  TOKO BERKAH JAYA  —  by Dhilan Djalani");
        lblTitle.setFont(FONT_TITLE); lblTitle.setForeground(Color.WHITE);
        lblStatusLogin = new JLabel("", SwingConstants.RIGHT);
        lblStatusLogin.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblStatusLogin.setForeground(new Color(255, 200, 180));
        JButton btnLogout = buatTombol("Keluar 🚪", Color.WHITE, PRIMER);
        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        headerRight.setOpaque(false);
        headerRight.add(lblStatusLogin); headerRight.add(btnLogout);
        header.add(lblTitle, BorderLayout.WEST); header.add(headerRight, BorderLayout.EAST);
        mainContainer.add(header, BorderLayout.NORTH);
        btnLogout.addActionListener(e -> cl.show(cardPanel, "login"));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(FONT_HEADER); tabs.setBackground(BG_APP);
        tabs.addTab("🛒  Kasir & Transaksi", buatTabKasir());
        tabs.addTab("📦  Manajemen Produk",  buatTabProduk());
        tabs.addTab("👤  Data Pelanggan",    buatTabPelanggan());
        tabs.addTab("📊  Laporan Omset",     buatTabLaporan());
        tabs.addChangeListener(e -> { if (tabs.getSelectedIndex() == 3) tampilkanLaporan(); });

        mainContainer.add(tabs, BorderLayout.CENTER);
        cardPanel.add(mainContainer, "main");
    }

    // ===== TAB KASIR =====
    private JPanel buatTabKasir() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBackground(BG_APP); p.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel kiri = buatCard("Pilih Barang ke Keranjang");
        JPanel fForm = new JPanel(); fForm.setLayout(new BoxLayout(fForm, BoxLayout.Y_AXIS)); fForm.setOpaque(false);
        cbPilihCust = new JComboBox<>(); cbPilihBarang = new JComboBox<>(); txtQty = new JTextField("1");
        fForm.add(buatInputRow("Pelanggan:", cbPilihCust)); fForm.add(Box.createRigidArea(new Dimension(0, 10)));
        fForm.add(buatInputRow("Pilih Barang:", cbPilihBarang)); fForm.add(Box.createRigidArea(new Dimension(0, 10)));
        fForm.add(buatInputRow("Jumlah (Qty):", txtQty)); fForm.add(Box.createRigidArea(new Dimension(0, 14)));
        JButton btnTambah = buatTombol("＋  Masukkan ke Keranjang", HIJAU, Color.WHITE);
        btnTambah.setAlignmentX(CENTER_ALIGNMENT); fForm.add(btnTambah); kiri.add(fForm, BorderLayout.CENTER);

        JPanel infoTotal = new JPanel(new BorderLayout());
        infoTotal.setBackground(new Color(255, 240, 235));
        infoTotal.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PRIMER, 1, true), new EmptyBorder(10, 14, 10, 14)));
        JLabel lblTotTitle = new JLabel("Total Belanja:"); lblTotTitle.setFont(FONT_BODY);
        lblTotalBelanja = new JLabel("Rp 0", SwingConstants.RIGHT); lblTotalBelanja.setFont(FONT_MONO); lblTotalBelanja.setForeground(PRIMER);
        infoTotal.add(lblTotTitle, BorderLayout.WEST); infoTotal.add(lblTotalBelanja, BorderLayout.EAST);

        JPanel fBayar = new JPanel(); fBayar.setLayout(new BoxLayout(fBayar, BoxLayout.Y_AXIS)); fBayar.setOpaque(false); fBayar.setBorder(new EmptyBorder(10, 0, 0, 0));
        txtBayar = new JTextField(); txtKembalian = new JTextField("Rp 0"); txtKembalian.setEditable(false); txtKembalian.setBackground(new Color(245, 255, 245));
        fBayar.add(buatInputRow("Uang Bayar (Rp):", txtBayar)); fBayar.add(Box.createRigidArea(new Dimension(0, 8)));
        fBayar.add(buatInputRow("Kembalian (Rp):", txtKembalian));
        JButton btnProses = buatTombol("💳  PROSES PEMBAYARAN", HIJAU, Color.WHITE); btnProses.setFont(new Font("SansSerif", Font.BOLD, 15));
        JPanel kiriBottom = new JPanel(new BorderLayout(8, 8)); kiriBottom.setOpaque(false);
        kiriBottom.add(infoTotal, BorderLayout.NORTH); kiriBottom.add(fBayar, BorderLayout.CENTER); kiriBottom.add(btnProses, BorderLayout.SOUTH);
        kiri.add(kiriBottom, BorderLayout.SOUTH);

        JPanel tengah = buatCard("🛒  Keranjang Belanja");
        modelKeranjang = new DefaultTableModel(new String[]{"Nama Barang", "Harga Satuan", "Qty", "Subtotal"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        tabelKeranjang = new JTable(modelKeranjang); rapikanTabel(tabelKeranjang);
        tengah.add(new JScrollPane(tabelKeranjang), BorderLayout.CENTER);
        JButton btnHapusItem = buatTombol("❌  Hapus Item Dipilih", PRIMER, Color.WHITE); tengah.add(btnHapusItem, BorderLayout.SOUTH);

        JPanel kanan = buatCard("📋  Riwayat Transaksi");
        modelTransaksi = new DefaultTableModel(new String[]{"ID", "Waktu", "Pelanggan", "Item", "Total (Rp)"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        tabelTransaksi = new JTable(modelTransaksi); rapikanTabel(tabelTransaksi);
        kanan.add(new JScrollPane(tabelTransaksi), BorderLayout.CENTER);
        JPanel saldoBox = new JPanel(new BorderLayout()); saldoBox.setBackground(new Color(235, 245, 255));
        saldoBox.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BIRU, 1, true), new EmptyBorder(10, 14, 10, 14)));
        JLabel saldoTitle = new JLabel("Total Omset Keseluruhan:"); saldoTitle.setFont(FONT_BODY); saldoTitle.setForeground(BIRU);
        lblSaldoPemasukan = new JLabel("Rp 0", SwingConstants.RIGHT); lblSaldoPemasukan.setFont(FONT_MONO); lblSaldoPemasukan.setForeground(BIRU);
        saldoBox.add(saldoTitle, BorderLayout.WEST); saldoBox.add(lblSaldoPemasukan, BorderLayout.EAST);
        JPanel kananBottom = new JPanel(new BorderLayout(6, 6)); kananBottom.setOpaque(false); kananBottom.add(saldoBox, BorderLayout.SOUTH);
        kanan.add(kananBottom, BorderLayout.SOUTH);

        JSplitPane sp1 = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, kiri, tengah); sp1.setDividerLocation(320);
        JSplitPane sp2 = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, sp1, kanan); sp2.setDividerLocation(750); sp2.setResizeWeight(0.65);
        p.add(sp2, BorderLayout.CENTER);

        btnTambah.addActionListener(e -> {
            try {
                Barang b = (Barang) cbPilihBarang.getSelectedItem();
                int qty = Integer.parseInt(txtQty.getText().trim());
                if (b == null || qty <= 0) { JOptionPane.showMessageDialog(null, "Pilih barang & qty valid!"); return; }
                if (qty > b.stok) { JOptionPane.showMessageDialog(null, "Stok tersisa " + b.stok + " unit!"); return; }
                double sub = b.harga * qty;
                listKeranjang.add(new ItemKeranjang(b.id, b.nama, b.harga, qty, sub));
                totalBelanjaan += sub; lblTotalBelanja.setText(rupiahFmt.format(totalBelanjaan));
                modelKeranjang.addRow(new Object[]{b.nama, rupiahFmt.format(b.harga), qty, rupiahFmt.format(sub)});
                txtQty.setText("1");
            } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(null, "Isi qty dengan angka!"); }
        });
        btnHapusItem.addActionListener(e -> {
            int r = tabelKeranjang.getSelectedRow();
            if (r >= 0) { totalBelanjaan -= listKeranjang.get(r).subtotal; lblTotalBelanja.setText(rupiahFmt.format(totalBelanjaan)); listKeranjang.remove(r); modelKeranjang.removeRow(r); }
            else JOptionPane.showMessageDialog(null, "Pilih item yang mau dihapus dulu!");
        });
        btnProses.addActionListener(e -> {
            if (listKeranjang.isEmpty()) { JOptionPane.showMessageDialog(null, "Keranjang masih kosong!"); return; }
            String bayarStr = txtBayar.getText().trim();
            if (bayarStr.isEmpty()) { JOptionPane.showMessageDialog(null, "Masukkan jumlah bayar!"); return; }
            try {
                double bayar = Double.parseDouble(bayarStr);
                if (bayar < totalBelanjaan) { JOptionPane.showMessageDialog(null, "Uang bayar kurang!"); return; }
                double kembalian = bayar - totalBelanjaan;
                txtKembalian.setText(rupiahFmt.format(kembalian));
                String namaCust = cbPilihCust.getSelectedItem().toString();
                StringBuilder sb = new StringBuilder();
                for (ItemKeranjang item : listKeranjang) {
                    sb.append(item.nama).append(" x").append(item.qty).append(", ");
                    stat.executeUpdate("UPDATE barang SET stok = stok - " + item.qty + " WHERE id_barang=" + item.idBarang);
                }
                stat.executeUpdate("INSERT INTO transaksi (waktu, customer, item, total) VALUES (NOW(),'" + namaCust + "','" + sb + "'," + totalBelanjaan + ")");
                JOptionPane.showMessageDialog(null, "✅ Transaksi Berhasil!\nKembalian: " + rupiahFmt.format(kembalian), "Sukses", JOptionPane.INFORMATION_MESSAGE);
                listKeranjang.clear(); modelKeranjang.setRowCount(0);
                totalBelanjaan = 0; lblTotalBelanja.setText("Rp 0"); txtBayar.setText(""); txtKembalian.setText("Rp 0");
                muatRiwayatTransaksi(); muatSaldoOmset(); muatDataBarang();
            } catch (Exception ex) { JOptionPane.showMessageDialog(null, "Input tidak valid: " + ex.getMessage()); }
        });
        return p;
    }

    private void muatRiwayatTransaksi() {
        if (modelTransaksi == null) return;
        modelTransaksi.setRowCount(0);
        try {
            rs = stat.executeQuery("SELECT * FROM transaksi ORDER BY id_transaksi DESC");
            while (rs.next())
                modelTransaksi.addRow(new Object[]{rs.getInt("id_transaksi"), rs.getString("waktu"), rs.getString("customer"), rs.getString("item"), rupiahFmt.format(rs.getDouble("total"))});
        } catch (Exception ignored) {}
    }

    private void muatSaldoOmset() {
        try {
            double totalSaldo = 0;
            rs = stat.executeQuery("SELECT SUM(total) AS total FROM transaksi");
            if (rs.next()) totalSaldo = rs.getDouble("total");
            lblSaldoPemasukan.setText(rupiahFmt.format(totalSaldo));
        } catch (Exception ignored) {}
    }

    private void muatDataBarang() {
        try {
            modelBarang.setRowCount(0); cbPilihBarang.removeAllItems();
            rs = stat.executeQuery("SELECT * FROM barang ORDER BY nama_barang");
            while (rs.next()) {
                Barang b = new Barang(rs.getInt("id_barang"), rs.getString("nama_barang"), rs.getDouble("harga"), rs.getInt("stok"));
                modelBarang.addRow(new Object[]{b.id, b.nama, rupiahFmt.format(b.harga), b.stok});
                cbPilihBarang.addItem(b);
            }
        } catch (Exception ignored) {}
    }

    // ===== TAB PRODUK =====
    private JPanel buatTabProduk() {
        JPanel p = new JPanel(new BorderLayout(12, 12)); p.setBackground(BG_APP); p.setBorder(new EmptyBorder(14, 14, 14, 14));
        JPanel formCard = buatCard("Form Input Produk (Admin Only)");
        JPanel fGrid = new JPanel(); fGrid.setLayout(new BoxLayout(fGrid, BoxLayout.Y_AXIS)); fGrid.setOpaque(false);
        txtNamaBarang = new JTextField(); txtHargaBarang = new JTextField(); txtStokBarang = new JTextField();
        fGrid.add(buatInputRow("Nama Barang:", txtNamaBarang)); fGrid.add(Box.createRigidArea(new Dimension(0, 10)));
        fGrid.add(buatInputRow("Harga (Rp):", txtHargaBarang)); fGrid.add(Box.createRigidArea(new Dimension(0, 10)));
        fGrid.add(buatInputRow("Stok Awal:", txtStokBarang)); formCard.add(fGrid, BorderLayout.CENTER);
        JPanel bPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)); bPanel.setOpaque(false);
        bPanel.add(btnAdd); bPanel.add(btnEdit); bPanel.add(btnDel);
        JButton btnResetForm = buatTombol("Reset Form", ABU, Color.WHITE); bPanel.add(btnResetForm);
        formCard.add(bPanel, BorderLayout.SOUTH);
        JPanel tabelCard = buatCard("Daftar Stok Produk");
        modelBarang = new DefaultTableModel(new String[]{"ID", "Nama Produk", "Harga (Rp)", "Stok"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        tabelBarang = new JTable(modelBarang); rapikanTabel(tabelBarang);
        tabelCard.add(new JScrollPane(tabelBarang), BorderLayout.CENTER);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, formCard, tabelCard); split.setDividerLocation(360);
        p.add(split, BorderLayout.CENTER);
        btnAdd.addActionListener(e -> { try { stat.executeUpdate("INSERT INTO barang (nama_barang, harga, stok) VALUES ('" + txtNamaBarang.getText() + "'," + txtHargaBarang.getText() + "," + txtStokBarang.getText() + ")"); updateUI(); clearFormBarang(); JOptionPane.showMessageDialog(null, "Barang berhasil ditambahkan!"); } catch (Exception ex) { JOptionPane.showMessageDialog(null, "Gagal: " + ex.getMessage()); } });
        btnEdit.addActionListener(e -> { int r = tabelBarang.getSelectedRow(); if (r < 0) { JOptionPane.showMessageDialog(null, "Pilih barang dulu!"); return; } try { stat.executeUpdate("UPDATE barang SET nama_barang='" + txtNamaBarang.getText() + "', harga=" + txtHargaBarang.getText() + ", stok=" + txtStokBarang.getText() + " WHERE id_barang=" + modelBarang.getValueAt(r, 0)); updateUI(); clearFormBarang(); JOptionPane.showMessageDialog(null, "Data diperbarui!"); } catch (Exception ex) { JOptionPane.showMessageDialog(null, "Gagal: " + ex.getMessage()); } });
        btnDel.addActionListener(e -> { int r = tabelBarang.getSelectedRow(); if (r < 0) { JOptionPane.showMessageDialog(null, "Pilih barang dulu!"); return; } int ok = JOptionPane.showConfirmDialog(null, "Hapus \"" + modelBarang.getValueAt(r, 1) + "\"?", "Konfirmasi", JOptionPane.YES_NO_OPTION); if (ok == JOptionPane.YES_OPTION) { try { stat.executeUpdate("DELETE FROM barang WHERE id_barang=" + modelBarang.getValueAt(r, 0)); updateUI(); clearFormBarang(); } catch (Exception ex) { JOptionPane.showMessageDialog(null, "Gagal: " + ex.getMessage()); } } });
        btnResetForm.addActionListener(e -> clearFormBarang());
        tabelBarang.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { int r = tabelBarang.getSelectedRow(); if (r >= 0) { txtNamaBarang.setText(modelBarang.getValueAt(r, 1).toString()); txtHargaBarang.setText(modelBarang.getValueAt(r, 2).toString()); txtStokBarang.setText(modelBarang.getValueAt(r, 3).toString()); } } });
        return p;
    }

    // ===== TAB PELANGGAN =====
    private JPanel buatTabPelanggan() {
        JPanel p = new JPanel(new BorderLayout(12, 12)); p.setBackground(BG_APP); p.setBorder(new EmptyBorder(14, 14, 14, 14));
        JPanel formCard = buatCard("Daftarkan Pelanggan Baru");
        JPanel fGrid = new JPanel(); fGrid.setLayout(new BoxLayout(fGrid, BoxLayout.Y_AXIS)); fGrid.setOpaque(false);
        txtNamaCust = new JTextField(); txtKontakCust = new JTextField(); txtAlamatCust = new JTextField();
        lblErrNama   = buatLabelError("Nama pelanggan wajib diisi.");
        lblErrKontak = buatLabelError("No. telepon wajib diisi.");
        lblErrAlamat = buatLabelError("Alamat wajib diisi.");
        txtNamaCust.addKeyListener(new KeyAdapter()   { public void keyTyped(KeyEvent e) { setFieldError(txtNamaCust,   false); lblErrNama.setVisible(false);   } });
        txtKontakCust.addKeyListener(new KeyAdapter() { public void keyTyped(KeyEvent e) { setFieldError(txtKontakCust, false); lblErrKontak.setVisible(false); } });
        txtAlamatCust.addKeyListener(new KeyAdapter() { public void keyTyped(KeyEvent e) { setFieldError(txtAlamatCust, false); lblErrAlamat.setVisible(false); } });
        fGrid.add(buatInputRow("Nama Pelanggan:", txtNamaCust)); fGrid.add(lblErrNama); fGrid.add(Box.createRigidArea(new Dimension(0, 8)));
        fGrid.add(buatInputRow("No. Telepon:", txtKontakCust)); fGrid.add(lblErrKontak); fGrid.add(Box.createRigidArea(new Dimension(0, 8)));
        fGrid.add(buatInputRow("Alamat:", txtAlamatCust)); fGrid.add(lblErrAlamat);
        formCard.add(fGrid, BorderLayout.CENTER); formCard.add(btnSimpanCust, BorderLayout.SOUTH);
        btnSimpanCust.addActionListener(e -> {
            String nama = txtNamaCust.getText().trim(), kontak = txtKontakCust.getText().trim(), alamat = txtAlamatCust.getText().trim();
            setFieldError(txtNamaCust, false); lblErrNama.setVisible(false);
            setFieldError(txtKontakCust, false); lblErrKontak.setVisible(false);
            setFieldError(txtAlamatCust, false); lblErrAlamat.setVisible(false);
            boolean err = false;
            if (nama.isEmpty()) { setFieldError(txtNamaCust, true); lblErrNama.setVisible(true); err = true; }
            if (kontak.isEmpty()) { setFieldError(txtKontakCust, true); lblErrKontak.setVisible(true); err = true; }
            if (alamat.isEmpty()) { setFieldError(txtAlamatCust, true); lblErrAlamat.setVisible(true); err = true; }
            if (err) return;
            if (isDuplikatPelanggan(nama, kontak)) {
                JOptionPane.showMessageDialog(null, "⚠ Pelanggan \"" + nama + "\" dengan No. Telepon " + kontak + " sudah terdaftar!", "Data Duplikat", JOptionPane.WARNING_MESSAGE);
                setFieldError(txtNamaCust, true); setFieldError(txtKontakCust, true); return;
            }
            try {
                stat.executeUpdate("INSERT INTO pelanggan (nama_pelanggan, kontak, alamat) VALUES ('" + nama + "','" + kontak + "','" + alamat + "')");
                JOptionPane.showMessageDialog(null, "✅ Pelanggan \"" + nama + "\" berhasil didaftarkan!", "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                txtNamaCust.setText(""); txtKontakCust.setText(""); txtAlamatCust.setText(""); updateUI();
            } catch (Exception ex) { JOptionPane.showMessageDialog(null, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); }
        });
        p.add(formCard, BorderLayout.NORTH);
        JLabel hint = new JLabel("  ℹ️ Pelanggan terdaftar otomatis muncul di dropdown Kasir.", SwingConstants.LEFT);
        hint.setFont(new Font("SansSerif", Font.ITALIC, 13)); hint.setForeground(TXT_MUTED); p.add(hint, BorderLayout.CENTER);
        return p;
    }

    // ===== TAB LAPORAN =====
    private JPanel buatTabLaporan() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBackground(BG_APP); p.setBorder(new EmptyBorder(14, 14, 14, 14));

        // --- Filter Waktu ---
        JPanel filterWaktuCard = buatCard("🕐  Filter Berdasarkan Waktu");
        JPanel fWaktu = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6)); fWaktu.setOpaque(false);
        cbFilterJam = new JComboBox<>(); cbFilterJam.addItem("Semua Jam");
        cbFilterTanggal = new JComboBox<>(); cbFilterTanggal.addItem("Semua Tanggal");
        cbFilterBulan = new JComboBox<>(); cbFilterBulan.addItem("Semua Bulan");
        cbFilterTahun = new JComboBox<>(); cbFilterTahun.addItem("Semua Tahun");
        for (int i = 0; i <= 23; i++) cbFilterJam.addItem(String.format("Jam %02d:00", i));
        for (int i = 1; i <= 31; i++) cbFilterTanggal.addItem("Tgl " + i);
        for (String nb : new String[]{"Januari","Februari","Maret","April","Mei","Juni","Juli","Agustus","September","Oktober","November","Desember"}) cbFilterBulan.addItem(nb);
        int tahunNow = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
        for (int y = tahunNow; y >= tahunNow - 5; y--) cbFilterTahun.addItem(String.valueOf(y));
        fWaktu.add(new JLabel("Jam:")); fWaktu.add(cbFilterJam);
        fWaktu.add(new JLabel("Tanggal:")); fWaktu.add(cbFilterTanggal);
        fWaktu.add(new JLabel("Bulan:")); fWaktu.add(cbFilterBulan);
        fWaktu.add(new JLabel("Tahun:")); fWaktu.add(cbFilterTahun);
        filterWaktuCard.add(fWaktu, BorderLayout.CENTER);

        // --- Filter Pelanggan ---
        JPanel filterCariCard = buatCard("🔍  Cari Berdasarkan Data Pelanggan");
        JPanel fCari = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6)); fCari.setOpaque(false);
        txtCariNama = new JTextField(14); txtCariKontak = new JTextField(12); txtCariAlamat = new JTextField(16);
        fCari.add(new JLabel("Nama Pelanggan:")); fCari.add(txtCariNama);
        fCari.add(new JLabel("No. Telepon:"));    fCari.add(txtCariKontak);
        fCari.add(new JLabel("Alamat:"));         fCari.add(txtCariAlamat);
        JButton btnCari = buatTombol("🔍 Cari", BIRU, Color.WHITE);
        JButton btnResetCari = buatTombol("✖ Reset", ABU, Color.WHITE);
        fCari.add(btnCari); fCari.add(btnResetCari);
        filterCariCard.add(fCari, BorderLayout.CENTER);

        // --- Tombol Aksi ---
        JPanel aksiPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); aksiPanel.setOpaque(false);
        JButton btnFilter     = buatTombol("📊 Tampilkan Laporan", BIRU,  Color.WHITE);
        JButton btnUpdateData = buatTombol("🔄 Update Data",       ABU,   Color.WHITE);
        // ===== TOMBOL DOWNLOAD PDF (BARU) =====
        JButton btnDownloadPDF = buatTombol("📄 Download PDF", UNGU, Color.WHITE);
        btnHapusLaporan = buatTombol("🗑 Hapus Transaksi Dipilih", PRIMER, Color.WHITE);
        aksiPanel.add(btnFilter); aksiPanel.add(btnUpdateData); aksiPanel.add(btnDownloadPDF); aksiPanel.add(btnHapusLaporan);

        JPanel panelAtas = new JPanel(); panelAtas.setLayout(new BoxLayout(panelAtas, BoxLayout.Y_AXIS)); panelAtas.setOpaque(false);
        panelAtas.add(filterWaktuCard); panelAtas.add(Box.createRigidArea(new Dimension(0, 8)));
        panelAtas.add(filterCariCard);  panelAtas.add(Box.createRigidArea(new Dimension(0, 6)));
        panelAtas.add(aksiPanel);
        p.add(panelAtas, BorderLayout.NORTH);

        // --- Tabel Laporan (TAMBAH KOLOM ALAMAT) ---
        JPanel tabelCard = buatCard("Hasil Laporan Transaksi");
        modelLaporan = new DefaultTableModel(
            new String[]{"ID", "Jam", "Tanggal", "Bulan", "Tahun", "Pelanggan", "No. Telepon", "Alamat", "Item", "Total (Rp)"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelLaporan = new JTable(modelLaporan); rapikanTabel(tabelLaporan);
        // Atur lebar kolom agar rapi
        tabelLaporan.getColumnModel().getColumn(0).setPreferredWidth(40);
        tabelLaporan.getColumnModel().getColumn(1).setPreferredWidth(55);
        tabelLaporan.getColumnModel().getColumn(2).setPreferredWidth(60);
        tabelLaporan.getColumnModel().getColumn(3).setPreferredWidth(70);
        tabelLaporan.getColumnModel().getColumn(4).setPreferredWidth(50);
        tabelLaporan.getColumnModel().getColumn(5).setPreferredWidth(150);
        tabelLaporan.getColumnModel().getColumn(6).setPreferredWidth(110);
        tabelLaporan.getColumnModel().getColumn(7).setPreferredWidth(130);
        tabelLaporan.getColumnModel().getColumn(8).setPreferredWidth(180);
        tabelLaporan.getColumnModel().getColumn(9).setPreferredWidth(110);
        tabelCard.add(new JScrollPane(tabelLaporan), BorderLayout.CENTER);

        JPanel totalBox = new JPanel(new BorderLayout()); totalBox.setBackground(new Color(235, 245, 255)); totalBox.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel lblTotalTitle = new JLabel("Total Omset dari Filter ini:"); lblTotalTitle.setFont(FONT_BODY); lblTotalTitle.setForeground(BIRU);
        lblTotalLaporan = new JLabel("Rp 0", SwingConstants.RIGHT); lblTotalLaporan.setFont(FONT_MONO); lblTotalLaporan.setForeground(BIRU);
        totalBox.add(lblTotalTitle, BorderLayout.WEST); totalBox.add(lblTotalLaporan, BorderLayout.EAST);
        tabelCard.add(totalBox, BorderLayout.SOUTH);
        p.add(tabelCard, BorderLayout.CENTER);

        // ===== LOGIKA =====
        btnFilter.addActionListener(e -> tampilkanLaporan());
        btnCari.addActionListener(e -> tampilkanLaporan());
        btnResetCari.addActionListener(e -> { txtCariNama.setText(""); txtCariKontak.setText(""); txtCariAlamat.setText(""); tampilkanLaporan(); });
        btnUpdateData.addActionListener(e -> {
            cbFilterJam.setSelectedIndex(0); cbFilterTanggal.setSelectedIndex(0); cbFilterBulan.setSelectedIndex(0); cbFilterTahun.setSelectedIndex(0);
            txtCariNama.setText(""); txtCariKontak.setText(""); txtCariAlamat.setText("");
            tampilkanLaporan(); muatRiwayatTransaksi(); muatSaldoOmset();
            JOptionPane.showMessageDialog(null, "Data laporan berhasil diperbarui!", "Update", JOptionPane.INFORMATION_MESSAGE);
        });
        btnHapusLaporan.addActionListener(e -> {
            int r = tabelLaporan.getSelectedRow();
            if (r < 0) { JOptionPane.showMessageDialog(null, "Pilih baris yang mau dihapus!"); return; }
            int idT = Integer.parseInt(modelLaporan.getValueAt(r, 0).toString());
            int ok = JOptionPane.showConfirmDialog(null, "Hapus transaksi ID " + idT + "?\nData tidak bisa dikembalikan.", "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok == JOptionPane.YES_OPTION) { try { stat.executeUpdate("DELETE FROM transaksi WHERE id_transaksi=" + idT); tampilkanLaporan(); muatSaldoOmset(); muatRiwayatTransaksi(); JOptionPane.showMessageDialog(null, "Transaksi berhasil dihapus."); } catch (Exception ex) { JOptionPane.showMessageDialog(null, "Gagal: " + ex.getMessage()); } }
        });

        // ===== DOWNLOAD PDF =====
        btnDownloadPDF.addActionListener(e -> downloadLaporanPDF());

        return p;
    }

    // ===================================================
    // TAMPILKAN LAPORAN (WITH KOLOM ALAMAT & NO TELEPON)
    // ===================================================
    private void tampilkanLaporan() {
        if (modelLaporan == null) return;
        modelLaporan.setRowCount(0);
        double totalOmset = 0;
        try {
            StringBuilder query = new StringBuilder(
                "SELECT t.id_transaksi, t.waktu, t.customer, t.item, t.total, " +
                "COALESCE(p.kontak, '-') AS kontak, COALESCE(p.alamat, '-') AS alamat " +
                "FROM transaksi t " +
                "LEFT JOIN pelanggan p ON t.customer LIKE CONCAT(p.nama_pelanggan, '%') " +
                "WHERE 1=1");

            if (cbFilterJam.getSelectedIndex() > 0)     query.append(" AND HOUR(t.waktu)=").append(cbFilterJam.getSelectedIndex() - 1);
            if (cbFilterTanggal.getSelectedIndex() > 0) query.append(" AND DAY(t.waktu)=").append(cbFilterTanggal.getSelectedIndex());
            if (cbFilterBulan.getSelectedIndex() > 0)   query.append(" AND MONTH(t.waktu)=").append(cbFilterBulan.getSelectedIndex());
            if (cbFilterTahun.getSelectedIndex() > 0)   query.append(" AND YEAR(t.waktu)=").append(cbFilterTahun.getSelectedItem());

            String cN = txtCariNama.getText().trim(), cK = txtCariKontak.getText().trim(), cA = txtCariAlamat.getText().trim();
            if (!cN.isEmpty()) query.append(" AND t.customer LIKE '%").append(cN).append("%'");
            if (!cK.isEmpty()) query.append(" AND p.kontak LIKE '%").append(cK).append("%'");
            if (!cA.isEmpty()) query.append(" AND p.alamat LIKE '%").append(cA).append("%'");
            query.append(" ORDER BY t.waktu DESC");

            rs = stat.executeQuery(query.toString());
            SimpleDateFormat fJ = new SimpleDateFormat("HH:mm"), fT = new SimpleDateFormat("dd"),
                fB = new SimpleDateFormat("MMMM", Locale.forLanguageTag("id-ID")), fTh = new SimpleDateFormat("yyyy");

            while (rs.next()) {
                java.sql.Timestamp waktu = rs.getTimestamp("waktu");
                double total = rs.getDouble("total");
                totalOmset += total;
                modelLaporan.addRow(new Object[]{
                    rs.getInt("id_transaksi"),
                    fJ.format(waktu), fT.format(waktu), fB.format(waktu), fTh.format(waktu),
                    rs.getString("customer"),
                    rs.getString("kontak"),
                    rs.getString("alamat"),
                    rs.getString("item"),
                    rupiahFmt.format(total)
                });
            }
            lblTotalLaporan.setText(rupiahFmt.format(totalOmset));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Error load laporan: " + ex.getMessage());
        }
    }

    // ===================================================
    // DOWNLOAD LAPORAN PDF (generate HTML → buka browser)
    // ===================================================
    private void downloadLaporanPDF() {
        if (modelLaporan == null || modelLaporan.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Tidak ada data laporan untuk didownload.\nTampilkan laporan terlebih dahulu.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        try {
            String waktuCetak = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")));
            String namaFile   = "Laporan_Omset_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".html";
            String outputPath = System.getProperty("user.home") + File.separator + "Downloads" + File.separator + namaFile;

            // Hitung total omset dari tabel saat ini
            double grandTotal = 0;
            for (int i = 0; i < modelLaporan.getRowCount(); i++) {
                String totalStr = modelLaporan.getValueAt(i, 9).toString().replaceAll("[^\\d,]", "").replace(",", ".");
                try { grandTotal += Double.parseDouble(totalStr.replace(".", "").replace(",", ".")); } catch (Exception ignored2) {}
            }

            // Build HTML
            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html lang='id'><head><meta charset='UTF-8'>")
                .append("<title>Laporan Omset - Toko Berkah Jaya</title>")
                .append("<style>")
                .append("@media print { .no-print { display:none; } @page { margin: 1.5cm; } }")
                .append("* { box-sizing: border-box; margin: 0; padding: 0; }")
                .append("body { font-family: Arial, sans-serif; font-size: 12px; color: #222; background: #fff; padding: 24px; }")
                .append(".header { text-align: center; border-bottom: 3px solid #EE4D2D; padding-bottom: 16px; margin-bottom: 20px; }")
                .append(".header h1 { color: #EE4D2D; font-size: 22px; margin-bottom: 4px; }")
                .append(".header p { color: #666; font-size: 12px; }")
                .append(".info-box { display: flex; gap: 20px; margin-bottom: 16px; }")
                .append(".info-item { background: #f8f9fa; border-left: 4px solid #EE4D2D; padding: 8px 14px; border-radius: 2px; flex: 1; }")
                .append(".info-item span { font-size: 11px; color: #888; display: block; }")
                .append(".info-item strong { font-size: 13px; color: #222; }")
                .append("table { width: 100%; border-collapse: collapse; margin-bottom: 20px; }")
                .append("thead tr { background: #EE4D2D; color: white; }")
                .append("th { padding: 9px 8px; text-align: left; font-size: 11.5px; }")
                .append("td { padding: 7px 8px; border-bottom: 1px solid #eee; font-size: 11.5px; vertical-align: top; }")
                .append("tr:nth-child(even) td { background: #fafafa; }")
                .append(".total-bar { background: #EE4D2D; color: white; padding: 12px 16px; border-radius: 4px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }")
                .append(".total-bar span { font-size: 14px; font-weight: bold; }")
                .append(".footer { text-align: center; color: #aaa; font-size: 11px; margin-top: 20px; border-top: 1px solid #eee; padding-top: 12px; }")
                .append(".btn-print { background: #27AE60; color: white; border: none; padding: 10px 24px; font-size: 13px; border-radius: 4px; cursor: pointer; margin-right: 10px; }")
                .append(".btn-close { background: #888; color: white; border: none; padding: 10px 24px; font-size: 13px; border-radius: 4px; cursor: pointer; }")
                .append(".action-bar { text-align: center; margin-bottom: 20px; }")
                .append("</style></head><body>");

            // Header
            html.append("<div class='header'>")
                .append("<h1>&#x1F3EA; TOKO BERKAH JAYA</h1>")
                .append("<p>Laporan Omset Transaksi &nbsp;|&nbsp; Dicetak oleh: <strong>")
                .append(usernameSekarang).append("</strong> &nbsp;|&nbsp; ").append(waktuCetak)
                .append("</p></div>");

            // Tombol print (tidak ikut tercetak)
            html.append("<div class='action-bar no-print'>")
                .append("<button class='btn-print' onclick='window.print()'>&#x1F5A8; Cetak / Simpan sebagai PDF</button>")
                .append("<button class='btn-close' onclick='window.close()'>Tutup</button>")
                .append("</div>");

            // Info box
            html.append("<div class='info-box'>")
                .append("<div class='info-item'><span>Jumlah Transaksi</span><strong>").append(modelLaporan.getRowCount()).append(" transaksi</strong></div>")
                .append("<div class='info-item'><span>Total Omset</span><strong>").append(lblTotalLaporan.getText()).append("</strong></div>")
                .append("<div class='info-item'><span>Filter Aktif</span><strong>Lihat kondisi filter di aplikasi</strong></div>")
                .append("</div>");

            // Tabel
            html.append("<table><thead><tr>")
                .append("<th>ID</th><th>Jam</th><th>Tanggal</th><th>Bulan</th><th>Tahun</th>")
                .append("<th>Pelanggan</th><th>No. Telepon</th><th>Alamat</th><th>Item</th><th>Total (Rp)</th>")
                .append("</tr></thead><tbody>");

            for (int i = 0; i < modelLaporan.getRowCount(); i++) {
                html.append("<tr>");
                for (int j = 0; j < 10; j++) {
                    Object val = modelLaporan.getValueAt(i, j);
                    html.append("<td>").append(val != null ? val.toString() : "-").append("</td>");
                }
                html.append("</tr>");
            }
            html.append("</tbody></table>");

            // Grand total bar
            html.append("<div class='total-bar'>")
                .append("<span>TOTAL OMSET KESELURUHAN</span>")
                .append("<span>").append(lblTotalLaporan.getText()).append("</span>")
                .append("</div>");

            // Footer
            html.append("<div class='footer'>Laporan ini digenerate otomatis oleh Sistem Kasir Toko Berkah Jaya &nbsp;&bull;&nbsp; by Dhilan Djalani</div>")
                .append("</body></html>");

            // Tulis file
            Files.write(Paths.get(outputPath), html.toString().getBytes("UTF-8"));

            // Buka di browser
            Desktop.getDesktop().open(new File(outputPath));

            JOptionPane.showMessageDialog(this,
                "✅ Laporan berhasil dibuka di browser!\n\n" +
                "Untuk menyimpan sebagai PDF:\n" +
                "1. Klik tombol 'Cetak / Simpan sebagai PDF' di browser\n" +
                "2. Pilih printer: 'Save as PDF' atau 'Microsoft Print to PDF'\n" +
                "3. Klik Save\n\n" +
                "File HTML tersimpan di:\n" + outputPath,
                "Download PDF", JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal membuat laporan PDF:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===== UPDATE UI =====
    private void updateUI() {
        try {
            if (modelBarang != null) modelBarang.setRowCount(0);
            if (cbPilihBarang != null) cbPilihBarang.removeAllItems();
            if (cbPilihCust != null) { cbPilihCust.removeAllItems(); cbPilihCust.addItem("Pelanggan Umum (Non-Member)"); }
            rs = stat.executeQuery("SELECT * FROM pelanggan ORDER BY nama_pelanggan");
            while (rs.next()) if (cbPilihCust != null) cbPilihCust.addItem(rs.getString("nama_pelanggan") + " [" + rs.getString("kontak") + "]");
            rs = stat.executeQuery("SELECT * FROM barang ORDER BY nama_barang");
            while (rs.next()) {
                Barang b = new Barang(rs.getInt("id_barang"), rs.getString("nama_barang"), rs.getDouble("harga"), rs.getInt("stok"));
                if (modelBarang != null) modelBarang.addRow(new Object[]{b.id, b.nama, rupiahFmt.format(b.harga), b.stok});
                if (cbPilihBarang != null) cbPilihBarang.addItem(b);
            }
            muatSaldoOmset();
        } catch (Exception ignored) {}
    }

    private void clearFormBarang() {
        txtNamaBarang.setText(""); txtHargaBarang.setText(""); txtStokBarang.setText(""); tabelBarang.clearSelection();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AplikasiTokoBerkahJaya().setVisible(true));
    }
}
