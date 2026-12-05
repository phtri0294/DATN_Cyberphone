package cyberphone.com.account.service;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import cyberphone.com.security.crypto.JwtRsaKeyRing;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Issues signed JWTs; matches existing Nimbus verifier and strict V3.6 claim policy. */
@Component
public final class TokenIssuer {
    private final String issuer,audience,accessKid,refreshKid;
    private final RSAPrivateKey access,refresh;
    public TokenIssuer(@Value("${cyberphone.jwt.issuer}")String issuer,
                         @Value("${cyberphone.jwt.audience}")String audience,
                         @Value("${cyberphone.jwt.access.kid}")String accessKid,
                         @Value("${cyberphone.jwt.refresh.kid}")String refreshKid,
                         @Value("${cyberphone.jwt.access.private-key-file:}")String accessPath,
                         @Value("${cyberphone.jwt.refresh.private-key-file:}")String refreshPath,
                         JwtRsaKeyRing ring) {
        this.issuer=issuer;this.audience=audience;this.accessKid=accessKid;this.refreshKid=refreshKid;
        try {
            this.access=load(accessPath);this.refresh=load(refreshPath);
            if(!this.access.getModulus().equals(ring.select(JwtRsaKeyRing.Purpose.ACCESS,accessKid).getModulus())
                || !this.refresh.getModulus().equals(ring.select(JwtRsaKeyRing.Purpose.REFRESH,refreshKid).getModulus()))
                throw new IllegalArgumentException("JWT signing keys do not match configured public verification keys");
        } catch(Exception ex) {throw new IllegalStateException("Configured local JWT private keys invalid or missing",ex);}
    }
    private static RSAPrivateKey load(String path) throws Exception {
        if(path==null||path.isBlank())throw new IllegalArgumentException("private key path required");
        String pem=Files.readString(Path.of(path), StandardCharsets.US_ASCII);
        String base64=pem.replace("-----BEGIN PRIVATE KEY-----","").replace("-----END PRIVATE KEY-----","").replaceAll("\\s+","");
        return (RSAPrivateKey)KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
    }
    public String sign(long userId, UUID sid, int roleVersion, int generation,Instant now,Instant end, boolean refreshPurpose) {
        try {
            JWTClaimsSet.Builder claims=new JWTClaimsSet.Builder()
                .issuer(issuer).audience(audience).subject(Long.toString(userId))
                .jwtID(UUID.randomUUID().toString()).issueTime(Date.from(now)).expirationTime(Date.from(end))
                .claim("sid",sid.toString()).claim("typ",refreshPurpose?"refresh":"access");
            if(refreshPurpose)claims.claim("generation",generation);
            else claims.claim("role_version",roleVersion);
            SignedJWT jwt=new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .type(JOSEObjectType.JWT).keyID(refreshPurpose?refreshKid:accessKid).build(),claims.build());
            jwt.sign(new RSASSASigner(refreshPurpose?refresh:access));
            return jwt.serialize();
        } catch(Exception ex){throw new IllegalStateException("JWT signing failed",ex);}
    }
}
