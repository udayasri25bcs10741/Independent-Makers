package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.Product;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query("select distinct p from Product p join p.categoryTags tag where lower(tag) = lower(:tag)")
    List<Product> findDistinctByTag(@Param("tag") String tag);

    List<Product> findByOwner_Id(Long ownerId);

    @Query("select distinct p from Product p where p.status <> edu.sst.independentmakersmarketplace.entity.ProductStatus.ARCHIVED")
    List<Product> findAllVisible();

    @Query("select distinct p from Product p left join p.categoryTags tag " +
            "where p.status = edu.sst.independentmakersmarketplace.entity.ProductStatus.PUBLISHED " +
            "and (:category is null or lower(tag) = :category) " +
            "and (:minPrice is null or p.price >= :minPrice) " +
            "and (:maxPrice is null or p.price <= :maxPrice)")
    List<Product> findVisibleByFilters(@Param("category") String category,
                                       @Param("minPrice") BigDecimal minPrice,
                                       @Param("maxPrice") BigDecimal maxPrice);
}
