import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Utils {

    private Utils() {
    }

    public static String lireFichier(String nomFichier) throws IOException {
        ClassLoader classLoader = Utils.class.getClassLoader();
        InputStream resource = classLoader.getResourceAsStream(nomFichier);
        if (resource == null) {
            resource = classLoader.getResourceAsStream("resources/" + nomFichier);
        }
        if (resource == null) {
            throw new IOException("Fichier introuvable dans le classpath : " + nomFichier);
        }

        try (InputStream input = resource) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public static String escapeJson(String texte) {
        StringBuilder resultat = new StringBuilder();

        for (char c : texte.toCharArray()) {
            switch (c) {
                case '"':
                    resultat.append("\\\"");
                    break;
                case '\\':
                    resultat.append("\\\\");
                    break;
                case '\n':
                    resultat.append("\\n");
                    break;
                case '\r':
                    resultat.append("\\r");
                    break;
                case '\t':
                    resultat.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        resultat.append(String.format("\\u%04x", (int) c));
                    } else {
                        resultat.append(c);
                    }
            }
        }

        return resultat.toString();
    }

    public static String extraireChaineJson(String json, String cle)
            throws Exception {
        String recherche = "\"" + cle + "\"";
        int position = json.indexOf(recherche);

        if (position < 0) {
            throw new Exception("Champ JSON introuvable : " + cle);
        }

        position = json.indexOf(':', position + recherche.length());
        if (position < 0) {
            throw new Exception("Format JSON invalide");
        }

        position++;
        while (position < json.length()
                && Character.isWhitespace(json.charAt(position))) {
            position++;
        }
        if (position >= json.length() || json.charAt(position) != '"') {
            throw new Exception("Valeur JSON invalide : " + cle);
        }

        position++;
        StringBuilder resultat = new StringBuilder();
        boolean echappement = false;

        while (position < json.length()) {
            char c = json.charAt(position++);

            if (echappement) {
                switch (c) {
                    case '"':
                        resultat.append('"');
                        break;
                    case '\\':
                        resultat.append('\\');
                        break;
                    case '/':
                        resultat.append('/');
                        break;
                    case 'n':
                        resultat.append('\n');
                        break;
                    case 'r':
                        resultat.append('\r');
                        break;
                    case 't':
                        resultat.append('\t');
                        break;
                    case 'b':
                        resultat.append('\b');
                        break;
                    case 'f':
                        resultat.append('\f');
                        break;
                    case 'u':
                        if (position + 4 > json.length()) {
                            throw new Exception("Échappement Unicode invalide");
                        }
                        String hex = json.substring(position, position + 4);
                        resultat.append((char) Integer.parseInt(hex, 16));
                        position += 4;
                        break;
                    default:
                        throw new Exception("Échappement JSON invalide");
                }
                echappement = false;
            } else if (c == '\\') {
                echappement = true;
            } else if (c == '"') {
                return resultat.toString();
            } else {
                resultat.append(c);
            }
        }

        throw new Exception("Chaîne JSON incomplète");
    }

    public static String extraireContenu(String json) throws Exception {

        int choices = json.indexOf("\"choices\"");
        if (choices < 0) {
            throw new Exception("Réponse Groq invalide : choices introuvable");
        }

        int message = json.indexOf("\"message\"", choices);
        if (message < 0) {
            throw new Exception("Réponse Groq invalide : message introuvable");
        }

        return Utils.extraireChaineJson(json.substring(message), "content");
    }

    public static String lireConfiguration(String nom) throws IOException {
        String valeur = System.getenv(nom);
        if (valeur != null && !valeur.isBlank()) {
            return valeur;
        }

        Path fichierEnv = Path.of(".env");
        if (Files.isRegularFile(fichierEnv)) {
            Properties proprietes = new Properties();
            try (Reader reader = Files.newBufferedReader(fichierEnv, StandardCharsets.UTF_8)) {
                proprietes.load(reader);
            }
            valeur = proprietes.getProperty(nom);
            if (valeur != null && !valeur.isBlank()) {
                return valeur.trim();
            }
        }

        throw new IOException("La configuration " + nom
                + " est absente de l'environnement et du fichier .env");
    }
}
