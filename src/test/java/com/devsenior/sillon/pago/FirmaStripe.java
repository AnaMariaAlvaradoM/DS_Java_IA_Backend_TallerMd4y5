package com.devsenior.sillon.pago;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Firma avisos de prueba igual que Stripe: HMAC-SHA256 de "momento.cuerpo". */
public final class FirmaStripe {

    private FirmaStripe() {
    }

    public static String firmar(String cuerpo, String secreto) {
        try {
            long momento = Instant.now().getEpochSecond();
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] firma = mac.doFinal((momento + "." + cuerpo).getBytes(StandardCharsets.UTF_8));
            return "t=" + momento + ",v1=" + HexFormat.of().formatHex(firma);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
