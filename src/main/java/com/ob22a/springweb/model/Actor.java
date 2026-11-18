
package com.ob22a.springweb.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/*
    open http://localhost:3000/h2-console and run this to populate the h2 database

    INSERT INTO actors (id, name, movie_name) VALUES
    (1, 'Tom Hanks', 'Forrest Gump'),
    (2, 'Samuel Jackson', 'Pulp Fiction'),
    (3, 'Jim Carrey', 'The Trueman show'),
    (4, 'Al Pacino', 'Scarface'),
    (5, 'Aaron Paul', 'Malcom in the middle');
 */

@Data
@ToString
@Entity
@Table(name = "actors")
@AllArgsConstructor
@NoArgsConstructor
public class Actor {

    @Id
    private int id;

    private String name;

    private String movieName;
}
