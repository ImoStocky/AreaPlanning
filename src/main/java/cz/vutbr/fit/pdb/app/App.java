package cz.vutbr.fit.pdb.app;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import cz.vutbr.fit.pdb.app.controler.DBConnection;
import oracle.jdbc.OracleDriver;

/**
 * Hello world!
 *
 */
public class App {
    static Connection conn;
    public static void main(String[] args) throws Exception {
        System.out.println("*** Oracle driver information ***");
        OracleDriver.main(args);
        System.out.println("*** Connecting to the Oracle db. and running a simple query ***");
        try {
            conn = DBConnection.getInstance();
                // create a Statement
                try (Statement stmt = conn.createStatement()) {
                    // select something from the system's dual table
                    try (ResultSet rset = stmt.executeQuery(
                            "select 1+2 as col1, 3-4 as col2 from dual")) {
                        // iterate through the result and print the values
                        while (rset.next()) {
                            System.out.println("col1: '" + rset.getString(1)
                                    + "'\tcol2: '" + rset.getString(2) + "'");
                        }
                    } // close the ResultSet
                } // close the Statement
        } catch (SQLException sqlEx) {
            System.err.println("SQLException: " + sqlEx.getMessage());
        }

    }
}
