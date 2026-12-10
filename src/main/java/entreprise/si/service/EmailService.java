package entreprise.si.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ByteArrayResource;
import java.util.concurrent.CompletableFuture;
import java.util.List;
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
            String emailFournisseur,
            Integer demandeId,
            String motif,
            List<LigneDemandeEmail> lignes,
            byte[] fichierExcel) {
        String reference = null;
        String motifAffiche = motif == null ? "" : motif;
        if (motifAffiche.startsWith("[REFERENCE=")) {
            int finReference = motifAffiche.indexOf(']');
            if (finReference > 11) {
                reference = motifAffiche.substring(11, finReference);
                motifAffiche = motifAffiche.substring(finReference + 1);
            }
        }
        return envoyerDemandeAchatFournisseur(
                emailFournisseur, demandeId, motifAffiche, lignes, fichierExcel, reference);
    }

    @Async
    public CompletableFuture<Void> envoyerDemandeAchatFournisseur(
            String emailFournisseur,
            Integer demandeId,
            String motif,
            List<LigneDemandeEmail> lignes,
            byte[] fichierExcel,
            String reference) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(emailFournisseur);
            helper.setSubject("Demande d'achat #" + demandeId);

            StringBuilder lignesHtml = new StringBuilder();
            for (LigneDemandeEmail ligne : lignes) {
                lignesHtml.append("<tr><td>")
                        .append(echapper(ligne.produit()))
                        .append("</td><td>")
                        .append(ligne.quantite())
                        .append("</td><td>")
                        .append(echapper(ligne.criteres()))
                        .append("</td></tr>");
            }

            String html = "<h2>Demande d'achat #" + demandeId + "</h2>"
                    + (reference == null ? "" : "<p><strong>Référence d'envoi :</strong> "
                            + echapper(reference) + "</p>")
                    + "<p><strong>Motif :</strong> " + echapper(motif) + "</p>"
                    + "<table border=\"1\"><tr><th>Produit</th><th>Quantité</th><th>Critères demandés</th></tr>"
                    + lignesHtml + "</table>"
                    + "<p>Veuillez compléter le modèle Excel joint avec vos prix, délais "
                    + "et réponses aux critères, puis nous le retourner avec votre proforma.</p>";
            helper.setText(html, true);
            helper.addAttachment(
                    "demande-achat-" + demandeId + "-reponse.xlsx",
                    new ByteArrayResource(fichierExcel));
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

    public record LigneDemandeEmail(String produit, int quantite, String criteres) {
        public LigneDemandeEmail(String produit, int quantite) {
            this(produit, quantite, "");
        }
    }
}
