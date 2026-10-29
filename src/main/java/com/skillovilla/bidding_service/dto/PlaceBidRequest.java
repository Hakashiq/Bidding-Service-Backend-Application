package com.skillovilla.bidding_service.dto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PlaceBidRequest(@NotNull @Min(1) Long amount) {}