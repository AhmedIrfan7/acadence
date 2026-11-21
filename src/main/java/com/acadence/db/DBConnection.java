package com.acadence.db;

import com.acadence.bl.exception.DataAccessException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import oracle.ucp.jdbc.PoolDataSource;
import oracle.ucp.jdbc.PoolDataSourceFactory;

public class DBConnection {
    private static DBConnection instance;
    private PoolDataSource dataSource;

    private DBConnection() {
        try {
            Properties settings = new Properties();
            InputStream in = DBConnection.class.getResourceAsStream("/db.properties");
            if (in == null) {
                throw new DataAccessException("db.properties was not found. Copy db.properties.example to src/main/resources.", null);
            }
            settings.load(in);
            in.close();
            dataSource = PoolDataSourceFactory.getPoolDataSource();
            dataSource.setConnectionFactoryClassName("oracle.jdbc.pool.OracleDataSource");
            dataSource.setURL(settings.getProperty("db.url"));
            dataSource.setUser(settings.getProperty("db.user"));
            dataSource.setPassword(settings.getProperty("db.password"));
            dataSource.setConnectionProperty("oracle.net.CONNECT_TIMEOUT", "3000");
            dataSource.setInitialPoolSize(0);
            dataSource.setMinPoolSize(0);
            dataSource.setMaxPoolSize(5);
            dataSource.setLoginTimeout(5);
            dataSource.setValidateConnectionOnBorrow(true);
        } catch (Exception e) {
            throw new DataAccessException("The database connection could not be set up: " + e.getMessage(), e);
        }
    }

    public static DBConnection getInstance() {
        if (instance == null) {
            instance = new DBConnection();
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public boolean testConnection() {
        try (Connection connection = getConnection()) {
            return connection.isValid(3);
        } catch (SQLException e) {
            return false;
        }
    }
}
