package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import entreprise.si.model.BonCommande;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonRetour;
import entreprise.si.model.DetailBonRetour;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.Produit;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class NotificationRetourServiceTest {

    @Test
    void inclutLeMotifEtLesQuantitesDansLeCourrielFournisseur() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        NotificationRetourService service = new NotificationRetourService(mailSender, "achats@example.test");
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setNom("Fournisseur Exemple");
        fournisseur.setEmail("contact@example.test");
        BonCommande commande = new BonCommande();
        commande.setFournisseur(fournisseur);
        BonLivraison livraison = new BonLivraison();
        livraison.setReference("BL-2026-0010");
        livraison.setBonCommande(commande);
        BonRetour retour = new BonRetour();
        retour.setId(50L);
        retour.setBonLivraison(livraison);
        retour.setMotifGeneral("Articles endommagés");
        Produit produit = new Produit();
        produit.setLibelle("Clavier");
        DetailBonRetour detail = new DetailBonRetour();
        detail.setProduit(produit);
        detail.setQuantiteRetournee(java.math.BigDecimal.valueOf(2));
        detail.setMotifDetail("Boîtier cassé");
        retour.getDetails().add(detail);

        service.envoyer(retour);

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        SimpleMailMessage message = messageCaptor.getValue();
        assertEquals("contact@example.test", message.getTo()[0]);
        assertEquals("Retour fournisseur #50", message.getSubject());
        assertTrue(message.getText().contains("Articles endommagés"));
        assertTrue(message.getText().contains("Clavier : 2"));
        assertTrue(message.getText().contains("Boîtier cassé"));
    }
}
