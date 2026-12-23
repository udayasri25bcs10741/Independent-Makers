package edu.sst.independentmakersmarketplace.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.independentmakersmarketplace.dto.*;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.service.ProductService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/listings")
public class ProductController {
    private final ProductService service;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Validator validator;
    public ProductController(ProductService service, Validator validator) {
        this.service = service; this.validator = validator;
    }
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
    @PatchMapping("/{id}") public ProductResponse patch(@PathVariable @Min(1) Long id, @Valid @RequestBody String rawBody) {
        JsonNode body = readBody(rawBody);
        rejectExplicitNulls(body, "name", "description", "categoryTags", "sellerId");
        return service.patch(id, validated(body, ProductPatchRequest.class));
    }
    @GetMapping("/search") public ProductPageResponse searchByTag(@RequestParam @NotBlank @Size(max=40) String tag,
            @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="10") @Min(1) @Max(100) int size) {
        return service.searchByTag(tag, page, size);
    }
    @GetMapping("/by-owner/{ownerId}") public ProductPageResponse findByOwnerId(@PathVariable @Min(1) Long ownerId,
            @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="10") @Min(1) @Max(100) int size) {
        return service.findByOwnerId(ownerId, page, size);
    }
    private <T> T validated(JsonNode body, Class<T> type) {
        if (body == null || !body.isObject()) throw new InvalidRequestException("Request body must be a JSON object");
        final T value;
        try { value = objectMapper.treeToValue(body, type); }
        catch (JsonProcessingException ex) { throw new InvalidRequestException("Request body contains an invalid value type"); }
        Set<ConstraintViolation<T>> violations = validator.validate(value);
        if (!violations.isEmpty()) {
            Map<String, String> errors = new LinkedHashMap<>();
            violations.forEach(v -> errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
            throw new InvalidRequestException("Request validation failed: " + errors);
        }
        return value;
    }
    private JsonNode readBody(String rawBody) {
        try { return objectMapper.readTree(rawBody); }
        catch (JsonProcessingException ex) { throw new InvalidRequestException("Request body is malformed JSON"); }
    }
    private void rejectExplicitNulls(JsonNode body, String... fields) {
        if (body == null || !body.isObject()) throw new InvalidRequestException("Request body must be a JSON object");
        for (String field : fields) if (body.has(field) && body.get(field).isNull())
            throw new InvalidRequestException(field + " must not be null");
    }
}

