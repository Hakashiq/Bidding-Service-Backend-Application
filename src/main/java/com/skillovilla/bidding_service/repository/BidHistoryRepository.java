package com.skillovilla.bidding_service.repository;
import com.skillovilla.bidding_service.entity.BidHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BidHistoryRepository extends JpaRepository<BidHistory, Long> {
    List<BidHistory> findByBidIdOrderByChangedAtAsc(Long bidId);
    List<BidHistory> findByBidIdInOrderByChangedAtAsc(List<Long> bidIds);
}