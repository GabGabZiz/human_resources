package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OcrResumeServiceTests {

    @Test
    void recognizesSpanishResumeImageAndBuildsReviewPreview() throws Exception {
        BufferedImage image = new BufferedImage(1800, 1300, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        graphics.setColor(Color.BLACK);
        graphics.setFont(new Font("Arial", Font.PLAIN, 48));
        int y = 100;
        for (String line : List.of(
                "NOMBRES: Gabriela Maria",
                "PRIMER APELLIDO: Zizold",
                "SEGUNDO APELLIDO: Sempertegui",
                "CI: 5042308",
                "FECHA DE NACIMIENTO: 19/02/1988",
                "CORREO: gabriela.zizold@example.com",
                "FORMACION ACADEMICA",
                "MAESTRIA EN EDUCACION SUPERIOR",
                "Universidad Catolica Boliviana",
                "2022",
                "EXPERIENCIA PROFESIONAL"
        )) {
            graphics.drawString(line, 80, y);
            y += 90;
        }
        graphics.dispose();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "curriculum-1.png",
                "image/png",
                output.toByteArray()
        );

        OcrResumeService service = new OcrResumeService(new OcrResumeTextParser());
        OcrResumePreview result = service.preview(
                List.of(file),
                List.of("personal", "academic")
        );

        assertThat(result.pages()).hasSize(1);
        assertThat(result.pages().get(0).text()).containsIgnoringCase("Gabriela");
        assertThat(result.preview().personal().names()).containsIgnoringCase("Gabriela");
        assertThat(result.preview().personal().documentNumber()).contains("5042308");
        assertThat(result.preview().academicGrades()).isNotEmpty();
        assertThat(result.overallConfidence()).isGreaterThan(50);
        assertThat(result.fieldConfidences()).containsKey("personal.names");
    }

    @Test
    void convertsSourceImagesToPdfForTraceability() throws Exception {
        BufferedImage image = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        graphics.dispose();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        MockMultipartFile file = new MockMultipartFile("files", "pagina.png", "image/png", output.toByteArray());

        OcrResumeService service = new OcrResumeService(new OcrResumeTextParser());
        byte[] pdf = service.createSourcePdf(List.of(file));

        assertThat(pdf).startsWith('%', 'P', 'D', 'F', '-');
    }
}
