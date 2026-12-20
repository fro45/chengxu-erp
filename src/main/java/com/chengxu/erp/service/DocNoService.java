package com.chengxu.erp.service;

import com.chengxu.erp.repo.InboundOrderRepository;
import com.chengxu.erp.repo.OutboundOrderRepository;
import com.chengxu.erp.repo.PurchaseOrderRepository;
import com.chengxu.erp.repo.StocktakeRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class DocNoService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final InboundOrderRepository inboundOrderRepository;
    private final OutboundOrderRepository outboundOrderRepository;
    private final StocktakeRepository stocktakeRepository;

    public DocNoService(PurchaseOrderRepository purchaseOrderRepository,
                        InboundOrderRepository inboundOrderRepository,
                        OutboundOrderRepository outboundOrderRepository,
                        StocktakeRepository stocktakeRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.inboundOrderRepository = inboundOrderRepository;
        this.outboundOrderRepository = outboundOrderRepository;
        this.stocktakeRepository = stocktakeRepository;
    }

    public synchronized String nextPurchaseNo() {
        String prefix = "CG" + LocalDate.now().format(DAY);
        return prefix + String.format("%04d", purchaseOrderRepository.countByOrderNoStartingWith(prefix) + 1);
    }

    public synchronized String nextInboundNo() {
        String prefix = "RK" + LocalDate.now().format(DAY);
        return prefix + String.format("%04d", inboundOrderRepository.countByOrderNoStartingWith(prefix) + 1);
    }

    public synchronized String nextOutboundNo() {
        String prefix = "CK" + LocalDate.now().format(DAY);
        return prefix + String.format("%04d", outboundOrderRepository.countByOrderNoStartingWith(prefix) + 1);
    }

    public synchronized String nextStocktakeNo() {
        String prefix = "PD" + LocalDate.now().format(DAY);
        return prefix + String.format("%04d", stocktakeRepository.countByOrderNoStartingWith(prefix) + 1);
    }
}
