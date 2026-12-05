package cyberphone.com.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.GeneralSecurityException;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Objects;

/**
 * CODE0012 candidate: load ONLY pre-provisioned X.509 RSA PUBLIC keys from
 * trusted local absolute paths, never JWT headers, URLs or HTTP requests.
 * Refuses symlinks and files larger than 16KB. Does not load or ship private keys.
 */
public final class TrustedRsaPemLoader {
    private TrustedRsaPemLoader() {}
    public static RSAPublicKey loadPublicKey(Path configuredPath) throws IOException, GeneralSecurityException {
        Objects.requireNonNull(configuredPath, "trusted configured file path");
        if (!configuredPath.isAbsolute() || Files.isSymbolicLink(configuredPath)
                || !Files.isRegularFile(configuredPath, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("trusted RSA public key file must be a regular absolute non-symlink path");
        long length = Files.size(configuredPath);
        if (length < 100 || length > 16_384) throw new IOException("invalid public key file size");
        String pem = Files.readString(configuredPath);
        if (!pem.startsWith("-----BEGIN PUBLIC KEY-----")
                || !pem.stripTrailing().endsWith("-----END PUBLIC KEY-----"))
            throw new GeneralSecurityException("only X.509 PUBLIC KEY PEM is accepted");
        String base64 = pem.replace("-----BEGIN PUBLIC KEY-----", "")
                           .replace("-----END PUBLIC KEY-----", "").replaceAll("\\s", "");
        if (base64.length() > 16_384 || !base64.matches("[A-Za-z0-9+/=]+"))
            throw new GeneralSecurityException("invalid base64 public key encoding");
        try {
            byte[] encoded = Base64.getDecoder().decode(base64);
            var parsed = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(encoded));
            if (!(parsed instanceof RSAPublicKey rsa) || rsa.getModulus().bitLength() < 2048)
                throw new GeneralSecurityException("RSA public key too weak");
            return rsa;
        } catch (IllegalArgumentException invalid) {
            throw new GeneralSecurityException("invalid public key PEM", invalid);
        }
    }
}
