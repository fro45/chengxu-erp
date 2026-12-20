const MENUS = [
    { id: "dashboard", title: "工作台", desc: "今日经营与库存概况", roles: ["ADMIN", "BUYER", "KEEPER"] },
    { id: "products", title: "商品档案", desc: "维护编码、价格与安全库存", roles: ["ADMIN", "BUYER", "KEEPER"] },
    { id: "suppliers", title: "供应商档案", desc: "采购往来单位", roles: ["ADMIN", "BUYER"] },
    { id: "purchases", title: "采购单", desc: "草稿、提交、取消与入库进度", roles: ["ADMIN", "BUYER"] },
    { id: "inbounds", title: "采购入库", desc: "按采购单收货并增加库存", roles: ["ADMIN", "KEEPER"] },
    { id: "outbounds", title: "销售出库", desc: "按客户发货并扣减库存", roles: ["ADMIN", "KEEPER"] },
    { id: "stocks", title: "库存查询", desc: "按仓库查看本仓结存；预警按全仓合计与安全库存比较", roles: ["ADMIN", "BUYER", "KEEPER"] },
    { id: "ledgers", title: "库存流水", desc: "入库、出库、盘点变动前后数量", roles: ["ADMIN", "KEEPER"] },
    { id: "stocktakes", title: "盘点", desc: "录入实盘数量并调整账面", roles: ["ADMIN", "KEEPER"] }
];

const state = {
    user: null,
    page: "dashboard",
    warehouses: [],
    products: [],
    suppliers: []
};

const view = document.getElementById("view");

document.getElementById("logoutBtn").addEventListener("click", async () => {
    await api("/api/auth/logout", { method: "POST" });
    location.replace("/login.html");
});

init();

async function init() {
    try {
        state.user = await api("/api/auth/me");
    } catch (err) {
        location.replace("/login.html");
        return;
    }
    document.getElementById("userName").textContent = state.user.displayName;
    document.getElementById("userRole").textContent = state.user.roleLabel;
    renderMenu();
    await refreshLookups();
    const hash = location.hash.replace("#", "");
    const allowed = MENUS.find((item) => item.id === hash && item.roles.includes(state.user.role));
    await openPage(allowed ? allowed.id : firstPage());
}

function firstPage() {
    return MENUS.find((item) => item.roles.includes(state.user.role)).id;
}

function renderMenu() {
    const menu = document.getElementById("menu");
    menu.innerHTML = MENUS.filter((item) => item.roles.includes(state.user.role))
        .map((item) => `<button data-page="${item.id}">${item.title}</button>`)
        .join("");
    menu.querySelectorAll("button").forEach((btn) => {
        btn.addEventListener("click", () => openPage(btn.dataset.page));
    });
}

async function refreshLookups() {
    state.warehouses = await api("/api/warehouses");
    state.products = await api("/api/products");
    if (["ADMIN", "BUYER"].includes(state.user.role)) {
        state.suppliers = await api("/api/suppliers");
    }
}

async function openPage(page) {
    const meta = MENUS.find((item) => item.id === page);
    if (!meta || !meta.roles.includes(state.user.role)) {
        page = firstPage();
    }
    state.page = page;
    location.hash = page;
    const current = MENUS.find((item) => item.id === page);
    document.getElementById("pageTitle").textContent = current.title;
    document.getElementById("pageDesc").textContent = current.desc;
    document.querySelectorAll("#menu button").forEach((btn) => {
        btn.classList.toggle("active", btn.dataset.page === page);
    });
    view.innerHTML = `<div class="panel empty">正在加载...</div>`;
    try {
        await PAGES[page]();
    } catch (err) {
        view.innerHTML = `<div class="panel empty">${escapeHtml(err.message || "加载失败")}</div>`;
    }
}

const PAGES = {
    dashboard: renderDashboard,
    products: renderProducts,
    suppliers: renderSuppliers,
    purchases: renderPurchases,
    inbounds: renderInbounds,
    outbounds: renderOutbounds,
    stocks: renderStocks,
    ledgers: renderLedgers,
    stocktakes: renderStocktakes
};

async function renderDashboard() {
    const data = await api("/api/dashboard");
    view.innerHTML = `
        <div class="cards">
            ${dashCard("库存金额（进价）", "¥ " + money(data.stockAmount), "stocks")}
            ${dashCard("今日入库单", data.todayInboundCount, "inbounds")}
            ${dashCard("今日出库单", data.todayOutboundCount, "outbounds")}
            ${dashCard("待入库采购单", data.pendingInboundCount, "purchases")}
        </div>
        <div class="split">
            <div class="panel">
                <h3>低于安全库存的商品</h3>
                ${tableOrEmpty(data.lowStockItems, ["编码", "商品", "当前库存", "安全库存"], (row) => `
                    <tr>
                        <td>${escapeHtml(row.productCode)}</td>
                        <td>${escapeHtml(row.productName)}</td>
                        <td>${qty(row.totalQty)} ${escapeHtml(row.unit)}</td>
                        <td>${qty(row.safetyStock)} ${escapeHtml(row.unit)}</td>
                    </tr>`)}
            </div>
            <div class="panel">
                <h3>待入库采购单</h3>
                ${tableOrEmpty(data.pendingInboundOrders, ["单号", "供应商", "状态"], (row) => `
                    <tr>
                        <td>${escapeHtml(row.orderNo)}</td>
                        <td>${escapeHtml(row.supplierName)}</td>
                        <td>${statusTag(row.status, row.statusLabel)}</td>
                    </tr>`)}
            </div>
        </div>`;
    document.querySelectorAll("[data-go]").forEach((btn) => {
        btn.onclick = () => openPage(btn.dataset.go);
    });
}

