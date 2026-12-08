package entreprise.si.controller;

import entreprise.si.model.Province;
import entreprise.si.service.ProvinceService;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/provinces")
public class ProvinceController {

    private final ProvinceService provinceService;

    public ProvinceController(ProvinceService provinceService) {
        this.provinceService = provinceService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("provinces", provinceService.findAll());
        return "provinces/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("province", new Province());
        return "provinces/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("province", findProvince(id));
        return "provinces/form";
    }

    @PostMapping
    public String save(@ModelAttribute Province province) {
        provinceService.save(province);
        return "redirect:/provinces";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Province province) {
        Province existing = findProvince(id);
        BeanUtils.copyProperties(province, existing, "id");
        provinceService.save(existing);
        return "redirect:/provinces";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        provinceService.deleteById(id);
        return "redirect:/provinces";
    }

    private Province findProvince(Integer id) {
        return provinceService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Province introuvable : " + id));
    }
}
