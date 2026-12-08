package mg.itu.rh.commun;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RegleMetierException.class)
    public String regleMetier(RegleMetierException e, Model model) {
        model.addAttribute("erreur", e.getMessage());
        return "erreur";
    }

    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    public String fichierInvalide(Exception e, Model model) {
        model.addAttribute("erreur", "Le fichier joint est invalide ou absent");
        return "erreur";
    }
}
