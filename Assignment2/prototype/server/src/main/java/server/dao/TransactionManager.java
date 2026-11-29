package server.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Opens a database connection for one request and runs it as one transaction.
 * Every request gets its own connection, so row locks work between clients.
 */
public class TransactionManager
{
    private String dbUrl;
    private String dbUser;
    private String dbPassword;
    private Connection connection;
    // A client waits at most this long for a locked row, then gets an error.
    private final int lockTimeoutSeconds = 5;

    // The address, user and password come from the server screen, never from the code.
    public TransactionManager(String dbUrl, String dbUser, String dbPassword) {
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
    }

    public void begin() throws SQLException {
        connection = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
        // Nothing is saved until commit() is called.
        connection.setAutoCommit(false);
        // Set the lock timeout for this transaction
        try (Statement st = connection.createStatement()) {
            st.execute("SET SESSION innodb_lock_wait_timeout = " + lockTimeoutSeconds);
        }
    }

    // Saves all changes. The connection is always closed, even if saving fails.
    public void commit() throws SQLException {
        try {
            connection.commit();
        } finally {
            connection.close();
        }
    }

    // Cancels all changes and closes the connection.
    public void rollback() throws SQLException {
        // If begin() failed (for example, MySQL is down), there is nothing to cancel.
        if (connection == null) {
            return;
        }
        try {
            connection.rollback();
        } finally {
            connection.close();
        }
    }

    public ResourceDAO getResourceDAO() {
        return new ResourceDAO(connection);
    }

}
