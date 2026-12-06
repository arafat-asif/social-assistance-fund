package ke.go.socialassistance.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FrontendController {
    @GetMapping({"/", "/app"})
    public String index() {
        return "index";
    }
}
