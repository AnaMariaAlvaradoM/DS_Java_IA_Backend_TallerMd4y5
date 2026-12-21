package com.devsenior.salon.ia.provider;


import com.devsenior.salon.ia.model.RespuestaIa;

public interface ProveedorIa {

    String nombre();

    RespuestaIa responder(
            String instrucciones,
            String mensaje);
}