package org.example.firstlab.obssa;

import java.sql.Connection;
import java.sql.DriverManager;

public class App
{
  public static void main( String[] args )
  {
    String url = "jdbc:mysql://localhost:3306/studentsdb";
    String user = "root";
    String pwd = "nicoNunezOb22@Werner";

    try {
      Connection con = DriverManager.getConnection(url, user, pwd);

      if (con != null) {
        System.out.println("Successfully connected");
      }
    } catch (Exception e) {
      e.printStackTrace();
    } // Added missing closing bracket for the catch block
  }
}