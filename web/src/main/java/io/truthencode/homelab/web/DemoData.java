package io.truthencode.homelab.web;

import io.truthencode.homelab.domain.AcquisitionState;
import io.truthencode.homelab.domain.EntityType;
import io.truthencode.homelab.domain.IdType;
import io.truthencode.homelab.domain.Identifiers;
import io.truthencode.homelab.domain.ImplementationState;
import io.truthencode.homelab.domain.LabEntity;
import io.truthencode.homelab.domain.LabEntityRepository;
import io.truthencode.homelab.domain.PricingLink;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

@ApplicationScoped
public class DemoData {
    private final DataSource dataSource;
    private final LabEntityRepository repository;

    @Inject
    public DemoData(DataSource dataSource, LabEntityRepository repository) {
        this.dataSource = dataSource;
        this.repository = repository;
    }

    void initialize(@Observes StartupEvent event) {
        initializeSchema();
        if (repository.findAll().isEmpty()) {
            List.of(
                    new LabEntity("gateway", "OPNsense router", EntityType.HARDWARE, "Gateway & firewall",
                        AcquisitionState.OWNED, ImplementationState.IN_USE, "Routes between trusted, server, and IoT networks.",
                        1, List.of("Internet", "Inter-VLAN routing"), List.of("vlan-admin"),
                        List.of(new Identifiers(IdType.IP4_ADDRESS, "192.168.1.1")),
                        List.of()),
                    new LabEntity("switch", "Managed switch", EntityType.HARDWARE, "Core switch",
                        AcquisitionState.OWNED, ImplementationState.IN_USE, "Trunk uplink with tagged VLANs.",
                        1, List.of("VLAN trunk"),
                        List.of("gateway", "vlan-admin", "vlan-servers", "vlan-iot", "vlan-storage"),
                        List.of(new Identifiers(IdType.IP4_ADDRESS, "192.168.1.2")),
                        List.of()),
                    new LabEntity("host", "Proxmox host", EntityType.HARDWARE, "Virtualization host",
                        AcquisitionState.OWNED, ImplementationState.IN_USE, "Runs virtual machines and containers.",
                        10, List.of("Admin LAN", "Storage"), List.of("switch", "vlan-servers"),
                        List.of(new Identifiers(IdType.IP4_ADDRESS, "192.168.10.10", 8006)),
                        List.of()),
                    new LabEntity("home-assistant", "Home Assistant", EntityType.SERVICE, "Home automation",
                        AcquisitionState.OWNED, ImplementationState.IN_USE, "Smart home control plane.",
                        20, List.of("IoT devices", "Admin LAN"), List.of("host", "vlan-iot"),
                        List.of(
                            new Identifiers(IdType.IP4_ADDRESS, "192.168.20.20", 8123),
                            new Identifiers(IdType.MDNS, "homeassistant.local", 8123)
                        ),
                        List.of()),
                    new LabEntity("nas", "4-bay NAS", EntityType.HARDWARE, "Storage",
                        AcquisitionState.TO_PURCHASE, ImplementationState.NOT_IMPLEMENTED, "Shared storage and backup target.",
                        30, List.of("Server VLAN", "Backup"), List.of("vlan-storage"),
                        List.of(new Identifiers(IdType.INTERNAL, "nas.homelab.local")),
                        List.of(
                            new PricingLink("https://www.amazon.com/dp/B08NAS4BAY", "Amazon", new BigDecimal("399.99")),
                            new PricingLink("https://www.newegg.com/p/N82E168NAS4BAY", "NewEgg", new BigDecimal("389.99")),
                            new PricingLink("https://www.microcenter.com/product/600000/nas-4bay", "MicroCenter", new BigDecimal("379.99"))
                        )),
                    new LabEntity("adguard", "AdGuard Home", EntityType.SOFTWARE, "DNS filtering",
                        AcquisitionState.OWNED, ImplementationState.RETIRED, "Local DNS and network-wide ad blocking.",
                        10, List.of("DNS", "All VLANs"), List.of("host", "switch", "vlan-servers"),
                        List.of(new Identifiers(IdType.IP4_ADDRESS, "192.168.10.53")),
                        List.of()),
                    new LabEntity("vlan-admin", "Management", EntityType.NETWORK, "VLAN 1",
                        AcquisitionState.OWNED, ImplementationState.IN_USE, "Trusted management and admin devices.", 1, List.of(), List.of(), List.of(), List.of(),
                        List.of("192.168.1.0/24")),
                    new LabEntity("vlan-servers", "Servers", EntityType.NETWORK, "VLAN 10",
                        AcquisitionState.OWNED, ImplementationState.IN_USE, "Hosts and internal services.", 10, List.of(), List.of(), List.of(), List.of(),
                        List.of("192.168.10.0/24")),
                    new LabEntity("vlan-iot", "IoT", EntityType.NETWORK, "VLAN 20",
                        AcquisitionState.OWNED, ImplementationState.IN_USE, "Smart home devices and automation.", 20, List.of(), List.of(), List.of(), List.of(),
                        List.of("192.168.20.0/24")),
                    new LabEntity("vlan-storage", "Storage", EntityType.NETWORK, "VLAN 30",
                        AcquisitionState.OWNED, ImplementationState.IN_USE, "NAS and backup traffic.", 30, List.of(), List.of(), List.of(), List.of(),
                        List.of("192.168.30.0/24"))
            ).forEach(repository::save);
        }
    }

    private void initializeSchema() {
        try (var input = getClass().getClassLoader().getResourceAsStream("schema.sql")) {
            if (input == null) {
                throw new IllegalStateException("Database schema resource schema.sql was not found.");
            }
            String schema = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection connection = dataSource.getConnection();
                 Statement statement = connection.createStatement()) {
                for (String sql : schema.split(";")) {
                    if (!sql.isBlank()) {
                        statement.execute(sql);
                    }
                }
            }
        } catch (java.io.IOException | SQLException exception) {
            throw new IllegalStateException("Unable to initialize the database schema.", exception);
        }
    }
}
