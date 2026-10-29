package com.skillovilla.bidding_service.controller;
import com.skillovilla.bidding_service.dto.PlaceBidRequest;
import com.skillovilla.bidding_service.dto.BidResponse;
import com.skillovilla.bidding_service.service.BidService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events/{eventId}/bids")
public class BidController {
    private final BidService bidService;
    public BidController(BidService bidService) {
        this.bidService = bidService;
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BidResponse placeBid(@PathVariable Long eventId, @RequestHeader("X-User-Id") Long bidderId, @Valid @RequestBody PlaceBidRequest request) {
        return BidResponse.from(bidService.placeOrUpdateBid(eventId, bidderId, request));
    }
}