function dashCard(label, value, page) {
    const allowed = MENUS.find((item) => item.id === page && item.roles.includes(state.user.role));
    if (!allowed) {
        return `<div class="card"><span>${label}</span><strong>${value}</strong></div>`;
    }
    return `<button class="card card-link" type="button" data-go="${page}"><span>${label}</span><strong>${value}</strong></button>`;
}

async function renderProducts() {
    const canEdit = state.user.role === "ADMIN";
    view.innerHTML = `
        <div class="panel">
            <div class="toolbar">
                <input id="keyword" class="grow" placeholder="按编码、名称或规格筛选">
                <button class="btn" id="searchBtn">查询</button>
                ${canEdit ? `<button class="btn primary" id="createBtn">新建商品</button>` : ""}
            </div>
            <div id="tableBox"></div>
        </div>`;
    const load = async () => {
        const keyword = document.getElementById("keyword").value.trim();
        const rows = await api("/api/products?keyword=" + encodeURIComponent(keyword));
        document.getElementById("tableBox").innerHTML = tableOrEmpty(rows,
            ["编码", "名称", "规格", "单位", "进价", "售价", "安全库存", "状态", canEdit ? "操作" : ""].filter(Boolean),
            (row) => `<tr>
                <td>${escapeHtml(row.code)}</td>
                <td>${escapeHtml(row.name)}</td>
                <td>${escapeHtml(row.spec || "—")}</td>
                <td>${escapeHtml(row.unit)}</td>
                <td>${money(row.purchasePrice)}</td>
                <td>${money(row.salePrice)}</td>
                <td>${qty(row.safetyStock)}</td>
                <td>${row.enabled ? statusTag("ok", "启用") : statusTag("CANCELLED", "停用")}</td>
                ${canEdit ? `<td><button class="btn" data-edit="${row.id}">编辑</button></td>` : ""}
            </tr>`);
        document.querySelectorAll("[data-edit]").forEach((btn) => {
            btn.addEventListener("click", () => openProductModal(rows.find((item) => String(item.id) === btn.dataset.edit)));
        });
    };
    document.getElementById("searchBtn").onclick = load;
    if (canEdit) document.getElementById("createBtn").onclick = () => openProductModal(null);
    await load();
}

function openProductModal(row) {
    openModal(row ? "编辑商品" : "新建商品", `
        <div class="form-grid">
            <label>商品编码<input id="fCode" value="${escapeAttr(row?.code || "")}"></label>
            <label>商品名称<input id="fName" value="${escapeAttr(row?.name || "")}"></label>
            <label>规格<input id="fSpec" value="${escapeAttr(row?.spec || "")}"></label>
            <label>单位<input id="fUnit" value="${escapeAttr(row?.unit || "")}"></label>
            <label>进价<input id="fPurchase" type="number" step="0.0001" value="${row?.purchasePrice ?? ""}"></label>
            <label>售价<input id="fSale" type="number" step="0.0001" value="${row?.salePrice ?? ""}"></label>
            <label>安全库存<input id="fSafety" type="number" step="0.001" value="${row?.safetyStock ?? ""}"></label>
            <label>状态
                <select id="fEnabled">
                    <option value="true" ${row?.enabled !== false ? "selected" : ""}>启用</option>
                    <option value="false" ${row?.enabled === false ? "selected" : ""}>停用</option>
                </select>
            </label>
        </div>`, async () => {
        const payload = {
            code: val("fCode"),
            name: val("fName"),
            spec: val("fSpec"),
            unit: val("fUnit"),
            purchasePrice: num("fPurchase"),
            salePrice: num("fSale"),
            safetyStock: num("fSafety"),
            enabled: val("fEnabled") === "true"
        };
        if (row) await api("/api/products/" + row.id, { method: "PUT", body: payload });
        else await api("/api/products", { method: "POST", body: payload });
        toast("商品已保存");
        await refreshLookups();
        await renderProducts();
    });
}

