package com.skillovilla.bidding_service.exception;

import com.skillovilla.bidding_service.controller.AuctionEventController;
import com.skillovilla.bidding_service.service.AuctionEventService;
import com.skillovilla.bidding_service.service.EventViewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private AuctionEventService eventService;

    @Mock
    private EventViewService eventViewService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AuctionEventController controller = new AuctionEventController(eventService, eventViewService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void missingHeaderShouldReturnBadRequestJson() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Laptop\",\"description\":\"Dev\",\"type\":\"SEALED_TENDER\",\"closingTime\":\"2099-01-01T12:00:00\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Required request header 'X-User-Id' is missing"));
    }

    @Test
    void invalidHeaderTypeShouldReturnBadRequestJson() throws Exception {
        mockMvc.perform(get("/api/events/1")
                        .header("X-User-Id", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'X-User-Id'"));
    }

    @Test
    void malformedJsonBodyShouldReturnBadRequestJson() throws Exception {
        mockMvc.perform(post("/api/events")
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Laptop\",\"type\":\"INVALID_TYPE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed or invalid request body"));
    }

    @Test
    void illegalArgumentWithNullMessageShouldNotThrowNpe() throws Exception {
        when(eventViewService.viewEvent(anyLong(), anyLong())).thenThrow(new IllegalArgumentException());

        mockMvc.perform(get("/api/events/1")
                        .header("X-User-Id", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Bad Request"));
    }
}
