package com.example.consumer.api;

import com.example.consumer.alerts.AlertService;
import com.example.consumer.storage.LogStorage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConsumerController.class)
class ConsumerControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean LogStorage storage;
    @MockitoBean AlertService alerts;

    @Test
    void validLimitIsAccepted() throws Exception {
        when(storage.find(null, null, 10)).thenReturn(List.of());
        mvc.perform(get("/api/logs").param("limit", "10")).andExpect(status().isOk());
    }

    @Test
    void negativeLimitIsRejected() throws Exception {
        mvc.perform(get("/api/logs").param("limit", "-1")).andExpect(status().isBadRequest());
    }

    @Test
    void hugeLimitIsRejected() throws Exception {
        mvc.perform(get("/api/logs").param("limit", "100000")).andExpect(status().isBadRequest());
    }

    @Test
    void unknownLevelIsRejected() throws Exception {
        mvc.perform(get("/api/logs").param("level", "NOPE")).andExpect(status().isBadRequest());
    }
}
