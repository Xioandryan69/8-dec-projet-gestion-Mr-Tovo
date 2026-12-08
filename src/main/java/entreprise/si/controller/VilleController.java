package entreprise.si.controller;

import entreprise.si.model.Province;
import entreprise.si.model.Ville;
import entreprise.si.service.ProvinceService;
import entreprise.si.service.VilleService;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/villes")
public class VilleController {

    private final VilleService villeService;
    private final ProvinceService provinceService;

    public VilleController(VilleService villeService, ProvinceService provinceService) {
        this.villeService = villeService;
        this.provinceService = provinceService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("villes", villeService.findAll());
        return "villes/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("ville", new Ville());
        addFormData(model);
        return "villes/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("ville", findVille(id));
        addFormData(model);
        return "villes/form";
    }

    @PostMapping
    public String save(@ModelAttribute Ville ville, @RequestParam("province.id") Integer provinceId) {
        ville.setProvince(findProvince(provinceId));
        villeService.save(ville);
        return "redirect:/villes";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Ville ville,
                         @RequestParam("province.id") Integer provinceId) {
        Ville existing = findVille(id);
        BeanUtils.copyProperties(ville, existing, "id");
        existing.setProvince(findProvince(provinceId));
        villeService.save(existing);
        return "redirect:/villes";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        villeService.deleteById(id);
        return "redirect:/villes";
    }

    private Ville findVille(Integer id) {
        return villeService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ville introuvable : " + id));
    }

    private Province findProvince(Integer id) {
        return provinceService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Province introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("provinces", provinceService.findAll());
    }
}