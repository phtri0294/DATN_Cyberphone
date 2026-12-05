package cyberphone.com.account.restController;

import cyberphone.com.common.dto.Envelope;
import cyberphone.com.account.service.AuthService;
import cyberphone.com.account.service.AuthService.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.SimpleMailMessage;
import java.util.Optional;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthRestController {
    private final AuthService auth;
    private final ObjectProvider<JavaMailSender> mail;
    private final String resetBaseUrl;
    private final String sender;

    private static final String COOKIE="cp_refresh";
    public AuthRestController(AuthService auth,ObjectProvider<JavaMailSender> mail,
            @Value("${cyberphone.reset.base-url:http://localhost:5173/reset-password}")String resetBaseUrl,
            @Value("${cyberphone.reset.mail-from:}")String sender){
        this.auth=auth;this.mail=mail;this.resetBaseUrl=resetBaseUrl;this.sender=sender;
    }
    @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken csrf){return Map.of("token",csrf.getToken(),"header",csrf.getHeaderName());}
    @PostMapping("/register") public ResponseEntity<?> register(@RequestBody Register body){long id=auth.register(body);return ResponseEntity.status(201).body(new Envelope<>(Map.of("id",id)));}
    @PostMapping("/login") public ResponseEntity<?> login(@RequestBody Login body){return cookies(auth.login(body));}
    @PostMapping("/refresh") public ResponseEntity<?> refresh(@CookieValue(name=COOKIE,required=false)String token){
        if(token==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        Tokens next=auth.rotate(token);if(next==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return cookies(next);
    }
    @PostMapping("/logout") public ResponseEntity<?> logout(@CookieValue(name=COOKIE,required=false)String token){
        auth.logout(token);return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, refreshCookie("",0)).build();
    }
    @PostMapping("/forgot-password") public ResponseEntity<?> forgot(@RequestBody Forgot body){
        JavaMailSender senderBean=mail.getIfAvailable();
        if(senderBean==null||sender.isBlank())return ResponseEntity.status(503).body(Map.of("code","EMAIL_DELIVERY_NOT_CONFIGURED"));
        Optional<ResetDelivery> delivery=auth.prepareReset(body);
        if(delivery.isPresent()){
            ResetDelivery target=delivery.get();SimpleMailMessage message=new SimpleMailMessage();
            message.setFrom(sender);message.setTo(target.email());message.setSubject("CyberPhone_DATN - Đặt lại mật khẩu");
            String url=resetBaseUrl+"?token="+URLEncoder.encode(target.oneTimeToken(),StandardCharsets.UTF_8);
            message.setText("Liên kết đặt lại mật khẩu (hết hạn sau 15 phút): "+url);
            senderBean.send(message);
        }
        return ResponseEntity.accepted().body(new Envelope<>(Map.of("message","If the account exists, a reset message will be sent")));
    }
    @PostMapping("/reset-password") public ResponseEntity<?> reset(@RequestBody Reset body){
        auth.resetPassword(body);return ResponseEntity.noContent().build();
    }
    private ResponseEntity<?> cookies(Tokens t){
        // Refresh JWT is never serialized in JSON and is only sent as an HttpOnly cookie.
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,refreshCookie(t.refreshToken(),t.refreshExpiresSeconds()))
            .body(new Envelope<>(Map.of("accessToken",t.accessToken(),"userId",t.userId(),"expiresIn",t.accessExpiresSeconds())));
    }
    private static String refreshCookie(String value,long seconds){return ResponseCookie.from(COOKIE,value)
        .httpOnly(true).secure(true).sameSite("Lax").path("/api/v1/auth").maxAge(Duration.ofSeconds(seconds)).build().toString();}
}
