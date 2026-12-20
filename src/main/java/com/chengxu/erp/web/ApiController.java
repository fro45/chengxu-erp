package com.chengxu.erp.web;

import com.chengxu.erp.dto.InboundRequest;
import com.chengxu.erp.dto.OutboundRequest;
import com.chengxu.erp.dto.ProductRequest;
import com.chengxu.erp.dto.PurchaseOrderRequest;
import com.chengxu.erp.dto.StocktakeRequest;
import com.chengxu.erp.dto.SupplierRequest;
import com.chengxu.erp.service.CatalogService;
import com.chengxu.erp.service.DashboardService;
import com.chengxu.erp.service.InboundService;
import com.chengxu.erp.service.InventoryQueryService;
import com.chengxu.erp.service.OutboundService;
import com.chengxu.erp.service.PurchaseService;
import com.chengxu.erp.service.StocktakeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final DashboardService dashboardService;
    private final CatalogService catalogService;
    private final PurchaseService purchaseService;
    private final InboundService inboundService;
    private final OutboundService outboundService;
    private final InventoryQueryService inventoryQueryService;
    private final StocktakeService stocktakeService;

    public ApiController(DashboardService dashboardService,
                         CatalogService catalogService,
                         PurchaseService purchaseService,
                         InboundService inboundService,
                         OutboundService outboundService,
                         InventoryQueryService inventoryQueryService,
                         StocktakeService stocktakeService) {
        this.dashboardService = dashboardService;
        this.catalogService = catalogService;
        this.purchaseService = purchaseService;
        this.inboundService = inboundService;
        this.outboundService = outboundService;
        this.inventoryQueryService = inventoryQueryService;
        this.stocktakeService = stocktakeService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return dashboardService.overview();
    }

    @GetMapping("/warehouses")
    public List<Map<String, Object>> warehouses() {
        return catalogService.listWarehouses();
    }

    @GetMapping("/products")
    public List<Map<String, Object>> products(@RequestParam(required = false) String keyword) {
        return catalogService.listProducts(keyword);
    }

    @PostMapping("/products")
    public Map<String, Object> createProduct(@Valid @RequestBody ProductRequest request) {
        return catalogService.saveProduct(null, request);
    }

    @PutMapping("/products/{id}")
    public Map<String, Object> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return catalogService.saveProduct(id, request);
    }

    @GetMapping("/suppliers")
    public List<Map<String, Object>> suppliers(@RequestParam(required = false) String keyword) {
        return catalogService.listSuppliers(keyword);
    }

    @PostMapping("/suppliers")
    public Map<String, Object> createSupplier(@Valid @RequestBody SupplierRequest request) {
        return catalogService.saveSupplier(null, request);
    }

    @PutMapping("/suppliers/{id}")
    public Map<String, Object> updateSupplier(@PathVariable Long id, @Valid @RequestBody SupplierRequest request) {
        return catalogService.saveSupplier(id, request);
    }

    @GetMapping("/purchase-orders")
    public List<Map<String, Object>> purchaseOrders(@RequestParam(required = false) String status,
                                                    @RequestParam(required = false) String keyword) {
        return purchaseService.list(status, keyword);
    }

    @GetMapping("/purchase-orders/pending-inbound")
    public List<Map<String, Object>> pendingInbound() {
        return purchaseService.pendingInbound();
    }

    @GetMapping("/purchase-orders/{id}")
    public Map<String, Object> purchaseOrder(@PathVariable Long id) {
        return purchaseService.detail(id);
    }

    @PostMapping("/purchase-orders")
    public Map<String, Object> createPurchaseOrder(@Valid @RequestBody PurchaseOrderRequest request) {
        return purchaseService.create(request);
    }

    @PutMapping("/purchase-orders/{id}")
    public Map<String, Object> updatePurchaseOrder(@PathVariable Long id,
                                                   @Valid @RequestBody PurchaseOrderRequest request) {
        return purchaseService.update(id, request);
    }

    @PostMapping("/purchase-orders/{id}/submit")
    public Map<String, Object> submitPurchaseOrder(@PathVariable Long id) {
        return purchaseService.submit(id);
    }

    @PostMapping("/purchase-orders/{id}/cancel")
    public Map<String, Object> cancelPurchaseOrder(@PathVariable Long id) {
        return purchaseService.cancel(id);
    }

    @GetMapping("/inbounds")
    public List<Map<String, Object>> inbounds() {
        return inboundService.list();
    }

    @GetMapping("/inbounds/{id}")
    public Map<String, Object> inbound(@PathVariable Long id) {
        return inboundService.detail(id);
    }

    @PostMapping("/inbounds")
    public Map<String, Object> receive(@Valid @RequestBody InboundRequest request) {
        return inboundService.receive(request);
    }

    @GetMapping("/outbounds")
    public List<Map<String, Object>> outbounds() {
        return outboundService.list();
    }

    @GetMapping("/outbounds/{id}")
    public Map<String, Object> outbound(@PathVariable Long id) {
        return outboundService.detail(id);
    }

    @PostMapping("/outbounds")
    public Map<String, Object> createOutbound(@Valid @RequestBody OutboundRequest request) {
        return outboundService.create(request);
    }

    @GetMapping("/stocks")
    public List<Map<String, Object>> stocks(@RequestParam(required = false) Long warehouseId,
                                            @RequestParam(required = false) Long productId,
                                            @RequestParam(defaultValue = "false") boolean lowOnly) {
        return inventoryQueryService.stocks(warehouseId, productId, lowOnly);
    }

    @GetMapping("/ledgers")
    public List<Map<String, Object>> ledgers(@RequestParam(required = false) Long warehouseId,
                                             @RequestParam(required = false) Long productId,
                                             @RequestParam(required = false) String type) {
        return inventoryQueryService.ledgers(warehouseId, productId, type);
    }

    @GetMapping("/stocktakes")
    public List<Map<String, Object>> stocktakes() {
        return stocktakeService.list();
    }

    @GetMapping("/stocktakes/{id}")
    public Map<String, Object> stocktake(@PathVariable Long id) {
        return stocktakeService.detail(id);
    }

    @PostMapping("/stocktakes")
    public Map<String, Object> confirmStocktake(@Valid @RequestBody StocktakeRequest request) {
        return stocktakeService.confirm(request);
    }
}
