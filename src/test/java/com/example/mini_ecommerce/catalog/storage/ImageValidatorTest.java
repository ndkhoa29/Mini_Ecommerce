package com.example.mini_ecommerce.catalog.storage;

import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ImageValidatorTest {

    @Test
    void rejectsDisguisedNonImageFile() {
        byte[] fakeExe = "MZ-fake-executable-renamed-to-jpg".getBytes(StandardCharsets.UTF_8);

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> ImageValidator.validateAndInspect(fakeExe)
        );
        assertEquals(ErrorCode.PRD_011, ex.getErrorCode());
    }

    @Test
    void acceptsValidPngAndReadsDimensions() throws Exception {
        BufferedImage img = new BufferedImage(12, 8, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);

        ImageValidator.DetectedImage detected = ImageValidator.validateAndInspect(out.toByteArray());

        assertEquals("image/png", detected.contentType());
        assertEquals("png", detected.extension());
        assertEquals(12, detected.width());
        assertEquals(8, detected.height());
    }
}
