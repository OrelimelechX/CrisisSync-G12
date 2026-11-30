package server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Base class for all DAO classes. Only the server.dao package talks to MySQL.
 */
public abstract class BaseDAO {
    private final Connection connection;

    protected BaseDAO(Connection connection) {
        this.connection = connection;
    }

    // Always use "?" in SQL and fill values later. Never build SQL by joining strings.
    protected PreparedStatement prepare(String sql) throws SQLException {
        return connection.prepareStatement(sql);
    }
}
