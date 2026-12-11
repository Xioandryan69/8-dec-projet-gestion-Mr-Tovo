package entreprise.si.service;

import entreprise.si.model.BonRetour;
import entreprise.si.model.DetailBonRetour;
import entreprise.si.model.Fournisseur;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class NotificationRetourService {

    private final JavaMailSender mailSender;
    private final String adresseExpediteur;

    public NotificationRetourService(
            JavaMailSender mailSender,
            @Value("${app.mail.from:${spring.mail.username:no-reply@localhost}}") String adresseExpediteur) {
        this.mailSender = mailSender;
        this.adresseExpediteur = adresseExpediteur;
    }

    public void envoyer(BonRetour retour) {
        Fournisseur fournisseur = retour.getBonLivraison().getBonCommande().getFournisseur();
        if (fournisseur.getEmail() == null || fournisseur.getEmail().isBlank()) {
            throw new IllegalStateException("Le fournisseur n'a pas d'adresse courriel configurée.");
        }

        StringBuilder contenu = new StringBuilder()
                .append("Bonjour ").append(fournisseur.getNom()).append(",\n\n")
                .append("Nous vous notifions le retour fournisseur #").append(retour.getId())
                .append(" associé au bon de livraison ")
                .append(retour.getBonLivraison().getReference()).append(".\n")
                .append("Date du retour : ").append(retour.getDateRetour()).append("\n")
                .append("Motif général : ")
                .append(retour.getMotifGeneral() == null ? "Non précisé" : retour.getMotifGeneral())
                .append("\n\nArticles retournés :\n");
        for (DetailBonRetour detail : retour.getDetails()) {
            contenu.append("- ").append(detail.getProduit().getLibelle())
                    .append(" : ").append(detail.getQuantiteRetournee())
                    .append(" — ").append(detail.getMotifDetail() == null
                            ? "Motif non précisé" : detail.getMotifDetail())
                    .append('\n');
        }
        contenu.append("\nCordialement.");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(adresseExpediteur);
        message.setTo(fournisseur.getEmail());
        message.setSubject("Retour fournisseur #" + retour.getId());
        message.setText(contenu.toString());
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new IllegalStateException(
                    "Le courriel de notification du retour n'a pas pu être envoyé.", exception);
        }
    }
}
