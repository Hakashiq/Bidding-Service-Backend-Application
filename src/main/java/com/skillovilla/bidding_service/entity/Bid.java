package com.skillovilla.bidding_service.entity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bids")
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private AuctionEvent event;

    @Column(nullable = false)
    private Long bidderId;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false)
    private LocalDateTime submittedAt;

    protected Bid() {}
    public Bid(AuctionEvent event, Long bidderId, long amount, LocalDateTime submittedAt) {
        this.event = event;
        this.bidderId = bidderId;
        this.amount = amount;
        this.submittedAt = submittedAt;
    }

    public Long getId() {
        return id;
    }

    @JsonIgnore
    public AuctionEvent getEvent() {
        return event;
    }

    public Long getBidderId() {
        return bidderId;
    }

    public long getAmount() {
        return amount;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void updateAmount(long amount, LocalDateTime submittedAt) {
        this.amount = amount;
        this.submittedAt = submittedAt;
    }
}