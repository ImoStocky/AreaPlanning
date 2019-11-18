package cz.vutbr.fit.pdb.app.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Entity {

    protected static final String ERR_INSERT = "Saving failed, no rows affected.";
    protected static final String ERR_SAVE ="Saving failed, no ID obtained.";

    /**
     * Check whether Entity is already in DB
     * @param connection
     * @return
     * @throws SQLException
     * @throws ImageEntity.NotFoundException
     */
    public boolean isInDb(Connection connection, int id, String SQL_SELECT_ANY ) throws SQLException, NotFoundException {
        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_SELECT_ANY)) {
            preparedStatement.setInt(1, id);
            try {
                if(preparedStatement.executeQuery().next()) return true;
                else throw new NotFoundException();
            }
            catch (Exception e) {
                throw e;
            }
        }
    }

    public class NotFoundException extends Exception {
        // nothing to extend
    }
}
