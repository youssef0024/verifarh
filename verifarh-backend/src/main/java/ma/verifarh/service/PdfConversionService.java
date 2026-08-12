package ma.verifarh.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Isole toute la conversion PDF -> image. C'est la SEULE classe du projet
 * qui sait qu'un document peut arriver au format PDF - ni le microservice
 * Python, ni Tesseract, ni le composant frontend de consultation
 * (DocumentViewer) n'ont besoin de le savoir : ils ne manipulent que des
 * images, comme avant l'ajout de cette fonctionnalite.
 */
public interface PdfConversionService {

    /**
     * Rasterise chaque page d'un PDF en une image PNG independante.
     * @return une image PNG (bytes) par page, dans l'ordre du document.
     */
    List<byte[]> convertirEnImages(MultipartFile fichierPdf);
}
