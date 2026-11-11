package com.example.actor_management.controller;

import com.example.actor_management.model.Actor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/actors")
public class ActorController {
    private List<Actor> actors = new ArrayList<Actor>(List.of(
            new Actor(1, "Tom Hanks", "Forrest Gump"),
            new Actor(2, "Samuel Jackson", "Pulp Fiction"),
            new Actor(3, "Jim Carrey", "The Trueman show"),
            new Actor(4, "Al Pacino","Scarface"),
            new Actor(5, "Aaron Paul","Malcom in the middle")
    ));

    @GetMapping
    public List<Actor> getActors(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String movie) {
        List<Actor> result = new ArrayList<>();
        for (Actor actor : actors) {
            boolean matchesName = name == null || actor.getName().toLowerCase().contains(name.toLowerCase());
            boolean matchesMovie = movie == null || actor.getMovieName().toLowerCase().contains(movie.toLowerCase());
            if (matchesName && matchesMovie) result.add(actor);
        }
        return result;
    }

    @GetMapping("/{id}")
    public Actor getActorById(@PathVariable int id) {
        for (Actor actor : actors) {
            if (actor.getId() == id) return actor;
        }
        return null;
    }

    @PostMapping
    public Actor addActor(@RequestBody Actor actor) {
        actors.add(actor);
        return actor;
    }

    @PutMapping("/{id}")
    public Actor editActor(@PathVariable int id, @RequestBody Actor actor) { // Added @PathVariable
        for (Actor a : actors) {
            if (a.getId() == id) {
                a.setName(actor.getName());
                a.setMovieName(actor.getMovieName());
                return a; // Returned the updated actor 'a'
            }
        }
        return null;
    }

    @DeleteMapping("/{id}")
    public String deleteActor(@PathVariable int id) {
        for (Actor a : actors) {
            if (a.getId() == id) {
                actors.remove(a);
                return "Actor deleted";
            }
        }
        return "Actor not found";
    }
}