async function renderSuppliers() {
    const canEdit = ["ADMIN", "BUYER"].includes(state.user.role);
    view.innerHTML = `
        <div class="panel">
            <div class="toolbar">
                <input id="keyword" class="grow" placeholder="按编码、名称或联系人筛选">
                <button class="btn" id="searchBtn">查询</button>
                ${canEdit ? `<button class="btn primary" id="createBtn">新建供应商</button>` : ""}
            </div>
            <div id="tableBox"></div>
        </div>`;
    const load = async () => {
        const rows = await api("/api/suppliers?keyword=" + encodeURIComponent(document.getElementById("keyword").value.trim()));
        document.getElementById("tableBox").innerHTML = tableOrEmpty(rows,
            ["编码", "名称", "联系人", "电话", "地址", "状态", "操作"],
            (row) => `<tr>
                <td>${escapeHtml(row.code)}</td>
                <td>${escapeHtml(row.name)}</td>
                <td>${escapeHtml(row.contact || "—")}</td>
                <td>${escapeHtml(row.phone || "—")}</td>
                <td>${escapeHtml(row.address || "—")}</td>
                <td>${row.enabled ? statusTag("ok", "启用") : statusTag("CANCELLED", "停用")}</td>
                <td>${canEdit ? `<button class="btn" data-edit="${row.id}">编辑</button>` : "—"}</td>
            </tr>`);
        document.querySelectorAll("[data-edit]").forEach((btn) => {
            btn.addEventListener("click", () => openSupplierModal(rows.find((item) => String(item.id) === btn.dataset.edit)));
        });
    };
    document.getElementById("searchBtn").onclick = load;
    if (canEdit) document.getElementById("createBtn").onclick = () => openSupplierModal(null);
    await load();
}

function openSupplierModal(row) {
    openModal(row ? "编辑供应商" : "新建供应商", `
        <div class="form-grid">
            <label>供应商编码<input id="fCode" value="${escapeAttr(row?.code || "")}"></label>
            <label>供应商名称<input id="fName" value="${escapeAttr(row?.name || "")}"></label>
            <label>联系人<input id="fContact" value="${escapeAttr(row?.contact || "")}"></label>
            <label>电话<input id="fPhone" value="${escapeAttr(row?.phone || "")}"></label>
            <label class="full">地址<input id="fAddress" value="${escapeAttr(row?.address || "")}"></label>
            <label class="full">备注<textarea id="fRemark">${escapeHtml(row?.remark || "")}</textarea></label>
        </div>`, async () => {
        const payload = {
            code: val("fCode"), name: val("fName"), contact: val("fContact"),
            phone: val("fPhone"), address: val("fAddress"), remark: val("fRemark"), enabled: true
        };
        if (row) await api("/api/suppliers/" + row.id, { method: "PUT", body: payload });
        else await api("/api/suppliers", { method: "POST", body: payload });
        toast("供应商已保存");
        await refreshLookups();
        await renderSuppliers();
    });
}

async function renderPurchases() {
    view.innerHTML = `
        <div class="panel">
            <div class="toolbar">
                <input id="keyword" class="grow" placeholder="按单号或供应商筛选">
                <select id="status">
                    <option value="">全部状态</option>
                    <option value="DRAFT">草稿</option>
                    <option value="SUBMITTED">已提交</option>
                    <option value="PARTIAL">部分入库</option>
                    <option value="COMPLETED">已完成</option>
                    <option value="CANCELLED">已取消</option>
                </select>
                <button class="btn" id="searchBtn">查询</button>
                <button class="btn primary" id="createBtn">新建采购单</button>
            </div>
            <div id="tableBox"></div>
        </div>`;
    const load = async () => {
        const params = new URLSearchParams({
            keyword: document.getElementById("keyword").value.trim(),
            status: document.getElementById("status").value
        });
        const rows = await api("/api/purchase-orders?" + params.toString());
        document.getElementById("tableBox").innerHTML = tableOrEmpty(rows,
            ["单号", "供应商", "仓库", "金额", "状态", "制单人", "操作"],
            (row) => `<tr>
                <td>${escapeHtml(row.orderNo)}</td>
                <td>${escapeHtml(row.supplierName)}</td>
                <td>${escapeHtml(row.warehouseName)}</td>
                <td>${money(row.totalAmount)}</td>
                <td>${statusTag(row.status, row.statusLabel)}</td>
                <td>${escapeHtml(row.createdBy)}</td>
                <td class="actions">
                    <button class="btn" data-view="${row.id}">查看</button>
                    ${row.status === "DRAFT" ? `<button class="btn" data-edit="${row.id}">编辑</button>
                    <button class="btn primary" data-submit="${row.id}">提交</button>` : ""}
                    ${row.status === "DRAFT" || row.status === "SUBMITTED" ? `<button class="btn danger" data-cancel="${row.id}">取消</button>` : ""}
                </td>
            </tr>`);
        bindPurchaseActions(rows);
    };
    document.getElementById("searchBtn").onclick = load;
    document.getElementById("createBtn").onclick = () => openPurchaseModal(null);
    await load();
}

