package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.Product;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query(value = "select distinct p from Product p join p.categoryTags tag where lower(tag) = lower(:tag)",
            countQuery = "select count(distinct p) from Product p join p.categoryTags tag where lower(tag) = lower(:tag)")
    Page<Product> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    Page<Product> findByOwner_Id(Long ownerId, Pageable pageable);

    @Query(value = "select distinct p from Product p where p.status <> edu.sst.independentmakersmarketplace.entity.ProductStatus.ARCHIVED",
            countQuery = "select count(distinct p) from Product p where p.status <> edu.sst.independentmakersmarketplace.entity.ProductStatus.ARCHIVED")
    Page<Product> findAllVisible(Pageable pageable);

    @Query(value = "select distinct p from Product p left join p.categoryTags tag " +
            "where p.status = edu.sst.independentmakersmarketplace.entity.ProductStatus.PUBLISHED " +
            "and (:category is null or lower(tag) = :category) and (:minPrice is null or p.price >= :minPrice) " +
            "and (:maxPrice is null or p.price <= :maxPrice)",
            countQuery = "select count(distinct p) from Product p left join p.categoryTags tag " +
            "where p.status = edu.sst.independentmakersmarketplace.entity.ProductStatus.PUBLISHED " +
            "and (:category is null or lower(tag) = :category) and (:minPrice is null or p.price >= :minPrice) " +
            "and (:maxPrice is null or p.price <= :maxPrice)")
    Page<Product> findVisibleByFilters(@Param("category") String category,
                                       @Param("minPrice") BigDecimal minPrice,
                                       @Param("maxPrice") BigDecimal maxPrice, Pageable pageable);
}

