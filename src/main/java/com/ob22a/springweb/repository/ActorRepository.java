package com.ob22a.springweb.repository;

import com.ob22a.springweb.model.Actor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActorRepository extends JpaRepository<Actor, Integer> {
}
