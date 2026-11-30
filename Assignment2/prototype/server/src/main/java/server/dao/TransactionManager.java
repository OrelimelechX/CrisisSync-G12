package server.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Opens a database connection for one request and runs it as one transaction.
 * Every request gets its own connection, so row locks work between clients.
 */
public class TransactionManager {
    // A client waits at most this long for a locked row, then gets an error.
    private static final int LOCK_TIMEOUT_SECONDS = 5;

    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    // Open between begin() and commit()/rollback(), null otherwise.
    private Connection connection;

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
        // Set the lock timeout for this transaction.
        try (Statement st = connection.createStatement()) {
            st.execute("SET SESSION innodb_lock_wait_timeout = " + LOCK_TIMEOUT_SECONDS);
        }
    }

    // Saves all changes. The connection is always closed, even if saving fails.
    public void commit() throws SQLException {
        try {
            connection.commit();
        } finally {
            closeConnection();
        }
    }

    // Cancels all changes and closes the connection.
    public void rollback() throws SQLException {
        // Nothing to cancel if begin() failed or the transaction already ended.
        if (connection == null) {
            return;
        }
        try {
            connection.rollback();
        } finally {
            closeConnection();
        }
    }

    public ResourceDAO getResourceDAO() {
        return new ResourceDAO(connection);
    }

    // Closes the connection and forgets it, so a later rollback() knows there is nothing to cancel.
    private void closeConnection() throws SQLException {
        try {
            connection.close();
        } finally {
            connection = null;
        }
    }
}
