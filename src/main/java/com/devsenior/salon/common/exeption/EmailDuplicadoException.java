package com.devsenior.salon.common.exeption;
public class EmailDuplicadoException extends RuntimeException {

  public EmailDuplicadoException(String mensaje) {
    super(mensaje);
  }
}