package com.skillovilla.bidding_service.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "auction_events")
public class AuctionEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EventType type;

    @Column(nullable = false)
    private Long creatorId;

    @Column(nullable = false)
    private LocalDateTime closingTime;

    @Column(nullable = false)
    private LocalDateTime createdAt;
    protected AuctionEvent() {}
    public AuctionEvent(String title, String description, EventType type, Long creatorId, LocalDateTime closingTime) {
        this(title, description, type, creatorId, closingTime, LocalDateTime.now());
    }
    public AuctionEvent(String title, String description, EventType type, Long creatorId, LocalDateTime closingTime, LocalDateTime createdAt) {
        this.title = title;
        this.description = description;
        this.type = type;
        this.creatorId = creatorId;
        this.closingTime = closingTime;
        this.createdAt = createdAt;
    }
    public Long getId() {
        return id;
    }
    public String getTitle() {
        return title;
    }
    public String getDescription() {
        return description;
    }
    public EventType getType() {
        return type;
    }
    public Long getCreatorId() {
        return creatorId;
    }
    public LocalDateTime getClosingTime() {
        return closingTime;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}