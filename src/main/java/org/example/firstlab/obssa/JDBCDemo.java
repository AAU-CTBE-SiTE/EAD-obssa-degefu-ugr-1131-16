package org.example.firstlab.obssa;
import java.sql.*;

public class JDBCDemo {
    public static void main(String[] args) throws SQLException {
        String url = "jdbc:mysql://localhost:3306/studentsdb";
        String user = "root";
        String pwd = "nicoNunezOb22@Werner";

        Connection con = null;

        try {
            con = DriverManager.getConnection(url, user, pwd);

            if (con != null) {
                System.out.println("Successfully connected");
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (con!=null){
                con.close();
                System.out.println("Connection Closed");
            }
        }
    }
}
