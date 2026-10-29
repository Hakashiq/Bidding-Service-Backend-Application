package com.skillovilla.bidding_service.dto;
import com.skillovilla.bidding_service.entity.EventType;
import java.time.LocalDateTime;
import java.util.List;

public record EventViewResponse(
        Long id,
        String title,
        String description,
        EventType type,
        Long creatorId,
        LocalDateTime closingTime,
        boolean closed,
        List<VisibleBid> bids,
        VisibleBid myBid,
        List<VisibleBidHistory> bidHistory,
        Long currentHighestBidderId,
        Long currentHighestAmount,
        Long winnerBidderId,
        Long winningAmount
) {
    public record VisibleBid(Long bidderId, long amount, LocalDateTime submittedAt) {}

    public record VisibleBidHistory(Long bidId, Long bidderId, long previousAmount, LocalDateTime previousSubmittedAt, LocalDateTime changedAt) {}
}
