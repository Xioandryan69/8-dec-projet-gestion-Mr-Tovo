package entreprise.si.ia;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class GroqComparaisonService {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ResultatComparaison analyser(String donneesJson) {
        Configuration configuration = lireConfiguration();
        String regles = lireRegles();
        String requete;
        try {
            requete = objectMapper.writeValueAsString(Map.of(
                    "model", configuration.modele(),
                    "temperature", 0,
                    "response_format", Map.of("type", "json_object"),
                    "messages", List.of(
                            Map.of("role", "system", "content", regles),
                            Map.of("role", "user", "content", donneesJson))));
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Impossible de préparer la requête Groq.", exception);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(configuration.url()))
                .timeout(Duration.ofSeconds(75))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + configuration.cleApi())
                .POST(HttpRequest.BodyPublishers.ofString(requete, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("La requête Groq a été interrompue.", exception);
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de joindre l'API Groq.", exception);
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("L'API Groq a retourné le statut HTTP "
                    + response.statusCode() + ".");
        }

        try {
            JsonNode content = objectMapper.readTree(response.body())
                    .path("choices").path(0).path("message").path("content");
            if (!content.isString() || content.asString().isBlank()) {
                throw new IllegalStateException("La réponse Groq ne contient pas de résultat JSON.");
            }
            return objectMapper.readValue(content.asString(), ResultatComparaison.class);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("La réponse JSON de Groq est invalide.", exception);
        }
    }

    public String modeleConfigure() {
        return lireConfiguration().modele();
    }

    private String lireRegles() {
        try (InputStream input = getClass().getResourceAsStream("/ia/regleComparaison.txt")) {
            if (input == null) {
                throw new IllegalStateException("Le fichier de règles IA est introuvable.");
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de lire les règles IA.", exception);
        }
    }

    private Configuration lireConfiguration() {
        String url = lireValeur("GROQ_API_URL");
        String cleApi = lireValeur("GROQ_API_KEY");
        String modele = lireValeur("GROQ_MODEL");
        return new Configuration(url, cleApi, modele);
    }

    private String lireValeur(String nom) {
        String valeur = System.getenv(nom);
        if (valeur != null && !valeur.isBlank()) {
            return valeur.trim();
        }

        for (Path fichier : List.of(Path.of(".env"), Path.of("ia/.env"))) {
            if (!Files.isRegularFile(fichier)) {
                continue;
            }
            Properties proprietes = new Properties();
            try (InputStreamReader reader = new InputStreamReader(
                    Files.newInputStream(fichier), StandardCharsets.UTF_8)) {
                proprietes.load(reader);
            } catch (IOException exception) {
                throw new IllegalStateException("Impossible de lire la configuration Groq.", exception);
            }
            valeur = proprietes.getProperty(nom);
            if (valeur != null && !valeur.isBlank()) {
                return valeur.trim();
            }
        }
        throw new IllegalStateException("Configuration Groq manquante : " + nom + ".");
    }

    private record Configuration(String url, String cleApi, String modele) {
    }

    public record ResultatComparaison(String synthese, List<ResultatFournisseur> resultats) {
    }

    public record ResultatFournisseur(
            String reference,
            Integer rang,
            Double scoreTotal,
            String justification,
            List<ResultatCritere> criteres,
            List<String> avantages,
            List<String> avertissements) {
    }

    public record ResultatCritere(Integer critereId, Double score, String analyse) {
    }
}
