package com.devsenior.salon.ia.config;


import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "sillon.ia")
public class ConfiguracionIa {

    private Proveedor openai = new Proveedor();
    private Proveedor claude = new Proveedor();
    private Integer timeoutSegundos = 30;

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

    public Integer getTimeoutSegundos() {
        return timeoutSegundos;
    }

    public void setTimeoutSegundos(Integer timeoutSegundos) {
        this.timeoutSegundos = timeoutSegundos;
    }

    public static class Proveedor {

        private String nombre;
        private String url;
        private String llave;
        private String modelo;
        private Double costoEntradaPorMillon = 0.0;
        private Double costoSalidaPorMillon = 0.0;

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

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

        public Double getCostoEntradaPorMillon() {
            return costoEntradaPorMillon;
        }

        public void setCostoEntradaPorMillon(
                Double costoEntradaPorMillon) {

            this.costoEntradaPorMillon =
                    costoEntradaPorMillon;
        }

        public Double getCostoSalidaPorMillon() {
            return costoSalidaPorMillon;
        }

        public void setCostoSalidaPorMillon(
                Double costoSalidaPorMillon) {

            this.costoSalidaPorMillon =
                    costoSalidaPorMillon;
        }
    }
}