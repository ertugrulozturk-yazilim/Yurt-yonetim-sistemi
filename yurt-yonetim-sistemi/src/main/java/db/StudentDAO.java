package db;

import model.Student;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentDAO {

    public boolean deleteStudent(int id) {
        return Database.getInstance().deleteStudent(id);
    }
    public List<Student> searchStudentsByName(String name) {
        List<Student> list = new ArrayList<>();
        // Senin Database sınıfındaki tablo ve sütun isimlerine göre güncelledim
        String sql = "SELECT * FROM users WHERE role = 'STUDENT'";

        if (name != null && !name.trim().isEmpty()) {
            sql += " AND name LIKE ?";
        }

        try (Connection con = Database.getInstance().getConnection(); // Hata alırsan burayı DatabaseConnection yap
             PreparedStatement pst = con.prepareStatement(sql)) {

            if (name != null && !name.trim().isEmpty()) {
                pst.setString(1, "%" + name + "%");
            }

            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                // Senin Database.java'daki UserFactory yapısına uygun nesne üretimi
                list.add(new Student(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("name"),
                        rs.getString("password"),
                        rs.getString("room_number")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // 3. TÜM ÖĞRENCİLERİ GETİRME
    public List<Student> getAllStudents() {
        return searchStudentsByName("");
    }
}