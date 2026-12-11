package entreprise.si.repository;

import entreprise.si.model.Utilisateur;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Integer> {
    @EntityGraph(attributePaths = "role")
    Optional<Utilisateur> findByLogin(String login);

    @EntityGraph(attributePaths = "role")
    List<Utilisateur> findAllByOrderByLoginAsc();

    boolean existsByLoginIgnoreCase(String login);

    boolean existsByLoginIgnoreCaseAndIdNot(String login, Integer id);
}