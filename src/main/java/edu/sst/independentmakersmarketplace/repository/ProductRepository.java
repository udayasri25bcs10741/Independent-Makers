package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query("select distinct p from Product p join p.categoryTags tag where lower(tag) = lower(:tag)")
    List<Product> findDistinctByTag(@Param("tag") String tag);

    List<Product> findByOwner_Id(Long ownerId);
}
