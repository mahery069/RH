package mg.itu.rh.socle.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.service.NotificationServiceImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationServiceImpl service;

    @GetMapping
    public String liste(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", service.mesNotifications(PageRequest.of(page, 15)));
        return "notifications/liste";
    }

    @PostMapping("/{id}/lue")
    public String marquerLue(@PathVariable Long id,
                             @RequestParam(value = "next", required = false) String next) {
        service.marquerLue(id);
        if (StringUtils.hasText(next) && next.startsWith("/")) {
            return "redirect:" + next;
        }
        return "redirect:/notifications";
    }

    @PostMapping("/toutes-lues")
    public String toutMarquerLu() {
        service.toutMarquerLu();
        return "redirect:/notifications";
    }
}