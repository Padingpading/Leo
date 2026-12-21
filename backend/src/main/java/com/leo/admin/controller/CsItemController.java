package com.leo.admin.controller;

import com.leo.admin.common.ApiResponse;
import com.leo.admin.common.PageData;
import com.leo.admin.dto.cs.CsItemCreateRequest;
import com.leo.admin.dto.cs.CsItemOut;
import com.leo.admin.dto.cs.CsItemStatsOut;
import com.leo.admin.dto.cs.CsItemUpdateRequest;
import com.leo.admin.dto.cs.CsPriceSyncResultOut;
import com.leo.admin.security.RequirePermission;
import com.leo.admin.service.CsItemPriceSyncService;
import com.leo.admin.service.CsItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/v1/cs-items")
public class CsItemController {

    @Autowired
    private CsItemService csItemService;

    @Autowired
    private CsItemPriceSyncService csItemPriceSyncService;

    @GetMapping
    @RequirePermission("cs:list")
    public ApiResponse<PageData<CsItemOut>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(value = "sort_by", defaultValue = "steam_total") String sortBy,
            @RequestParam(value = "sort_order", defaultValue = "desc") String sortOrder,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(value = "page_size", defaultValue = "20") @Min(1) @Max(200) Integer pageSize
    ) {
        return ApiResponse.ok(csItemService.listItems(keyword, category, sortBy, sortOrder, page, pageSize));
    }

    @GetMapping("/stats")
    @RequirePermission("cs:list")
    public ApiResponse<CsItemStatsOut> stats(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category
    ) {
        return ApiResponse.ok(csItemService.getStats(keyword, category));
    }

    @GetMapping("/{itemId}")
    @RequirePermission("cs:read")
    public ApiResponse<CsItemOut> get(@PathVariable Integer itemId) {
        return ApiResponse.ok(csItemService.getItem(itemId));
    }

    @PostMapping
    @RequirePermission("cs:create")
    public ApiResponse<CsItemOut> create(@Valid @RequestBody CsItemCreateRequest request) {
        return ApiResponse.ok(csItemService.createItem(request), "CS item created");
    }

    @PutMapping("/{itemId}")
    @RequirePermission("cs:update")
    public ApiResponse<CsItemOut> update(
            @PathVariable Integer itemId,
            @Valid @RequestBody CsItemUpdateRequest request
    ) {
        return ApiResponse.ok(csItemService.updateItem(itemId, request), "CS item updated");
    }

    @DeleteMapping("/{itemId}")
    @RequirePermission("cs:delete")
    public ApiResponse<Void> delete(@PathVariable Integer itemId) {
        csItemService.deleteItem(itemId);
        return ApiResponse.ok(null, "CS item deleted");
    }

    @PostMapping("/sync-prices")
    @RequirePermission("cs:update")
    public ApiResponse<CsPriceSyncResultOut> syncPrices() {
        return ApiResponse.ok(csItemPriceSyncService.syncPrices(), "Price sync finished");
    }
}
