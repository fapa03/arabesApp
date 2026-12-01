package com.cobalion.pos.compartido;

import java.security.SecureRandom;
import java.util.UUID;

/**
 * Generador de UUID versión 7 (RFC 9562): los primeros 48 bits son el timestamp en ms,
 * por lo que los IDs se ordenan por tiempo (buenos para índices B-tree) y se pueden
 * generar en el cliente sin coordinarse con el servidor (necesario para el modo sin internet).
 */
public final class UuidV7 {

    private static final SecureRandom RANDOM = new SecureRandom();

    private UuidV7() {
    }

    public static UUID nuevo() {
        long ms = System.currentTimeMillis();
        long randA = RANDOM.nextInt(1 << 12);
        long msb = (ms << 16) | (0x7L << 12) | randA;
        long lsb = (RANDOM.nextLong() & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;
        return new UUID(msb, lsb);
    }
}
