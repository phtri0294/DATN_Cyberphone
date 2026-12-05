package cyberphone.com.account.restController;

import cyberphone.com.common.dto.Envelope;
import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.account.service.SelfProfileUpdateService;
import cyberphone.com.account.service.SelfProfileUpdateService.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class SelfProfileUpdateRestController {
    private final RequestAccess gate;private final SelfProfileUpdateService service;
    public SelfProfileUpdateRestController(RequestAccess gate,SelfProfileUpdateService service){this.gate=gate;this.service=service;}
    @PatchMapping("/api/v1/me") public Envelope<PublicProfile> update(@RequestHeader(value="Authorization",required=false)String a,@RequestBody Update req){return new Envelope<>(service.update(gate.self(a),req));}
}
