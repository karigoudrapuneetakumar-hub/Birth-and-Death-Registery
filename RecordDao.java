package com.gov.register.dao;

import com.gov.register.config.DatabaseManager;
import com.gov.register.model.VitalRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for the records (birth & death) table.
 */
public class RecordDao {

    private static final String BASE_SELECT =
            "SELECT r.record_id, r.registration_no, r.record_type, r.full_name, r.gender, "
            + "r.event_date, r.event_time, r.place_of_event, r.hospital_id, h.name AS hospital_name, "
            + "r.father_name, r.mother_name, r.informant_name, r.cause_of_death, r.permanent_address, "
            + "r.status, r.registered_at "
            + "FROM records r "
            + "LEFT JOIN hospitals h ON r.hospital_id = h.hospital_id ";

    public List<VitalRecord> findFiltered(String recordType, String status, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (recordType != null && !recordType.isBlank() && !"ALL".equalsIgnoreCase(recordType)) {
            sql.append("AND r.record_type = ? ");
            params.add(recordType.trim().toUpperCase());
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND r.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim() + "%";
            sql.append("AND (r.registration_no LIKE ? OR r.full_name LIKE ? OR r.father_name LIKE ? "
                    + "OR r.mother_name LIKE ? OR r.place_of_event LIKE ? OR COALESCE(h.name, '') LIKE ?) ");
            for (int i = 0; i < 6; i++) {
                params.add(pattern);
            }
        }
        sql.append("ORDER BY r.record_id DESC");

        List<VitalRecord> list = new ArrayList<>();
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

    public List<VitalRecord> findRecent(int limit) throws SQLException {
        String sql = BASE_SELECT + "ORDER BY r.record_id DESC LIMIT ?";
        List<VitalRecord> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    /**
     * Returns VERIFIED records that do not yet have a certificate issued.
     */
    public List<VitalRecord> findEligibleForCertification() throws SQLException {
        String sql = BASE_SELECT
                + "LEFT JOIN certificates c ON c.record_id = r.record_id "
                + "WHERE r.status = 'VERIFIED' AND c.certificate_id IS NULL "
                + "ORDER BY r.record_id DESC";
        List<VitalRecord> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public int insert(VitalRecord record) throws SQLException {
        String sql = "INSERT INTO records (registration_no, record_type, full_name, gender, event_date, "
                + "event_time, place_of_event, hospital_id, father_name, mother_name, informant_name, "
                + "cause_of_death, permanent_address, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindFields(ps, record);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    record.setRecordId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public void update(VitalRecord record) throws SQLException {
        String sql = "UPDATE records SET registration_no = ?, record_type = ?, full_name = ?, gender = ?, "
                + "event_date = ?, event_time = ?, place_of_event = ?, hospital_id = ?, father_name = ?, "
                + "mother_name = ?, informant_name = ?, cause_of_death = ?, permanent_address = ?, status = ? "
                + "WHERE record_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFields(ps, record);
            ps.setInt(15, record.getRecordId());
            ps.executeUpdate();
        }
    }

    public void updateStatus(int recordId, String status) throws SQLException {
        String sql = "UPDATE records SET status = ? WHERE record_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, recordId);
            ps.executeUpdate();
        }
    }

    public void delete(int recordId) throws SQLException {
        String sql = "DELETE FROM records WHERE record_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recordId);
            ps.executeUpdate();
        }
    }

    public String generateNextRegistrationNo(String recordType) throws SQLException {
        String prefix = "DEATH".equalsIgnoreCase(recordType) ? "D" : "B";
        String sql = "SELECT COALESCE(MAX(record_id), 0) + 1 FROM records";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int next = rs.next() ? rs.getInt(1) : 1;
            return String.format("REG-%s-%d-%04d", prefix, Year.now().getValue(), next);
        }
    }

    public Map<String, Integer> fetchSummaryCounts() throws SQLException {
        String sql = "SELECT "
                + "COUNT(*) AS total_records, "
                + "SUM(CASE WHEN record_type = 'BIRTH' THEN 1 ELSE 0 END) AS birth_count, "
                + "SUM(CASE WHEN record_type = 'DEATH' THEN 1 ELSE 0 END) AS death_count, "
                + "SUM(CASE WHEN status = 'VERIFIED' THEN 1 ELSE 0 END) AS verified_count, "
                + "SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) AS pending_count "
                + "FROM records";

        Map<String, Integer> stats = new HashMap<>();
        stats.put("total", 0);
        stats.put("birth", 0);
        stats.put("death", 0);
        stats.put("verified", 0);
        stats.put("pending", 0);

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.put("total", rs.getInt("total_records"));
                stats.put("birth", rs.getInt("birth_count"));
                stats.put("death", rs.getInt("death_count"));
                stats.put("verified", rs.getInt("verified_count"));
                stats.put("pending", rs.getInt("pending_count"));
            }
        }
        return stats;
    }

    private void bindFields(PreparedStatement ps, VitalRecord r) throws SQLException {
        ps.setString(1, r.getRegistrationNo());
        ps.setString(2, r.getRecordType());
        ps.setString(3, r.getFullName());
        ps.setString(4, r.getGender());
        ps.setDate(5, r.getEventDate());
        if (r.getEventTime() != null) {
            ps.setTime(6, r.getEventTime());
        } else {
            ps.setNull(6, Types.TIME);
        }
        ps.setString(7, r.getPlaceOfEvent());
        if (r.getHospitalId() != null && r.getHospitalId() > 0) {
            ps.setInt(8, r.getHospitalId());
        } else {
            ps.setNull(8, Types.INTEGER);
        }
        ps.setString(9, r.getFatherName());
        ps.setString(10, r.getMotherName());
        ps.setString(11, r.getInformantName());
        if (r.getCauseOfDeath() != null && !r.getCauseOfDeath().isBlank()) {
            ps.setString(12, r.getCauseOfDeath().trim());
        } else {
            ps.setNull(12, Types.VARCHAR);
        }
        ps.setString(13, r.getPermanentAddress());
        ps.setString(14, r.getStatus());
    }

    private VitalRecord mapRow(ResultSet rs) throws SQLException {
        VitalRecord r = new VitalRecord();
        r.setRecordId(rs.getInt("record_id"));
        r.setRegistrationNo(rs.getString("registration_no"));
        r.setRecordType(rs.getString("record_type"));
        r.setFullName(rs.getString("full_name"));
        r.setGender(rs.getString("gender"));
        r.setEventDate(rs.getDate("event_date"));
        r.setEventTime(rs.getTime("event_time"));
        r.setPlaceOfEvent(rs.getString("place_of_event"));
        int hospId = rs.getInt("hospital_id");
        r.setHospitalId(rs.wasNull() ? null : hospId);
        r.setHospitalName(rs.getString("hospital_name"));
        r.setFatherName(rs.getString("father_name"));
        r.setMotherName(rs.getString("mother_name"));
        r.setInformantName(rs.getString("informant_name"));
        r.setCauseOfDeath(rs.getString("cause_of_death"));
        r.setPermanentAddress(rs.getString("permanent_address"));
        r.setStatus(rs.getString("status"));
        r.setRegisteredAt(rs.getTimestamp("registered_at"));
        return r;
    }
}
