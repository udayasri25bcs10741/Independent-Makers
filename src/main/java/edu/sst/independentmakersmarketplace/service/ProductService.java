package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        Product product = new Product(request.name(), request.description(), request.categoryTags(), owner,
                request.price(), request.inventory());
        return toResponse(products.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() { return products.findAll().stream().map(this::toResponse).toList(); }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) { return toResponse(requireProduct(id)); }

    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product product = requireProduct(id);
        requireOwner(product.getOwner());
        if (!product.getOwner().getId().equals(request.sellerId())) {
            throw new edu.sst.independentmakersmarketplace.exception.InvalidRequestException("A listing cannot be moved to another seller");
        }
        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategoryTags(request.categoryTags());
        product.setPrice(request.price());
        product.setInventory(request.inventory());
        return toResponse(products.save(product));
    }

    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product product = requireProduct(id);
        requireOwner(product.getOwner());
        if (request.name() != null) product.setName(request.name());
        if (request.description() != null) product.setDescription(request.description());
        if (request.categoryTags() != null) product.setCategoryTags(request.categoryTags());
        if (request.sellerId() != null && !request.sellerId().equals(product.getOwner().getId())) {
            throw new edu.sst.independentmakersmarketplace.exception.InvalidRequestException("A listing cannot be moved to another seller");
        }
        if (request.price() != null) product.setPrice(request.price());
        if (request.inventory() != null) product.setInventory(request.inventory());
        return toResponse(products.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchByTag(String tag) {
        return products.findDistinctByTag(tag).stream().map(this::toResponse).toList();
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

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                List.copyOf(product.getCategoryTags()), product.getOwner().getId(), product.getPrice(), product.getInventory());
    }
}
