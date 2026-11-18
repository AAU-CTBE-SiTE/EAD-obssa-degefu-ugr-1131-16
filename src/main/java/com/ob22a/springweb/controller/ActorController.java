package com.ob22a.springweb.controller;

import com.ob22a.springweb.model.Actor;
import com.ob22a.springweb.service.ActorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/actors")
public class ActorController {
    @Autowired
    private ActorService actorService;


    @GetMapping
    public List<Actor> getAllActors(@RequestParam(required = false) String name, @RequestParam(required = false) String movie) {
        return actorService.getAllActors(name, movie);
    }

    @GetMapping("/{id}")
    public Actor getActorById(@PathVariable int id) {
        return actorService.getActorById(id);
    }

    @PostMapping
    public Actor createActor(@RequestBody Actor actor) {
        return actorService.createActor(actor);
    }

    @PutMapping("/{id}")
    public Actor updateActor(@PathVariable int id, @RequestBody Actor actor) {
        return actorService.updateActor(id, actor);
    }

    @DeleteMapping("/{id}")
    public String deleteActor(@PathVariable int id) {
        return actorService.deleteActor(id);
    }
}
