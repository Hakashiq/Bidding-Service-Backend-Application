package com.skillovilla.bidding_service.service;
import com.skillovilla.bidding_service.dto.CreateEventRequest;
import com.skillovilla.bidding_service.dto.EventStatus;
import com.skillovilla.bidding_service.entity.AuctionEvent;
import com.skillovilla.bidding_service.repository.AuctionEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class AuctionEventService {
    private final AuctionEventRepository eventRepository;
    private final Clock clock;
    public AuctionEventService(AuctionEventRepository eventRepository, Clock clock) {
        this.eventRepository = eventRepository;
        this.clock = clock;
    }

    @Transactional
    public AuctionEvent createEvent(CreateEventRequest request, Long creatorId) {
        if (request == null) throw new IllegalArgumentException("Event request must not be null");

        if (creatorId == null || creatorId <= 0) throw new IllegalArgumentException("Creator ID must be a positive number");

        LocalDateTime now = LocalDateTime.now(clock);
        if (request.closingTime() == null || !request.closingTime().isAfter(now)) throw new IllegalArgumentException("Closing time must be in the future");

        AuctionEvent event = new AuctionEvent(request.title(), request.description(), request.type(), creatorId, request.closingTime(), now);
        return eventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public Page<AuctionEvent> listEvents(EventStatus status, int page, int size) {
        if (page < 0) throw new IllegalArgumentException("Page number cannot be negative");

        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100");

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        LocalDateTime now = LocalDateTime.now(clock);

        if (status == EventStatus.OPEN) return eventRepository.findByClosingTimeAfter(now, pageable);

        if (status == EventStatus.CLOSED) return eventRepository.findByClosingTimeLessThanEqual(now, pageable);

        return eventRepository.findAll(pageable);
    }
}