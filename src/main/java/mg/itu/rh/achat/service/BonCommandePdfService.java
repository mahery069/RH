package mg.itu.rh.achat.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.BonCommande;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Génère le PDF du bon de commande (WOW 2 bis) avec QR code (référence + version). */
@Service
@RequiredArgsConstructor
@Slf4j
public class BonCommandePdfService {

    private final TemplateEngine templateEngine;

    public byte[] genererPdf(BonCommande bc) throws IOException {
        Path dossier = Files.createTempDirectory("bc-pdf-");
        try {
            String qrNom = "qr-" + bc.getId() + ".png";
            Files.write(dossier.resolve(qrNom), qrPng("BC " + bc.getReference() + " v" + bc.getVersion()));

            Context context = new Context();
            context.setVariable("bc", bc);
            String html = templateEngine.process("bons-commande/pdf", context);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.toStream(out);
            builder.withHtmlContent(html, dossier.toUri().toString());
            builder.run();
            return out.toByteArray();
        } finally {
            try (var fichiers = Files.list(dossier)) {
                fichiers.forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                });
            }
            Files.deleteIfExists(dossier);
        }
    }

    private byte[] qrPng(String contenu) throws IOException {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(contenu, BarcodeFormat.QR_CODE, 160, 160);
            BufferedImage image = MatrixToImageWriter.toBufferedImage(matrix);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (com.google.zxing.WriterException e) {
            throw new IOException("Impossible de générer le QR code", e);
        }
    }
}
