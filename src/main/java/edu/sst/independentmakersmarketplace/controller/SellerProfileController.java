package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.*;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/profiles")
public class SellerProfileController {
    private final SellerProfileService service;
    public SellerProfileController(SellerProfileService service) { this.service = service; }
    @PostMapping public ResponseEntity<SellerProfileResponse> create(@Valid @RequestBody SellerProfileCreateRequest request) {
        SellerProfileResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/profiles/" + result.id())).body(result);
    }
    @GetMapping public SellerProfilePageResponse findAll(@RequestParam(defaultValue="0") @Min(0) int page,
            @RequestParam(defaultValue="10") @Min(1) @Max(100) int size) { return service.findAll(page, size); }
    @GetMapping("/{id}") public SellerProfileResponse findById(@PathVariable @Min(1) Long id) { return service.findById(id); }
    @PutMapping("/{id}") public SellerProfileResponse replace(@PathVariable @Min(1) Long id,
            @Valid @RequestBody SellerProfileReplaceRequest request) { return service.replace(id, request); }
    @PatchMapping("/{id}") public SellerProfileResponse patch(@PathVariable @Min(1) Long id,
            @Valid @RequestBody SellerProfilePatchRequest request) { return service.patch(id, request); }
    @GetMapping("/search") public SellerProfilePageResponse searchByTag(@RequestParam @NotBlank @Size(max=40) String tag,
            @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="10") @Min(1) @Max(100) int size) {
        return service.searchByTag(tag, page, size);
    }
}

