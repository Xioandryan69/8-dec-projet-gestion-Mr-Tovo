package entreprise.si.controller;

import entreprise.si.dto.ChatMessage;
import entreprise.si.ia.GroqComparaisonService;
import entreprise.si.ia.GroqComparaisonService.MessageChat;
import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import entreprise.si.service.ChatContexteService;
import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/chat")
public class ChatController {

    private static final String SESSION_HISTORIQUE = "chatHistorique";
    private static final int LONGUEUR_MAX_MESSAGE = 2000;
    private static final int MESSAGES_ENVOYES_A_L_IA = 20;
    private static final int MESSAGES_CONSERVES = 40;

    private final GroqComparaisonService groqService;
    private final ChatContexteService contexteService;

    public ChatController(GroqComparaisonService groqService, ChatContexteService contexteService) {
        this.groqService = groqService;
        this.contexteService = contexteService;
    }

    @GetMapping
    public String page(HttpSession session, Model model) {
        utilisateurConnecte(session);
        model.addAttribute("historique", copieHistorique(session));
        return "chat/index";
    }

    @PostMapping("/message")
    @ResponseBody
    public ResponseEntity<Map<String, String>> envoyer(@RequestParam("message") String message,
                                                       HttpSession session) {
        Utilisateur utilisateur = utilisateurConnecte(session);
        String texte = message == null ? "" : message.trim();
        if (texte.isEmpty()) {
            return erreur(HttpStatus.BAD_REQUEST, "Écrivez un message avant d'envoyer.");
        }
        if (texte.length() > LONGUEUR_MAX_MESSAGE) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le message dépasse " + LONGUEUR_MAX_MESSAGE + " caractères.");
        }

        List<ChatMessage> historique = historiqueSession(session);
        List<MessageChat> aEnvoyer = new ArrayList<>();
        synchronized (historique) {
            int debut = Math.max(0, historique.size() - (MESSAGES_ENVOYES_A_L_IA - 1));
            for (ChatMessage precedent : historique.subList(debut, historique.size())) {
                aEnvoyer.add(new MessageChat(precedent.role(), precedent.contenu()));
            }
        }
        aEnvoyer.add(new MessageChat("user", texte));

        String reponse;
        try {
            reponse = groqService.discuter(contexteService.consigneSysteme(utilisateur), aEnvoyer);
        } catch (IllegalStateException exception) {
            return erreur(HttpStatus.SERVICE_UNAVAILABLE,
                    "L'assistant est indisponible : " + exception.getMessage());
        }

        synchronized (historique) {
            historique.add(new ChatMessage("user", texte));
            historique.add(new ChatMessage("assistant", reponse));
            while (historique.size() > MESSAGES_CONSERVES) {
                historique.remove(0);
            }
        }
        return ResponseEntity.ok(Map.of("reponse", reponse));
    }

    @PostMapping("/reinitialiser")
    @ResponseBody
    public ResponseEntity<Void> reinitialiser(HttpSession session) {
        utilisateurConnecte(session);
        session.removeAttribute(SESSION_HISTORIQUE);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(Map.of("erreur", message));
    }

    @SuppressWarnings("unchecked")
    private List<ChatMessage> historiqueSession(HttpSession session) {
        synchronized (session) {
            Object valeur = session.getAttribute(SESSION_HISTORIQUE);
            if (valeur instanceof List<?>) {
                return (List<ChatMessage>) valeur;
            }
            List<ChatMessage> nouvelle = new ArrayList<>();
            session.setAttribute(SESSION_HISTORIQUE, nouvelle);
            return nouvelle;
        }
    }

    private List<ChatMessage> copieHistorique(HttpSession session) {
        List<ChatMessage> historique = historiqueSession(session);
        synchronized (historique) {
            return new ArrayList<>(historique);
        }
    }

    private Utilisateur utilisateurConnecte(HttpSession session) {
        Object value = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (value instanceof Utilisateur utilisateur) {
            return utilisateur;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion requise.");
    }
}
