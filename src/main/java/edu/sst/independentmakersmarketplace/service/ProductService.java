package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.ProductStatus;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional
public class ProductService {
    private final ProductRepository products;
    private final SellerProfileService profiles;
    private final CurrentUserService currentUser;

    public ProductService(ProductRepository products, SellerProfileService profiles, CurrentUserService currentUser) {
        this.products = products;
        this.profiles = profiles;
        this.currentUser = currentUser;
    }

    public ProductResponse create(ProductCreateRequest request) {
        SellerProfile owner = profiles.requireProfile(request.sellerId());
        requireOwner(owner);
        validateName(request.name());
        validateTags(request.categoryTags(), "categoryTags");
        // Lab 02 does not include these later-lab fields. Validate them only when supplied.
        if (request.price() != null) validatePrice(request.price());
        if (request.stockQuantity() != null) validateStock(request.stockQuantity());
        BigDecimal price = request.price() == null ? BigDecimal.ZERO : request.price();
        int stockQuantity = request.stockQuantity() == null ? 0 : request.stockQuantity();
        ProductStatus status = request.status() == null ? ProductStatus.DRAFT : parseStatus(request.status());
        Product product = new Product(request.name(), request.description(), request.categoryTags(), owner,
                price, stockQuantity, request.photoUrl(), status);
        return toResponse(products.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return products.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll(String category, BigDecimal minPrice, BigDecimal maxPrice) {
        validatePriceRange(minPrice, maxPrice);
        return products.findVisibleByFilters(normalize(category), minPrice, maxPrice).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) { return toResponse(requireProduct(id)); }

    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product product = requireProduct(id);
        requireOwner(product.getOwner());
        if (!product.getOwner().getId().equals(request.sellerId())) {
            throw new InvalidRequestException("A listing cannot be moved to another seller");
        }
        validateName(request.name());
        validateTags(request.categoryTags(), "categoryTags");
        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategoryTags(request.categoryTags());
        // PUT replaces the Lab 02 fields; later-lab fields are preserved when omitted.
        if (request.price() != null) {
            validatePrice(request.price());
            product.setPrice(request.price());
        }
        if (request.stockQuantity() != null) {
            validateStock(request.stockQuantity());
            product.setStockQuantity(request.stockQuantity());
        }
        if (request.photoUrl() != null) product.setPhotoUrl(request.photoUrl());
        if (request.status() != null) product.setStatus(parseStatus(request.status()));
        return toResponse(products.save(product));
    }

    /**
     * Only non-null fields are applied. Both an omitted JSON field and an explicit
     * JSON null leave the persisted field unchanged; use PUT to clear a field.
     */
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product product = requireProduct(id);
        requireOwner(product.getOwner());
        if (request.name() != null) {
            validateName(request.name());
            product.setName(request.name());
        }
        if (request.description() != null) product.setDescription(request.description());
        if (request.categoryTags() != null) {
            validateTags(request.categoryTags(), "categoryTags");
            product.setCategoryTags(request.categoryTags());
        }
        if (request.sellerId() != null && !request.sellerId().equals(product.getOwner().getId())) {
            throw new InvalidRequestException("A listing cannot be moved to another seller");
        }
        if (request.price() != null) {
            validatePrice(request.price());
            product.setPrice(request.price());
        }
        if (request.stockQuantity() != null) {
            validateStock(request.stockQuantity());
            product.setStockQuantity(request.stockQuantity());
        }
        if (request.photoUrl() != null) product.setPhotoUrl(request.photoUrl());
        if (request.status() != null) product.setStatus(parseStatus(request.status()));
        return toResponse(products.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchByTag(String tag) {
        if (!StringUtils.hasText(tag)) throw new InvalidRequestException("tag must not be blank");
        return products.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findByOwnerId(Long ownerId) {
        profiles.requireProfile(ownerId);
        return products.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    public Product requireProduct(Long id) {
        return products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product " + id + " was not found"));
    }

    private void requireOwner(SellerProfile profile) {
        var account = currentUser.requireRole(AccountRole.SELLER);
        if (profile.getUserAccount() == null || !profile.getUserAccount().getId().equals(account.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("You do not own this listing");
        }
    }

    private void validateName(String name) {
        if (!StringUtils.hasText(name)) throw new InvalidRequestException("name must not be blank");
    }

    private void validateTags(List<String> tags, String fieldName) {
        if (tags == null || tags.isEmpty()) throw new InvalidRequestException(fieldName + " must not be empty");
        if (tags.stream().anyMatch(tag -> !StringUtils.hasText(tag))) {
            throw new InvalidRequestException(fieldName + " must not contain blank values");
        }
    }

    private void validatePrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) throw new InvalidRequestException("price must be positive");
    }

    private void validateStock(Integer stockQuantity) {
        if (stockQuantity == null || stockQuantity < 0) throw new InvalidRequestException("stockQuantity must not be negative");
    }

    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && minPrice.signum() < 0) throw new InvalidRequestException("minPrice must not be negative");
        if (maxPrice != null && maxPrice.signum() < 0) throw new InvalidRequestException("maxPrice must not be negative");
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new InvalidRequestException("minPrice must not be greater than maxPrice");
        }
    }

    private String normalize(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed.toLowerCase(Locale.ROOT);
    }

    private ProductStatus parseStatus(String status) {
        if (!StringUtils.hasText(status)) throw new InvalidRequestException("status must be DRAFT, PUBLISHED, or ARCHIVED");
        try {
            return ProductStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException("status must be DRAFT, PUBLISHED, or ARCHIVED");
        }
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                List.copyOf(product.getCategoryTags()), product.getOwner().getId(), product.getPrice(),
                product.getStockQuantity(), product.getPhotoUrl(), product.getStatus().name());
    }
}
