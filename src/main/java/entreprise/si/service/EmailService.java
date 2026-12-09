package entreprise.si.service;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.LigneDemande;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String from;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.from:no-reply@localhost}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Async
    public CompletableFuture<Void> envoyerDemandeAchatFournisseur(
            Fournisseur fournisseur,
            DemandeAchat demande,
            java.util.List<LigneDemande> lignes) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(fournisseur.getEmail());
            helper.setSubject("Demande d'achat #" + demande.getId());

            StringBuilder lignesHtml = new StringBuilder();
            for (LigneDemande ligne : lignes) {
                lignesHtml.append("<tr><td>")
                        .append(echapper(ligne.getProduit().getLibelle()))
                        .append("</td><td>")
                        .append(ligne.getQuantite())
                        .append("</td></tr>");
            }

            String html = "<h2>Demande d'achat #" + demande.getId() + "</h2>"
                    + "<p><strong>Motif :</strong> " + echapper(demande.getMotif()) + "</p>"
                    + "<table border=\"1\"><tr><th>Produit</th><th>Quantité</th></tr>"
                    + lignesHtml + "</table>"
                    + "<p>Veuillez répondre avec votre proforma.</p>";
            helper.setText(html, true);
            mailSender.send(message);
            return CompletableFuture.completedFuture(null);
        } catch (MessagingException | RuntimeException exception) {
            CompletableFuture<Void> result = new CompletableFuture<>();
            result.completeExceptionally(exception);
            return result;
        }
    }

    private String echapper(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
