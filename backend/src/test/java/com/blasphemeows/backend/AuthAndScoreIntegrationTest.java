package com.blasphemeows.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class AuthAndScoreIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registerLoginSubmitScoreAndLeaderboard() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"catpriest\",\"password\":\"meowmeow\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("catpriest"));

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"catpriest\",\"password\":\"meowmeow\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String token = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(login.getResponse().getContentAsString())
                .get("token")
                .asText();

        mockMvc.perform(post("/api/scores")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":31500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(31500))
                .andExpect(jsonPath("$.username").value("catpriest"));

        mockMvc.perform(post("/api/scores")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(32000));

        mockMvc.perform(get("/api/scores/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].score").value(32000))
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].score").value(32000))
                .andExpect(jsonPath("$[0].username").value("catpriest"));
    }

    @Test
    void gameSavesArePrivateToEachAccountAndCanBeDeleted() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String firstToken = registerAndGetToken("saveuser1" + suffix);
        String secondToken = registerAndGetToken("saveuser2" + suffix);
        String save = "{\"level\":4,\"continueCheckpointRegion\":\"TUTORIAL_HUB\"}";

        mockMvc.perform(put("/api/game-save")
                        .header("Authorization", "Bearer " + firstToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(save))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value(4));

        mockMvc.perform(get("/api/game-save")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.continueCheckpointRegion").value("TUTORIAL_HUB"));

        mockMvc.perform(get("/api/game-save")
                        .header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/game-save")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/game-save")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isNoContent());
    }

    private String registerAndGetToken(String username) throws Exception {
        MvcResult registration = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"meowmeow\"}"))
                .andExpect(status().isOk())
                .andReturn();

        return com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(registration.getResponse().getContentAsString())
                .get("token")
                .asText();
    }
}
