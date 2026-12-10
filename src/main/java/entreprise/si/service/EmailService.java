package entreprise.si.service;

import jakarta.activation.DataHandler;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final String from;
    private final String senderName;
    private final String username;
    private final String password;
    private final String host;
    private final int port;
    private final MailTransport transport;

    @Autowired
    public EmailService(
            @Value("${app.mail.from:no-reply@localhost}") String from,
            @Value("${app.mail.sender-name:Gestion Entreprise}") String senderName,
            @Value("${spring.mail.username:${app.mail.from:no-reply@localhost}}") String username,
            @Value("${spring.mail.password:}") String springPassword,
            @Value("${app.mail.password:}") String appPassword,
            @Value("${spring.mail.host:smtp.gmail.com}") String host,
            @Value("${spring.mail.port:587}") int port) {
        this(from, senderName, username, choisirMotDePasse(springPassword, appPassword),
                host, port, Transport::send);
    }

    EmailService(
            String from,
            String senderName,
            String username,
            String password,
            String host,
            int port,
            MailTransport transport) {
        this.from = from;
        this.senderName = senderName;
        this.username = username;
        this.password = password;
        this.host = host;
        this.port = port;
        this.transport = transport;
    }

    private static String choisirMotDePasse(String springPassword, String appPassword) {
        return springPassword == null || springPassword.isBlank() ? appPassword : springPassword;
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
            envoyer(emailFournisseur, demandeId, motif, lignes, fichierExcel, reference);
            return CompletableFuture.completedFuture(null);
        } catch (Exception exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    @Async
    public CompletableFuture<Void> envoyerBonCommandeFournisseur(
            String emailFournisseur,
            Long bonCommandeId,
            Integer demandeId,
            LocalDate dateCommande,
            BigDecimal montantTotal,
            List<LigneBonCommandeEmail> lignes) {
        try {
            envoyerBonCommande(emailFournisseur, bonCommandeId, demandeId, dateCommande, montantTotal, lignes);
            return CompletableFuture.completedFuture(null);
        } catch (Exception exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    private void envoyerBonCommande(
            String emailFournisseur,
            Long bonCommandeId,
            Integer demandeId,
            LocalDate dateCommande,
            BigDecimal montantTotal,
            List<LigneBonCommandeEmail> lignes) throws Exception {
        String motDePasseNettoye = password == null ? "" : password.replaceAll("\\s", "");
        if (username == null || username.isBlank() || motDePasseNettoye.isBlank()) {
            throw new IllegalStateException(
                    "Identifiants SMTP manquants : configurez l'adresse et le mot de passe.");
        }

        StringBuilder lignesHtml = new StringBuilder();
        for (LigneBonCommandeEmail ligne : lignes) {
            lignesHtml.append("<tr><td>").append(echapper(ligne.produit()))
                    .append("</td><td>").append(ligne.quantite())
                    .append("</td><td>").append(ligne.prixUnitaire().toPlainString())
                    .append("</td><td>").append(ligne.montant().toPlainString())
                    .append("</td></tr>");
        }
        String html = "<h2>Bon de commande #" + bonCommandeId + "</h2>"
                + "<p>Demande d'achat #" + demandeId + " — date : " + dateCommande + "</p>"
                + "<table border=\"1\"><tr><th>Produit</th><th>Quantité</th>"
                + "<th>Prix unitaire</th><th>Montant</th></tr>"
                + lignesHtml + "</table>"
                + "<p><strong>Total : </strong>" + montantTotal.toPlainString() + "</p>";

        Session session = creerSession(motDePasseNettoye);
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(from, senderName, StandardCharsets.UTF_8.name()));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(emailFournisseur));
        message.setSubject("Bon de commande #" + bonCommandeId, StandardCharsets.UTF_8.name());
        message.setSentDate(new java.util.Date());
        message.setContent(html, "text/html; charset=UTF-8");
        message.saveChanges();
        transport.envoyer(message);
    }

    private void envoyer(
            String emailFournisseur,
            Integer demandeId,
            String motif,
            List<LigneDemandeEmail> lignes,
            byte[] fichierExcel,
            String reference) throws Exception {
        String motDePasseNettoye = password == null ? "" : password.replaceAll("\\s", "");
        if (username == null || username.isBlank() || motDePasseNettoye.isBlank()) {
            throw new IllegalStateException(
                    "Identifiants SMTP manquants : configurez l'adresse et le mot de passe.");
        }

        Session session = creerSession(motDePasseNettoye);
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(from, senderName, StandardCharsets.UTF_8.name()));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(emailFournisseur));
        message.setSubject("Demande d'achat #" + demandeId, StandardCharsets.UTF_8.name());
        message.setSentDate(new java.util.Date());

        String html = construireContenuHtml(demandeId, motif, lignes, reference);
        if (fichierExcel == null) {
            message.setContent(html, "text/html; charset=UTF-8");
        } else {
            MimeBodyPart texte = new MimeBodyPart();
            texte.setContent(html, "text/html; charset=UTF-8");

            MimeBodyPart pieceJointe = new MimeBodyPart();
            pieceJointe.setDataHandler(new DataHandler(
                    new ByteArrayDataSource(fichierExcel, XLSX_CONTENT_TYPE)));
            pieceJointe.setFileName("demande-achat-" + demandeId + "-reponse.xlsx");
            pieceJointe.setDisposition(Part.ATTACHMENT);

            Multipart multipart = new MimeMultipart();
            multipart.addBodyPart(texte);
            multipart.addBodyPart(pieceJointe);
            message.setContent(multipart);
        }
        message.saveChanges();
        transport.envoyer(message);
    }

    private Session creerSession(String motDePasseNettoye) {
        Properties proprietes = new Properties();
        proprietes.put("mail.smtp.auth", "true");
        proprietes.put("mail.smtp.starttls.enable", "true");
        proprietes.put("mail.smtp.host", host);
        proprietes.put("mail.smtp.port", Integer.toString(port));
        proprietes.put("mail.smtp.connectiontimeout", "15000");
        proprietes.put("mail.smtp.timeout", "15000");
        proprietes.put("mail.smtp.writetimeout", "15000");

        return Session.getInstance(proprietes, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, motDePasseNettoye);
            }
        });
    }

    private String construireContenuHtml(
            Integer demandeId,
            String motif,
            List<LigneDemandeEmail> lignes,
            String reference) {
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

        return "<h2>Demande d'achat #" + demandeId + "</h2>"
                + (reference == null ? "" : "<p><strong>Référence d'envoi :</strong> "
                        + echapper(reference) + "</p>")
                + "<p><strong>Motif :</strong> " + echapper(motif) + "</p>"
                + "<table border=\"1\"><tr><th>Produit</th><th>Quantité</th>"
                + "<th>Critères demandés</th></tr>"
                + lignesHtml + "</table>"
                + "<p>Veuillez compléter le modèle Excel joint avec vos prix, délais "
                + "et réponses aux critères, puis nous le retourner avec votre proforma.</p>";
    }

    private String echapper(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    @FunctionalInterface
    interface MailTransport {
        void envoyer(MimeMessage message) throws MessagingException, UnsupportedEncodingException;
    }

    public record LigneDemandeEmail(String produit, int quantite, String criteres) {
        public LigneDemandeEmail(String produit, int quantite) {
            this(produit, quantite, "");
        }
    }

    public record LigneBonCommandeEmail(
            String produit,
            BigDecimal quantite,
            BigDecimal prixUnitaire,
            BigDecimal montant) {
    }
}
