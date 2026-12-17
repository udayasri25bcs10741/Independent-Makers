package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.CartItemRequest;
import edu.sst.independentmakersmarketplace.dto.CartLineResponse;
import edu.sst.independentmakersmarketplace.dto.CartQuantityRequest;
import edu.sst.independentmakersmarketplace.dto.CartResponse;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.Cart;
import edu.sst.independentmakersmarketplace.entity.CartItem;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.ProductStatus;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.CartRepository;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.UserAccountRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CartService {
    private final CartRepository carts;
    private final ProductRepository products;
    private final UserAccountRepository users;
    private final CurrentUserService currentUser;

    public CartService(CartRepository carts, ProductRepository products, UserAccountRepository users, CurrentUserService currentUser) {
        this.carts = carts; this.products = products; this.users = users; this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public CartResponse getCart() {
        UserAccount shopper = currentUser.requireRole(AccountRole.SHOPPER);
        return carts.findWithItemsByShopperId(shopper.getId()).map(this::toResponse)
                .orElseGet(() -> new CartResponse(List.of(), BigDecimal.ZERO.setScale(2)));
    }

    public CartResponse addItem(CartItemRequest request) {
        UserAccount shopper = lockShopper();
        Cart cart = getOrCreateCart(shopper);
        Product product = products.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product " + request.productId() + " was not found"));
        if (product.getStatus() != ProductStatus.PUBLISHED) {
            throw new InvalidRequestException("Only published products can be added to the cart");
        }
        CartItem existing = cart.getItems().stream().filter(item -> item.getProduct().getId().equals(product.getId())).findFirst().orElse(null);
        int quantity = request.quantity() + (existing == null ? 0 : existing.getQuantity());
        if (quantity <= 0) throw new InvalidRequestException("Quantity must be positive");
        if (existing == null) cart.addItem(new CartItem(product, quantity)); else existing.setQuantity(quantity);
        return toResponse(carts.save(cart));
    }

    public CartResponse updateItem(Long productId, CartQuantityRequest request) {
        UserAccount shopper = lockShopper();
        Cart cart = getOrCreateCart(shopper);
        CartItem item = findItem(cart, productId);
        item.setQuantity(request.quantity());
        return toResponse(carts.save(cart));
    }

    public CartResponse removeItem(Long productId) {
        UserAccount shopper = lockShopper();
        Cart cart = getOrCreateCart(shopper);
        cart.removeItem(findItem(cart, productId));
        return toResponse(carts.save(cart));
    }

    public CartResponse clearCart() {
        UserAccount shopper = lockShopper();
        Cart cart = getOrCreateCart(shopper);
        cart.clear();
        return toResponse(carts.save(cart));
    }

    private UserAccount lockShopper() {
        UserAccount shopper = currentUser.requireRole(AccountRole.SHOPPER);
        return users.findForUpdateById(shopper.getId()).orElseThrow(() -> new ResourceNotFoundException("Shopper account was not found"));
    }

    private Cart getOrCreateCart(UserAccount shopper) {
        return carts.findForUpdateByShopperId(shopper.getId()).orElseGet(() -> carts.save(new Cart(shopper)));
    }

    public CartItem findItem(Cart cart, Long productId) {
        return cart.getItems().stream().filter(item -> item.getProduct().getId().equals(productId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item for product " + productId + " was not found"));
    }

    public CartResponse toResponse(Cart cart) {
        List<CartLineResponse> lines = cart.getItems().stream().map(item -> {
            Product product = item.getProduct();
            BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            return new CartLineResponse(product.getId(), product.getName(), product.getOwner().getId(),
                    product.getOwner().getShopName(), product.getPrice(), product.getStockQuantity(), item.getQuantity(), lineTotal);
        }).toList();
        BigDecimal total = lines.stream().map(CartLineResponse::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(lines, total);
    }
}
