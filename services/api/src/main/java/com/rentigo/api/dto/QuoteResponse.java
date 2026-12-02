package com.rentigo.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class QuoteResponse {

    private UUID quoteId;
    private UUID vehicleId;
    private Instant startAt;
    private Instant endAt;
    private Instant expiresAt;
    private Long subtotalPaise;
    private Long feesPaise;
    private Long taxPaise;
    private Long discountPaise;
    private Long depositPaise;
    private Long totalPaise;
    private String currency = "INR";
    private List<PriceItemDto> priceItems;

    public QuoteResponse() {}

    public QuoteResponse(UUID quoteId, UUID vehicleId, Instant startAt, Instant endAt,
                         Instant expiresAt, Long subtotalPaise, Long feesPaise, Long taxPaise,
                         Long discountPaise, Long depositPaise, Long totalPaise,
                         String currency, List<PriceItemDto> priceItems) {
        this.quoteId = quoteId;
        this.vehicleId = vehicleId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.expiresAt = expiresAt;
        this.subtotalPaise = subtotalPaise;
        this.feesPaise = feesPaise;
        this.taxPaise = taxPaise;
        this.discountPaise = discountPaise;
        this.depositPaise = depositPaise;
        this.totalPaise = totalPaise;
        this.currency = currency;
        this.priceItems = priceItems;
    }

    public UUID getQuoteId() { return quoteId; }
    public void setQuoteId(UUID quoteId) { this.quoteId = quoteId; }
    public UUID getVehicleId() { return vehicleId; }
    public void setVehicleId(UUID vehicleId) { this.vehicleId = vehicleId; }
    public Instant getStartAt() { return startAt; }
    public void setStartAt(Instant startAt) { this.startAt = startAt; }
    public Instant getEndAt() { return endAt; }
    public void setEndAt(Instant endAt) { this.endAt = endAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Long getSubtotalPaise() { return subtotalPaise; }
    public void setSubtotalPaise(Long subtotalPaise) { this.subtotalPaise = subtotalPaise; }
    public Long getFeesPaise() { return feesPaise; }
    public void setFeesPaise(Long feesPaise) { this.feesPaise = feesPaise; }
    public Long getTaxPaise() { return taxPaise; }
    public void setTaxPaise(Long taxPaise) { this.taxPaise = taxPaise; }
    public Long getDiscountPaise() { return discountPaise; }
    public void setDiscountPaise(Long discountPaise) { this.discountPaise = discountPaise; }
    public Long getDepositPaise() { return depositPaise; }
    public void setDepositPaise(Long depositPaise) { this.depositPaise = depositPaise; }
    public Long getTotalPaise() { return totalPaise; }
    public void setTotalPaise(Long totalPaise) { this.totalPaise = totalPaise; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public List<PriceItemDto> getPriceItems() { return priceItems; }
    public void setPriceItems(List<PriceItemDto> priceItems) { this.priceItems = priceItems; }

    public static class PriceItemDto {
        private String label;
        private Long amountPaise;
        private String itemType;

        public PriceItemDto() {}

        public PriceItemDto(String label, Long amountPaise, String itemType) {
            this.label = label;
            this.amountPaise = amountPaise;
            this.itemType = itemType;
        }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public Long getAmountPaise() { return amountPaise; }
        public void setAmountPaise(Long amountPaise) { this.amountPaise = amountPaise; }
        public String getItemType() { return itemType; }
        public void setItemType(String itemType) { this.itemType = itemType; }
    }
}