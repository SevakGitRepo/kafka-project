package com.example.producer.api;

import com.example.producer.model.SendResultResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LogController.class)
class LogControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean LogProducerService producer;

    private void stubSend() {
        when(producer.send(any())).thenAnswer(inv -> CompletableFuture.completedFuture(
                new SendResultResponse("id", "logs", "svc", 0, 1L)));
    }

    @Test
    void createPublishesValidLog() throws Exception {
        stubSend();
        MvcResult result = mvc.perform(post("/api/logs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"service\":\"order-service\",\"level\":\"ERROR\",\"message\":\"DB timeout\"}"))
                .andExpect(request().asyncStarted())
                .andReturn();
        mvc.perform(asyncDispatch(result))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.partition").value(0));
        verify(producer).send(any());
    }

    @Test
    void createRejectsMissingFields() throws Exception {
        mvc.perform(post("/api/logs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"service\":\"\",\"message\":\"x\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(producer);
    }

    @Test
    void generateSendsRequestedCount() throws Exception {
        stubSend();
        MvcResult result = mvc.perform(post("/api/logs/generate").param("count", "5"))
                .andExpect(request().asyncStarted())
                .andReturn();
        mvc.perform(asyncDispatch(result))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.length()").value(5));
        verify(producer, times(5)).send(any());
    }

    @Test
    void generateRejectsOutOfRangeCount() throws Exception {
        mvc.perform(post("/api/logs/generate").param("count", "0")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/logs/generate").param("count", "10001")).andExpect(status().isBadRequest());
        verifyNoInteractions(producer);
    }
}
