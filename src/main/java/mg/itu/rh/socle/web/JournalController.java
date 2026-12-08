package mg.itu.rh.socle.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.dto.JournalFilter;
import mg.itu.rh.socle.service.JournalServiceImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/journal")
@RequiredArgsConstructor
public class JournalController {

    private final JournalServiceImpl service;

    @GetMapping
    public String liste(@ModelAttribute("filter") JournalFilter filter,
                        @PageableDefault(size = 20, sort = "dateHeure", direction = Sort.Direction.DESC) Pageable pageable,
                        Model model) {
        model.addAttribute("page", service.search(filter, pageable));
        return "journal/liste";
    }

    /** Journal d'une entite precise, par exemple /journal/DEMANDE/12 */
    @GetMapping("/{entite}/{idEntite}")
    public String parEntite(@PathVariable String entite, @PathVariable Long idEntite,
                            @PageableDefault(size = 20, sort = "dateHeure", direction = Sort.Direction.DESC) Pageable pageable,
                            Model model) {
        JournalFilter filter = new JournalFilter();
        filter.setEntite(entite);
        filter.setIdEntite(idEntite);
        model.addAttribute("filter", filter);
        model.addAttribute("page", service.search(filter, pageable));
        return "journal/liste";
    }
}