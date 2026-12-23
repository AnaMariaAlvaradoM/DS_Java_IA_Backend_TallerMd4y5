package com.devsenior.salon.auth.dto;

import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegistroSalonRequest {
    @NotBlank
    private String nombreSalon;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(min = 8)
    private String password;

    @NotBlank
    private String telefono;

    @NotBlank
    private String ciudad;

    @NotBlank
    private String direccion;

    @NotBlank
    @JsonProperty("nombreDueno")
    private String nombreDueno;

    @NotBlank
    @JsonProperty("apellidoDueno")
    private String apellidoDueno;


        public String getNombreSalon() {
            return nombreSalon;
        }

        public void setNombreSalon(String nombreSalon) {
            this.nombreSalon = nombreSalon;
        }

        public String getNombreDueno() {
            return nombreDueno;
        }

        public void setNombreDueno(String nombreDueno) {
            this.nombreDueno = nombreDueno;
        }

        public String getApellidoDueno() {
            return apellidoDueno;
        }

        public void setApellidoDueno(String apellidoDueno) {
            this.apellidoDueno = apellidoDueno;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getTelefono() {
            return telefono;
        }

        public void setTelefono(String telefono) {
            this.telefono = telefono;
        }

        public String getCiudad() {
            return ciudad;
        }

        public void setCiudad(String ciudad) {
            this.ciudad = ciudad;
        }

        public String getDireccion() {
            return direccion;
        }

        public void setDireccion(String direccion) {
            this.direccion = direccion;
        }
}

