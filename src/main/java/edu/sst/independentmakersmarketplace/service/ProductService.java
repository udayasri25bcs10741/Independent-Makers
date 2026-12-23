package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.ProductStatus;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
        validateDescription(request.description());
        validateTags(request.categoryTags(), "categoryTags");
        // Lab 02 does not include these later-lab fields. Validate them only when supplied.
        if (request.price() != null) validatePrice(request.price());
        if (request.stockQuantity() != null) validateStock(request.stockQuantity());
        BigDecimal price = request.price() == null ? BigDecimal.ZERO : request.price();
        int stockQuantity = request.stockQuantity() == null ? 0 : request.stockQuantity();
        ProductStatus status = request.status() == null ? ProductStatus.DRAFT : parseStatus(request.status());
        Product product = new Product(request.name().trim(), request.description().trim(), request.categoryTags().stream().map(String::trim).toList(), owner,
                price, stockQuantity, request.photoUrl(), status);
        return toResponse(products.save(product));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse findAll(int page, int size) {
        return page(products.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"))));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse findAll(String category, BigDecimal minPrice, BigDecimal maxPrice, int page, int size) {
        validatePriceRange(minPrice, maxPrice);
        return page(products.findVisibleByFilters(normalize(category), minPrice, maxPrice,
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"))));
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
        validateDescription(request.description());
        validateTags(request.categoryTags(), "categoryTags");
        product.setName(request.name().trim());
        product.setDescription(request.description().trim());
        product.setCategoryTags(request.categoryTags().stream().map(String::trim).toList());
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
        if (request.nameSupplied() && request.name() == null) throw new InvalidRequestException("name must not be null");
        if (request.descriptionSupplied() && request.description() == null) throw new InvalidRequestException("description must not be null");
        if (request.categoryTagsSupplied() && request.categoryTags() == null) throw new InvalidRequestException("categoryTags must not be null; use [] to clear tags");
        if (request.sellerIdSupplied() && request.sellerId() == null) throw new InvalidRequestException("sellerId must not be null");
        if (request.name() != null) {
            validateName(request.name());
            product.setName(request.name().trim());
        }
        if (request.description() != null) {
            validateDescription(request.description());
            product.setDescription(request.description().trim());
        }
        if (request.categoryTags() != null) {
            validateTags(request.categoryTags(), "categoryTags");
            product.setCategoryTags(request.categoryTags().stream().map(String::trim).toList());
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
    public ProductPageResponse searchByTag(String tag, int page, int size) {
        if (!StringUtils.hasText(tag)) throw new InvalidRequestException("tag must not be blank");
        return page(products.findDistinctByTag(tag.trim(), PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"))));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse findByOwnerId(Long ownerId, int page, int size) {
        profiles.requireProfile(ownerId);
        return page(products.findByOwner_Id(ownerId, PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"))));
    }

    public Product requireProduct(Long id) {
        return products.findById(id).orElseThrow(() -> new ProductNotFoundException("Product " + id + " was not found"));
    }

    private void requireOwner(SellerProfile profile) {
        var account = currentUser.requireRole(AccountRole.SELLER);
        if (profile.getUserAccount() == null || !profile.getUserAccount().getId().equals(account.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("You do not own this listing");
        }
    }

    private void validateName(String name) {
        if (!StringUtils.hasText(name) || name.trim().length() < 2 || name.trim().length() > 100)
            throw new InvalidRequestException("name must be 2 to 100 characters after trimming");
    }

    private void validateDescription(String description) {
        if (!StringUtils.hasText(description) || description.trim().length() < 5 || description.trim().length() > 1000)
            throw new InvalidRequestException("description must be 5 to 1000 characters after trimming");
    }

    private void validateTags(List<String> tags, String fieldName) {
        if (tags == null) throw new InvalidRequestException(fieldName + " is required");
        if (tags.size() > 10 || tags.stream().anyMatch(tag -> !StringUtils.hasText(tag) || tag.trim().length() > 40)) {
            throw new InvalidRequestException(fieldName + " must contain at most 10 tags of 1 to 40 characters");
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

    private ProductPageResponse page(Page<Product> result) {
        return new ProductPageResponse(result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(),
                result.getTotalElements() == 0 || result.isFirst(), result.getTotalElements() == 0 || result.isLast());
    }
}

