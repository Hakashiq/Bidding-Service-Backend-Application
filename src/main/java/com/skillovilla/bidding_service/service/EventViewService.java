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
import java.util.Objects;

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

        if (eventId == null || eventId <= 0) throw new IllegalArgumentException("Event ID must be a positive number");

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
            if (event.getType() == EventType.SEALED_TENDER) {
                if (!requesterId.equals(event.getCreatorId())) {
                    myBid = bidRepository
                            .findByEvent_IdAndBidderId(eventId, requesterId)
                            .map(this::toVisibleBid)
                            .orElse(null);
                }
            } else {
                myBid = allBids.stream()
                        .filter(bid -> requesterId.equals(bid.getBidderId()))
                        .max(Comparator.comparing(Bid::getSubmittedAt)
                                .thenComparing(Bid::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                        .map(this::toVisibleBid)
                        .orElse(null);
            }
        }

        Comparator<Bid> openAuctionHighestComparator = Comparator.comparingLong(Bid::getAmount)
                .reversed()
                .thenComparing(Bid::getSubmittedAt)
                .thenComparing(Bid::getId, Comparator.nullsLast(Comparator.naturalOrder()));

        if (!closed && event.getType() == EventType.OPEN_AUCTION) {
            Bid highestBid = allBids.stream().min(openAuctionHighestComparator).orElse(null);

            if (highestBid != null) {
                currentHighestBidderId = highestBid.getBidderId();
                currentHighestAmount = highestBid.getAmount();
            }
        }

        if (closed) {
            List<Long> bidIds = allBids.stream().map(Bid::getId).filter(Objects::nonNull).toList();

            visibleHistory = bidIds.isEmpty() ? List.of() : historyRepository.findByBidIdInOrderByChangedAtAsc(bidIds).stream().map(this::toVisibleHistory).toList();

            Comparator<Bid> winnerComparator = (event.getType() == EventType.OPEN_AUCTION)
                    ? openAuctionHighestComparator
                    : Comparator.comparingLong(Bid::getAmount)
                            .thenComparing(Bid::getSubmittedAt)
                            .thenComparing(Bid::getId, Comparator.nullsLast(Comparator.naturalOrder()));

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