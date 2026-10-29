package com.skillovilla.bidding_service.dto;
import com.skillovilla.bidding_service.entity.EventType;
import java.time.LocalDateTime;

public record MyBidResponse(Long bidId, Long eventId, String eventTitle, EventType eventType, long amount, LocalDateTime submittedAt) {}