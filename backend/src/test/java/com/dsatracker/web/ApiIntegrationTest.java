package com.dsatracker.web;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:apitest;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired MockMvc mvc;

    String token;

    @BeforeEach
    void registerFreshUser() throws Exception {
        String email = "user" + System.nanoTime() + "@example.com";
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Asha\",\"email\":\"" + email + "\",\"password\":\"correct-horse\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.startDate").value("2026-12-16"))
                .andReturn().getResponse().getContentAsString();
        token = JsonPath.read(body, "$.token");
    }

    private String auth() {
        return "Bearer " + token;
    }

    @Test
    void protectedEndpointsNeedAToken() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/roadmap").param("today", "2026-12-16").header("Authorization", "Bearer nonsense"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    void duplicateEmailAndBadLogin() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"email\":\"dup@example.com\",\"password\":\"password1\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"email\":\"DUP@example.com\",\"password\":\"password1\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error", containsString("already exists")));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"dup@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"dup@example.com\",\"password\":\"password1\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void validationErrorsExplainThemselves() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"nope\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.email").exists())
                .andExpect(jsonPath("$.fields.password").exists());
    }

    @Test
    void roadmapHas365DaysAndNeedsTheClientDate() throws Exception {
        mvc.perform(get("/api/roadmap").header("Authorization", auth())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("today")));
        mvc.perform(get("/api/roadmap").param("today", "2026-12-18").header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(365)))
                .andExpect(jsonPath("$[0].type").value("question"))
                .andExpect(jsonPath("$[0].question.url").value("https://leetcode.com/problems/two-sum/"))
                .andExpect(jsonPath("$[0].status").value("overdue"))
                .andExpect(jsonPath("$[2].status").value("today"))
                .andExpect(jsonPath("$[3].status").value("upcoming"))
                .andExpect(jsonPath("$[4].type").value("revision"))
                .andExpect(jsonPath("$[4].itemKey").value("R1"))
                .andExpect(jsonPath("$[4].question").value(nullValue()));
    }

    @Test
    void markingDoneAndUndoing() throws Exception {
        mvc.perform(put("/api/progress/Q1").header("Authorization", auth()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"done\":true,\"completedOn\":\"2026-12-16\",\"notes\":\"used modulo\",\"timeMinutes\":12,\"needsRevision\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progress.done").value(true))
                .andExpect(jsonPath("$.progress.completedOn").value("2026-12-16"))
                .andExpect(jsonPath("$.status").value("done"));

        mvc.perform(get("/api/today").param("today", "2026-12-17").header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.focus.itemKey").value("Q2"))
                .andExpect(jsonPath("$.streak.current").value(1))
                .andExpect(jsonPath("$.questionsDone").value(1));

        // Partial update keeps the rest; done=false clears the date but keeps the notes.
        mvc.perform(put("/api/progress/Q1").header("Authorization", auth()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"done\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progress.done").value(false))
                .andExpect(jsonPath("$.progress.completedOn").value(nullValue()))
                .andExpect(jsonPath("$.progress.notes").value("used modulo"))
                .andExpect(jsonPath("$.progress.timeMinutes").value(12));

        mvc.perform(get("/api/stats").param("today", "2026-12-17").header("Authorization", auth()))
                .andExpect(jsonPath("$.totalDone").value(0))
                .andExpect(jsonPath("$.heatmap", anEmptyMap()))
                .andExpect(jsonPath("$.needsRevision", hasSize(1)));
    }

    @Test
    void progressValidation() throws Exception {
        mvc.perform(put("/api/progress/Q999").header("Authorization", auth()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"done\":true,\"completedOn\":\"2026-12-16\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/progress/Q1").header("Authorization", auth()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"done\":true}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error", containsString("completedOn")));
        mvc.perform(put("/api/progress/Q1").header("Authorization", auth()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timeMinutes\":-5}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sundayTodayShowsRevisionDayAndItems() throws Exception {
        mvc.perform(put("/api/progress/Q2").header("Authorization", auth()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"done\":true,\"completedOn\":\"2026-12-17\",\"needsRevision\":true}")).andExpect(status().isOk());
        for (String k : new String[] {"Q1", "Q3", "Q4"}) {
            mvc.perform(put("/api/progress/" + k).header("Authorization", auth()).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"done\":true,\"completedOn\":\"2026-12-18\"}")).andExpect(status().isOk());
        }
        mvc.perform(get("/api/today").param("today", "2026-12-20").header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.focus").value(nullValue()))
                .andExpect(jsonPath("$.revisionDay.itemKey").value("R1"))
                .andExpect(jsonPath("$.revisionItems[0].itemKey").value("Q2"))
                .andExpect(jsonPath("$.revisionItems", hasSize(4)));
    }

    @Test
    void updatingStartDateReshufflesTheRoadmap() throws Exception {
        mvc.perform(put("/api/me").header("Authorization", auth()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Asha K\",\"startDate\":\"2027-01-03\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.startDate").value("2027-01-03"));
        mvc.perform(get("/api/roadmap").param("today", "2027-01-03").header("Authorization", auth()))
                .andExpect(jsonPath("$[0].type").value("revision"))
                .andExpect(jsonPath("$[1].itemKey").value("Q1"));
    }
}
