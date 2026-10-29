package com.skillovilla.bidding_service.service;
import com.skillovilla.bidding_service.dto.EventViewResponse;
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
import java.util.Comparator;
import java.util.List;

@Service
public class EventViewService {
    private final AuctionEventRepository eventRepository;
    private final BidRepository bidRepository;
    private final BidHistoryRepository historyRepository;
    private final Clock clock;

    public EventViewService(AuctionEventRepository eventRepository, BidRepository bidRepository, BidHistoryRepository historyRepository, Clock clock) {
        this.eventRepository = eventRepository;
        this.bidRepository = bidRepository;
        this.historyRepository = historyRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public EventViewResponse viewEvent(Long eventId, Long requesterId) {

        AuctionEvent event = eventRepository.findById(eventId).orElseThrow(() -> new IllegalArgumentException("Event not found"));

        boolean closed = !LocalDateTime.now(clock).isBefore(event.getClosingTime());

        List<Bid> allBids = bidRepository.findByEvent_Id(eventId);

        List<EventViewResponse.VisibleBid> visibleBids = List.of();
        EventViewResponse.VisibleBid myBid = null;

        List<EventViewResponse.VisibleBidHistory> visibleHistory = List.of();

        Long currentHighestBidderId = null;
        Long currentHighestAmount = null;
        Long winnerBidderId = null;
        Long winningAmount = null;

        if (event.getType() == EventType.OPEN_AUCTION || closed) visibleBids = allBids.stream().map(this::toVisibleBid).toList();

        if (!closed && requesterId != null) {
            if (event.getType() == EventType.SEALED_TENDER && requesterId.equals(event.getCreatorId())) myBid = null;
            else {
                myBid = bidRepository
                        .findByEvent_IdAndBidderId(eventId, requesterId)
                        .map(this::toVisibleBid)
                        .orElse(null);
            }
        }

        if (!closed && event.getType() == EventType.OPEN_AUCTION) {
            Bid highestBid = allBids.stream().max(Comparator.comparingLong(Bid::getAmount)).orElse(null);

            if (highestBid != null) {
                currentHighestBidderId = highestBid.getBidderId();
                currentHighestAmount = highestBid.getAmount();
            }
        }

        if (closed) {
            List<Long> bidIds = allBids.stream().map(Bid::getId).toList();

            visibleHistory = bidIds.isEmpty() ? List.of() : historyRepository.findByBidIdInOrderByChangedAtAsc(bidIds).stream().map(this::toVisibleHistory).toList();

            Comparator<Bid> winnerComparator = (event.getType() == EventType.OPEN_AUCTION)
                    ? Comparator.comparingLong(Bid::getAmount).reversed().thenComparing(Bid::getSubmittedAt)
                    : Comparator.comparingLong(Bid::getAmount).thenComparing(Bid::getSubmittedAt);

            Bid winningBid = allBids.stream().min(winnerComparator).orElse(null);

            if (winningBid != null) {
                winnerBidderId = winningBid.getBidderId();
                winningAmount = winningBid.getAmount();
            }
        }

        return new EventViewResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getType(),
                event.getCreatorId(),
                event.getClosingTime(),
                closed,
                visibleBids,
                myBid,
                visibleHistory,
                currentHighestBidderId,
                currentHighestAmount,
                winnerBidderId,
                winningAmount
        );
    }

    private EventViewResponse.VisibleBid toVisibleBid(Bid bid) {
        return new EventViewResponse.VisibleBid(bid.getBidderId(), bid.getAmount(), bid.getSubmittedAt());
    }

    private EventViewResponse.VisibleBidHistory toVisibleHistory(BidHistory history) {
        return new EventViewResponse.VisibleBidHistory(history.getBidId(), history.getBidderId(), history.getPreviousAmount(), history.getPreviousSubmittedAt(), history.getChangedAt());
    }
}