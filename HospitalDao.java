package com.gov.register.dao;

import com.gov.register.config.DatabaseManager;
import com.gov.register.model.Hospital;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the hospitals table.
 */
public class HospitalDao {

    public List<Hospital> findAll(String keyword) throws SQLException {
        String filter = keyword == null ? "" : keyword.trim();
        boolean hasFilter = !filter.isEmpty();

        String sql = "SELECT hospital_id, registration_code, name, hospital_type, district, state_name, contact_number, created_at "
                + "FROM hospitals "
                + (hasFilter ? "WHERE registration_code LIKE ? OR name LIKE ? OR district LIKE ? OR state_name LIKE ? " : "")
                + "ORDER BY hospital_id DESC";

        List<Hospital> hospitals = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasFilter) {
                String pattern = "%" + filter + "%";
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                ps.setString(3, pattern);
                ps.setString(4, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hospitals.add(mapRow(rs));
                }
            }
        }
        return hospitals;
    }

    public List<Hospital> findAllOrderedByName() throws SQLException {
        String sql = "SELECT hospital_id, registration_code, name, hospital_type, district, state_name, contact_number, created_at "
                + "FROM hospitals ORDER BY name ASC";
        List<Hospital> hospitals = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hospitals.add(mapRow(rs));
            }
        }
        return hospitals;
    }

    public int insert(Hospital hospital) throws SQLException {
        String sql = "INSERT INTO hospitals (registration_code, name, hospital_type, district, state_name, contact_number) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindFields(ps, hospital);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    hospital.setHospitalId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public void update(Hospital hospital) throws SQLException {
        String sql = "UPDATE hospitals SET registration_code = ?, name = ?, hospital_type = ?, "
                + "district = ?, state_name = ?, contact_number = ? WHERE hospital_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFields(ps, hospital);
            ps.setInt(7, hospital.getHospitalId());
            ps.executeUpdate();
        }
    }

    public void delete(int hospitalId) throws SQLException {
        String sql = "DELETE FROM hospitals WHERE hospital_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hospitalId);
            ps.executeUpdate();
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM hospitals";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public String generateNextCode() throws SQLException {
        String sql = "SELECT COALESCE(MAX(hospital_id), 0) + 1 FROM hospitals";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int next = rs.next() ? rs.getInt(1) : 1;
            return String.format("HOSP-REG-%03d", next);
        }
    }

    private void bindFields(PreparedStatement ps, Hospital h) throws SQLException {
        ps.setString(1, h.getRegistrationCode());
        ps.setString(2, h.getName());
        ps.setString(3, h.getHospitalType());
        ps.setString(4, h.getDistrict());
        ps.setString(5, h.getStateName());
        ps.setString(6, h.getContactNumber());
    }

    private Hospital mapRow(ResultSet rs) throws SQLException {
        Hospital h = new Hospital();
        h.setHospitalId(rs.getInt("hospital_id"));
        h.setRegistrationCode(rs.getString("registration_code"));
        h.setName(rs.getString("name"));
        h.setHospitalType(rs.getString("hospital_type"));
        h.setDistrict(rs.getString("district"));
        h.setStateName(rs.getString("state_name"));
        h.setContactNumber(rs.getString("contact_number"));
        h.setCreatedAt(rs.getTimestamp("created_at"));
        return h;
    }
}