function bindPurchaseActions(rows) {
    document.querySelectorAll("[data-view]").forEach((btn) => btn.onclick = async () => {
        const detail = await api("/api/purchase-orders/" + btn.dataset.view);
        showPurchaseDetail(detail);
    });
    document.querySelectorAll("[data-edit]").forEach((btn) => btn.onclick = async () => {
        const detail = await api("/api/purchase-orders/" + btn.dataset.edit);
        openPurchaseModal(detail);
    });
    document.querySelectorAll("[data-submit]").forEach((btn) => btn.onclick = async () => {
        await api("/api/purchase-orders/" + btn.dataset.submit + "/submit", { method: "POST" });
        toast("采购单已提交");
        renderPurchases();
    });
    document.querySelectorAll("[data-cancel]").forEach((btn) => btn.onclick = async () => {
        await api("/api/purchase-orders/" + btn.dataset.cancel + "/cancel", { method: "POST" });
        toast("采购单已取消");
        renderPurchases();
    });
}

function showPurchaseDetail(detail) {
    openModal("采购单 " + detail.orderNo, `
        <div class="detail-list">
            <span class="muted">供应商</span><span>${escapeHtml(detail.supplierName)}</span>
            <span class="muted">仓库</span><span>${escapeHtml(detail.warehouseName)}</span>
            <span class="muted">状态</span><span>${statusTag(detail.status, detail.statusLabel)}</span>
            <span class="muted">金额</span><span>¥ ${money(detail.totalAmount)}</span>
            <span class="muted">备注</span><span>${escapeHtml(detail.remark || "—")}</span>
        </div>
        <div class="table-wrap" style="margin-top:16px">
            <table>
                <thead><tr><th>商品</th><th>数量</th><th>单价</th><th>金额</th><th>已入库</th></tr></thead>
                <tbody>
                    ${detail.lines.map((line) => `<tr>
                        <td>${escapeHtml(line.productName)}</td>
                        <td>${qty(line.qty)} ${escapeHtml(line.unit)}</td>
                        <td>${money(line.unitPrice)}</td>
                        <td>${money(line.amount)}</td>
                        <td>${qty(line.receivedQty)}</td>
                    </tr>`).join("")}
                </tbody>
            </table>
        </div>`, null, "关闭");
}

function openPurchaseModal(detail) {
    const lines = detail?.lines?.length ? detail.lines : [{ productId: "", qty: "", unitPrice: "" }];
    openModal(detail ? "编辑采购单" : "新建采购单", `
        <div class="form-grid">
            <label>供应商<select id="fSupplier">${options(state.suppliers, detail?.supplierId, "name")}</select></label>
            <label>收货仓库<select id="fWarehouse">${options(state.warehouses, detail?.warehouseId, "name")}</select></label>
            <label class="full">备注<textarea id="fRemark">${escapeHtml(detail?.remark || "")}</textarea></label>
        </div>
        <div class="toolbar" style="margin-top:14px">
            <strong>采购明细</strong>
            <button class="btn" type="button" id="addLine">增加一行</button>
        </div>
        <div class="table-wrap">
            <table class="line-table">
                <thead><tr><th>商品</th><th>数量</th><th>单价</th><th></th></tr></thead>
                <tbody id="lineBody">${lines.map(purchaseLineHtml).join("")}</tbody>
            </table>
        </div>`, async () => {
        const payload = {
            supplierId: Number(val("fSupplier")),
            warehouseId: Number(val("fWarehouse")),
            remark: val("fRemark"),
            lines: collectPurchaseLines()
        };
        if (!payload.lines.length) throw new Error("请至少添加一行采购明细");
        payload.lines.forEach((line, index) => {
            if (!line.productId) throw new Error("第 " + (index + 1) + " 行请选择商品");
            if (!line.qty || line.qty <= 0) throw new Error("第 " + (index + 1) + " 行请填写大于 0 的采购数量");
            if (line.unitPrice === "" || line.unitPrice == null || Number.isNaN(line.unitPrice) || line.unitPrice < 0) {
                throw new Error("第 " + (index + 1) + " 行请填写采购单价");
            }
        });
        if (detail) await api("/api/purchase-orders/" + detail.id, { method: "PUT", body: payload });
        else await api("/api/purchase-orders", { method: "POST", body: payload });
        toast("采购单已保存");
        await renderPurchases();
    });
    document.getElementById("addLine").onclick = () => {
        document.getElementById("lineBody").insertAdjacentHTML("beforeend", purchaseLineHtml({}));
        bindRemoveLine();
    };
    bindRemoveLine();
}

function purchaseLineHtml(line) {
    return `<tr>
        <td><select class="line-product">${options(state.products, line.productId, "name")}</select></td>
        <td><input class="line-qty" type="number" step="0.001" value="${line.qty ?? ""}"></td>
        <td><input class="line-price" type="number" step="0.0001" value="${line.unitPrice ?? ""}"></td>
        <td><button class="btn danger remove-line" type="button">删除</button></td>
    </tr>`;
}

