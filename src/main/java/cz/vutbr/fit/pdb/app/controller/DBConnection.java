package cz.vutbr.fit.pdb.app.controller;

import oracle.jdbc.pool.OracleDataSource;
import java.sql.SQLException;
import java.sql.Connection;

/**
 * @author Imrich Štoffa
 * @author Silvester Lipjanec
 * Singleton class for managing parameters for connecting to database
 * Intended usage is that loginController retieves necessary info login pasword and url stirng and one connection is
 * saved for whole app
 * If get instance is requested existing connection is returned
 * Reconnect is possible
 */

public class DBConnection {
    private static DBConnection single = null;
    private static OracleDataSource ods = null;
    public static Connection Conn = null;

    /**
     * Create singleton instance and make connection to database
     * @param login username valid in target db
     * @param password password
     * @param serviceName just orclpdb
     * @param hostName machine name
     * @param port port to connect to
     * @return connection object
     * @throws SQLException when it was not possible to connect to database
     */
    public static Connection setConnection(String login, String password, String serviceName, String hostName, String port) throws SQLException {
        if (single == null) {
            DBConnection instance = new DBConnection();
            ods = new OracleDataSource();
            //jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb
            String connectionUrl = "jdbc:oracle:thin:@//"+ hostName + ":" + port + "/"+ serviceName;
            ods.setURL(connectionUrl);

            ods.setUser(login);
            ods.setPassword(password);

            Conn = ods.getConnection();
            single = instance;
        }
        return Conn;
    }

    /**
     * Simpler version
     * @return connection based on default parameters
     * @throws SQLException when connecting fails
     */
    public static Connection getInstance() throws SQLException {
        if (single == null ) {
            DBConnection instance = new DBConnection();
            ods = new OracleDataSource();
            ods.setURL("jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb");

            ods.setUser(System.getProperty("login"));
            ods.setPassword(System.getProperty("password"));

            Conn = ods.getConnection();
            single = instance;
        }
        return Conn;
    }

    /**
     *
     * @return
     * @throws SQLException
     */
    public static Connection reconnect() throws SQLException {
        if (single== null) {
            return getInstance();
        }
        return ods.getConnection();
    }

    private DBConnection() {
    }
}
