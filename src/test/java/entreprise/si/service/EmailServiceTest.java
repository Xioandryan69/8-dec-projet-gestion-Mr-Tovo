package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.mail.internet.MimeMessage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EmailServiceTest {

    @Test
    void jointLeModeleExcelAuCourrielEnvoyeAuFournisseur() throws Exception {
        List<MimeMessage> messages = new ArrayList<>();
        EmailService emailService = new EmailService(
                "achats@example.test",
                "Achats",
                "achats@example.test",
                "application password",
                "smtp.gmail.com",
                587,
                messages::add);
        byte[] contenuExcel = {1, 2, 3};

        emailService.envoyerDemandeAchatFournisseur(
                "fournisseur@example.test",
                42,
                "Fournitures",
                java.util.List.of(new EmailService.LigneDemandeEmail("Ramette A4", 5)),
                contenuExcel).join();

        assertEquals(1, messages.size());
        MimeMessage mimeMessage = messages.getFirst();
        var multipart = (jakarta.mail.Multipart) mimeMessage.getContent();
        assertEquals(2, multipart.getCount());
        assertEquals("demande-achat-42-reponse.xlsx", multipart.getBodyPart(1).getFileName());
        try (InputStream attachment = multipart.getBodyPart(1).getInputStream()) {
            assertEquals(3, attachment.readAllBytes().length);
        }
    }
}
