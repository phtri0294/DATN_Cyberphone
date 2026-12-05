package cyberphone.com.account.service;

import cyberphone.com.account.entity.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import cyberphone.com.account.repository.*;
import cyberphone.com.common.service.IdSequence;
import cyberphone.com.common.service.IdSequence.Table;
import cyberphone.com.security.crypto.JwtRegisteredClaimsPolicy;
import cyberphone.com.security.crypto.NimbusRs256JwtVerifier;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** V3.6 local authenticated session: BCrypt, RS256 access/refresh, DB-hashed refresh, rotation, revocation. */
@Service
public class AuthService {
    public record Register(String username,String email,String password,String fullName,String phone) {
        @Override public String toString(){return "Register{[REDACTED]}";}
    }
    public record Login(String identifier,String password) {
        @Override public String toString(){return "Login{[REDACTED]}";}
    }
    public record Tokens(String accessToken,String refreshToken,long userId,long accessExpiresSeconds,long refreshExpiresSeconds) {
        @Override public String toString(){return "Tokens{[REDACTED]}";}
    }
    private final AppUserRepository users;private final RoleRepository roles;private final UserRoleRepository assignments;
    private final CustomerRepository customers;private final AuthSessionRepository sessions;
    private final IdSequence ids;private final TokenIssuer issuer;private final NimbusRs256JwtVerifier verifier;
    private final EntityManager entityManager;
    private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder(12);
    private static final SecureRandom RANDOM=new SecureRandom();
    public AuthService(AppUserRepository users,RoleRepository roles,UserRoleRepository assignments,
        CustomerRepository customers,AuthSessionRepository sessions,IdSequence ids,
        TokenIssuer issuer,NimbusRs256JwtVerifier verifier,EntityManager entityManager){
        this.users=users;this.roles=roles;this.assignments=assignments;this.customers=customers;
        this.sessions=sessions;this.ids=ids;this.issuer=issuer;this.verifier=verifier;this.entityManager=entityManager;
    }
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST);}
    private static String normalized(String s,int max){if(s==null||s.isBlank()||s.length()>max||s.contains("\n")||s.contains("\r"))throw invalid();return s.trim();}
    private static LocalDateTime date(Instant instant){return LocalDateTime.ofInstant(instant,ZoneOffset.UTC);}
    private static String sha(String input){try{
        byte[] bytes=MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(bytes);
    }catch(Exception ex){throw new IllegalStateException("SHA-256 unavailable",ex);}}
    @Transactional public long register(Register input){
        if(input==null)throw invalid();String username=normalized(input.username(),60);
        String email=normalized(input.email(),254).toLowerCase(Locale.ROOT);
        if(!username.matches("[A-Za-z0-9_.-]{3,60}")||!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw invalid();
        String password=input.password();if(password==null||password.length()<8||password.length()>72)throw invalid();
        String fullName=normalized(input.fullName(),150);
        if(users.findByUsernameIgnoreCase(username).isPresent()||users.findByEmailIgnoreCase(email).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        Role customerRole=roles.findByCode("CUSTOMER").orElseThrow(()->new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        Instant now=Instant.now();AppUser u=new AppUser();u.setId(ids.next(Table.APP_USER));u.setUsername(username);
        u.setEmail(email);u.setPasswordHash(encoder.encode(password));u.setFullName(fullName);
        if(input.phone()!=null && !input.phone().isBlank()){
            if(!input.phone().matches("[0-9+() .-]{7,20}"))throw invalid();u.setPhone(input.phone());}
        u.setStatus("ACTIVE");u.setRoleVersion(0);u.setCreatedAt(date(now));u.setUpdatedAt(date(now));users.saveAndFlush(u);
        assignments.save(UserRole.create(u.getId(),customerRole.getId(),null,date(now)));
        Customer c=new Customer();c.setId(ids.next(Table.CUSTOMER));c.setUserId(u.getId());c.setFullName(fullName);
        c.setPhone(u.getPhone());c.setEmail(email);c.setAutoTier("NORMAL");c.setCreatedAt(date(now));c.setUpdatedAt(date(now));
        customers.saveAndFlush(c);
        return u.getId();
    }
    @Transactional public Tokens login(Login input){
        if(input==null||input.password()==null||input.password().isBlank()||input.password().length()>1024)throw invalid();
        String name=normalized(input.identifier(),254);
        AppUser user=(name.contains("@")?users.findByEmailIgnoreCase(name):users.findByUsernameIgnoreCase(name)).orElse(null);
        if(user==null || !"ACTIVE".equals(user.getStatus()) || !encoder.matches(input.password(),user.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        Instant now=Instant.now();UUID sid=UUID.randomUUID();AuthSession s=new AuthSession();
        s.setId(ids.next(Table.AUTH_SESSION));s.setUserId(user.getId());s.setSessionPublicId(sid);s.setRotationCounter(0);
        s.setCreatedAt(date(now));s.setExpiresAt(date(now.plusSeconds(7*24*3600)));s.setVersion(0);
        Tokens tokens=issue(user,s,now);s.setRefreshTokenHash(sha(tokens.refreshToken()));sessions.saveAndFlush(s);
        return tokens;
    }
    private Tokens issue(AppUser user,AuthSession s,Instant now){
        long remaining=Math.min(7*24*3600,Math.max(0,s.getExpiresAt().toEpochSecond(ZoneOffset.UTC)-now.getEpochSecond()));
        if(remaining<1)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        String access=issuer.sign(user.getId(),s.getSessionPublicId(),user.getRoleVersion(),0,now,now.plusSeconds(900),false);
        String refresh=issuer.sign(user.getId(),s.getSessionPublicId(),user.getRoleVersion(),s.getRotationCounter(),now,now.plusSeconds(remaining),true);
        return new Tokens(access,refresh,user.getId(),900,remaining);
    }
    @Transactional public Tokens rotate(String token){
        var proof=verifier.verify(JwtRegisteredClaimsPolicy.Kind.REFRESH,token,Instant.now());
        if(proof.isEmpty())throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var claims=proof.get();AuthSession s=sessions.findForGuardBySessionPublicId(claims.sid()).orElse(null);
        if(s==null||!s.getUserId().equals(claims.sub())||s.getRevokedAt()!=null||s.getExpiresAt().isBefore(date(Instant.now())))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if(!MessageDigest.isEqual(sha(token).getBytes(StandardCharsets.US_ASCII),s.getRefreshTokenHash().getBytes(StandardCharsets.US_ASCII))
                || !Objects.equals(s.getRotationCounter(),claims.generation())){
            s.setRevokedAt(date(Instant.now()));s.setRevokeReason("REFRESH_REPLAY");sessions.saveAndFlush(s);
            return null; // commit the revocation BEFORE caller reports HTTP 401
        }
        AppUser user=users.findById(s.getUserId()).orElse(null);
        if(user==null||!"ACTIVE".equals(user.getStatus()))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if(s.getRotationCounter()>=Integer.MAX_VALUE-1)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        s.setRotationCounter(s.getRotationCounter()+1);Instant now=Instant.now();
        s.setLastRotatedAt(date(now));s.setLastUsedAt(date(now));Tokens tokens=issue(user,s,now);
        s.setRefreshTokenHash(sha(tokens.refreshToken()));sessions.saveAndFlush(s);return tokens;
    }
    public record Forgot(String email) {}
    public record Reset(String token,String newPassword) {
        @Override public String toString(){return "Reset{[REDACTED]}";}
    }
    public record ResetDelivery(String email,String oneTimeToken) {
        @Override public String toString(){return "ResetDelivery{[REDACTED]}";}
    }
    /** Return only for server-side SMTP sending AFTER DB commit. Never return reset token to API caller. */
    @Transactional public Optional<ResetDelivery> prepareReset(Forgot request){
        if(request==null)throw invalid();String email=normalized(request.email(),254).toLowerCase(Locale.ROOT);
        if(!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw invalid();
        AppUser user=users.findByEmailIgnoreCase(email).orElse(null);
        if(user==null || !"ACTIVE".equals(user.getStatus()))return Optional.empty();
        byte[] bytes=new byte[32];RANDOM.nextBytes(bytes);
        String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        user.setResetTokenHash(sha(token));user.setResetExpiresAt(date(Instant.now().plusSeconds(15*60)));
        user.setUpdatedAt(date(Instant.now()));users.saveAndFlush(user);
        return Optional.of(new ResetDelivery(email,token));
    }
    @Transactional public void resetPassword(Reset request){
        if(request==null||request.token()==null||!request.token().matches("[A-Za-z0-9_-]{43}"))throw invalid();
        if(request.newPassword()==null||request.newPassword().length()<8||request.newPassword().length()>72)throw invalid();
        String hash=sha(request.token());
        AppUser candidate=users.findByResetTokenHash(hash).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST));
        // Row lock prevents concurrent token reuse; re-check after locking.
        AppUser u=entityManager.find(AppUser.class,candidate.getId(),LockModeType.PESSIMISTIC_WRITE);
        if(u==null||!"ACTIVE".equals(u.getStatus())||u.getResetExpiresAt()==null
            ||!u.getResetExpiresAt().isAfter(date(Instant.now()))||u.getResetTokenHash()==null
            ||!MessageDigest.isEqual(hash.getBytes(StandardCharsets.US_ASCII),
                u.getResetTokenHash().getBytes(StandardCharsets.US_ASCII)))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        u.setPasswordHash(encoder.encode(request.newPassword()));
        u.setResetTokenHash(null);u.setResetExpiresAt(null);u.setUpdatedAt(date(Instant.now()));
        // Previously issued access/refresh tokens cannot pass roleVersion/session gates.
        if(u.getRoleVersion()>=Integer.MAX_VALUE-1)throw new ResponseStatusException(HttpStatus.CONFLICT);
        u.setRoleVersion(u.getRoleVersion()+1);
        users.saveAndFlush(u);
        // Refresh tokens can still refresh unless sessions are revoked too.
        for(AuthSession session:sessions.findAllByUserId(u.getId())){
            if(session.getRevokedAt()==null){session.setRevokedAt(date(Instant.now()));
                session.setRevokeReason("PASSWORD_RESET");sessions.save(session);}
        }
        sessions.flush();
    }
    @Transactional public void logout(String token){
        if(token==null||token.length()>8192)return;
        var proof=verifier.verify(JwtRegisteredClaimsPolicy.Kind.REFRESH,token,Instant.now());
        if(proof.isEmpty())return;
        var claims=proof.get();AuthSession s=sessions.findForGuardBySessionPublicId(claims.sid()).orElse(null);
        if(s!=null&&s.getUserId().equals(claims.sub())&&s.getRevokedAt()==null){
            s.setRevokedAt(date(Instant.now()));s.setRevokeReason("LOGOUT");sessions.saveAndFlush(s);
        }
    }
}
