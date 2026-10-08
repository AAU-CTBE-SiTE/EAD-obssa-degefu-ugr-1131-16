package org.example.firstlab.obssa;
import java.sql.*;

public class CreateDatabaseExample {
    public static void main(String[] args) throws SQLException{
        String url = "jdbc:mysql://localhost:3306/";
        String username = "root";
        String password = "nicoNunezOb22@Werner";

        String databaseName = "teachersdb";

        Connection connection = DriverManager.getConnection
                (url, username, password);

        Statement statement = connection.createStatement();

        String createDatabaseSQL = "CREATE DATABASE " + databaseName;
        statement.executeUpdate(createDatabaseSQL);
        System.out.println("Database '" + databaseName + "' created.");

        statement.close();
        connection.close();
    }
}
