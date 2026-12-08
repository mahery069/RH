package mg.itu.rh.contrat.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.contrat.model.Contrat;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
@RequiredArgsConstructor
public class ContratPdfService {

    private final TemplateEngine templateEngine;

    public byte[] genererPdf(Contrat contrat) throws IOException {
        Context context = new Context();
        context.setVariable("contrat", contrat);
        context.setVariable("employe", contrat.getEmploye());
        context.setVariable("typeContrat", contrat.getTypeContrat());
        
        String html = templateEngine.process("contrats/pdf", context);
        
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.toStream(outputStream);
        builder.withHtmlContent(html, "");
        builder.run();
        
        return outputStream.toByteArray();
    }
}
