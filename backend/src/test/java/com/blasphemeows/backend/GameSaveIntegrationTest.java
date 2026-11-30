package com.blasphemeows.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.json.JsonMapper;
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
class GameSaveIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/game-save"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/game-save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"level\":1}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/game-save"))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullSavePayloadRoundTripsAndUpdatesPerUser() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String tokenA = registerAndGetToken("cloudA_" + suffix);
        String tokenB = registerAndGetToken("cloudB_" + suffix);

        // New account has no save -> 204 No Content
        mockMvc.perform(get("/api/game-save")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());

        String fullSave = """
                {
                  "level": 5,
                  "currentXP": 320,
                  "attributePoints": 2,
                  "vitality": 14,
                  "strength": 16,
                  "endurance": 12,
                  "dexterity": 11,
                  "equippedWeapon": "GREATSWORD",
                  "unlockedAbilities": ["DASH", "SEISMIC_SLAM"],
                  "completedRegions": ["FORGOTTEN_TEMPLE"],
                  "lastCheckpointId": "ashen_foundry_checkpoint",
                  "lastCheckpointRegion": "ASHEN_FOUNDRY",
                  "respawnX": 90.0,
                  "respawnY": 80.0,
                  "continueCheckpointId": "ashen_foundry_checkpoint",
                  "continueCheckpointRegion": "ASHEN_FOUNDRY",
                  "continueRespawnX": 90.0,
                  "continueRespawnY": 80.0
                }
                """;

        mockMvc.perform(put("/api/game-save")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fullSave))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value(5))
                .andExpect(jsonPath("$.equippedWeapon").value("GREATSWORD"))
                .andExpect(jsonPath("$.unlockedAbilities[0]").value("DASH"))
                .andExpect(jsonPath("$.completedRegions[0]").value("FORGOTTEN_TEMPLE"));

        // User B still has no save (no cross-user exposure)
        mockMvc.perform(get("/api/game-save")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNoContent());

        // User A retrieves full save
        mockMvc.perform(get("/api/game-save")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value(5))
                .andExpect(jsonPath("$.strength").value(16))
                .andExpect(jsonPath("$.continueCheckpointRegion").value("ASHEN_FOUNDRY"));

        // Overwrite save with updated level
        mockMvc.perform(put("/api/game-save")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"level\":7,\"equippedWeapon\":\"SPEAR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value(7));
    }

    @Test
    void nonObjectSavePayloadIsRejected() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String token = registerAndGetToken("badsave_" + suffix);

        mockMvc.perform(put("/api/game-save")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[1,2,3]"))
                .andExpect(status().isBadRequest());
    }

    private String registerAndGetToken(String username) throws Exception {
        MvcResult registration = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"meowmeow\"}"))
                .andExpect(status().isOk())
                .andReturn();

        return JsonMapper.builder().build()
                .readTree(registration.getResponse().getContentAsString())
                .get("token")
                .asText();
    }
}
