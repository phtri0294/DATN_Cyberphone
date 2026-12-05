package cyberphone.com.security.crypto;

import java.security.GeneralSecurityException;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.util.Objects;

/**
 * CODE0008 -- directly testable JCA SHA256withRSA (RS256) signature primitive.
 * NOT a JOSE/JWT parser, NOT a claims validator, and NOT a JWT auth decision.
 * JWT handling in production MUST go through the maintained Nimbus adapter.
 */
public final class Rs256SignatureEvidence {
    private Rs256SignatureEvidence() {}
    public static boolean verify(byte[] exactSigningInput, byte[] signature, RSAPublicKey trustedKey) {
        Objects.requireNonNull(exactSigningInput, "signing input");
        Objects.requireNonNull(signature, "signature");
        Objects.requireNonNull(trustedKey, "trusted key");
        if (exactSigningInput.length == 0 || exactSigningInput.length > 16384
                || signature.length != (trustedKey.getModulus().bitLength() + 7) / 8
                || trustedKey.getModulus().bitLength() < 2048) return false;
        try {
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(trustedKey);
            verifier.update(exactSigningInput);
            return verifier.verify(signature);
        } catch (GeneralSecurityException ex) {
            return false; // Fail closed; never log token bytes or crypto materials.
        }
    }
}
