package entreprise.si.controller;

import entreprise.si.controller.form.DemandeAchatForm;
import java.util.List;
import java.util.Locale;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.junit.jupiter.api.Test;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DemandeAchatTemplateTest {

    @Test
    void createFormRendersWithMultipleProductAndCriterionFields() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);

        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);

        MockServletContext servletContext = new MockServletContext();
        MockHttpServletRequest request = new MockHttpServletRequest(servletContext);
        MockHttpServletResponse response = new MockHttpServletResponse();
        WebContext context = new WebContext(
                JakartaServletWebApplication.buildApplication(servletContext).buildExchange(request, response),
                Locale.FRENCH);
        context.setVariable("demande", new DemandeAchatForm());
        context.setVariable("departements", List.of());
        context.setVariable("utilisateurs", List.of());
        context.setVariable("produits", List.of());
        context.setVariable("criteres", List.of());

        String rendered = engine.process("demandes-achat/form", context);

        assertTrue(rendered.contains("Nouvelle demande d'achat"));
        assertTrue(rendered.contains("lignes[0].criteres[0].valeur"));
    }
}
