package edu.sst.independentmakersmarketplace.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shopping_carts", uniqueConstraints = @UniqueConstraint(name = "uk_cart_shopper", columnNames = "shopper_id"))
public class Cart {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "shopper_id", nullable = false)
    private UserAccount shopper;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CartItem> items = new ArrayList<>();

    protected Cart() { }
    public Cart(UserAccount shopper) { this.shopper = shopper; }
    public Long getId() { return id; }
    public UserAccount getShopper() { return shopper; }
    public List<CartItem> getItems() { return items; }
    public void addItem(CartItem item) { items.add(item); item.setCart(this); }
    public void removeItem(CartItem item) { items.remove(item); item.setCart(null); }
    public void clear() { items.clear(); }
}
