package com.devsenior.sillon.ia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.devsenior.sillon.compartido.PasarelaException;

import jakarta.validation.Validation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.json.JsonMapper;

class LectorJsonTest {

    record Mensaje(@NotBlank @Size(max = 20) String mensaje) {
    }

    private final LectorJson lector = new LectorJson(JsonMapper.shared(),
            Validation.buildDefaultValidatorFactory().getValidator());

    @Test
    void leeElJsonAunqueTengaTextoAlrededor() {
        assertThat(lector.leer("{\"mensaje\":\"Hola\"}", Mensaje.class).mensaje()).isEqualTo("Hola");
        assertThat(lector.leer("Claro:\n```json\n{\"mensaje\":\"Hola\"}\n```", Mensaje.class).mensaje())
                .isEqualTo("Hola");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Hola", "}{", "{\"mensaje\":", "{\"mensaje\":}", "{}", "{\"mensaje\":\"  \"}",
            "{\"mensaje\":null}", "{\"mensaje\":\"Este mensaje pasa del máximo\"}"})
    void loQueNoSirveResponde502(String texto) {
        assertThatThrownBy(() -> lector.leer(texto, Mensaje.class)).isInstanceOf(PasarelaException.class);
    }
}
