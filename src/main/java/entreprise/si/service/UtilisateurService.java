package entreprise.si.service;

import entreprise.si.model.Utilisateur;
import entreprise.si.repository.StatutUtilisateurRepository;
import entreprise.si.repository.UtilisateurRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final StatutUtilisateurRepository statutUtilisateurRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UtilisateurService(UtilisateurRepository utilisateurRepository,
                              StatutUtilisateurRepository statutUtilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
        this.statutUtilisateurRepository = statutUtilisateurRepository;
    }

    public List<Utilisateur> findAll() {
        return utilisateurRepository.findAll();
    }

    public Optional<Utilisateur> findById(Integer id) {
        return utilisateurRepository.findById(id);
    }

    public Optional<Utilisateur> findByLogin(String login) {
        return utilisateurRepository.findByLogin(login);
    }

    public Utilisateur save(Utilisateur utilisateur) {
        String mdp = utilisateur.getMotDePasse();
        if (mdp != null && !isBcryptHash(mdp)) {
            utilisateur.setMotDePasse(passwordEncoder.encode(mdp));
        }
        return utilisateurRepository.save(utilisateur);
    }

    public void deleteById(Integer id) {
        utilisateurRepository.deleteById(id);
    }

    public boolean verifierMotDePasse(String motDePasseSaisi, Utilisateur utilisateur) {
        if (motDePasseSaisi == null || utilisateur == null || utilisateur.getMotDePasse() == null) {
            return false;
        }

        String motDePasseStocke = utilisateur.getMotDePasse();
        if (isBcryptHash(motDePasseStocke)) {
            return passwordEncoder.matches(motDePasseSaisi, motDePasseStocke);
        }

        boolean identique = MessageDigest.isEqual(
                motDePasseSaisi.getBytes(StandardCharsets.UTF_8),
                motDePasseStocke.getBytes(StandardCharsets.UTF_8));
        if (identique) {
            utilisateur.setMotDePasse(passwordEncoder.encode(motDePasseSaisi));
            utilisateurRepository.save(utilisateur);
        }
        return identique;
    }

    public boolean estActif(Utilisateur utilisateur) {
        return utilisateur != null
                && utilisateur.getStatutId() != null
                && statutUtilisateurRepository.findById(utilisateur.getStatutId())
                        .map(statut -> "ACTIF".equalsIgnoreCase(statut.getLibelle()))
                        .orElse(false);
    }

    private boolean isBcryptHash(String value) {
        return value != null
                && value.matches("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");
    }
}