package org.example.firstlab.obssa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

public class App
{
  public static EntityManagerFactory emf =
          Persistence.createEntityManagerFactory("studentPU");

  public static EntityManager getEntityManager() {
    return emf.createEntityManager();
  }
  public static void createStudent(Student student) {
    EntityManager entityManager = getEntityManager();
    entityManager.getTransaction().begin();
    entityManager.persist(student);
    entityManager.getTransaction().commit();
  }

  public static Student getStudentById(int id) {
    EntityManager entityManager = getEntityManager();
    return entityManager.find(Student.class, id);
  }

  public static Student getStudentByName(String name){
    EntityManager entityManager = getEntityManager();
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<Student> query = cb.createQuery(Student.class);
    Root<Student> user = query.from(Student.class);

    query.select(user)
            .where(cb.equal(user.get("name"), name));

    return entityManager.createQuery(query).getSingleResult();
  }

  public static void updateStudentName(String newName, int id) {
    EntityManager entityManager = getEntityManager();
    entityManager.getTransaction().begin();
    Student student = entityManager.find(Student.class, id);
    student.setName(newName);
    entityManager.getTransaction().commit();
  }

  public static void deleteStudentById(int id) {
    EntityManager entityManager = getEntityManager();
    entityManager.getTransaction().begin();
    Student student = entityManager.find(Student.class, id);
    entityManager.remove(student);
    entityManager.getTransaction().commit();
  }

  public static void updateStudentNameAndTech(String newName, String newTech,
                                              int id) {
    EntityManager entityManager = getEntityManager();
    entityManager.getTransaction().begin();
    Student student = entityManager.find(Student.class, id);
    student.setName(newName);
    student.setTech(newTech);
    entityManager.getTransaction().commit();
  }

  public static void main( String[] args )
  {
    Student student1 = new Student();
    student1.setName("Mohammed ali");
    student1.setTech("Python");
    // createStudent(student1);
    // updateStudentName("Alemayehu", 2);
    //System.out.println(getStudentById(2));
    //System.out.println(getStudentByName("John Snow"));

    updateStudentNameAndTech("Bernardo Silva","Java",1);
    System.out.println(getStudentByName("Bernardo Silva"));

//    Student student3 = new Student();
//    student3.setName("Kevin Debryune");
//    student3.setTech("Go");
//    createStudent(student3);

    //deleteStudentById(3);
  }
}