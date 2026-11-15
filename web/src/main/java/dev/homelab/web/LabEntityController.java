package dev.homelab.web;

import dev.homelab.application.LabEntityService;
import dev.homelab.domain.LabEntity;
import dev.homelab.domain.LabEntityInput;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/entities")
public class LabEntityController {
    private final LabEntityService service;

    public LabEntityController(LabEntityService service) {
        this.service = service;
    }

    @GetMapping
    public List<LabEntity> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public LabEntity get(@PathVariable String id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LabEntity create(@RequestBody LabEntityInput input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    public LabEntity update(@PathVariable String id, @RequestBody LabEntityInput input) {
        return service.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }
}
