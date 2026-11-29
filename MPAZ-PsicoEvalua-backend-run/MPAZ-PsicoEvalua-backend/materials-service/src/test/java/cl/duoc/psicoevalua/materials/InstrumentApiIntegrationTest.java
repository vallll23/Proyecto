package cl.duoc.psicoevalua.materials;

import cl.duoc.psicoevalua.materials.repository.InstrumentRepository;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InstrumentApiIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired InstrumentRepository instruments;
    @Autowired SecretKey jwtSecretKey;

    @BeforeEach
    void cleanDatabase() {
        instruments.deleteAll();
    }

    @Test
    void psychologistCanCreateListAndUpdateMaterial() throws Exception {
        String psychologistToken = signedToken("PSYCHOLOGIST");

        mockMvc.perform(post("/api/v1/materials")
                        .header("Authorization", "Bearer " + psychologistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest("Cuestionario inicial")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Cuestionario inicial"))
                .andExpect(jsonPath("$.status").value("DISPONIBLE"));

        Long id = instruments.findAll().get(0).getId();
        mockMvc.perform(get("/api/v1/materials")
                        .header("Authorization", "Bearer " + signedToken("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Cuestionario inicial"));

        mockMvc.perform(put("/api/v1/materials/" + id)
                        .header("Authorization", "Bearer " + psychologistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest("Cuestionario actualizado")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cuestionario actualizado"));
    }

    @Test
    void studentCannotCreateMaterialAndAnonymousCannotRead() throws Exception {
        mockMvc.perform(post("/api/v1/materials")
                        .header("Authorization", "Bearer " + signedToken("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest("No autorizado")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/materials"))
                .andExpect(status().isUnauthorized());
    }

    private String validRequest(String name) {
        return """
                {
                  "name":"%s",
                  "type":"Cuestionario educativo",
                  "description":"Material de prueba",
                  "ageRange":"1.º a 8.º básico",
                  "timeMinutes":10,
                  "status":"DISPONIBLE",
                  "instructions":"Responde según corresponda.",
                  "scale":["Nunca","A veces","Siempre"],
                  "questions":["¿Te sientes seguro?","¿Pides ayuda?"],
                  "scoreable":true
                }
                """.formatted(name);
    }

    private String signedToken(String role) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("1")
                .issuer("psicoevalua-identity-test")
                .expirationTime(new Date(System.currentTimeMillis() + 300000))
                .claim("role", role)
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims);
        jwt.sign(new MACSigner(jwtSecretKey.getEncoded()));
        return jwt.serialize();
    }
}
