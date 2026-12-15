package vn.demo.inventory;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final JdbcTemplate jdbc;
    public InventoryController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping
    public List<Stock> all() {
        return jdbc.query("SELECT product_id, product_name, available_quantity FROM inventory_stock ORDER BY product_id",
                (rs, row) -> new Stock(rs.getLong(1), rs.getString(2), rs.getInt(3)));
    }

    @GetMapping("/{productId}")
    public Stock get(@PathVariable long productId) {
        return jdbc.query("SELECT product_id, product_name, available_quantity FROM inventory_stock WHERE product_id = ?",
                (rs, row) -> new Stock(rs.getLong(1), rs.getString(2), rs.getInt(3)), productId)
            .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong kho"));
    }

    // Atomic conditional update prevents two simultaneous orders from overselling the same stock.
    @PostMapping("/reserve")
    public Stock reserve(@RequestBody StockRequest request) {
        if (request.quantity() < 1 || request.quantity() > 99) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng không hợp lệ");
        int changed = jdbc.update("UPDATE inventory_stock SET available_quantity = available_quantity - ?, updated_at = CURRENT_TIMESTAMP WHERE product_id = ? AND available_quantity >= ?",
                request.quantity(), request.productId(), request.quantity());
        if (changed == 0) {
            boolean exists = Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM inventory_stock WHERE product_id = ?)", Boolean.class, request.productId()));
            if (!exists) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong kho");
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không đủ hàng tồn kho");
        }
        return get(request.productId());
    }

    @PostMapping("/release")
    public Stock release(@RequestBody StockRequest request) {
        if (request.quantity() < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng không hợp lệ");
        int changed = jdbc.update("UPDATE inventory_stock SET available_quantity = available_quantity + ?, updated_at = CURRENT_TIMESTAMP WHERE product_id = ?",
                request.quantity(), request.productId());
        if (changed == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong kho");
        return get(request.productId());
    }

    public record Stock(long productId, String productName, int availableQuantity) {}
    public record StockRequest(long productId, int quantity) {}
}
