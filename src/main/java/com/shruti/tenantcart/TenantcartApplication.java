package com.shruti.tenantcart;

import jakarta.persistence.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@SpringBootApplication
public class TenantcartApplication {
    public static void main(String[] args) {
        SpringApplication.run(TenantcartApplication.class, args);
    }
}

@Entity
class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String tenantId;
    public String name;
    public int stock;

    @Version
    public Long version;
}

interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByTenantId(String tenantId);
    Product findByIdAndTenantId(Long id, String tenantId);
}

@RestController
@RequestMapping("/api/products")
class StoreController {
    private final ProductRepository repo;

    public StoreController(ProductRepository repo) {
        this.repo = repo;
    }

    @PostMapping
    public Product addProduct(@RequestHeader("X-Tenant-ID") String tenantId, @RequestBody Product p) {
        p.tenantId = tenantId;
        return repo.save(p);
    }

    @GetMapping
    public List<Product> getProducts(@RequestHeader("X-Tenant-ID") String tenantId) {
        return repo.findByTenantId(tenantId);
    }

    @PostMapping("/{id}/order")
    @Transactional
    public ResponseEntity<String> placeOrder(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable Long id,
            @RequestParam int qty) {
        Product p = repo.findByIdAndTenantId(id, tenantId);
        if (p == null) return ResponseEntity.notFound().build();
        if (p.stock < qty) return ResponseEntity.badRequest().body("Insufficient stock");

        p.stock -= qty;
        repo.save(p);
        return ResponseEntity.ok("Order placed! Remaining stock: " + p.stock);
    }
}

