package entreprise.si.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    @GetMapping("/login")
    public String loginPage() {
        return "authentification/login";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "produits/list";
    }
}