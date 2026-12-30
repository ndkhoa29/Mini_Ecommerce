package com.example.mini_ecommerce.catalog.service;

import com.example.mini_ecommerce.catalog.dto.ProductDtos.ProductImageResponse;
import com.example.mini_ecommerce.catalog.entity.Product;
import com.example.mini_ecommerce.catalog.entity.ProductImage;
import com.example.mini_ecommerce.catalog.entity.ProductVariant;
import com.example.mini_ecommerce.catalog.repository.ProductImageRepository;
import com.example.mini_ecommerce.catalog.repository.ProductRepository;
import com.example.mini_ecommerce.catalog.repository.ProductVariantRepository;
import com.example.mini_ecommerce.catalog.storage.ImageStorage;
import com.example.mini_ecommerce.catalog.storage.ImageValidator;
import com.example.mini_ecommerce.catalog.storage.ImageValidator.DetectedImage;
import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductImageService {

    private static final int MAX_IMAGES_PER_PRODUCT = 8;

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final ImageStorage imageStorage;

    @Value("${app.media.max-file-mb:5}")
    private long maxFileMb;

    @Transactional
    public ProductImageResponse upload(Long productId, Long variantId, MultipartFile file) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy sản phẩm id=" + productId));

        long currentCount = imageRepository.countByProductId(productId);
        if (currentCount >= MAX_IMAGES_PER_PRODUCT) {
            throw new BusinessException(ErrorCode.PRD_012, "Sản phẩm đã đạt tối đa 8 ảnh");
        }

        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PRD_011, "Tệp ảnh rỗng");
        }
        long maxBytes = maxFileMb * 1024L * 1024L;
        if (file.getSize() > maxBytes) {
            throw new BusinessException(ErrorCode.PRD_010, "Dung lượng ảnh vượt quá " + maxFileMb + "MB");
        }

        ProductVariant variant = null;
        if (variantId != null) {
            variant = variantRepository.findById(variantId)
                    .filter(v -> v.getProduct().getId().equals(productId))
                    .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy biến thể id=" + variantId));
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.PRD_011, "Không thể đọc tệp tải lên");
        }

        DetectedImage detected = ImageValidator.validateAndInspect(bytes);
        String uuid = UUID.randomUUID().toString();
        String storageKey = productId + "/" + uuid + "." + detected.extension();
        String thumbExt = "png".equals(detected.extension()) ? "png" : "jpg";
        String thumbKey = productId + "/" + uuid + "_400." + thumbExt;

        byte[] thumbBytes = ImageValidator.createThumbnail(bytes, detected.extension());
        imageStorage.save(storageKey, bytes);
        imageStorage.save(thumbKey, thumbBytes);

        // Nếu ghi DB lỗi thì xóa ngay file vừa lưu để không bị rác ổ đĩa
        registerRollbackCleanup(storageKey, thumbKey);

        List<ProductImage> existing = imageRepository.findAllByProductIdOrderBySortOrderAsc(productId);
        int nextSortOrder = existing.stream()
                .mapToInt(ProductImage::getSortOrder)
                .max()
                .orElse(-1) + 1;
        boolean makePrimary = existing.stream().noneMatch(ProductImage::isPrimary);

        ProductImage saved = imageRepository.save(new ProductImage(
                product,
                variant,
                storageKey,
                "/media/" + storageKey,
                "/media/" + thumbKey,
                detected.contentType(),
                (long) bytes.length,
                detected.width(),
                detected.height(),
                nextSortOrder,
                makePrimary
        ));
        return ProductImageResponse.from(saved);
    }

    @Transactional
    public ProductImageResponse setPrimary(Long productId, Long imageId) {
        ProductImage target = imageRepository.findByIdAndProductId(imageId, productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy ảnh id=" + imageId));
        if (target.isPrimary()) {
            return ProductImageResponse.from(target);
        }

        imageRepository.findFirstByProductIdAndPrimaryTrue(productId)
                .ifPresent(current -> {
                    current.setPrimary(false);
                    imageRepository.saveAndFlush(current);
                });
        target.setPrimary(true);
        return ProductImageResponse.from(target);
    }

    @Transactional
    public List<ProductImageResponse> reorder(Long productId, List<Long> orderedImageIds) {
        List<ProductImage> images = imageRepository.findAllByProductIdOrderBySortOrderAsc(productId);
        if (images.size() != orderedImageIds.size()) {
            throw new BusinessException(ErrorCode.REQ_001, "Danh sách imageIds phải chứa đầy đủ ảnh của sản phẩm");
        }
        Map<Long, ProductImage> map = images.stream()
                .collect(Collectors.toMap(ProductImage::getId, Function.identity()));

        // Gán giá trị âm tạm thời rồi flush để tránh đụng unique constraint (product_id, sort_order)
        for (int i = 0; i < images.size(); i++) {
            images.get(i).setSortOrder(-(i + 1));
        }
        imageRepository.flush();

        for (int i = 0; i < orderedImageIds.size(); i++) {
            ProductImage img = map.get(orderedImageIds.get(i));
            if (img == null) {
                throw new BusinessException(ErrorCode.PRD_001, "Ảnh không thuộc sản phẩm: " + orderedImageIds.get(i));
            }
            img.setSortOrder(i);
        }

        return imageRepository.findAllByProductIdOrderBySortOrderAsc(productId).stream()
                .map(ProductImageResponse::from)
                .toList();
    }

    @Transactional
    public void deleteImage(Long imageId) {
        ProductImage image = imageRepository.findById(imageId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy ảnh id=" + imageId));
        String storageKey = image.getStorageKey();
        String thumbKey = image.getThumbnailUrl().replaceFirst("^/media/", "");

        imageRepository.delete(image);

        // Xóa DB trước, chỉ xóa file sau khi transaction commit thành công
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    imageStorage.delete(storageKey);
                    imageStorage.delete(thumbKey);
                }
            });
        }
    }

    private void registerRollbackCleanup(String storageKey, String thumbKey) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        imageStorage.delete(storageKey);
                        imageStorage.delete(thumbKey);
                    }
                }
            });
        }
    }
}
