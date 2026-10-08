package org.example.firstlab.obssa;
import java.sql.*;

public class StatementWithResultSet {
    public static void main(String[] args) throws SQLException {
        String jdbcURL = "jdbc:mysql://localhost:3306/teachersdb";
        String username = "root";
        String pwd = "nicoNunezOb22@Werner";

        Connection connection = DriverManager.getConnection(jdbcURL,
                username, pwd);
        Statement statement = connection.createStatement();
        String query = "Select * from teachers";
        String createTableSQL = "CREATE TABLE IF NOT EXISTS teachers (" +
                "id int auto_increment primary key," +
                "first_name varchar(255)," +
                "last_name varchar(255)," +
                "school varchar(255)," +
                "hire_date date," +
                "salary decimal(10, 2))";
        statement.executeUpdate(createTableSQL);
        System.out.println("Table Teachers have been successfully created.");


        String[] insertStatements = {
                "INSERT INTO teachers(first_name, last_name, school,hire_date, salary) values('Aster', 'Nega', 'Yekatit 12', '2021-01-01')",
                "INSERT INTO teachers(first_name, last_name, school,hire_date, salary) values('Jemal', 'Edris', 'Bole', '2021-09-11', 20000)",
                "INSERT INTO teachers(first_name, last_name, school,hire_date, salary) values('Haile', 'Anaol', 'Saris', '2022-01-22', 15000)",
                "INSERT INTO teachers(first_name, last_name, school,hire_date, salary) values('Teddy', 'Anbesaw', 'Bole', '2021-01-01', 8000)"
        };

        for(String stmt:insertStatements){
            statement.execute(stmt);
        }

        System.out.println("Data inserted Successfully");

        ResultSet res = statement.executeQuery(query);
        while(res.next()) {
            int id = res.getInt("id");
            String fname = res.getString("first_name");
            // String lname = res.getString("last_name");
            // String school = res.getString("school");
            Date hire_date = res.getDate("hire_date");
            double salary = res.getDouble("salary");
            System.out.println("Teacher ID: " + id);
            System.out.println("Teacher Name: " + fname);
            System.out.println("Teacher Hire Date: " + hire_date);
            System.out.println("Teacher Salary: " + salary);
            System.out.println("...............");
        }
        //res.close(); statement.close(); connection.close();
    }
}