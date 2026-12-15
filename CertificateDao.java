package com.gov.register.dao;

import com.gov.register.config.DatabaseManager;
import com.gov.register.model.Certificate;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the certificates table with joined vital record and hospital info.
 */
public class CertificateDao {

    private static final String BASE_SELECT =
            "SELECT c.certificate_id, c.certificate_no, c.record_id, c.issue_date, "
            + "c.issuing_authority, c.registrar_name, c.remarks, c.certificate_status, c.issued_at, "
            + "r.registration_no, r.record_type, r.full_name, r.gender, r.event_date, "
            + "r.place_of_event, r.father_name, r.mother_name, r.cause_of_death, r.permanent_address, "
            + "h.name AS hospital_name "
            + "FROM certificates c "
            + "INNER JOIN records r ON c.record_id = r.record_id "
            + "LEFT JOIN hospitals h ON r.hospital_id = h.hospital_id ";

    public List<Certificate> findFiltered(String recordType, String status, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (recordType != null && !recordType.isBlank() && !"ALL".equalsIgnoreCase(recordType)) {
            sql.append("AND r.record_type = ? ");
            params.add(recordType.trim().toUpperCase());
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND c.certificate_status = ? ");
            params.add(status.trim().toUpperCase());
        }
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim() + "%";
            sql.append("AND (c.certificate_no LIKE ? OR r.registration_no LIKE ? OR r.full_name LIKE ? "
                    + "OR c.registrar_name LIKE ? OR c.issuing_authority LIKE ?) ");
            for (int i = 0; i < 5; i++) {
                params.add(pattern);
            }
        }
        sql.append("ORDER BY c.certificate_id DESC");

        List<Certificate> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public int insert(Certificate cert) throws SQLException {
        String sql = "INSERT INTO certificates (certificate_no, record_id, issue_date, "
                + "issuing_authority, registrar_name, remarks, certificate_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cert.getCertificateNo());
            ps.setInt(2, cert.getRecordId());
            ps.setDate(3, cert.getIssueDate());
            ps.setString(4, cert.getIssuingAuthority());
            ps.setString(5, cert.getRegistrarName());
            ps.setString(6, cert.getRemarks());
            ps.setString(7, cert.getCertificateStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    cert.setCertificateId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public void updateStatus(int certificateId, String newStatus) throws SQLException {
        String sql = "UPDATE certificates SET certificate_status = ? WHERE certificate_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, certificateId);
            ps.executeUpdate();
        }
    }

    public void delete(int certificateId) throws SQLException {
        String sql = "DELETE FROM certificates WHERE certificate_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, certificateId);
            ps.executeUpdate();
        }
    }

    public int countIssued() throws SQLException {
        String sql = "SELECT COUNT(*) FROM certificates WHERE certificate_status = 'ISSUED'";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public String generateNextCertificateNo(String recordType) throws SQLException {
        String prefix = "DEATH".equalsIgnoreCase(recordType) ? "D" : "B";
        String sql = "SELECT COALESCE(MAX(certificate_id), 0) + 1 FROM certificates";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int next = rs.next() ? rs.getInt(1) : 1;
            return String.format("CERT-%s-%d-%04d", prefix, Year.now().getValue(), 1000 + next);
        }
    }

    private Certificate mapRow(ResultSet rs) throws SQLException {
        Certificate c = new Certificate();
        c.setCertificateId(rs.getInt("certificate_id"));
        c.setCertificateNo(rs.getString("certificate_no"));
        c.setRecordId(rs.getInt("record_id"));
        c.setIssueDate(rs.getDate("issue_date"));
        c.setIssuingAuthority(rs.getString("issuing_authority"));
        c.setRegistrarName(rs.getString("registrar_name"));
        c.setRemarks(rs.getString("remarks"));
        c.setCertificateStatus(rs.getString("certificate_status"));
        c.setIssuedAt(rs.getTimestamp("issued_at"));

        c.setRegistrationNo(rs.getString("registration_no"));
        c.setRecordType(rs.getString("record_type"));
        c.setPersonName(rs.getString("full_name"));
        c.setGender(rs.getString("gender"));
        c.setEventDate(rs.getDate("event_date"));
        c.setPlaceOfEvent(rs.getString("place_of_event"));
        c.setFatherName(rs.getString("father_name"));
        c.setMotherName(rs.getString("mother_name"));
        c.setCauseOfDeath(rs.getString("cause_of_death"));
        c.setPermanentAddress(rs.getString("permanent_address"));
        c.setHospitalName(rs.getString("hospital_name"));
        return c;
    }
}
