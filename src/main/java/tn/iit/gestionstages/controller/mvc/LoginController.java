
package tn.iit.gestionstages.controller.mvc;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    @GetMapping("/login")
    public String afficherLogin() {
        return "login";
    }
}
