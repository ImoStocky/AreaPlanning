package cz.vutbr.fit.pdb.app.controller;

import oracle.jdbc.pool.OracleDataSource;
import java.sql.SQLException;
import java.sql.Connection;


//TODO: Treba pridat nejaky formular na pripojenie do db
//Singleton trieda pre pripojenie do DB
public class DBConnection {
    private static DBConnection single = null;
    private static OracleDataSource ods = null;
    public static Connection Conn = null;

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
    public static Connection getInstance() {
        return Conn;
    }

    private DBConnection() {
    }
}
