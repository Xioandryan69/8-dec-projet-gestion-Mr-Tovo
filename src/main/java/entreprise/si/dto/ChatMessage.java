package entreprise.si.dto;

import java.io.Serializable;

/**
 * Message de la conversation avec l'assistant IA, conservé dans la session HTTP.
 * Le rôle vaut "user" ou "assistant".
 */
public record ChatMessage(String role, String contenu) implements Serializable {
}