function collectPurchaseLines() {
    return [...document.querySelectorAll("#lineBody tr")].map((tr) => {
        const qtyText = tr.querySelector(".line-qty").value.trim();
        const priceText = tr.querySelector(".line-price").value.trim();
        return {
            productId: Number(tr.querySelector(".line-product").value),
            qty: qtyText === "" ? "" : Number(qtyText),
            unitPrice: priceText === "" ? "" : Number(priceText)
        };
    }).filter((line) => line.productId || line.qty !== "" || line.unitPrice !== "");
}

async function renderInbounds() {
    const pending = await api("/api/purchase-orders/pending-inbound");
    const rows = await api("/api/inbounds");
    view.innerHTML = `
        <div class="panel">
            <div class="toolbar">
                <strong>待收货采购单</strong>
            </div>
            ${tableOrEmpty(pending, ["单号", "供应商", "仓库", "状态", "操作"], (row) => `
                <tr>
                    <td>${escapeHtml(row.orderNo)}</td>
                    <td>${escapeHtml(row.supplierName)}</td>
                    <td>${escapeHtml(row.warehouseName)}</td>
                    <td>${statusTag(row.status, row.statusLabel)}</td>
                    <td><button class="btn primary" data-receive="${row.id}">收货入库</button></td>
                </tr>`)}
        </div>
        <div class="panel">
            <h3>入库记录</h3>
            ${tableOrEmpty(rows, ["入库单号", "采购单", "供应商", "仓库", "经办人", "时间", "操作"], (row) => `
                <tr>
                    <td>${escapeHtml(row.orderNo)}</td>
                    <td>${escapeHtml(row.purchaseOrderNo)}</td>
                    <td>${escapeHtml(row.supplierName)}</td>
                    <td>${escapeHtml(row.warehouseName)}</td>
                    <td>${escapeHtml(row.createdBy)}</td>
                    <td>${time(row.createdAt)}</td>
                    <td><button class="btn" data-inbound="${row.id}">查看明细</button></td>
                </tr>`)}
        </div>`;
    document.querySelectorAll("[data-receive]").forEach((btn) => {
        btn.onclick = () => openReceiveModal(pending.find((item) => String(item.id) === btn.dataset.receive));
    });
    document.querySelectorAll("[data-inbound]").forEach((btn) => {
        btn.onclick = async () => {
            const detail = await api("/api/inbounds/" + btn.dataset.inbound);
            openModal("入库单 " + detail.orderNo, `
                <div class="detail-list">
                    <span class="muted">采购单</span><span>${escapeHtml(detail.purchaseOrderNo)}</span>
                    <span class="muted">供应商</span><span>${escapeHtml(detail.supplierName)}</span>
                    <span class="muted">仓库</span><span>${escapeHtml(detail.warehouseName)}</span>
                    <span class="muted">经办人</span><span>${escapeHtml(detail.createdBy)}</span>
                    <span class="muted">时间</span><span>${time(detail.createdAt)}</span>
                    <span class="muted">备注</span><span>${escapeHtml(detail.remark || "—")}</span>
                </div>
                <div class="table-wrap" style="margin-top:16px">
                    <table>
                        <thead><tr><th>编码</th><th>商品</th><th>收货数量</th></tr></thead>
                        <tbody>
                            ${(detail.lines || []).map((line) => `<tr>
                                <td>${escapeHtml(line.productCode)}</td>
                                <td>${escapeHtml(line.productName)}</td>
                                <td>${qty(line.qty)} ${escapeHtml(line.unit)}</td>
                            </tr>`).join("")}
                        </tbody>
                    </table>
                </div>`, null, "关闭");
        };
    });
}

function openReceiveModal(order) {
    openModal("采购收货 " + order.orderNo, `
        <p class="muted">收货仓库：${escapeHtml(order.warehouseName)}。超收将被系统拒绝。</p>
        <div class="table-wrap">
            <table>
                <thead><tr><th>商品</th><th>采购数量</th><th>已入库</th><th>未入库</th><th>本次收货</th></tr></thead>
                <tbody>
                    ${order.lines.map((line) => `<tr>
                        <td>${escapeHtml(line.productName)}</td>
                        <td>${qty(line.qty)}</td>
                        <td>${qty(line.receivedQty)}</td>
                        <td>${qty(line.remainingQty)}</td>
                        <td><input class="recv-qty" data-line="${line.id}" type="number" step="0.001" value="${line.remainingQty}"></td>
                    </tr>`).join("")}
                </tbody>
            </table>
        </div>
        <label class="stack" style="margin-top:12px">备注<textarea id="fRemark"></textarea></label>
    `, async () => {
        const lines = [...document.querySelectorAll(".recv-qty")]
            .map((input) => ({ purchaseOrderLineId: Number(input.dataset.line), qty: Number(input.value) }))
            .filter((line) => line.qty > 0);
        if (!lines.length) throw new Error("请填写本次收货数量");
        await api("/api/inbounds", {
            method: "POST",
            body: { purchaseOrderId: order.id, warehouseId: order.warehouseId, remark: val("fRemark"), lines }
        });
        toast("入库完成，库存已更新");
        await renderInbounds();
    }, "确认入库");
}

