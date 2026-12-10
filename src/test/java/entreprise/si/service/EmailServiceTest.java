package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.InputStream;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

class EmailServiceTest {

    @Test
    void jointLeModeleExcelAuCourrielEnvoyeAuFournisseur() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        EmailService emailService = new EmailService(mailSender, "achats@example.test");
        byte[] contenuExcel = {1, 2, 3};

        emailService.envoyerDemandeAchatFournisseur(
                "fournisseur@example.test",
                42,
                "Fournitures",
                java.util.List.of(new EmailService.LigneDemandeEmail("Ramette A4", 5)),
                contenuExcel).join();

        verify(mailSender).send(mimeMessage);
        var multipart = (jakarta.mail.Multipart) mimeMessage.getContent();
        assertEquals(2, multipart.getCount());
        assertEquals("demande-achat-42-reponse.xlsx", multipart.getBodyPart(1).getFileName());
        try (InputStream attachment = multipart.getBodyPart(1).getInputStream()) {
            assertEquals(3, attachment.readAllBytes().length);
        }
    }
}
