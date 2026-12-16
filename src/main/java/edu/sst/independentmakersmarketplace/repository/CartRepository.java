package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.Cart;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartRepository extends JpaRepository<Cart, Long> {
    @EntityGraph(attributePaths = {"items", "items.product", "items.product.owner"})
    @Query("select distinct c from Cart c where c.shopper.id = :shopperId")
    Optional<Cart> findWithItemsByShopperId(@Param("shopperId") Long shopperId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.shopper.id = :shopperId")
    Optional<Cart> findForUpdateByShopperId(@Param("shopperId") Long shopperId);
}
