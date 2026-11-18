
package com.ob22a.springweb.service;

import com.ob22a.springweb.model.Actor;
import com.ob22a.springweb.repository.ActorRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ActorService {

    private final ActorRepository actorRepository;

    public ActorService(ActorRepository actorRepository) {
        this.actorRepository = actorRepository;
    }

    // Get all actors, optionally filtering by name and movie
    public List<Actor> getAllActors(String name, String movie) {

        return actorRepository.findAll()
                .stream()
                .filter(actor ->
                        name == null ||
                                actor.getName().toLowerCase()
                                        .contains(name.toLowerCase()))
                .filter(actor ->
                        movie == null ||
                                actor.getMovieName().toLowerCase()
                                        .contains(movie.toLowerCase()))
                .toList();
    }

    // Get actor by ID
    public Actor getActorById(int id) {

        return actorRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Actor not found with ID: " + id));
    }

    // Create actor
    public Actor createActor(Actor actor) {
        return actorRepository.save(actor);
    }

    // Update actor
    public Actor updateActor(int id, Actor updatedActor) {

        Actor existingActor = getActorById(id);

        existingActor.setName(updatedActor.getName());
        existingActor.setMovieName(updatedActor.getMovieName());

        return actorRepository.save(existingActor);
    }

    // Delete actor
    public String deleteActor(int id) {

        Actor actor = getActorById(id);

        actorRepository.delete(actor);

        return "Actor with ID " + id + " deleted successfully";
    }
}
