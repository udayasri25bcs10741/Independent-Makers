package edu.sst.independentmakersmarketplace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.sst.independentmakersmarketplace.dto.CheckoutRequest;
import edu.sst.independentmakersmarketplace.dto.OrderResponse;
import edu.sst.independentmakersmarketplace.entity.AccountRole;
import edu.sst.independentmakersmarketplace.entity.Cart;
import edu.sst.independentmakersmarketplace.entity.CartItem;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.entity.UserAccount;
import edu.sst.independentmakersmarketplace.exception.ConflictException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.PaymentDeclinedException;
import edu.sst.independentmakersmarketplace.repository.CartRepository;
import edu.sst.independentmakersmarketplace.repository.MarketplaceOrderRepository;
import edu.sst.independentmakersmarketplace.repository.InboxNotificationRepository;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.repository.UserAccountRepository;
import edu.sst.independentmakersmarketplace.service.CheckoutService;
import edu.sst.independentmakersmarketplace.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class CheckoutConcurrencyIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("makers_test").withUsername("makers").withPassword("makers");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired private CheckoutService checkout;
    @Autowired private OrderService orderService;
    @Autowired private UserAccountRepository users;
    @Autowired private SellerProfileRepository profiles;
    @Autowired private ProductRepository products;
    @Autowired private CartRepository carts;
    @Autowired private MarketplaceOrderRepository orders;
    @Autowired private InboxNotificationRepository notifications;

    @BeforeEach
    void clearDatabase() {
        notifications.deleteAll();
        orders.deleteAll();
        carts.deleteAll();
        products.deleteAll();
        profiles.deleteAll();
        users.deleteAll();
    }

    @Test
    void insufficientStockLeavesCartAndEveryStockCountUnchanged() {
        Fixture fixture = fixture(1, 2);
        assertTrue(runAs(fixture.shopperEmail(), () -> checkout.checkout(new CheckoutRequest("approved"))) instanceof ConflictException);
        assertEquals(1, products.findById(fixture.productId()).orElseThrow().getInventory());
        assertEquals(1, carts.findWithItemsByShopperId(fixture.shopperId()).orElseThrow().getItems().size());
        assertEquals(0, orders.count());
    }

    @Test
    void declinedPaymentLeavesStockAndCartUnchanged() {
        Fixture fixture = fixture(1, 1);
        Object result = runAs(fixture.shopperEmail(), () -> checkout.checkout(new CheckoutRequest("decline")));
        assertTrue(result instanceof PaymentDeclinedException);
        assertEquals(1, products.findById(fixture.productId()).orElseThrow().getInventory());
        assertEquals(1, carts.findWithItemsByShopperId(fixture.shopperId()).orElseThrow().getItems().size());
        assertEquals(0, orders.count());
    }

    @Test
    void checkoutFromTwoSellersIsRejectedWithoutChangingStockOrCart() {
        Fixture fixture = fixture(3, 1);
        Product secondSellerProduct = createProduct(5);
        Cart cart = carts.findWithItemsByShopperId(fixture.shopperId()).orElseThrow();
        cart.addItem(new CartItem(secondSellerProduct, 1));
        carts.save(cart);

        Object result = runAs(fixture.shopperEmail(), () -> checkout.checkout(new CheckoutRequest("approved")));

        assertTrue(result instanceof InvalidRequestException);
        assertEquals(3, products.findById(fixture.productId()).orElseThrow().getInventory());
        assertEquals(5, products.findById(secondSellerProduct.getId()).orElseThrow().getInventory());
        assertEquals(2, carts.findWithItemsByShopperId(fixture.shopperId()).orElseThrow().getItems().size());
        assertEquals(0, orders.count());
    }

    @Test
    void orderHistoryKeepsProductNameAndPriceFromCheckout() {
        Fixture fixture = fixture(3, 1);
        OrderResponse placed = (OrderResponse) runAs(fixture.shopperEmail(),
                () -> checkout.checkout(new CheckoutRequest("approved")));
        Product product = products.findById(fixture.productId()).orElseThrow();
        product.setName("Renamed after checkout");
        product.setPrice(new BigDecimal("99.00"));
        products.save(product);

        OrderResponse history = runAs(fixture.shopperEmail(), () -> orderService.findById(placed.id()));

        assertEquals("Glazed mug", history.items().get(0).productName());
        assertEquals(new BigDecimal("24.00"), history.items().get(0).unitPrice());
    }

    @Test
    void concurrentCheckoutsForLastItemCreateOneOrderAndKeepLosingCart() throws Exception {
        Product sharedProduct = createProduct(1);
        Fixture first = addShopperCart(sharedProduct, 1);
        Fixture second = addShopperCart(sharedProduct, 1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Object> firstCheckout = () -> runAs(first.shopperEmail(), () -> checkout.checkout(new CheckoutRequest("approved")));
            Callable<Object> secondCheckout = () -> runAs(second.shopperEmail(), () -> checkout.checkout(new CheckoutRequest("approved")));
            var firstFuture = pool.submit(firstCheckout);
            var secondFuture = pool.submit(secondCheckout);
            Object firstResult = firstFuture.get(30, TimeUnit.SECONDS);
            Object secondResult = secondFuture.get(30, TimeUnit.SECONDS);
            long successes = List.of(firstResult, secondResult).stream().filter(OrderResponse.class::isInstance).count();
            long stockFailures = List.of(firstResult, secondResult).stream().filter(ConflictException.class::isInstance).count();
            assertEquals(1, successes);
            assertEquals(1, stockFailures);
            assertEquals(0, products.findById(first.productId()).orElseThrow().getInventory());
            assertEquals(1, orders.count());
            long remainingCarts = List.of(first, second).stream()
                    .filter(f -> !carts.findWithItemsByShopperId(f.shopperId()).orElseThrow().getItems().isEmpty()).count();
            assertEquals(1, remainingCarts);
        } finally {
            pool.shutdownNow();
        }
    }

    private Fixture fixture(int stock, int quantity) {
        Product product = createProduct(stock);
        return addShopperCart(product, quantity);
    }

    private Product createProduct(int stock) {
        UserAccount seller = users.save(new UserAccount("seller" + System.nanoTime() + "@test.local", "hash", AccountRole.SELLER));
        SellerProfile profile = new SellerProfile("Studio " + seller.getId(), seller.getEmail(), "Maker", List.of("craft"));
        profile.setUserAccount(seller);
        profile = profiles.save(profile);
        return products.save(new Product("Glazed mug", "Blue stoneware", List.of("drinkware"), profile,
                new BigDecimal("24.00"), stock));
    }

    private Fixture addShopperCart(Product product, int quantity) {
        UserAccount shopper = users.save(new UserAccount("shopper" + System.nanoTime() + "@test.local", "hash", AccountRole.SHOPPER));
        Cart cart = new Cart(shopper);
        cart.addItem(new CartItem(product, quantity));
        carts.save(cart);
        return new Fixture(product.getId(), shopper.getId(), shopper.getEmail());
    }

    @SuppressWarnings("unchecked")
    private <T> T runAs(String email, Callable<T> work) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(email, "n/a",
                List.of(new SimpleGrantedAuthority("ROLE_SHOPPER"))));
        SecurityContextHolder.setContext(context);
        try { return work.call(); }
        catch (RuntimeException exception) { return (T) exception; }
        catch (Exception exception) { throw new IllegalStateException(exception); }
        finally { SecurityContextHolder.clearContext(); }
    }

    private record Fixture(Long productId, Long shopperId, String shopperEmail) { }
}
