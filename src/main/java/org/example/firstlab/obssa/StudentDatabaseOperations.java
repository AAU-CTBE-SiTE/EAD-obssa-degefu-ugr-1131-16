package org.example.firstlab.obssa;

import java.sql.*;

public class StudentDatabaseOperations {
    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3306/StudentsDB";
        String username = "root";
        String password = "nicoNunezOb22@Werner";

        try {
            Connection connection = DriverManager.getConnection(url, username, password);
            Statement statement = connection.createStatement();

            statement.execute("CREATE TABLE IF NOT EXISTS students (" + "id INT PRIMARY KEY, " + "firstname VARCHAR(255), " + "lastname VARCHAR(255), " + "grade INT)");

            insertSampleData(connection);

            retrieveData(connection);

            updateStudentName(connection, 1, "Abdissa");

            deleteStudent(connection, 2);

            calculateAverageGrade(connection);

            statement.close();
            connection.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void insertSampleData(Connection connection) {
        try {
            Statement statement = connection.createStatement();

            String[] insertStatements = {
                    "INSERT INTO students(id, firstname, lastname, grade) VALUES(1, 'Abebe', 'Degefu', 99)",
                    "INSERT INTO students(id, firstname, lastname, grade) VALUES(2, 'Ayele', 'Chala', 85)",
                    "INSERT INTO students(id, firstname, lastname, grade) VALUES(3, 'Obssa', 'Degefu', 100)",
                    "INSERT INTO students(id, firstname, lastname, grade) VALUES(4, 'Amelework', 'Asebelign', 100)",
                    "INSERT INTO students(id, firstname, lastname, grade) VALUES(5, 'Kebede', 'Sentayew', 88)",
            };

            for (String stmt : insertStatements) {
                statement.execute(stmt);
            }

            System.out.println("Data inserted successfully.");

            statement.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void retrieveData(Connection connection) {
        try {
            Statement statement = connection.createStatement();

            ResultSet resultSet =
                    statement.executeQuery("SELECT * FROM students LIMIT 5");

            while (resultSet.next()) {
                int id = resultSet.getInt("id");
                String firstname = resultSet.getString("firstname");
                String lastname = resultSet.getString("lastname");
                int grade = resultSet.getInt("grade");

                System.out.println("ID: " + id + ", Name: " + firstname + " " + lastname + ", Grade: " + grade);
            }

            resultSet.close();
            statement.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void updateStudentName(Connection connection, int id, String newFirstName) {

        try {
            PreparedStatement updateStatement = connection.prepareStatement("UPDATE students SET firstname = ? WHERE id = ?");

            updateStatement.setString(1, newFirstName);
            updateStatement.setInt(2, id);

            updateStatement.executeUpdate();

            updateStatement.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void deleteStudent(Connection connection, int id) {
        try {
            PreparedStatement deleteStatement = connection.prepareStatement("DELETE FROM students WHERE id = ?");

            deleteStatement.setInt(1, id);
            deleteStatement.executeUpdate();

            deleteStatement.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void calculateAverageGrade(Connection connection) {
        try {
            Statement statement = connection.createStatement();

            ResultSet resultSet = statement.executeQuery("SELECT AVG(grade) AS average_grade FROM students");

            while (resultSet.next()) {
                double averageGrade = resultSet.getDouble("average_grade");
                System.out.println("Average Grade: " + averageGrade);
            }

            resultSet.close();
            statement.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}