import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.time.Duration;

public class RequeteIAService {


    private final HttpClient client;
    public RequeteIAService() {
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

   

    // Générer une requête SQL avec Groq
    public String genererSQL(String question) throws Exception {

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("La question est obligatoire");
        }

        String apiKey = Utils.lireConfiguration("GROQ_API_KEY");

        // Lire les fichiers
        String structure = Utils.lireFichier("requetteIA.sql");
        String regles = Utils.lireFichier("regle.txt");

        // Construire le prompt
        String prompt = """
                STRUCTURE DE LA BASE DE DONNÉES :

                %s

                RÈGLES À RESPECTER :

                %s

                QUESTION DE L'UTILISATEUR :

                %sji9
                """.formatted(structure, regles, question);

        // Construire le JSON
        String body = """
                {
                    "model": "%s",
                    "messages": [
                        {
                            "role": "user",
                            "content": "%s"
                        }
                    ],
                    "temperature": 0
                }
                """.formatted(Utils.lireConfiguration("GROQ_MODEL"), Utils.escapeJson(prompt));

        // Préparer la requête HTTP
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(Utils.lireConfiguration("GROQ_API_URL")))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        // Envoyer la requête
        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new Exception(
                    "Erreur Groq HTTP " + response.statusCode()
                    + " : " + response.body()
            );
        }

        // Extraire choices[0].message.content
        String sql = Utils.extraireContenu(response.body());

        // Nettoyer la réponse
        sql = sql.trim()
                .replaceAll("(?i)^```sql\\s*", "")
                .replaceAll("^```\\s*", "")
                .replaceAll("\\s*```$", "")
                .trim();

        return sql;
    }

  

    // Test rapide
    public static void main(String[] args) {

        try {

            RequeteIAService service = new RequeteIAService();

            String question =
                    "regarde les fournisseurs qui vendent le plus de produit";

            String sql = service.genererSQL(question);

            System.out.println(sql);

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}