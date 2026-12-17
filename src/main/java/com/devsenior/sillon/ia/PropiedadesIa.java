package com.devsenior.sillon.ia;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "sillon.ia")
public class PropiedadesIa {

    private String geminiLlave;
    private int tiempoMaximoSegundos = 30;
    private Proveedor openai = new Proveedor();
    private Proveedor claude = new Proveedor();

    public static class Proveedor {
        private String url;
        private String llave;
        private String modelo;
        private double precioEntradaMillon;
        private double precioSalidaMillon;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getLlave() {
            return llave;
        }

        public void setLlave(String llave) {
            this.llave = llave;
        }

        public String getModelo() {
            return modelo;
        }

        public void setModelo(String modelo) {
            this.modelo = modelo;
        }

        public double getPrecioEntradaMillon() {
            return precioEntradaMillon;
        }

        public void setPrecioEntradaMillon(double precioEntradaMillon) {
            this.precioEntradaMillon = precioEntradaMillon;
        }

        public double getPrecioSalidaMillon() {
            return precioSalidaMillon;
        }

        public void setPrecioSalidaMillon(double precioSalidaMillon) {
            this.precioSalidaMillon = precioSalidaMillon;
        }
    }

    public String getGeminiLlave() {
        return geminiLlave;
    }

    public void setGeminiLlave(String geminiLlave) {
        this.geminiLlave = geminiLlave;
    }

    public int getTiempoMaximoSegundos() {
        return tiempoMaximoSegundos;
    }

    public void setTiempoMaximoSegundos(int tiempoMaximoSegundos) {
        this.tiempoMaximoSegundos = tiempoMaximoSegundos;
    }

    public Proveedor getOpenai() {
        return openai;
    }

    public void setOpenai(Proveedor openai) {
        this.openai = openai;
    }

    public Proveedor getClaude() {
        return claude;
    }

    public void setClaude(Proveedor claude) {
        this.claude = claude;
    }
}