async function renderOutbounds() {
    const rows = await api("/api/outbounds");
    view.innerHTML = `
        <div class="panel">
            <div class="toolbar">
                <button class="btn primary" id="createBtn">新建销售出库</button>
            </div>
            ${tableOrEmpty(rows, ["出库单号", "客户", "仓库", "金额", "经办人", "时间", "操作"], (row) => `
                <tr>
                    <td>${escapeHtml(row.orderNo)}</td>
                    <td>${escapeHtml(row.customerName)}</td>
                    <td>${escapeHtml(row.warehouseName)}</td>
                    <td>${money(row.totalAmount)}</td>
                    <td>${escapeHtml(row.createdBy)}</td>
                    <td>${time(row.createdAt)}</td>
                    <td><button class="btn" data-outbound="${row.id}">查看明细</button></td>
                </tr>`)}
        </div>`;
    document.getElementById("createBtn").onclick = openOutboundModal;
    document.querySelectorAll("[data-outbound]").forEach((btn) => {
        btn.onclick = async () => {
            const detail = await api("/api/outbounds/" + btn.dataset.outbound);
            openModal("出库单 " + detail.orderNo, `
                <div class="detail-list">
                    <span class="muted">客户</span><span>${escapeHtml(detail.customerName)}</span>
                    <span class="muted">仓库</span><span>${escapeHtml(detail.warehouseName)}</span>
                    <span class="muted">金额</span><span>¥ ${money(detail.totalAmount)}</span>
                    <span class="muted">经办人</span><span>${escapeHtml(detail.createdBy)}</span>
                    <span class="muted">时间</span><span>${time(detail.createdAt)}</span>
                    <span class="muted">备注</span><span>${escapeHtml(detail.remark || "—")}</span>
                </div>
                <div class="table-wrap" style="margin-top:16px">
                    <table>
                        <thead><tr><th>编码</th><th>商品</th><th>数量</th><th>单价</th><th>金额</th></tr></thead>
                        <tbody>
                            ${(detail.lines || []).map((line) => `<tr>
                                <td>${escapeHtml(line.productCode)}</td>
                                <td>${escapeHtml(line.productName)}</td>
                                <td>${qty(line.qty)} ${escapeHtml(line.unit)}</td>
                                <td>${money(line.unitPrice)}</td>
                                <td>${money(line.amount)}</td>
                            </tr>`).join("")}
                        </tbody>
                    </table>
                </div>`, null, "关闭");
        };
    });
}

function openOutboundModal() {
    openModal("销售出库", `
        <div class="form-grid">
            <label>出库仓库<select id="fWarehouse">${options(state.warehouses, "", "name")}</select></label>
            <label>客户名称<input id="fCustomer" placeholder="请填写客户名称"></label>
            <label class="full">备注<textarea id="fRemark"></textarea></label>
        </div>
        <div class="toolbar" style="margin-top:14px">
            <strong>出库明细</strong>
            <button class="btn" type="button" id="addLine">增加一行</button>
        </div>
        <div class="table-wrap">
            <table class="line-table">
                <thead><tr><th>商品</th><th>数量</th><th></th></tr></thead>
                <tbody id="lineBody">${outboundLineHtml()}</tbody>
            </table>
        </div>`, async () => {
        const payload = {
            warehouseId: Number(val("fWarehouse")),
            customerName: val("fCustomer"),
            remark: val("fRemark"),
            lines: [...document.querySelectorAll("#lineBody tr")].map((tr) => ({
                productId: Number(tr.querySelector(".line-product").value),
                qty: Number(tr.querySelector(".line-qty").value)
            })).filter((line) => line.productId && line.qty)
        };
        if (!payload.customerName) throw new Error("请填写客户名称");
        if (!payload.lines.length) throw new Error("请至少添加一行出库明细");
        await api("/api/outbounds", { method: "POST", body: payload });
        toast("出库成功，库存已扣减");
        await renderOutbounds();
    }, "确认出库");
    document.getElementById("addLine").onclick = () => {
        document.getElementById("lineBody").insertAdjacentHTML("beforeend", outboundLineHtml());
        bindRemoveLine();
    };
    bindRemoveLine();
}

function outboundLineHtml() {
    return `<tr>
        <td><select class="line-product">${options(state.products, "", "name")}</select></td>
        <td><input class="line-qty" type="number" step="0.001"></td>
        <td><button class="btn danger remove-line" type="button">删除</button></td>
    </tr>`;
}

