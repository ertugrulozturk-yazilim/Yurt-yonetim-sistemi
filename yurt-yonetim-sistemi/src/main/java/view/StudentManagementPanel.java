package view;

import com.formdev.flatlaf.FlatClientProperties;
import db.Database;
import db.StudentDAO; // Silme işlemi için DAO sınıfı
import model.LeaveRequest;
import model.Student;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class StudentManagementPanel extends JPanel {

    private JTextField txtSearchName;
    private JTextField txtStartDate;
    private JTextField txtEndDate;
    private JTable table;
    private DefaultTableModel tableModel;

    public StudentManagementPanel() {
        initUI();
    }

    private void initUI() {
        // Layout: Üstte filtreler, Ortada tablo, En altta işlem butonları
        setLayout(new MigLayout("fill, insets 30 40 30 40", "[grow]", "[]20[]20[grow]20[]"));
        setOpaque(false);

        // --- 1. BAŞLIK ---
        JLabel lblTitle = new JLabel("Öğrenci Yönetimi ve Sorgulama");
        lblTitle.putClientProperty(FlatClientProperties.STYLE, "font: Serif bold +24; foreground: #333");
        add(lblTitle, "wrap");

        // --- 2. FİLTRELEME ALANI ---
        JPanel filterPanel = new JPanel(new MigLayout("fillx, insets 0, gap 20", "[grow]20[grow]", "[]"));
        filterPanel.setOpaque(false);

        // Sol: İsim Arama
        JPanel pnlNameSearch = createCard("Öğrenci Ara");
        txtSearchName = new JTextField();
        txtSearchName.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Öğrenci adı veya soyadı...");
        JButton btnSearchName = createButton("Ara", new Color(118, 142, 82)); // Yeşil ton

        pnlNameSearch.add(txtSearchName, "growx, pushx, split 2, h 35!");
        pnlNameSearch.add(btnSearchName, "width 80!, h 35!");

        // Sağ: Tarih Arama
        JPanel pnlDateSearch = createCard("İzinli Öğrenci Listele");
        txtStartDate = new JTextField(LocalDate.now().toString());
        txtEndDate = new JTextField(LocalDate.now().plusDays(7).toString());
        txtStartDate.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "YYYY-AA-GG");
        txtEndDate.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "YYYY-AA-GG");
        JButton btnFilterDate = createButton("Listele", new Color(187, 189, 149)); // Açık yeşil

        pnlDateSearch.add(new JLabel("Başlangıç:"), "split 5");
        pnlDateSearch.add(txtStartDate, "width 100!, h 35!");
        pnlDateSearch.add(new JLabel("Bitiş:"), "gapleft 10");
        pnlDateSearch.add(txtEndDate, "width 100!, h 35!");
        pnlDateSearch.add(btnFilterDate, "gapleft 10, width 80!, h 35!");

        filterPanel.add(pnlNameSearch, "grow");
        filterPanel.add(pnlDateSearch, "grow");
        add(filterPanel, "wrap, growx");

        // --- 3. TABLO ALANI ---
        String[] cols = {"ID", "Ad Soyad", "Oda No", "Telefon / Durum"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };

        table = new JTable(tableModel);
        table.setRowHeight(40);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        table.setFont(new Font("SansSerif", Font.PLAIN, 14));
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(Color.WHITE);
        add(scrollPane, "grow, wrap"); // Tablodan sonra alt satıra geç

        // --- 4. İŞLEM BUTONLARI ---
        JPanel actionPanel = new JPanel(new MigLayout("insets 0, fillx", "[push][][]", "[]"));
        actionPanel.setOpaque(false);

        JButton btnAddStudent = createButton("Yeni Öğrenci Ekle", new Color(52, 152, 219)); // Mavi Buton
        JButton btnDeleteStudent = createButton("Seçili Öğrenciyi Sil", new Color(231, 76, 60)); // Kırmızı Buton

        // Buton Olayları (Actions)
        btnAddStudent.addActionListener(e -> {
            new AddStudentFrame().setVisible(true);
        });

        btnDeleteStudent.addActionListener(e -> deleteSelectedStudent());

        // Butonları panele ekle
        actionPanel.add(btnAddStudent, "w 160!, h 40!");
        actionPanel.add(btnDeleteStudent, "gapleft 15, w 160!, h 40!");

        add(actionPanel, "growx");

        // Mevcut Arama Aksiyonları
        btnSearchName.addActionListener(e -> searchStudent());
        txtSearchName.addActionListener(e -> searchStudent());
        btnFilterDate.addActionListener(e -> searchLeaves());

        // --- KRİTİK EKLEME ---
        // Sayfa açılır açılmaz boş arama yaparak tüm listeyi getirir.
        searchStudent();
    }

    // --- FONKSİYONLAR ---

    // 1. İsimle Arama
    private void searchStudent() {
        String name = txtSearchName.getText().trim();
        // İsim boşsa DAO zaten hepsini getirir, o yüzden ekstra if kontrolüne gerek yok.
        List<Student> students = Database.getInstance().searchStudentsByName(name);
        updateTableForStudents(students);
    }

    // 2. İzin Tarihi Arama
    private void searchLeaves() {
        try {
            LocalDate start = LocalDate.parse(txtStartDate.getText());
            LocalDate end = LocalDate.parse(txtEndDate.getText());

            if (start.isAfter(end)) {
                JOptionPane.showMessageDialog(this, "Başlangıç tarihi bitişten büyük olamaz.");
                return;
            }
            List<LeaveRequest> leaves = Database.getInstance().searchLeavesByDate(start, end);
            updateTableForLeaves(leaves);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Tarih formatı hatalı! (Örn: 2023-12-31)\n" + ex.getMessage());
        }
    }

    // 3. Öğrenci Silme
    private void deleteSelectedStudent() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Lütfen silmek istediğiniz öğrenciyi tablodan seçiniz.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Güvenlik: Eğer şu an "İzin Listesi" görüntüleniyorsa silme yapma
        if (!tableModel.getColumnName(0).equals("ID")) {
            JOptionPane.showMessageDialog(this, "Silme işlemi yapmak için lütfen önce 'Öğrenci Ara' kısmından öğrenci listelemesi yapınız.");
            return;
        }

        // Tablodan ID ve İsim bilgisini al
        int id = Integer.parseInt(tableModel.getValueAt(selectedRow, 0).toString());
        String name = tableModel.getValueAt(selectedRow, 1).toString();

        int confirm = JOptionPane.showConfirmDialog(this,
                "'" + name + "' isimli öğrenciyi silmek istediğinize emin misiniz?",
                "Silme Onayı", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            StudentDAO dao = new StudentDAO();
            boolean success = dao.deleteStudent(id);

            if (success) {
                JOptionPane.showMessageDialog(this, "Öğrenci başarıyla silindi.");
                // Listeyi yenile
                searchStudent();
            } else {
                JOptionPane.showMessageDialog(this, "Hata: Öğrenci silinemedi.", "Hata", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // --- YARDIMCI METOTLAR ---

    private void updateTableForStudents(List<Student> students) {
        tableModel.setRowCount(0);
        // Sütun başlıklarını öğrenciye göre ayarla
        tableModel.setColumnIdentifiers(new String[]{"ID", "Ad Soyad", "Oda No", "Telefon"});

        if (students.isEmpty()) {
            // İlk açılışta veya aramada sonuç yoksa uyarı verebiliriz veya boş bırakabiliriz.
            // JOptionPane.showMessageDialog(this, "Kayıt bulunamadı.");
            return;
        }

        for (Student s : students) {
            tableModel.addRow(new Object[]{
                    s.getId(),
                    s.getName(),
                    (s.getRoomNumber() == null ? "-" : s.getRoomNumber()),
                    (s.getPhone() == null ? "-" : s.getPhone())
            });
        }
    }

    private void updateTableForLeaves(List<LeaveRequest> leaves) {
        tableModel.setRowCount(0);
        // Sütun başlıklarını izine göre ayarla
        tableModel.setColumnIdentifiers(new String[]{"Öğrenci Adı", "Başlangıç", "Bitiş", "Sebep"});

        if (leaves.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Bu tarihlerde izinli öğrenci yok.");
            return;
        }

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        for (LeaveRequest lr : leaves) {
            tableModel.addRow(new Object[]{
                    lr.getStudentName(),
                    lr.getStartDate().format(dtf),
                    lr.getEndDate().format(dtf),
                    lr.getReason()
            });
        }
    }

    private JPanel createCard(String title) {
        JPanel card = new JPanel(new MigLayout("wrap, fillx, insets 20", "[grow]", "[]10[]"));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230), 1));

        JLabel lblTitle = new JLabel(title);
        lblTitle.putClientProperty(FlatClientProperties.STYLE, "font: SansSerif bold; foreground: #7f8c8d");
        card.add(lblTitle);
        return card;
    }

    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        return btn;
    }
}