package com.skillovilla.bidding_service.dto;
import com.skillovilla.bidding_service.entity.Bid;
import java.time.LocalDateTime;

public record BidResponse(Long bidId, Long eventId, Long bidderId, long amount, LocalDateTime submittedAt) {
    public static BidResponse from(Bid bid) {
        return new BidResponse(bid.getId(), bid.getEvent().getId(), bid.getBidderId(), bid.getAmount(), bid.getSubmittedAt());
    }
}