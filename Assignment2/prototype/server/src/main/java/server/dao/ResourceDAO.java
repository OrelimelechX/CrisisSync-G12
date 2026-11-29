package server.dao;

import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.EquipmentType;
import common.entity.Resource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * All SQL for the Equipment table.
 */
public class ResourceDAO extends BaseDAO
{
    public ResourceDAO(Connection connection) {
        super(connection);
    }

    // Turns the current row into an Equipment object. Column names are the names in MySQL.
    private Equipment mapEquipment(ResultSet rs) throws SQLException {
        return new Equipment(
                rs.getInt("equipment_id"),
                EquipmentType.valueOf(rs.getString("equipment_type")),
                EquipmentStatus.valueOf(rs.getString("status")),
                rs.getInt("current_station_id"),
                rs.getInt("engine_hours"),
                rs.getTimestamp("last_status_update").toLocalDateTime(),
                rs.getInt("version")
        );
    }

    public List<Equipment> findEquipment() throws SQLException {
        List<Equipment> result = new ArrayList<>();
        String sql = "SELECT * FROM Equipment ORDER BY equipment_id";
        try (PreparedStatement ps = prepare(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapEquipment(rs));
            }
        }
        return result;
    }

    // Same as findEquipment(), but only items with the given status (READ demo).
    public List<Equipment> findEquipment(EquipmentStatus status) throws SQLException {
        List<Equipment> result = new ArrayList<>();
        String sql = "SELECT * FROM Equipment WHERE status = ? ORDER BY equipment_id";

        try (PreparedStatement ps = prepare(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapEquipment(rs));
                }
            }
        }
        return result;
    }

    // Reads and locks the rows. Another client that asks for the same row waits
    // until this transaction ends (commit or rollback).
    public List<Resource> lockResources(List<Integer> resourceIds) throws SQLException {
        List<Resource> result = new ArrayList<>();

        // Lock in ascending ID order, so two clients never wait for each other forever.
        List<Integer> sorted = new ArrayList<>(resourceIds);
        Collections.sort(sorted);

        String sql = "SELECT * FROM Equipment WHERE equipment_id = ? FOR UPDATE";

        for (int id : sorted) {
            try (PreparedStatement ps = prepare(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        result.add(mapEquipment(rs));
                    }
                }
            }
        }
        return result;
    }

    // Saves the new status and station, and adds 1 to the version.
    // The row changes only if its version is still the one the client saw.
    // Returns false when another client changed the item first.
    public boolean updateStatus(Resource resource) throws SQLException {
        Equipment e = (Equipment) resource;
        String sql = "UPDATE Equipment SET status = ?, current_station_id = ?, "
                + "last_status_update = NOW(), version = version + 1 "
                + "WHERE equipment_id = ? AND version = ?";

        try (PreparedStatement ps = prepare(sql)) {
            ps.setString(1, e.getStatus().name());
            ps.setInt(2, e.getCurrentStationId());
            ps.setInt(3, e.getResourceId());
            ps.setInt(4, e.getVersion());
            return ps.executeUpdate() == 1;
        }
    }
}

