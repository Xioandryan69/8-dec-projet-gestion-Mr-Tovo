package entreprise.si.controller;

import entreprise.si.model.Fournisseur;
import entreprise.si.model.FournisseurDemande;
import entreprise.si.model.FournisseurReponse;
import entreprise.si.model.LigneDemande;
import entreprise.si.service.DemandeAchatService;
import entreprise.si.service.FournisseurDemandeService;
import entreprise.si.service.FournisseurService;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/demandes-achat")
public class FournisseurDemandeController {

    private final DemandeAchatService demandeAchatService;
    private final FournisseurService fournisseurService;
    private final FournisseurDemandeService fournisseurDemandeService;

    public FournisseurDemandeController(DemandeAchatService demandeAchatService,
                                        FournisseurService fournisseurService,
                                        FournisseurDemandeService fournisseurDemandeService) {
        this.demandeAchatService = demandeAchatService;
        this.fournisseurService = fournisseurService;
        this.fournisseurDemandeService = fournisseurDemandeService;
    }

    @GetMapping("/{id}/fournisseurs")
    public String dispatch(@PathVariable Integer id, Model model) {
        model.addAttribute("demande",
                demandeAchatService.getDemandeAvecLignes(id).orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable")));
        model.addAttribute("fournisseurs", fournisseurService.findAll());
        List<FournisseurDemande> envois = fournisseurDemandeService.findByDemande(id);
        model.addAttribute("envois", envois);
        model.addAttribute("fournisseursDejaSollicites", envois.stream()
                .map(envoi -> envoi.getFournisseur().getId())
                .collect(java.util.stream.Collectors.toSet()));
        Map<Integer, entreprise.si.model.FournisseurReponse> responses = new HashMap<>();
        for (FournisseurDemande envoi : envois) {
            fournisseurDemandeService.findResponseByDemandeFournisseur(envoi.getId())
                    .ifPresent(response -> responses.put(envoi.getId(), response));
        }
        model.addAttribute("responses", responses);
        return "demandes-achat/envoi-fournisseurs";
    }

    @PostMapping("/{id}/envoyer")
    public String envoyer(@PathVariable Integer id,
                          @RequestParam(required = false) List<Integer> fournisseurIds,
                          @RequestParam(required = false) List<Integer> ligneIds) {
        if (fournisseurIds == null || fournisseurIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Sélectionnez au moins un fournisseur.");
        }
        if (ligneIds == null || ligneIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Sélectionnez au moins une ligne de produit.");
        }

        var demande = demandeAchatService.getDemandeAvecLignes(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Demande introuvable"));
        List<LigneDemande> lignes = new ArrayList<>();
        for (LigneDemande ligne : demande.getLignes()) {
            if (ligneIds.contains(ligne.getId())) {
                lignes.add(ligne);
            }
        }

        for (Integer fournisseurId : fournisseurIds) {
            Fournisseur fournisseur = fournisseurService.findById(fournisseurId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Fournisseur introuvable"));
            fournisseurDemandeService.envoyer(id, fournisseur, lignes);
        }
        return "redirect:/demandes-achat/" + id + "/fournisseurs";
    }

    @PostMapping("/fournisseur-demandes/{id}/renvoyer")
    public String renvoyer(@PathVariable Integer id) {
        FournisseurDemande envoi;
        try {
            envoi = fournisseurDemandeService.reenvoyer(id);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
        return "redirect:/demandes-achat/" + envoi.getDemandeAchat().getId() + "/fournisseurs";
    }

    @GetMapping("/fournisseur-demandes/{id}/proforma")
    public String formulaireProforma(@PathVariable Integer id, Model model) {
        FournisseurDemande envoi = fournisseurDemandeService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Envoi introuvable"));
        Map<Integer, List<entreprise.si.model.DemandeAchatCritere>> criteresParLigne =
                new HashMap<>();
        for (var detail : envoi.getLignes()) {
            criteresParLigne.put(
                    detail.getLigneDemande().getId(),
                    fournisseurDemandeService.findCriteresLigne(detail.getLigneDemande().getId()));
        }
        model.addAttribute("envoi", envoi);
        model.addAttribute("demande", envoi.getDemandeAchat());
        model.addAttribute("lignes", envoi.getLignes());
        model.addAttribute("criteresParLigne", criteresParLigne);
        return "demandes-achat/proforma";
    }

    @GetMapping("/fournisseur-demandes/{id}/modele-reponse")
    public ResponseEntity<byte[]> telechargerModeleReponse(@PathVariable Integer id) {
        byte[] fichier;
        try {
            fichier = fournisseurDemandeService.genererModeleReponse(id);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"reponse-demande-fournisseur-" + id + ".xlsx\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(fichier);
    }

    @PostMapping("/fournisseur-demandes/{id}/recevoir")
    public String recevoir(@PathVariable Integer id,
                           @RequestParam(required = false) String pathDocument,
                           @RequestParam("fichierReponse") MultipartFile fichierReponse) {
        FournisseurDemande fd = fournisseurDemandeService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Envoi introuvable"));
        FournisseurReponse reponse;
        try {
            reponse = fournisseurDemandeService.recevoirResponse(id, pathDocument, fichierReponse);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
        return "redirect:/demandes-achat/" + fd.getDemandeAchat().getId()
                + "/fournisseurs#reponse-" + reponse.getId();
    }

    @PostMapping("/fournisseur-demandes/{id}/recevoir-formulaire")
    public String recevoirFormulaire(@PathVariable Integer id,
                                     @RequestParam(required = false) String pathDocument,
                                     @RequestParam(required = false) Map<String, String> champs) {
        FournisseurDemande fd = fournisseurDemandeService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Envoi introuvable"));
        Map<Integer, BigDecimal> prix = new HashMap<>();
        Map<Integer, Integer> delais = new HashMap<>();
        Map<Integer, Map<Integer, String>> criteres = new HashMap<>();

        for (Map.Entry<String, String> champ : champs.entrySet()) {
            String nom = champ.getKey();
            String valeur = champ.getValue();
            if (nom.startsWith("prix_")) {
                try {
                    Integer ligneId = Integer.valueOf(nom.substring("prix_".length()));
                    prix.put(ligneId, new BigDecimal(valeur));
                } catch (NumberFormatException exception) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Prix unitaire invalide.", exception);
                }
            } else if (nom.startsWith("delai_")) {
                try {
                    Integer ligneId = Integer.valueOf(nom.substring("delai_".length()));
                    delais.put(ligneId, Integer.valueOf(valeur));
                } catch (NumberFormatException exception) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Délai invalide.", exception);
                }
            } else if (nom.startsWith("critere_")) {
                String[] ids = nom.substring("critere_".length()).split("_", 2);
                if (ids.length == 2) {
                    try {
                        Integer ligneId = Integer.valueOf(ids[0]);
                        Integer critereId = Integer.valueOf(ids[1]);
                        criteres.computeIfAbsent(ligneId, ignored -> new HashMap<>())
                                .put(critereId, valeur);
                    } catch (NumberFormatException ignored) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "Identifiant de critère invalide.");
                    }
                }
            }
        }

        FournisseurReponse reponse;
        try {
            reponse = fournisseurDemandeService.recevoirResponse(
                    id, pathDocument, prix, delais, criteres);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
        return "redirect:/demandes-achat/" + fd.getDemandeAchat().getId()
                + "/fournisseurs#reponse-" + reponse.getId();
    }

    @PostMapping("/reponses/{id}/valider")
    public String valider(@PathVariable Long id,
                          @RequestParam(defaultValue = "false") boolean retenue,
                          @RequestParam(defaultValue = "false") boolean retourComparaison) {
        // reponseId is validated here because retenue is the explicit final decision.
        FournisseurReponse reponse = fournisseurDemandeService.validerResponse(id, retenue);
        Integer demandeId = reponse.getFournisseurDemande().getDemandeAchat().getId();
        if (retourComparaison) {
            return "redirect:/fournisseurs/comparaison/" + demandeId;
        }
        return "redirect:/demandes-achat/" + demandeId + "/fournisseurs";
    }
}
