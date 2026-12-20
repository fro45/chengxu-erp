package com.chengxu.erp.seed;

import com.chengxu.erp.common.Money;
import com.chengxu.erp.domain.DocStatus;
import com.chengxu.erp.domain.InboundOrder;
import com.chengxu.erp.domain.InboundOrderLine;
import com.chengxu.erp.domain.LedgerType;
import com.chengxu.erp.domain.OutboundOrder;
import com.chengxu.erp.domain.OutboundOrderLine;
import com.chengxu.erp.domain.Product;
import com.chengxu.erp.domain.PurchaseOrder;
import com.chengxu.erp.domain.PurchaseOrderLine;
import com.chengxu.erp.domain.PurchaseStatus;
import com.chengxu.erp.domain.Role;
import com.chengxu.erp.domain.Stocktake;
import com.chengxu.erp.domain.StocktakeLine;
import com.chengxu.erp.domain.Supplier;
import com.chengxu.erp.domain.SysUser;
import com.chengxu.erp.domain.Warehouse;
import com.chengxu.erp.repo.InboundOrderRepository;
import com.chengxu.erp.repo.OutboundOrderRepository;
import com.chengxu.erp.repo.ProductRepository;
import com.chengxu.erp.repo.PurchaseOrderRepository;
import com.chengxu.erp.repo.StocktakeRepository;
import com.chengxu.erp.repo.SupplierRepository;
import com.chengxu.erp.repo.SysUserRepository;
import com.chengxu.erp.repo.WarehouseRepository;
import com.chengxu.erp.service.StockService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class DataSeeder implements CommandLineRunner {

    private final SysUserRepository userRepository;
    private final WarehouseRepository warehouseRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final InboundOrderRepository inboundOrderRepository;
    private final OutboundOrderRepository outboundOrderRepository;
    private final StocktakeRepository stocktakeRepository;
    private final StockService stockService;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(SysUserRepository userRepository,
                      WarehouseRepository warehouseRepository,
                      SupplierRepository supplierRepository,
                      ProductRepository productRepository,
                      PurchaseOrderRepository purchaseOrderRepository,
                      InboundOrderRepository inboundOrderRepository,
                      OutboundOrderRepository outboundOrderRepository,
                      StocktakeRepository stocktakeRepository,
                      StockService stockService,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.warehouseRepository = warehouseRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.inboundOrderRepository = inboundOrderRepository;
        this.outboundOrderRepository = outboundOrderRepository;
        this.stocktakeRepository = stocktakeRepository;
        this.stockService = stockService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        seedUsers();
        Warehouse east = warehouse("WH-HD", "华东仓", "上海市浦东新区川杨河路 188 号");
        Warehouse store = warehouse("WH-MD", "门店仓", "上海市徐汇区漕溪北路 45 号一层库房");

        Supplier s1 = supplier("GYS001", "上海锦程商贸有限公司", "王丽娟", "021-58881201", "上海市闵行区申长路 988 号", "办公耗材主力供应商");
        Supplier s2 = supplier("GYS002", "杭州云栖日用品有限公司", "陈浩", "0571-86771220", "杭州市西湖区文一西路 588 号", "清洁与日化");
        Supplier s3 = supplier("GYS003", "苏州恒达包装材料厂", "刘芳", "0512-62883319", "苏州市工业园区星湖街 218 号", "包装耗材");
        Supplier s4 = supplier("GYS004", "宁波海曙食品贸易有限公司", "周宁", "0574-87221008", "宁波市海曙区中山西路 66 号", "休闲食品与冲调");
        Supplier s5 = supplier("GYS005", "南京金陵办公用品有限公司", "赵倩", "025-83301976", "南京市鼓楼区中山北路 200 号", "纸品与文具");
        Supplier s6 = supplier("GYS006", "无锡太湖清洁用品有限公司", "孙伟", "0510-82775541", "无锡市滨湖区太湖大道 168 号", "清洁剂与劳保");

        Map<String, Product> products = new LinkedHashMap<>();
        products.put("SP001", product("SP001", "得力中性笔", "0.5mm 黑色 12支/盒", "盒", "8.50", "12.80", "40"));
        products.put("SP002", product("SP002", "晨光笔记本", "A5 80页 无线装订", "本", "3.20", "6.50", "60"));
        products.put("SP003", product("SP003", "文件夹", "A4 双夹 蓝色", "个", "4.80", "8.90", "30"));
        products.put("SP004", product("SP004", "订书机", "标准型 可订 20页", "台", "12.00", "19.90", "10"));
        products.put("SP005", product("SP005", "透明胶带", "48mm*100m", "卷", "2.60", "4.50", "50"));
        products.put("SP006", product("SP006", "气泡膜", "50cm*50m", "卷", "28.00", "42.00", "12"));
        products.put("SP007", product("SP007", "纸箱", "五层 40*30*25cm", "个", "3.40", "5.80", "80"));
        products.put("SP008", product("SP008", "抽纸", "3层 130抽*6包", "提", "11.50", "16.80", "36"));
        products.put("SP009", product("SP009", "洗衣液", "2kg 薰衣草香", "瓶", "18.90", "29.90", "24"));
        products.put("SP010", product("SP010", "垃圾袋", "45*50cm 加厚 100只", "卷", "6.80", "10.50", "40"));
        products.put("SP011", product("SP011", "矿泉水", "550ml*24瓶", "箱", "22.00", "32.00", "20"));
        products.put("SP012", product("SP012", "速溶咖啡", "1.8g*50条", "盒", "36.00", "52.00", "10"));
        products.put("SP013", product("SP013", "坚果礼盒", "混合坚果 1.2kg", "盒", "68.00", "98.00", "8"));
        products.put("SP014", product("SP014", "一次性纸杯", "250ml 加厚 50只", "包", "4.20", "7.50", "80"));
        products.put("SP015", product("SP015", "A4复印纸", "70g 500张/包", "包", "16.80", "24.00", "50"));
        products.put("SP016", product("SP016", "洗手液", "500ml 抑菌型", "瓶", "9.60", "15.80", "40"));

        LocalDateTime now = LocalDateTime.now();

        PurchaseOrder poDone1 = purchase("CG202612010001", s5, east, PurchaseStatus.COMPLETED,
                "月初纸品补货", "周采", now.minusDays(18), now.minusDays(18));
        addLine(poDone1, products.get("SP015"), "120", "16.80", "120");
        addLine(poDone1, products.get("SP002"), "200", "3.20", "200");
        addLine(poDone1, products.get("SP001"), "80", "8.50", "80");
        purchaseOrderRepository.save(poDone1);
        receiveAll(poDone1, "RK202612020001", "周采协助验收，林仓入库", now.minusDays(17));

        PurchaseOrder poDone2 = purchase("CG202612030001", s2, east, PurchaseStatus.COMPLETED,
                "日化常规补货", "周采", now.minusDays(16), now.minusDays(16));
        addLine(poDone2, products.get("SP008"), "90", "11.50", "90");
        addLine(poDone2, products.get("SP009"), "48", "18.90", "48");
        addLine(poDone2, products.get("SP010"), "70", "6.80", "70");
        addLine(poDone2, products.get("SP016"), "36", "9.60", "36");
        purchaseOrderRepository.save(poDone2);
        receiveAll(poDone2, "RK202612040001", "整单到货", now.minusDays(15));

        PurchaseOrder poDone3 = purchase("CG202612050001", s3, east, PurchaseStatus.COMPLETED,
                "包装耗材备货", "周采", now.minusDays(14), now.minusDays(14));
        addLine(poDone3, products.get("SP005"), "100", "2.60", "100");
        addLine(poDone3, products.get("SP006"), "24", "28.00", "24");
        addLine(poDone3, products.get("SP007"), "160", "3.40", "160");
        purchaseOrderRepository.save(poDone3);
        receiveAll(poDone3, "RK202612060001", "纸箱分两托盘入库", now.minusDays(13));

        PurchaseOrder poDone4 = purchase("CG202612070001", s4, store, PurchaseStatus.COMPLETED,
                "门店食品饮料补货", "周采", now.minusDays(12), now.minusDays(12));
        addLine(poDone4, products.get("SP011"), "40", "22.00", "40");
        addLine(poDone4, products.get("SP012"), "18", "36.00", "18");
        addLine(poDone4, products.get("SP013"), "12", "68.00", "12");
        purchaseOrderRepository.save(poDone4);
        receiveAll(poDone4, "RK202612080001", "门店仓收货", now.minusDays(11));

        PurchaseOrder poDone5 = purchase("CG202612080001", s1, store, PurchaseStatus.COMPLETED,
                "门店办公与纸杯", "周采", now.minusDays(11), now.minusDays(11));
        addLine(poDone5, products.get("SP003"), "40", "4.80", "40");
        addLine(poDone5, products.get("SP004"), "16", "12.00", "16");
        addLine(poDone5, products.get("SP014"), "50", "4.20", "50");
        purchaseOrderRepository.save(poDone5);
        receiveAll(poDone5, "RK202612090001", "门店仓收货", now.minusDays(10));

        outbound("CK202612100001", east, "上海瑞丰便利店", "周采开单，林仓发货", now.minusDays(9),
                line(products.get("SP001"), "18"),
                line(products.get("SP002"), "40"),
                line(products.get("SP008"), "12"));
        outbound("CK202612110001", east, "杭州青禾商贸", "整箱出库", now.minusDays(8),
                line(products.get("SP005"), "20"),
                line(products.get("SP007"), "30"),
                line(products.get("SP009"), "8"));
        outbound("CK202612120001", store, "徐汇社区团购点", "社区团购配送", now.minusDays(7),
                line(products.get("SP011"), "10"),
                line(products.get("SP012"), "4"),
                line(products.get("SP014"), "22"));
        outbound("CK202612140001", east, "苏州邻里超市", "纸品与清洁用品", now.minusDays(5),
                line(products.get("SP015"), "78"),
                line(products.get("SP016"), "18"),
                line(products.get("SP010"), "16"));
        outbound("CK202612180001", store, "漕溪路写字楼前台", "会议物资", now.minusDays(2),
                line(products.get("SP003"), "8"),
                line(products.get("SP013"), "3"),
                line(products.get("SP004"), "2"));

        stocktake(east, products.get("SP006"), "PD202612150001", "月末抽盘气泡膜", now.minusDays(4));

        PurchaseOrder poPartial = purchase("CG202612160001", s6, east, PurchaseStatus.PARTIAL,
                "清洁用品分批到货", "周采", now.minusDays(3), now.minusDays(3));
        addLine(poPartial, products.get("SP009"), "30", "18.90", "12");
        addLine(poPartial, products.get("SP016"), "40", "9.60", "10");
        purchaseOrderRepository.save(poPartial);
        receivePartial(poPartial, "RK202612170001", "首批到货，余量待补", now.minusDays(2));

        PurchaseOrder poSubmitted = purchase("CG202612190001", s1, east, PurchaseStatus.SUBMITTED,
                "办公耗材待入库", "周采", now.minusDays(1), now.minusDays(1));
        addLine(poSubmitted, products.get("SP001"), "60", "8.50", "0");
        addLine(poSubmitted, products.get("SP003"), "50", "4.80", "0");
        addLine(poSubmitted, products.get("SP014"), "40", "4.20", "0");
        purchaseOrderRepository.save(poSubmitted);

        PurchaseOrder poSubmitted2 = purchase("CG202612190002", s4, store, PurchaseStatus.SUBMITTED,
                "门店饮料待收货", "周采", now.minusHours(20), now.minusHours(20));
        addLine(poSubmitted2, products.get("SP011"), "24", "22.00", "0");
        addLine(poSubmitted2, products.get("SP012"), "10", "36.00", "0");
        purchaseOrderRepository.save(poSubmitted2);

        PurchaseOrder poDraft = purchase("CG202612200001", s5, east, PurchaseStatus.DRAFT,
                "下周纸品计划，尚未提交", "周采", now.minusHours(3), null);
        addLine(poDraft, products.get("SP015"), "80", "16.80", "0");
        addLine(poDraft, products.get("SP002"), "100", "3.20", "0");
        purchaseOrderRepository.save(poDraft);

        PurchaseOrder poCancel = purchase("CG202612130001", s3, east, PurchaseStatus.CANCELLED,
                "供应商交期延误，已取消", "周采", now.minusDays(6), now.minusDays(6));
        addLine(poCancel, products.get("SP006"), "10", "28.00", "0");
        purchaseOrderRepository.save(poCancel);

        PurchaseOrder todayPo = purchase("CG" + today() + "0002", s3, east, PurchaseStatus.COMPLETED,
                "当日胶带补货", "周采", LocalDateTime.now().minusHours(5), LocalDateTime.now().minusHours(5));
        addLine(todayPo, products.get("SP005"), "20", "2.60", "20");
        purchaseOrderRepository.save(todayPo);
        receiveAll(todayPo, "RK" + today() + "0001", "当日到货入库", LocalDateTime.now().minusHours(4));

        outbound("CK" + today() + "0001", store, "附近写字楼茶水间", "当日例行补货",
                LocalDateTime.now().minusHours(2),
                line(products.get("SP011"), "2"),
                line(products.get("SP012"), "1"));

        createMissingStocks(east, products);
        createMissingStocks(store, products);
    }

    private String today() {
        return java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE);
    }

    private void createMissingStocks(Warehouse warehouse, Map<String, Product> products) {
        for (Product product : products.values()) {
            BigDecimal current = stockService.currentQty(warehouse.getId(), product.getId());
            stockService.adjustTo(warehouse.getId(), product.getId(), current, "QC" + warehouse.getCode(), "初始化库存账面");
        }
    }

    private void seedUsers() {
        user("admin", "Admin@2026", "陈澄", Role.ADMIN);
        user("buyer", "Buyer@2026", "周采", Role.BUYER);
        user("keeper", "Keeper@2026", "林仓", Role.KEEPER);
    }

    private void user(String username, String password, String displayName, Role role) {
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setDisplayName(displayName);
        user.setRole(role);
        user.setEnabled(true);
        userRepository.save(user);
    }

    private Warehouse warehouse(String code, String name, String address) {
        Warehouse warehouse = new Warehouse();
        warehouse.setCode(code);
        warehouse.setName(name);
        warehouse.setAddress(address);
        warehouse.setEnabled(true);
        return warehouseRepository.save(warehouse);
    }

    private Supplier supplier(String code, String name, String contact, String phone, String address, String remark) {
        Supplier supplier = new Supplier();
        supplier.setCode(code);
        supplier.setName(name);
        supplier.setContact(contact);
        supplier.setPhone(phone);
        supplier.setAddress(address);
        supplier.setRemark(remark);
        supplier.setEnabled(true);
        return supplierRepository.save(supplier);
    }

    private Product product(String code, String name, String spec, String unit,
                            String purchasePrice, String salePrice, String safetyStock) {
        Product product = new Product();
        product.setCode(code);
        product.setName(name);
        product.setSpec(spec);
        product.setUnit(unit);
        product.setPurchasePrice(Money.price(new BigDecimal(purchasePrice)));
        product.setSalePrice(Money.price(new BigDecimal(salePrice)));
        product.setSafetyStock(Money.qty(new BigDecimal(safetyStock)));
        product.setEnabled(true);
        return productRepository.save(product);
    }

    private PurchaseOrder purchase(String orderNo, Supplier supplier, Warehouse warehouse, PurchaseStatus status,
                                   String remark, String createdBy, LocalDateTime createdAt, LocalDateTime submittedAt) {
        PurchaseOrder order = new PurchaseOrder();
        order.setOrderNo(orderNo);
        order.setSupplier(supplier);
        order.setWarehouse(warehouse);
        order.setStatus(status);
        order.setRemark(remark);
        order.setCreatedBy(createdBy);
        order.setCreatedAt(createdAt);
        order.setSubmittedAt(submittedAt);
        order.setTotalAmount(BigDecimal.ZERO);
        return order;
    }

    private void addLine(PurchaseOrder order, Product product, String qty, String price, String received) {
        PurchaseOrderLine line = new PurchaseOrderLine();
        line.setProduct(product);
        line.setQty(Money.qty(new BigDecimal(qty)));
        line.setUnitPrice(Money.price(new BigDecimal(price)));
        line.setAmount(Money.amount(line.getQty(), line.getUnitPrice()));
        line.setReceivedQty(Money.qty(new BigDecimal(received)));
        order.addLine(line);
        order.setTotalAmount(Money.amount(order.getTotalAmount().add(line.getAmount())));
    }

    private void receiveAll(PurchaseOrder order, String inboundNo, String remark, LocalDateTime time) {
        receivePartial(order, inboundNo, remark, time);
    }

    private void receivePartial(PurchaseOrder order, String inboundNo, String remark, LocalDateTime time) {
        InboundOrder inbound = new InboundOrder();
        inbound.setOrderNo(inboundNo);
        inbound.setPurchaseOrder(order);
        inbound.setWarehouse(order.getWarehouse());
        inbound.setStatus(DocStatus.DONE);
        inbound.setRemark(remark);
        inbound.setCreatedBy("林仓");
        inbound.setCreatedAt(time);
        for (PurchaseOrderLine line : order.getLines()) {
            if (line.getReceivedQty().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            InboundOrderLine inboundLine = new InboundOrderLine();
            inboundLine.setPurchaseOrderLine(line);
            inboundLine.setProduct(line.getProduct());
            inboundLine.setQty(line.getReceivedQty());
            inbound.addLine(inboundLine);
            stockService.increase(order.getWarehouse().getId(), line.getProduct().getId(), line.getReceivedQty(),
                    LedgerType.INBOUND, inboundNo, "采购单 " + order.getOrderNo() + " 收货");
        }
        inboundOrderRepository.save(inbound);
    }

    private void outbound(String orderNo, Warehouse warehouse, String customer, String remark, LocalDateTime time,
                          OutboundSeedLine... lines) {
        OutboundOrder order = new OutboundOrder();
        order.setOrderNo(orderNo);
        order.setWarehouse(warehouse);
        order.setCustomerName(customer);
        order.setStatus(DocStatus.DONE);
        order.setRemark(remark);
        order.setCreatedBy("林仓");
        order.setCreatedAt(time);
        BigDecimal total = BigDecimal.ZERO;
        for (OutboundSeedLine seedLine : lines) {
            if (seedLine.qty.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            stockService.decrease(warehouse.getId(), seedLine.product.getId(), seedLine.qty, LedgerType.OUTBOUND,
                    orderNo, "销售出库：" + customer);
            OutboundOrderLine line = new OutboundOrderLine();
            line.setProduct(seedLine.product);
            line.setQty(seedLine.qty);
            line.setUnitPrice(seedLine.product.getSalePrice());
            line.setAmount(Money.amount(seedLine.qty, seedLine.product.getSalePrice()));
            order.addLine(line);
            total = total.add(line.getAmount());
        }
        if (order.getLines().isEmpty()) {
            return;
        }
        order.setTotalAmount(Money.amount(total));
        outboundOrderRepository.save(order);
    }

    private void stocktake(Warehouse warehouse, Product product, String orderNo, String remark, LocalDateTime time) {
        BigDecimal book = stockService.currentQty(warehouse.getId(), product.getId());
        BigDecimal actual = book.subtract(new BigDecimal("1.000"));
        if (actual.compareTo(BigDecimal.ZERO) < 0) {
            actual = BigDecimal.ZERO;
        }
        stockService.adjustTo(warehouse.getId(), product.getId(), actual, orderNo, "盘点调整");
        Stocktake stocktake = new Stocktake();
        stocktake.setOrderNo(orderNo);
        stocktake.setWarehouse(warehouse);
        stocktake.setStatus(DocStatus.DONE);
        stocktake.setRemark(remark);
        stocktake.setCreatedBy("林仓");
        stocktake.setCreatedAt(time);
        StocktakeLine line = new StocktakeLine();
        line.setProduct(product);
        line.setBookQty(book);
        line.setActualQty(Money.qty(actual));
        line.setDiffQty(Money.qty(actual.subtract(book)));
        stocktake.addLine(line);
        stocktakeRepository.save(stocktake);
    }

    private OutboundSeedLine line(Product product, String qty) {
        return new OutboundSeedLine(product, Money.qty(new BigDecimal(qty)));
    }

    private record OutboundSeedLine(Product product, BigDecimal qty) {
    }
}