async function renderStocks() {
    view.innerHTML = `
        <div class="panel">
            <div class="toolbar">
                <select id="warehouseId"><option value="">全部仓库</option>${options(state.warehouses, "", "name")}</select>
                <select id="productId"><option value="">全部商品</option>${options(state.products, "", "name")}</select>
                <label style="display:flex;align-items:center;gap:6px"><input id="lowOnly" type="checkbox"> 仅看预警</label>
                <button class="btn" id="searchBtn">查询</button>
            </div>
            <div id="tableBox"></div>
        </div>`;
    const load = async () => {
        const params = new URLSearchParams();
        if (val("warehouseId")) params.set("warehouseId", val("warehouseId"));
        if (val("productId")) params.set("productId", val("productId"));
        params.set("lowOnly", document.getElementById("lowOnly").checked);
        const rows = await api("/api/stocks?" + params.toString());
        document.getElementById("tableBox").innerHTML = tableOrEmpty(rows,
            ["仓库", "编码", "商品", "规格", "本仓结存", "全仓结存", "安全库存", "库存金额", "预警"],
            (row) => `<tr>
                <td>${escapeHtml(row.warehouseName)}</td>
                <td>${escapeHtml(row.productCode)}</td>
                <td>${escapeHtml(row.productName)}</td>
                <td>${escapeHtml(row.spec || "—")}</td>
                <td>${qty(row.quantity)} ${escapeHtml(row.unit)}</td>
                <td>${qty(row.totalQty)} ${escapeHtml(row.unit)}</td>
                <td>${qty(row.safetyStock)}</td>
                <td>${money(row.amount)}</td>
                <td>${row.low ? statusTag("low", "全仓低于安全库存") : statusTag("ok", "正常")}</td>
            </tr>`);
    };
    document.getElementById("searchBtn").onclick = load;
    await load();
}

async function renderLedgers() {
    view.innerHTML = `
        <div class="panel">
            <div class="toolbar">
                <select id="warehouseId"><option value="">全部仓库</option>${options(state.warehouses, "", "name")}</select>
                <select id="productId"><option value="">全部商品</option>${options(state.products, "", "name")}</select>
                <select id="type">
                    <option value="">全部类型</option>
                    <option value="INBOUND">采购入库</option>
                    <option value="OUTBOUND">销售出库</option>
                    <option value="STOCKTAKE">盘点调整</option>
                </select>
                <button class="btn" id="searchBtn">查询</button>
            </div>
            <div id="tableBox"></div>
        </div>`;
    const load = async () => {
        const params = new URLSearchParams();
        if (val("warehouseId")) params.set("warehouseId", val("warehouseId"));
        if (val("productId")) params.set("productId", val("productId"));
        if (val("type")) params.set("type", val("type"));
        const rows = await api("/api/ledgers?" + params.toString());
        document.getElementById("tableBox").innerHTML = tableOrEmpty(rows,
            ["时间", "仓库", "商品", "类型", "单据", "变动", "变动前", "变动后", "经办人"],
            (row) => `<tr>
                <td>${time(row.createdAt)}</td>
                <td>${escapeHtml(row.warehouseName)}</td>
                <td>${escapeHtml(row.productName)}</td>
                <td>${statusTag(row.type, row.typeLabel)}</td>
                <td>${escapeHtml(row.refNo)}</td>
                <td>${qty(row.changeQty)}</td>
                <td>${qty(row.beforeQty)}</td>
                <td>${qty(row.afterQty)}</td>
                <td>${escapeHtml(row.operatorName)}</td>
            </tr>`);
    };
    document.getElementById("searchBtn").onclick = load;
    await load();
}

async function renderStocktakes() {
    const rows = await api("/api/stocktakes");
    view.innerHTML = `
        <div class="panel">
            <div class="toolbar">
                <button class="btn primary" id="createBtn">新建盘点</button>
            </div>
            ${tableOrEmpty(rows, ["盘点单号", "仓库", "经办人", "时间", "操作"], (row) => `
                <tr>
                    <td>${escapeHtml(row.orderNo)}</td>
                    <td>${escapeHtml(row.warehouseName)}</td>
                    <td>${escapeHtml(row.createdBy)}</td>
                    <td>${time(row.createdAt)}</td>
                    <td><button class="btn" data-view="${row.id}">查看盈亏</button></td>
                </tr>`)}
        </div>`;
    document.getElementById("createBtn").onclick = openStocktakeModal;
    document.querySelectorAll("[data-view]").forEach((btn) => btn.onclick = async () => {
        const detail = await api("/api/stocktakes/" + btn.dataset.view);
        openModal("盘点单 " + detail.orderNo, `
            <div class="table-wrap">
                <table>
                    <thead><tr><th>商品</th><th>账面</th><th>实盘</th><th>盈亏</th></tr></thead>
                    <tbody>
                        ${detail.lines.map((line) => `<tr>
                            <td>${escapeHtml(line.productName)}</td>
                            <td>${qty(line.bookQty)}</td>
                            <td>${qty(line.actualQty)}</td>
                            <td>${qty(line.diffQty)}</td>
                        </tr>`).join("")}
                    </tbody>
                </table>
            </div>`, null, "关闭");
    });
}

