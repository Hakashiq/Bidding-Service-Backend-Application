package com.skillovilla.bidding_service.dto;
import com.skillovilla.bidding_service.entity.EventType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record CreateEventRequest(
        @NotBlank
        @Size(max = 150)
        String title,

        @NotBlank
        @Size(max = 1000)
        String description,

        @NotNull
        EventType type,

        @NotNull
        @Future
        LocalDateTime closingTime
) {}