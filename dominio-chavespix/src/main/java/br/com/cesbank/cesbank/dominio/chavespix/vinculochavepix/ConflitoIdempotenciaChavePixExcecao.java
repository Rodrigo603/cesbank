package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

public final class ConflitoIdempotenciaChavePixExcecao extends IllegalStateException {
  public ConflitoIdempotenciaChavePixExcecao() {
    super("requestId já utilizado com dados ou operação diferentes");
  }
}