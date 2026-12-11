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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class GroqComparaisonService {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String apiUrl;
    private final String model;
    private final String rulesPath;
    private final ResourceLoader resourceLoader;

    public GroqComparaisonService(
            @Value("${app.ia.groq.api-key:}") String apiKey,
            @Value("${app.ia.groq.api-url:}") String apiUrl,
            @Value("${app.ia.groq.model:}") String model,
            @Value("${app.ia.comparaison.regle-path:classpath:ia/regleComparaison.txt}") String rulesPath,
            ResourceLoader resourceLoader) {
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.model = model;
        this.rulesPath = rulesPath;
        this.resourceLoader = resourceLoader;
    }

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

    /**
     * Conversation libre avec l'assistant : consigne système + historique des messages.
     * Retourne le texte de la réponse (sans contrainte de format JSON).
     */
    public String discuter(String consigneSysteme, List<MessageChat> messages) {
        Configuration configuration = lireConfiguration();
        List<Map<String, String>> corps = new java.util.ArrayList<>();
        corps.add(Map.of("role", "system", "content", consigneSysteme));
        for (MessageChat message : messages) {
            corps.add(Map.of("role", message.role(), "content", message.contenu()));
        }

        String requete;
        try {
            requete = objectMapper.writeValueAsString(Map.of(
                    "model", configuration.modele(),
                    "temperature", 0.3,
                    "messages", corps));
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Impossible de préparer la requête Groq.", exception);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(configuration.url()))
                .timeout(Duration.ofSeconds(60))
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

        JsonNode content;
        try {
            content = objectMapper.readTree(response.body())
                    .path("choices").path(0).path("message").path("content");
        } catch (RuntimeException exception) {
            throw new IllegalStateException("La réponse de Groq est invalide.", exception);
        }
        if (!content.isString() || content.asString().isBlank()) {
            throw new IllegalStateException("La réponse de Groq est vide.");
        }
        return content.asString().trim();
    }

    public record MessageChat(String role, String contenu) {
    }

    public String modeleConfigure() {
        return lireConfiguration().modele();
    }

    private String lireRegles() {
        Resource resource = resourceLoader.getResource(rulesPath);
        try (InputStream input = resource.getInputStream()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de lire les règles IA.", exception);
        }
    }

    private Configuration lireConfiguration() {
        String url = lireValeur(apiUrl, "GROQ_API_URL",
                "https://api.groq.com/openai/v1/chat/completions");
        String cleApi = lireValeur(apiKey, "GROQ_API_KEY", null);
        String modele = lireValeur(model, "GROQ_MODEL", "llama-3.3-70b-versatile");
        return new Configuration(url, cleApi, modele);
    }

    private String lireValeur(String valeurConfiguree, String nom, String valeurDefaut) {
        if (valeurConfiguree != null && !valeurConfiguree.isBlank()) {
            return valeurConfiguree.trim();
        }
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
        if (valeurDefaut != null) {
            return valeurDefaut;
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
