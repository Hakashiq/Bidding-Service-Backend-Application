package com.skillovilla.bidding_service.repository;
import com.skillovilla.bidding_service.entity.Bid;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BidRepository extends JpaRepository<Bid, Long> {
    List<Bid> findByEvent_Id(Long eventId);
    List<Bid> findByBidderId(Long bidderId);
    Optional<Bid> findByEvent_IdAndBidderId(Long eventId, Long bidderId);
    Optional<Bid> findTopByEvent_IdAndBidderIdOrderBySubmittedAtDescIdDesc(Long eventId, Long bidderId);
}