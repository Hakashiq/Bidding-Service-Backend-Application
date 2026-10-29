package com.skillovilla.bidding_service.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bid_history")
public class BidHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long bidId;

    @Column(nullable = false)
    private Long bidderId;

    @Column(nullable = false)
    private long previousAmount;

    @Column(nullable = false)
    private LocalDateTime previousSubmittedAt;

    @Column(nullable = false)
    private LocalDateTime changedAt;

    protected BidHistory() {}

    public BidHistory(Long bidId, Long bidderId, long previousAmount, LocalDateTime previousSubmittedAt, LocalDateTime changedAt) {
        this.bidId = bidId;
        this.bidderId = bidderId;
        this.previousAmount = previousAmount;
        this.previousSubmittedAt = previousSubmittedAt;
        this.changedAt = changedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getBidId() {
        return bidId;
    }

    public Long getBidderId() {
        return bidderId;
    }

    public long getPreviousAmount() {
        return previousAmount;
    }

    public LocalDateTime getPreviousSubmittedAt() {
        return previousSubmittedAt;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }
}