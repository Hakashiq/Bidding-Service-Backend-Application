package com.skillovilla.bidding_service.service;
import com.skillovilla.bidding_service.dto.CreateEventRequest;
import com.skillovilla.bidding_service.dto.EventViewResponse;
import com.skillovilla.bidding_service.dto.PlaceBidRequest;
import com.skillovilla.bidding_service.entity.AuctionEvent;
import com.skillovilla.bidding_service.entity.Bid;
import com.skillovilla.bidding_service.entity.BidHistory;
import com.skillovilla.bidding_service.entity.EventType;
import com.skillovilla.bidding_service.repository.AuctionEventRepository;
import com.skillovilla.bidding_service.repository.BidHistoryRepository;
import com.skillovilla.bidding_service.repository.BidRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BiddingTests {
    @Mock
    private AuctionEventRepository eventRepository;
    @Mock
    private BidRepository bidRepository;
    @Mock
    private BidHistoryRepository historyRepository;
    private BidService bidService;
    private EventViewService eventViewService;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 15, 12, 0);
    private static final Clock CLOCK = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        bidService = new BidService(eventRepository, bidRepository, historyRepository, CLOCK);
        eventViewService = new EventViewService(eventRepository, bidRepository, historyRepository, CLOCK);
    }

    @Test
    void openAuctionShouldSaveEachBidSeparately() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW.plusHours(2));
        when(eventRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(event));
        when(bidRepository.findTopByEvent_IdAndBidderIdOrderBySubmittedAtDescIdDesc(5L, 2L)).thenReturn(Optional.empty());
        when(bidRepository.save(any(Bid.class))).thenAnswer(call -> call.getArgument(0));
        Bid result = bidService.placeOrUpdateBid(5L, 2L, new PlaceBidRequest(5000L));
        assertEquals(5000L, result.getAmount());
        verify(bidRepository).save(any(Bid.class));
        verify(historyRepository, never()).save(any(BidHistory.class));
    }

    @Test
    void openAuctionShouldRejectLowerBid() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW.plusHours(2));
        Bid previousBid = new Bid(event, 2L, 6000L, NOW.minusMinutes(1));
        when(eventRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(event));
        when(bidRepository.findTopByEvent_IdAndBidderIdOrderBySubmittedAtDescIdDesc(5L, 2L)).thenReturn(Optional.of(previousBid));
        assertThrows(IllegalArgumentException.class, () -> bidService.placeOrUpdateBid(5L, 2L, new PlaceBidRequest(5500L)));
        verify(bidRepository, never()).save(any(Bid.class));
    }

    @Test
    void sealedTenderShouldSavePreviousBidInHistory() {
        LocalDateTime previousTime = NOW.minusMinutes(5);
        AuctionEvent event = createEvent(EventType.SEALED_TENDER, NOW.plusHours(2));
        Bid oldBid = new Bid(event, 2L, 9500L, previousTime);
        when(eventRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_IdAndBidderId(3L, 2L)).thenReturn(Optional.of(oldBid));
        when(bidRepository.save(any(Bid.class))).thenAnswer(call -> call.getArgument(0));
        Bid result = bidService.placeOrUpdateBid(3L, 2L, new PlaceBidRequest(8800L));
        assertEquals(8800L, result.getAmount());
        ArgumentCaptor<BidHistory> captor = ArgumentCaptor.forClass(BidHistory.class);
        verify(historyRepository).save(captor.capture());
        BidHistory history = captor.getValue();
        assertEquals(2L, history.getBidderId());
        assertEquals(9500L, history.getPreviousAmount());
        assertEquals(previousTime, history.getPreviousSubmittedAt());
    }

    @Test
    void bidBeforeClosingTimeShouldBeAccepted() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW.plusNanos(1_000_000));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(bidRepository.findTopByEvent_IdAndBidderIdOrderBySubmittedAtDescIdDesc(10L, 2L)).thenReturn(Optional.empty());
        when(bidRepository.save(any(Bid.class))).thenAnswer(call -> call.getArgument(0));
        Bid result = bidService.placeOrUpdateBid(10L, 2L, new PlaceBidRequest(5000L));
        assertEquals(5000L, result.getAmount());
        verify(bidRepository).save(any(Bid.class));
    }

    @Test
    void bidAtClosingTimeShouldBeRejected() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW);
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        assertThrows(IllegalArgumentException.class, () -> bidService.placeOrUpdateBid(10L, 2L, new PlaceBidRequest(5000L)));
        verify(bidRepository, never()).save(any(Bid.class));
    }

    @Test
    void creatorCannotBidOnOwnEvent() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW.plusHours(2));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        assertThrows(IllegalArgumentException.class, () -> bidService.placeOrUpdateBid(10L, 1L, new PlaceBidRequest(5000L)));
        verify(bidRepository, never()).save(any(Bid.class));
    }

    @Test
    void closedSealedTenderShouldSelectLowestBid() {
        AuctionEvent event = createEvent(EventType.SEALED_TENDER, NOW.minusMinutes(1));
        Bid highBid = new Bid(event, 2L, 9500L, NOW.minusHours(2));
        Bid lowBid = new Bid(event, 3L, 8000L, NOW.minusHours(1));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(1L)).thenReturn(List.of(highBid, lowBid));
        EventViewResponse response = eventViewService.viewEvent(1L, 4L);
        assertTrue(response.closed());
        assertEquals(3L, response.winnerBidderId());
        assertEquals(8000L, response.winningAmount());
        assertEquals(2, response.bids().size());
    }

    @Test
    void closedOpenAuctionShouldSelectHighestBid() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW.minusMinutes(1));
        Bid lowBid = new Bid(event, 2L, 5000L, NOW.minusHours(2));
        Bid highBid = new Bid(event, 3L, 9000L, NOW.minusHours(1));
        when(eventRepository.findById(2L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(2L)).thenReturn(List.of(lowBid, highBid));
        EventViewResponse response = eventViewService.viewEvent(2L, 4L);
        assertTrue(response.closed());
        assertEquals(3L, response.winnerBidderId());
        assertEquals(9000L, response.winningAmount());
        assertEquals(2, response.bids().size());
    }

    @Test
    void closedEventWithoutBidsShouldHaveNoWinner() {
        AuctionEvent event = createEvent(EventType.SEALED_TENDER, NOW.minusMinutes(1));
        when(eventRepository.findById(3L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(3L)).thenReturn(List.of());
        EventViewResponse response = eventViewService.viewEvent(3L, 4L);
        assertTrue(response.closed());
        assertTrue(response.bids().isEmpty());
        assertNull(response.winnerBidderId());
        assertNull(response.winningAmount());
        assertTrue(response.bidHistory().isEmpty());
    }

    @Test
    void closedSealedTenderShouldShowBidHistory() {
        AuctionEvent event = createEvent(EventType.SEALED_TENDER, NOW.minusMinutes(1));
        Bid bid = mock(Bid.class);
        when(bid.getId()).thenReturn(101L);
        when(bid.getBidderId()).thenReturn(2L);
        when(bid.getAmount()).thenReturn(8800L);
        when(bid.getSubmittedAt()).thenReturn(NOW.minusHours(1));
        BidHistory history = new BidHistory(101L, 2L, 9500L, NOW.minusHours(2), NOW.minusHours(1));
        when(eventRepository.findById(4L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(4L)).thenReturn(List.of(bid));
        when(historyRepository.findByBidIdInOrderByChangedAtAsc(List.of(101L))).thenReturn(List.of(history));
        EventViewResponse response = eventViewService.viewEvent(4L, 3L);
        assertTrue(response.closed());
        assertEquals(1, response.bids().size());
        assertEquals(1, response.bidHistory().size());
        assertEquals(9500L, response.bidHistory().get(0).previousAmount());
    }

    @Test
    void openSealedTenderShouldShowOnlyOwnBidToBidder() {
        AuctionEvent event = createEvent(EventType.SEALED_TENDER, NOW.plusHours(2));
        Bid myBid = new Bid(event, 2L, 7000L, NOW.minusMinutes(10));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(1L)).thenReturn(List.of(myBid));
        when(bidRepository.findByEvent_IdAndBidderId(1L, 2L)).thenReturn(Optional.of(myBid));
        EventViewResponse response = eventViewService.viewEvent(1L, 2L);
        assertFalse(response.closed());
        assertTrue(response.bids().isEmpty());
        assertNotNull(response.myBid());
        assertEquals(7000L, response.myBid().amount());
        assertNull(response.currentHighestBidderId());
        assertNull(response.winnerBidderId());
    }

    @Test
    void openSealedTenderShouldHideBidsFromNonBidderAndCreator() {
        AuctionEvent event = createEvent(EventType.SEALED_TENDER, NOW.plusHours(2));
        Bid bidderBid = new Bid(event, 2L, 7000L, NOW.minusMinutes(10));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(1L)).thenReturn(List.of(bidderBid));
        when(bidRepository.findByEvent_IdAndBidderId(1L, 3L)).thenReturn(Optional.empty());

        EventViewResponse nonBidderResponse = eventViewService.viewEvent(1L, 3L);
        assertFalse(nonBidderResponse.closed());
        assertTrue(nonBidderResponse.bids().isEmpty());
        assertNull(nonBidderResponse.myBid());

        EventViewResponse creatorResponse = eventViewService.viewEvent(1L, 1L);
        assertFalse(creatorResponse.closed());
        assertTrue(creatorResponse.bids().isEmpty());
        assertNull(creatorResponse.myBid());
    }

    @Test
    void openAuctionShouldShowAllBidsAndHighestBidderWhileOpen() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW.plusHours(2));
        Bid bid1 = new Bid(event, 2L, 4000L, NOW.minusMinutes(20));
        Bid bid2 = new Bid(event, 3L, 6500L, NOW.minusMinutes(10));
        when(eventRepository.findById(2L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(2L)).thenReturn(List.of(bid1, bid2));
        EventViewResponse response = eventViewService.viewEvent(2L, 4L);
        assertFalse(response.closed());
        assertEquals(2, response.bids().size());
        assertEquals(3L, response.currentHighestBidderId());
        assertEquals(6500L, response.currentHighestAmount());
        assertNull(response.winnerBidderId());
    }

    @Test
    void closedSealedTenderShouldBreakTieUsingEarlierSubmissionTime() {
        AuctionEvent event = createEvent(EventType.SEALED_TENDER, NOW.minusMinutes(1));
        Bid earlyBid = new Bid(event, 2L, 8000L, NOW.minusHours(2));
        Bid lateBid = new Bid(event, 3L, 8000L, NOW.minusHours(1));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(1L)).thenReturn(List.of(lateBid, earlyBid));
        EventViewResponse response = eventViewService.viewEvent(1L, 4L);
        assertTrue(response.closed());
        assertEquals(2L, response.winnerBidderId());
        assertEquals(8000L, response.winningAmount());
    }

    @Test
    void closedOpenAuctionShouldBreakTieUsingEarlierSubmissionTime() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW.minusMinutes(1));
        Bid earlyBid = new Bid(event, 2L, 9000L, NOW.minusHours(2));
        Bid lateBid = new Bid(event, 3L, 9000L, NOW.minusHours(1));
        when(eventRepository.findById(2L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(2L)).thenReturn(List.of(lateBid, earlyBid));
        EventViewResponse response = eventViewService.viewEvent(2L, 4L);
        assertTrue(response.closed());
        assertEquals(2L, response.winnerBidderId());
        assertEquals(9000L, response.winningAmount());
    }

    @Test
    void openAuctionWithMultipleBidsFromSameBidderShouldReturnLatestMyBid() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW.plusHours(2));
        Bid earlierBid = new Bid(event, 2L, 4500L, NOW.minusHours(2));
        Bid latestBid = new Bid(event, 2L, 5800L, NOW.minusHours(1));
        Bid higherOtherBid = new Bid(event, 3L, 6200L, NOW.minusMinutes(30));
        when(eventRepository.findById(2L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(2L)).thenReturn(List.of(earlierBid, latestBid, higherOtherBid));

        EventViewResponse response = eventViewService.viewEvent(2L, 2L);

        assertFalse(response.closed());
        assertNotNull(response.myBid());
        assertEquals(5800L, response.myBid().amount());
        assertEquals(3L, response.currentHighestBidderId());
        assertEquals(6200L, response.currentHighestAmount());
        verify(bidRepository, never()).findByEvent_IdAndBidderId(any(), any());
    }

    @Test
    void openAuctionShouldBreakCurrentHighestTieUsingEarlierSubmissionTime() {
        AuctionEvent event = createEvent(EventType.OPEN_AUCTION, NOW.plusHours(2));
        Bid earlyBid = new Bid(event, 2L, 7500L, NOW.minusHours(2));
        Bid lateBid = new Bid(event, 3L, 7500L, NOW.minusHours(1));
        when(eventRepository.findById(2L)).thenReturn(Optional.of(event));
        when(bidRepository.findByEvent_Id(2L)).thenReturn(List.of(lateBid, earlyBid));

        EventViewResponse response = eventViewService.viewEvent(2L, 4L);

        assertFalse(response.closed());
        assertEquals(2L, response.currentHighestBidderId());
        assertEquals(7500L, response.currentHighestAmount());
    }

    @Test
    void createEventShouldUseInjectedClockForCreatedAt() {
        AuctionEventService eventService = new AuctionEventService(eventRepository, CLOCK);
        when(eventRepository.save(any(AuctionEvent.class))).thenAnswer(call -> call.getArgument(0));

        CreateEventRequest request = new CreateEventRequest("Laptop", "Dev laptops", EventType.SEALED_TENDER, NOW.plusDays(1));
        AuctionEvent created = eventService.createEvent(request, 1L);

        assertEquals(NOW, created.getCreatedAt());
    }

    @Test
    void placeBidShouldRejectInvalidEventId() {
        assertThrows(IllegalArgumentException.class, () -> bidService.placeOrUpdateBid(null, 2L, new PlaceBidRequest(5000L)));
        assertThrows(IllegalArgumentException.class, () -> bidService.placeOrUpdateBid(0L, 2L, new PlaceBidRequest(5000L)));
        verify(eventRepository, never()).findByIdForUpdate(any());
    }

    private AuctionEvent createEvent(EventType type, LocalDateTime closingTime) {
        return new AuctionEvent("Test Event", "Testing auction behaviour", type, 1L, closingTime);
    }
}