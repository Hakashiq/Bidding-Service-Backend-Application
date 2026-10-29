package com.skillovilla.bidding_service.repository;
import com.skillovilla.bidding_service.entity.AuctionEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;

public interface AuctionEventRepository extends JpaRepository<AuctionEvent, Long> {
    Page<AuctionEvent> findByClosingTimeAfter(LocalDateTime now, Pageable pageable);

    Page<AuctionEvent> findByClosingTimeLessThanEqual(LocalDateTime now, Pageable pageable);
}