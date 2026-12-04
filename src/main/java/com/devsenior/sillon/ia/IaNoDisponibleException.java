package com.devsenior.sillon.ia;

import com.devsenior.sillon.compartido.excepciones.ServicioNoDisponibleException;

public class IaNoDisponibleException
        extends ServicioNoDisponibleException {

    public IaNoDisponibleException() {

        super("Ningún proveedor de IA está disponible en este momento");
    }
}