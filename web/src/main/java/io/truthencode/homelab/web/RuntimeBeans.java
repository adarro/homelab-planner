package io.truthencode.homelab.web;

import io.truthencode.homelab.application.DiscoveryService;
import io.truthencode.homelab.application.LabEntityService;
import io.truthencode.homelab.application.MigrationPlanService;
import io.truthencode.homelab.application.NetworkDiscoveryProvider;
import io.truthencode.homelab.domain.LabEntityRepository;
import io.truthencode.homelab.domain.MigrationPlanRepository;
import io.truthencode.homelab.persistence.JdbcLabEntityRepository;
import io.truthencode.homelab.persistence.JdbcMigrationPlanRepository;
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
