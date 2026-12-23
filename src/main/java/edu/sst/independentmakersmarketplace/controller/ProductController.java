package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.*;
import edu.sst.independentmakersmarketplace.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/listings")
public class ProductController {
    private final ProductService service;
    public ProductController(ProductService service) { this.service = service; }
    @PostMapping public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductCreateRequest request) {
        ProductResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/listings/" + result.id())).body(result);
    }
    @GetMapping public ProductPageResponse findAll(@RequestParam(required=false) String category,
            @RequestParam(required=false) BigDecimal minPrice, @RequestParam(required=false) BigDecimal maxPrice,
            @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="10") @Min(1) @Max(100) int size) {
        if (category == null && minPrice == null && maxPrice == null) return service.findAll(page, size);
        return service.findAll(category, minPrice, maxPrice, page, size);
    }
    @GetMapping("/{id}") public ProductResponse findById(@PathVariable @Min(1) Long id) { return service.findById(id); }
    @PutMapping("/{id}") public ProductResponse replace(@PathVariable @Min(1) Long id,
            @Valid @RequestBody ProductReplaceRequest request) { return service.replace(id, request); }
    @PatchMapping("/{id}") public ProductResponse patch(@PathVariable @Min(1) Long id,
            @Valid @RequestBody ProductPatchRequest request) { return service.patch(id, request); }
    @GetMapping("/search") public ProductPageResponse searchByTag(@RequestParam @NotBlank @Size(max=40) String tag,
            @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="10") @Min(1) @Max(100) int size) {
        return service.searchByTag(tag, page, size);
    }
    @GetMapping("/by-owner/{ownerId}") public ProductPageResponse findByOwnerId(@PathVariable @Min(1) Long ownerId,
            @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="10") @Min(1) @Max(100) int size) {
        return service.findByOwnerId(ownerId, page, size);
    }
}

