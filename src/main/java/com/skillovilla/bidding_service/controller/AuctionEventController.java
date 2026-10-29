package com.skillovilla.bidding_service.controller;
import com.skillovilla.bidding_service.dto.CreateEventRequest;
import com.skillovilla.bidding_service.dto.EventStatus;
import com.skillovilla.bidding_service.dto.EventViewResponse;
import com.skillovilla.bidding_service.entity.AuctionEvent;
import com.skillovilla.bidding_service.service.AuctionEventService;
import com.skillovilla.bidding_service.service.EventViewService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class AuctionEventController {
    private final AuctionEventService eventService;
    private final EventViewService eventViewService;
    public AuctionEventController(AuctionEventService eventService, EventViewService eventViewService) {
        this.eventService = eventService;
        this.eventViewService = eventViewService;
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuctionEvent createEvent(@Valid @RequestBody CreateEventRequest request, @RequestHeader("X-User-Id") Long creatorId) {
        return eventService.createEvent(request, creatorId);
    }
    @GetMapping("/{eventId}")
    public EventViewResponse viewEvent(@PathVariable Long eventId, @RequestHeader(value = "X-User-Id", required = false) Long requesterId) {
        return eventViewService.viewEvent(eventId, requesterId);
    }
    @GetMapping
    public Page<AuctionEvent> listEvents(@RequestParam(required = false) EventStatus status, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return eventService.listEvents(status, page, size);
    }
}