async function openStocktakeModal() {
    openModal("库存盘点", `
        <div class="form-grid">
            <label>盘点仓库<select id="fWarehouse">${options(state.warehouses, "", "name")}</select></label>
            <label class="full">备注<textarea id="fRemark" placeholder="例如：月末抽盘"></textarea></label>
        </div>
        <div class="toolbar" style="margin-top:14px">
            <button class="btn" type="button" id="loadStock">载入账面库存</button>
        </div>
        <div class="table-wrap">
            <table>
                <thead><tr><th>商品</th><th>账面数量</th><th>实盘数量</th></tr></thead>
                <tbody id="takeBody"><tr><td colspan="3" class="empty">请先选择仓库并载入账面库存</td></tr></tbody>
            </table>
        </div>`, async () => {
        const lines = [...document.querySelectorAll("#takeBody tr[data-product]")].map((tr) => ({
            productId: Number(tr.dataset.product),
            actualQty: Number(tr.querySelector(".actual-qty").value)
        }));
        if (!lines.length) throw new Error("请先载入账面库存并填写实盘数量");
        await api("/api/stocktakes", {
            method: "POST",
            body: { warehouseId: Number(val("fWarehouse")), remark: val("fRemark"), lines }
        });
        toast("盘点完成，库存已按实盘调整");
        await renderStocktakes();
    }, "确认盘点");
    document.getElementById("loadStock").onclick = async () => {
        const warehouseId = val("fWarehouse");
        if (!warehouseId) {
            toast("请选择盘点仓库");
            return;
        }
        const rows = await api("/api/stocks?warehouseId=" + warehouseId);
        document.getElementById("takeBody").innerHTML = rows.map((row) => `
            <tr data-product="${row.productId}">
                <td>${escapeHtml(row.productName)}</td>
                <td>${qty(row.quantity)} ${escapeHtml(row.unit)}</td>
                <td><input class="actual-qty" type="number" step="0.001" value="${row.quantity}"></td>
            </tr>`).join("") || `<tr><td colspan="3" class="empty">该仓库暂无库存记录</td></tr>`;
    };
}

function bindRemoveLine() {
    document.querySelectorAll(".remove-line").forEach((btn) => {
        btn.onclick = () => {
            const body = btn.closest("tbody");
            if (body.querySelectorAll("tr").length > 1) btn.closest("tr").remove();
        };
    });
}

function openModal(title, body, onOk, okText) {
    const root = document.getElementById("modalRoot");
    root.innerHTML = `
        <div class="modal-mask">
            <div class="modal">
                <h3>${escapeHtml(title)}</h3>
                <div>${body}</div>
                <div class="form-error" id="modalError" hidden></div>
                <div class="modal-actions">
                    <button class="btn" id="modalCancel">${onOk ? "取消" : (okText || "关闭")}</button>
                    ${onOk ? `<button class="btn primary" id="modalOk">${okText || "保存"}</button>` : ""}
                </div>
            </div>
        </div>`;
    const close = () => { root.innerHTML = ""; };
    document.getElementById("modalCancel").onclick = close;
    root.querySelector(".modal-mask").addEventListener("click", (event) => {
        if (event.target.classList.contains("modal-mask")) close();
    });
    if (onOk) {
        document.getElementById("modalOk").onclick = async () => {
            const errorBox = document.getElementById("modalError");
            errorBox.hidden = true;
            try {
                await onOk();
                close();
            } catch (err) {
                errorBox.hidden = false;
                errorBox.textContent = err.message || "保存失败";
            }
        };
    }
}

async function api(url, options = {}) {
    const config = {
        credentials: "include",
        headers: { ...(options.body ? { "Content-Type": "application/json" } : {}) },
        method: options.method || "GET"
    };
    if (options.body) config.body = JSON.stringify(options.body);
    const res = await fetch(url, config);
    if (res.status === 401) {
        location.replace("/login.html");
        throw new Error("请先登录");
    }
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.message || "请求失败");
    return data;
}

function tableOrEmpty(rows, headers, renderRow) {
    if (!rows || !rows.length) return `<div class="empty">暂无数据</div>`;
    return `<div class="table-wrap"><table><thead><tr>${headers.map((h) => `<th>${h}</th>`).join("")}</tr></thead>
        <tbody>${rows.map(renderRow).join("")}</tbody></table></div>`;
}

function options(list, selected, labelKey) {
    return (list || []).map((item) =>
        `<option value="${item.id}" ${String(item.id) === String(selected) ? "selected" : ""}>${escapeHtml(item[labelKey])}</option>`
    ).join("");
}

function statusTag(code, label) {
    return `<span class="tag ${escapeAttr(code)}">${escapeHtml(label)}</span>`;
}

function money(value) {
    return Number(value || 0).toLocaleString("zh-CN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function qty(value) {
    return Number(value || 0).toLocaleString("zh-CN", { maximumFractionDigits: 3 });
}

function time(value) {
    if (!value) return "—";
    return String(value).replace("T", " ").slice(0, 19);
}

function val(id) {
    return document.getElementById(id).value.trim();
}

function num(id) {
    return Number(val(id));
}

function toast(message) {
    const box = document.getElementById("toast");
    box.hidden = false;
    box.textContent = message;
    setTimeout(() => { box.hidden = true; }, 2200);
}

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, (ch) => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    }[ch]));
}

function escapeAttr(value) {
    return escapeHtml(value);
}
