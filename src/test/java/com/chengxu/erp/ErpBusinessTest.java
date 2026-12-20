package com.chengxu.erp;

import com.chengxu.erp.common.ApiException;
import com.chengxu.erp.common.Money;
import com.chengxu.erp.domain.Product;
import com.chengxu.erp.domain.PurchaseOrder;
import com.chengxu.erp.domain.PurchaseStatus;
import com.chengxu.erp.domain.Role;
import com.chengxu.erp.domain.Stock;
import com.chengxu.erp.domain.StockLedger;
import com.chengxu.erp.domain.Supplier;
import com.chengxu.erp.domain.SysUser;
import com.chengxu.erp.domain.Warehouse;
import com.chengxu.erp.dto.InboundLineRequest;
import com.chengxu.erp.dto.InboundRequest;
import com.chengxu.erp.dto.OutboundLineRequest;
import com.chengxu.erp.dto.OutboundRequest;
import com.chengxu.erp.dto.PurchaseLineRequest;
import com.chengxu.erp.dto.PurchaseOrderRequest;
import com.chengxu.erp.dto.StocktakeLineRequest;
import com.chengxu.erp.dto.StocktakeRequest;
import com.chengxu.erp.repo.ProductRepository;
import com.chengxu.erp.repo.PurchaseOrderRepository;
import com.chengxu.erp.repo.StockLedgerRepository;
import com.chengxu.erp.repo.StockRepository;
import com.chengxu.erp.repo.SupplierRepository;
import com.chengxu.erp.repo.SysUserRepository;
import com.chengxu.erp.repo.WarehouseRepository;
import com.chengxu.erp.security.ErpUserDetails;
import com.chengxu.erp.service.InboundService;
import com.chengxu.erp.service.OutboundService;
import com.chengxu.erp.service.PurchaseService;
import com.chengxu.erp.service.StockService;
import com.chengxu.erp.service.StocktakeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ErpBusinessTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private SysUserRepository userRepository;
    @Autowired
    private WarehouseRepository warehouseRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private SupplierRepository supplierRepository;
    @Autowired
    private StockRepository stockRepository;
    @Autowired
    private StockLedgerRepository ledgerRepository;
    @Autowired
    private PurchaseOrderRepository purchaseOrderRepository;
    @Autowired
    private StockService stockService;
    @Autowired
    private PurchaseService purchaseService;
    @Autowired
    private InboundService inboundService;
    @Autowired
    private OutboundService outboundService;
    @Autowired
    private StocktakeService stocktakeService;

    private Warehouse warehouse;
    private Product product;
    private Supplier supplier;

    @BeforeEach
    void setUp() {
        warehouse = warehouseRepository.findByCode("WH-HD").orElseThrow();
        product = productRepository.findByCode("SP001").orElseThrow();
        supplier = supplierRepository.findByCode("GYS001").orElseThrow();
    }

    @Test
    @Transactional
    void inboundIncreasesStockAndWritesLedger() {
        loginAs("keeper");
        BigDecimal before = stockService.currentQty(warehouse.getId(), product.getId());
        PurchaseOrder order = createSubmittedOrder(new BigDecimal("10"), new BigDecimal("8.50"));
        InboundRequest request = inboundRequest(order, new BigDecimal("10"));

        inboundService.receive(request);

        BigDecimal after = stockService.currentQty(warehouse.getId(), product.getId());
        assertEquals(0, before.add(new BigDecimal("10.000")).compareTo(after));
        List<StockLedger> ledgers = ledgerRepository.findByWarehouseIdAndProductIdOrderByIdAsc(
                warehouse.getId(), product.getId());
        StockLedger last = ledgers.get(ledgers.size() - 1);
        assertEquals(0, new BigDecimal("10.000").compareTo(last.getChangeQty()));
        assertEquals(0, before.compareTo(last.getBeforeQty()));
        assertEquals(0, after.compareTo(last.getAfterQty()));
        PurchaseOrder refreshed = purchaseOrderRepository.findDetail(order.getId()).orElseThrow();
        assertEquals(PurchaseStatus.COMPLETED, refreshed.getStatus());
    }

    @Test
    @Transactional
    void outboundRejectsWhenStockInsufficientAndKeepsQuantity() {
        loginAs("keeper");
        BigDecimal before = stockService.currentQty(warehouse.getId(), product.getId());
        OutboundRequest request = new OutboundRequest();
        request.setWarehouseId(warehouse.getId());
        request.setCustomerName("测试客户");
        OutboundLineRequest line = new OutboundLineRequest();
        line.setProductId(product.getId());
        line.setQty(before.add(new BigDecimal("999")));
        request.setLines(List.of(line));

        ApiException ex = assertThrows(ApiException.class, () -> outboundService.create(request));
        assertTrue(ex.getMessage().contains("库存不足"));
        BigDecimal after = stockRepository.findByWarehouseIdAndProductId(warehouse.getId(), product.getId())
                .map(Stock::getQuantity)
                .orElse(BigDecimal.ZERO);
        assertEquals(0, before.compareTo(after));
    }

    @Test
    @Transactional
    void overReceiveIsRejected() {
        loginAs("keeper");
        PurchaseOrder order = createSubmittedOrder(new BigDecimal("5"), new BigDecimal("8.50"));
        BigDecimal before = stockService.currentQty(warehouse.getId(), product.getId());
        InboundRequest request = inboundRequest(order, new BigDecimal("6"));

        ApiException ex = assertThrows(ApiException.class, () -> inboundService.receive(request));
        assertTrue(ex.getMessage().contains("超收"));
        BigDecimal after = stockService.currentQty(warehouse.getId(), product.getId());
        assertEquals(0, before.compareTo(after));
        PurchaseOrder refreshed = purchaseOrderRepository.findDetail(order.getId()).orElseThrow();
        assertEquals(PurchaseStatus.SUBMITTED, refreshed.getStatus());
        assertEquals(0, BigDecimal.ZERO.compareTo(refreshed.getLines().get(0).getReceivedQty()));
    }

    @Test
    @Transactional
    void stocktakeAdjustsToActualQuantity() {
        loginAs("keeper");
        BigDecimal book = stockService.currentQty(warehouse.getId(), product.getId());
        BigDecimal actual = book.subtract(new BigDecimal("2"));
        StocktakeRequest request = new StocktakeRequest();
        request.setWarehouseId(warehouse.getId());
        request.setRemark("测试盘点");
        StocktakeLineRequest line = new StocktakeLineRequest();
        line.setProductId(product.getId());
        line.setActualQty(actual);
        request.setLines(List.of(line));

        stocktakeService.confirm(request);

        BigDecimal after = stockService.currentQty(warehouse.getId(), product.getId());
        assertEquals(0, actual.compareTo(after));
        List<StockLedger> ledgers = ledgerRepository.findByWarehouseIdAndProductIdOrderByIdAsc(
                warehouse.getId(), product.getId());
        StockLedger last = ledgers.get(ledgers.size() - 1);
        assertEquals(0, actual.compareTo(last.getAfterQty()));
        assertEquals(0, book.compareTo(last.getBeforeQty()));
    }

    @Test
    void keeperCannotCreatePurchaseOrder() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"keeper\",\"password\":\"Keeper@2026\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(post("/api/purchase-orders")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "supplierId": %d,
                                  "warehouseId": %d,
                                  "lines": [{"productId": %d, "qty": 1, "unitPrice": 8.50}]
                                }
                                """.formatted(supplier.getId(), warehouse.getId(), product.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("无权执行该操作"));
    }

    @Test
    @Transactional
    void purchaseAmountUsesExactBigDecimal() {
        loginAs("buyer");
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId(supplier.getId());
        request.setWarehouseId(warehouse.getId());
        PurchaseLineRequest line = new PurchaseLineRequest();
        line.setProductId(product.getId());
        line.setQty(new BigDecimal("3"));
        line.setUnitPrice(new BigDecimal("19.99"));
        request.setLines(List.of(line));

        var created = purchaseService.create(request);
        assertEquals(new BigDecimal("59.97"), created.get("totalAmount"));
        assertEquals(new BigDecimal("59.97"), Money.amount(new BigDecimal("3"), new BigDecimal("19.99")));
        assertFalse(created.get("totalAmount").toString().contains("59.970"));
    }

    private PurchaseOrder createSubmittedOrder(BigDecimal qty, BigDecimal price) {
        loginAs("buyer");
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId(supplier.getId());
        request.setWarehouseId(warehouse.getId());
        PurchaseLineRequest line = new PurchaseLineRequest();
        line.setProductId(product.getId());
        line.setQty(qty);
        line.setUnitPrice(price);
        request.setLines(List.of(line));
        var created = purchaseService.create(request);
        Long id = ((Number) created.get("id")).longValue();
        purchaseService.submit(id);
        loginAs("keeper");
        return purchaseOrderRepository.findDetail(id).orElseThrow();
    }

    private InboundRequest inboundRequest(PurchaseOrder order, BigDecimal qty) {
        InboundRequest request = new InboundRequest();
        request.setPurchaseOrderId(order.getId());
        request.setWarehouseId(order.getWarehouse().getId());
        InboundLineRequest line = new InboundLineRequest();
        line.setPurchaseOrderLineId(order.getLines().get(0).getId());
        line.setQty(qty);
        request.setLines(List.of(line));
        return request;
    }

    private void loginAs(String username) {
        SysUser user = userRepository.findByUsername(username).orElseThrow();
        ErpUserDetails details = new ErpUserDetails(user);
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        assertEquals(username.equals("keeper") ? Role.KEEPER : username.equals("buyer") ? Role.BUYER : Role.ADMIN,
                user.getRole());
    }
}
