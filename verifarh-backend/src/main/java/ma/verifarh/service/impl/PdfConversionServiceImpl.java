package ma.verifarh.service.impl;

import ma.verifarh.exception.ExternalServiceException;
import ma.verifarh.service.PdfConversionService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class PdfConversionServiceImpl implements PdfConversionService {

    /** 200 DPI : bon compromis lisibilite OCR / poids du fichier genere. */
    private static final float RESOLUTION_DPI = 200f;

    @Override
    public List<byte[]> convertirEnImages(MultipartFile fichierPdf) {
        try (PDDocument document = Loader.loadPDF(fichierPdf.getBytes())) {
            if (document.getNumberOfPages() == 0) {
                throw new IllegalArgumentException("Le fichier PDF ne contient aucune page");
            }

            PDFRenderer renderer = new PDFRenderer(document);
            List<byte[]> images = new ArrayList<>();

            for (int i = 0; i < document.getNumberOfPages(); i++) {
                BufferedImage image = renderer.renderImageWithDPI(i, RESOLUTION_DPI);
                ByteArrayOutputStream sortie = new ByteArrayOutputStream();
                ImageIO.write(image, "png", sortie);
                images.add(sortie.toByteArray());
            }
            return images;

        } catch (IOException e) {
            throw new ExternalServiceException("Impossible de convertir le fichier PDF en image", e);
        }
    }
}
