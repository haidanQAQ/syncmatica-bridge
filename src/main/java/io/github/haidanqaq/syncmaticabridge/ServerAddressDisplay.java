package io.github.haidanqaq.syncmaticabridge;

import com.google.common.net.HostAndPort;

import java.util.Locale;

record ServerAddressDisplay(String name, String maskedHost) {
    private static final String MASK = "****";

    static ServerAddressDisplay of(String name, String address) {
        final String host;
        try {
            host = HostAndPort.fromString(address).getHost();
        } catch (IllegalArgumentException ignored) {
            return new ServerAddressDisplay(MASK, MASK);
        }

        String masked = mask(host);
        String normalizedName = name.toLowerCase(Locale.ROOT);
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        // A saved server name can itself contain the address.
        if (normalizedName.equals(normalizedHost)
                || normalizedName.contains(address.toLowerCase(Locale.ROOT))
                || (normalizedHost.length() > 4 && normalizedName.contains(normalizedHost))) {
            name = masked;
        }
        return new ServerAddressDisplay(name, masked);
    }

    private static String mask(String host) {
        int length = host.codePointCount(0, host.length());
        if (length <= 4) {
            return MASK;
        }
        int prefix = host.offsetByCodePoints(0, 2);
        int suffix = host.offsetByCodePoints(0, length - 2);
        return host.substring(0, prefix) + MASK + host.substring(suffix);
    }

    String label() {
        return name.equals(maskedHost) ? maskedHost : name + "  (" + maskedHost + ")";
    }
}
