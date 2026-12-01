package dev.homelab.web;

import dev.homelab.application.MigrationPlanService;
import dev.homelab.domain.MigrationPlan;
import dev.homelab.domain.MigrationPlanCreateInput;
import dev.homelab.domain.MigrationPlanInput;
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
@RequestMapping("/api/migration-plans")
public class MigrationPlanController {
    private final MigrationPlanService service;

    public MigrationPlanController(MigrationPlanService service) {
        this.service = service;
    }

    @GetMapping
    public List<MigrationPlan> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public MigrationPlan get(@PathVariable String id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MigrationPlan create(@RequestBody MigrationPlanCreateInput input) {
        return service.create(input.getName(), input.getDescription());
    }

    @PutMapping("/{id}")
    public MigrationPlan update(@PathVariable String id, @RequestBody MigrationPlanInput input) {
        return service.update(id, input);
    }

    @PostMapping("/{id}/refresh-current")
    public MigrationPlan refreshCurrent(@PathVariable String id) {
        return service.refreshCurrent(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }
}
