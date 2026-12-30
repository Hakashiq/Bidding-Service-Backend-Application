package com.skillovilla.bidding_service.service;
import com.skillovilla.bidding_service.dto.PlaceBidRequest;
import com.skillovilla.bidding_service.entity.AuctionEvent;
import com.skillovilla.bidding_service.entity.Bid;
import com.skillovilla.bidding_service.entity.BidHistory;
import com.skillovilla.bidding_service.entity.EventType;
import com.skillovilla.bidding_service.repository.AuctionEventRepository;
import com.skillovilla.bidding_service.repository.BidHistoryRepository;
import com.skillovilla.bidding_service.repository.BidRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class BidService {

    private final AuctionEventRepository eventRepository;
    private final BidRepository bidRepository;
    private final BidHistoryRepository historyRepository;
    private final Clock clock;

    public BidService(AuctionEventRepository eventRepository, BidRepository bidRepository, BidHistoryRepository historyRepository, Clock clock) {
        this.eventRepository = eventRepository;
        this.bidRepository = bidRepository;
        this.historyRepository = historyRepository;
        this.clock = clock;
    }

    @Transactional
    public Bid placeOrUpdateBid(Long eventId, Long bidderId, PlaceBidRequest request) {

        if (eventId == null || eventId <= 0) throw new IllegalArgumentException("Event ID must be a positive number");

        if (bidderId == null || bidderId <= 0) throw new IllegalArgumentException("Bidder ID must be a positive number");

        if (request == null || request.amount() == null || request.amount() <= 0) throw new IllegalArgumentException("Bid amount must be greater than zero");

        AuctionEvent event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found"));

        if (event.getCreatorId().equals(bidderId)) throw new IllegalArgumentException("Event creator cannot bid on their own event");

        LocalDateTime now = LocalDateTime.now(clock);

        if (!now.isBefore(event.getClosingTime())) throw new IllegalArgumentException("Bidding is closed for this event");

        if (event.getType() == EventType.SEALED_TENDER) {
            var existingBid = bidRepository.findByEvent_IdAndBidderId(eventId, bidderId);

            if (existingBid.isEmpty()) return bidRepository.save(new Bid(event, bidderId, request.amount(), now));

            Bid bid = existingBid.get();

            historyRepository.save(new BidHistory(bid.getId(), bid.getBidderId(), bid.getAmount(), bid.getSubmittedAt(), now));

            bid.updateAmount(request.amount(), now);
            return bidRepository.save(bid);
        }

        if (event.getType() == EventType.OPEN_AUCTION) {
            var latestBid = bidRepository
                    .findTopByEvent_IdAndBidderIdOrderBySubmittedAtDescIdDesc(eventId, bidderId);

            if (latestBid.isPresent() && request.amount() <= latestBid.get().getAmount())
                throw new IllegalArgumentException("Your new bid must exceed your previous bid");

            return bidRepository.save(new Bid(event, bidderId, request.amount(), now));
        }

        throw new IllegalArgumentException("Unsupported event type");
    }
}