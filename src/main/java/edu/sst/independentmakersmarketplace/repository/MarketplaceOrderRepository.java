package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.MarketplaceOrder;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MarketplaceOrderRepository extends JpaRepository<MarketplaceOrder, Long> {
    @EntityGraph(attributePaths = {"items", "seller", "shopper"})
    @Query("select distinct o from MarketplaceOrder o where o.id = :id")
    Optional<MarketplaceOrder> findDetailsById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from MarketplaceOrder o where o.id = :id")
    Optional<MarketplaceOrder> findForUpdateById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"items", "seller"})
    List<MarketplaceOrder> findByShopper_IdOrderByCreatedAtDesc(Long shopperId);

    @EntityGraph(attributePaths = {"items", "shopper"})
    List<MarketplaceOrder> findBySeller_IdOrderByCreatedAtDesc(Long sellerId);

    @EntityGraph(attributePaths = {"items", "shopper"})
    List<MarketplaceOrder> findBySeller_IdInOrderByCreatedAtDesc(List<Long> sellerIds);
}
