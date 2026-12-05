
package tn.iit.gestionstages.controller.mvc;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import tn.iit.gestionstages.service.MesStagesService;

@Controller
@RequestMapping("/mes-stages")
public class MesStagesMvcController {

    private final MesStagesService mesStagesService;

    public MesStagesMvcController(
            MesStagesService mesStagesService) {
        this.mesStagesService = mesStagesService;
    }

    @GetMapping
    public String afficherMesStages(
            Authentication authentication,
            Model model) {

        String username = authentication.getName();

        model.addAttribute(
                "stages",
                mesStagesService.getStagesEnseignant(username)
        );

        model.addAttribute("username", username);

        return "mes-stages/index";
    }
}
