package io.truthencode.homelab.web;

import io.truthencode.homelab.application.LocalNetworkInterfaceAddress;
import io.truthencode.homelab.application.MdnsDiscoveryResult;
import io.truthencode.homelab.application.MdnsServiceRecord;
import io.truthencode.homelab.application.NetworkDiscoveryProvider;
import jakarta.enterprise.context.ApplicationScoped;

import javax.jmdns.JmDNS;
import javax.jmdns.ServiceInfo;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

@ApplicationScoped
public class SystemNetworkDiscoveryProvider implements NetworkDiscoveryProvider {
    private static final String SERVICE_TYPE_ENUMERATION = "_services._dns-sd._udp.local.";
    private static final int TYPE_ENUMERATION_TIMEOUT_MS = 1_000;
    private static final int SERVICE_LOOKUP_TIMEOUT_MS = 350;
    private static final int MAX_SERVICE_TYPES = 20;
    private static final Pattern SERVICE_TYPE_PATTERN =
        Pattern.compile("^_[A-Za-z0-9-]+\\._(?:tcp|udp)\\.local\\.?$", Pattern.CASE_INSENSITIVE);
    private static final List<String> COMMON_SERVICE_TYPES = List.of(
        "_http._tcp.local.",
        "_https._tcp.local.",
        "_home-assistant._tcp.local.",
        "_hubitat._tcp.local.",
        "_hap._tcp.local.",
        "_mqtt._tcp.local.",
        "_googlecast._tcp.local.",
        "_airplay._tcp.local.",
        "_ipp._tcp.local.",
        "_printer._tcp.local.",
        "_ssh._tcp.local.",
        "_workstation._tcp.local."
    );

    @Override
    public List<LocalNetworkInterfaceAddress> interfaces() {
        try {
            List<LocalNetworkInterfaceAddress> result = new ArrayList<>();
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) return result;
            for (NetworkInterface networkInterface : Collections.list(interfaces)) {
                if (!networkInterface.isUp() || networkInterface.isLoopback()) continue;
                for (InterfaceAddress binding : networkInterface.getInterfaceAddresses()) {
                    InetAddress address = binding.getAddress();
                    if (binding.getNetworkPrefixLength() < 0 ||
                        address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isMulticastAddress()) continue;
                    result.add(new LocalNetworkInterfaceAddress(
                        networkInterface.getName(),
                        networkInterface.getDisplayName(),
                        address.getHostAddress().split("%", 2)[0],
                        binding.getNetworkPrefixLength(),
                        networkInterface.supportsMulticast()
                    ));
                }
            }
            return result;
        } catch (SocketException exception) {
            throw new DiscoveryUnavailableException("Unable to read local network interfaces.", exception);
        }
    }

    @Override
    public MdnsDiscoveryResult discoverMdns(String interfaceName, String address) {
        NetworkInterface networkInterface;
        InetAddress localAddress;
        try {
            networkInterface = NetworkInterface.getByName(interfaceName);
            if (networkInterface == null || !networkInterface.isUp() || !networkInterface.supportsMulticast()) {
                throw new DiscoveryUnavailableException("The selected interface is unavailable for mDNS discovery.");
            }
            String requestedAddress = address.split("%", 2)[0];
            localAddress = Collections.list(networkInterface.getInetAddresses()).stream()
                .filter(candidate -> candidate.getHostAddress().split("%", 2)[0].equalsIgnoreCase(requestedAddress))
                .findFirst()
                .orElseThrow(() -> new DiscoveryUnavailableException("The address is no longer available on the selected interface."));
        } catch (SocketException exception) {
            throw new DiscoveryUnavailableException("Unable to open the selected local interface.", exception);
        }

        List<MdnsServiceRecord> records = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        try (JmDNS jmDns = JmDNS.create(localAddress, "Homelab Planner")) {
            LinkedHashSet<String> serviceTypes = new LinkedHashSet<>(COMMON_SERVICE_TYPES);
            try {
                for (ServiceInfo typeInfo : jmDns.list(SERVICE_TYPE_ENUMERATION, TYPE_ENUMERATION_TIMEOUT_MS)) {
                    String type = normalizeServiceType(typeInfo.getName());
                    if (type != null) serviceTypes.add(type);
                }
            } catch (RuntimeException exception) {
                warnings.add("The mDNS service-type catalog could not be fully read.");
            }

            int queried = 0;
            for (String serviceType : serviceTypes) {
                if (queried++ >= MAX_SERVICE_TYPES) {
                    warnings.add("Some advertised service types were omitted to keep discovery bounded.");
                    break;
                }
                try {
                    for (ServiceInfo info : jmDns.list(serviceType, SERVICE_LOOKUP_TIMEOUT_MS)) {
                        if (!info.hasData()) continue;
                        List<String> addresses = new ArrayList<>();
                        for (InetAddress serviceAddress : info.getInetAddresses()) {
                            addresses.add(serviceAddress.getHostAddress().split("%", 2)[0]);
                        }
                        if (addresses.isEmpty()) continue;
                        records.add(new MdnsServiceRecord(
                            info.getName(),
                            normalizeServiceType(info.getType()) == null ? serviceType : normalizeServiceType(info.getType()),
                            info.hasServer() ? info.getServer() : null,
                            addresses,
                            List.of(),
                            info.getPort(),
                            readProperties(info),
                            Instant.now()
                        ));
                    }
                } catch (RuntimeException exception) {
                    warnings.add("Could not read mDNS advertisements for " + serviceType + ".");
                }
            }
        } catch (IOException exception) {
            throw new DiscoveryUnavailableException("Unable to start mDNS discovery on the selected interface.", exception);
        }
        return new MdnsDiscoveryResult(records, warnings);
    }

    private static Map<String, String> readProperties(ServiceInfo info) {
        Map<String, String> properties = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Enumeration<String> names = info.getPropertyNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            String value = info.getPropertyString(name);
            if (value != null) properties.put(name, value);
        }
        return properties;
    }

    private static String normalizeServiceType(String value) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.endsWith(".") ? value : value + ".";
        return SERVICE_TYPE_PATTERN.matcher(normalized).matches() ? normalized : null;
    }
}
