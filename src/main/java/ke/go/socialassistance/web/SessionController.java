package ke.go.socialassistance.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.List;
import java.util.stream.Collectors;

@RestController
public class SessionController {
    @GetMapping("/api/session")
    public Map<String, Object> session(Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority()).collect(Collectors.toList());
        return Map.of("username", authentication.getName(), "roles", roles);
    }
}
