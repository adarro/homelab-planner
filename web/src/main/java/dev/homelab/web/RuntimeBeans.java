package dev.homelab.web;

import dev.homelab.application.DiscoveryService;
import dev.homelab.application.LabEntityService;
import dev.homelab.application.MigrationPlanService;
import dev.homelab.application.NetworkDiscoveryProvider;
import dev.homelab.domain.LabEntityRepository;
import dev.homelab.domain.MigrationPlanRepository;
import dev.homelab.persistence.JdbcLabEntityRepository;
import dev.homelab.persistence.JdbcMigrationPlanRepository;
import tools.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import javax.sql.DataSource;

@ApplicationScoped
public class RuntimeBeans {
    @Produces
    @Singleton
    LabEntityRepository labEntityRepository(DataSource dataSource, ObjectMapper objectMapper) {
        return new JdbcLabEntityRepository(dataSource, objectMapper);
    }

    @Produces
    @Singleton
    MigrationPlanRepository migrationPlanRepository(DataSource dataSource, ObjectMapper objectMapper) {
        return new JdbcMigrationPlanRepository(dataSource, objectMapper);
    }

    @Produces
    @Singleton
    LabEntityService labEntityService(LabEntityRepository repository) {
        return new LabEntityService(repository);
    }

    @Produces
    @Singleton
    MigrationPlanService migrationPlanService(
        MigrationPlanRepository planRepository,
        LabEntityRepository entityRepository
    ) {
        return new MigrationPlanService(planRepository, entityRepository);
    }

    @Produces
    @Singleton
    DiscoveryService discoveryService(
        LabEntityRepository repository,
        LabEntityService entityService,
        NetworkDiscoveryProvider discoveryProvider
    ) {
        return new DiscoveryService(repository, entityService, discoveryProvider);
    }
}
