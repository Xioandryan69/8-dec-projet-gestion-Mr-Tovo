package entreprise.si.service;

public class ErreurValidationGroqException extends IllegalStateException {

    private final String jsonEnvoye;

    public ErreurValidationGroqException(String message, String jsonEnvoye, Throwable cause) {
        super(message, cause);
        this.jsonEnvoye = jsonEnvoye;
    }

    public String getJsonEnvoye() {
        return jsonEnvoye;
    }
}
