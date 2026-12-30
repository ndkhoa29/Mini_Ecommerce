package com.example.mini_ecommerce.catalog.storage;

import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

// Kiểm tra magic bytes thật của ảnh và sinh ảnh nhỏ (thumbnail) bằng ImageIO chuẩn JDK
public final class ImageValidator {

    public static final int MAX_DIMENSION_PX = 4000;
    public static final int THUMBNAIL_MAX_PX = 400;

    private ImageValidator() {
    }

    public record DetectedImage(String contentType, String extension, int width, int height) {
    }

    public static DetectedImage validateAndInspect(byte[] bytes) {
        if (bytes == null || bytes.length < 12) {
            throw new BusinessException(ErrorCode.PRD_011, "Tệp ảnh không hợp lệ hoặc rỗng");
        }

        String contentType;
        String extension;
        if (isJpeg(bytes)) {
            contentType = "image/jpeg";
            extension = "jpg";
        } else if (isPng(bytes)) {
            contentType = "image/png";
            extension = "png";
        } else if (isWebp(bytes)) {
            contentType = "image/webp";
            extension = "webp";
        } else {
            throw new BusinessException(ErrorCode.PRD_011, "Chỉ hỗ trợ định dạng JPEG, PNG hoặc WebP");
        }

        BufferedImage img;
        try {
            img = ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.PRD_011, "Không thể đọc nội dung ảnh");
        }
        if (img == null) {
            throw new BusinessException(ErrorCode.PRD_011, "Nội dung tệp không phải ảnh hợp lệ");
        }
        if (img.getWidth() > MAX_DIMENSION_PX || img.getHeight() > MAX_DIMENSION_PX) {
            throw new BusinessException(ErrorCode.PRD_011,
                    "Kích thước ảnh vượt quá " + MAX_DIMENSION_PX + "px");
        }

        return new DetectedImage(contentType, extension, img.getWidth(), img.getHeight());
    }

    public static byte[] createThumbnail(byte[] originalBytes, String extension) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(originalBytes));
            if (source == null) {
                return originalBytes;
            }
            int w = source.getWidth();
            int h = source.getHeight();
            if (w <= THUMBNAIL_MAX_PX && h <= THUMBNAIL_MAX_PX) {
                return originalBytes;
            }

            double scale = Math.min((double) THUMBNAIL_MAX_PX / w, (double) THUMBNAIL_MAX_PX / h);
            int targetW = Math.max(1, (int) Math.round(w * scale));
            int targetH = Math.max(1, (int) Math.round(h * scale));

            String format = "png".equals(extension) ? "png" : "jpg";
            int imageType = "png".equals(format) ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
            BufferedImage resized = new BufferedImage(targetW, targetH, imageType);

            Graphics2D g = resized.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, targetW, targetH, null);
            g.dispose();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(resized, format, out);
            return out.toByteArray();
        } catch (IOException ex) {
            return originalBytes;
        }
    }

    private static boolean isJpeg(byte[] b) {
        return (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private static boolean isPng(byte[] b) {
        return (b[0] & 0xFF) == 0x89 && (b[1] & 0xFF) == 0x50
                && (b[2] & 0xFF) == 0x4E && (b[3] & 0xFF) == 0x47
                && (b[4] & 0xFF) == 0x0D && (b[5] & 0xFF) == 0x0A
                && (b[6] & 0xFF) == 0x1A && (b[7] & 0xFF) == 0x0A;
    }

    private static boolean isWebp(byte[] b) {
        return b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
    }
}
